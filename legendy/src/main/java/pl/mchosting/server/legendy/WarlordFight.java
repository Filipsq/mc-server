package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.CAMP;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.random.RandomGenerator;
import pl.mchosting.server.legendy.DangerShape.Ground;

/**
 * The fight with the goblin king in the yard of his war {@link Lair#CAMP}. He walks the same floor as the party and
 * charges like a bull: whoever stands before one of the four old trunks and steps aside sees him run his horns into it,
 * and that is when he is hit.
 *
 * <p>Between his blows he has three great feats: he charges until a trunk stops him, he sits behind a wall of shields for
 * as long as his war drums beat, and his catapults pound every other part of the yard.
 *
 * <p>{@link WarlordStage} shows it and {@link WarlordMotion} moves him.
 */
final class WarlordFight extends DuelFight<WarlordFight.Act> {
    /** What he is doing. */
    enum Act implements Step {
        ENTER,
        WATCH,
        CHOP,
        SWEEP,
        WHIRL,
        RUSH,
        LEAP,
        BOMBS,
        BULL("szarza"),
        DRUMS("bebny"),
        SIEGE("katapulty"),
        RAGE,
        STUN;

        private final String word;

        Act() {
            this(null);
        }

        Act(String word) {
            this.word = word;
        }

        @Override
        public String word() {
            return word;
        }
    }

    /** One of the old trunks. A charge at full rage fells it. */
    static final class Trunk {
        final double x, z;
        /** The ticks in which something has hit it last and in which he felled it; -1 for never. */
        int struck = -1, fell = -1;
        /** Which way it falls. */
        double wayX, wayZ;

        Trunk(double x, double z) {
            this.x = x;
            this.z = z;
        }

        boolean stands() {
            return fell < 0;
        }

        /** Whether it comes down on this spot. */
        boolean crushes(double px, double pz) {
            double along = (px - x) * wayX + (pz - z) * wayZ;
            return along > 0 && along <= LONG && Math.abs((px - x) * wayZ - (pz - z) * wayX) <= Lair.TRUNK - .2;
        }
    }

    /**
     * A charge: from where he stands straight on until something stops him.
     *
     * @param length blocks he runs
     * @param into the trunk that stops him, or null
     * @param leaves the tick in which he sets out, {@code ends} the one in which he is stopped
     */
    record Rush(double x, double z, double wayX, double wayZ, double length, Trunk into, int leaves, int ends) {
        /** Half the width of the lane, blocks he runs in a tick, and ticks until he runs that fast. */
        static final double HALF = 2.1, FAST = 1.1;

        private static final int GATHERS = 4;

        static int takes(double length) {
            return Math.max(3, (int) Math.ceil(length / FAST + GATHERS / 2.0));
        }

        /** How far he has come. */
        double run(double now) {
            double t = Math.clamp(now - leaves, 0, ends - leaves), all = ends - leaves;
            // Slow for the first moment, then as fast as it takes to be there in time.
            double at = t < GATHERS ? t * t / (2 * GATHERS) : t - GATHERS / 2.0;
            double whole = all < GATHERS ? all * all / (2 * GATHERS) : all - GATHERS / 2.0;
            return length * at / whole;
        }

        double along(double px, double pz) {
            return (px - x) * wayX + (pz - z) * wayZ;
        }

        /** How far to the side of the lane's middle a spot is. */
        double aside(double px, double pz) {
            return (px - x) * wayZ - (pz - z) * wayX;
        }

        boolean covers(double px, double pz) {
            double along = along(px, pz);
            return along >= -1.5 && along <= length + REACHES && Math.abs(aside(px, pz)) <= HALF;
        }
    }

    /** A war drum. Every beat of it sends a ring over the floor. */
    static final class Drum {
        static final double RADIUS = 1.5;

        final double x, z;
        final int born;
        /** From 1 down to 0, when it bursts. */
        double health = 1;

        Drum(double x, double z, int born) {
            this.x = x;
            this.z = z;
            this.born = born;
        }

        boolean whole() {
            return health > 0;
        }
    }

    /** A boulder one of the catapults has shot: it comes down in the middle of ground that is hit as a whole. */
    record Boulder(double x, double z, int from, int born, int hit) {}

    private static final int CHOP_HURTS = 20, SWEEP_HURTS = 18, WHIRL_HURTS = 12, RUSH_HURTS = 22, LEAP_HURTS = 22;
    private static final int BOMB_HURTS = 14, QUAKE_HURTS = 12, BULL_HURTS = 26, FALLS_HURTS = 18, BEAT_HURTS = 10;
    private static final int LANDS_HURTS = 14, BOULDER_HURTS = 24, NOVA_HURTS = 40;

    /** Ticks: the entrance, his leap from the throne, where that ends, and his roar. */
    static final int ENTRANCE = 108, JUMPS = 46, ALIGHTS = 64, ROAR = 74;
    /** Where his throne stands, outside the yard, and where he comes down from it. */
    static final double THRONE = -25, FOOT = -12.5;

    /** How far his horns reach ahead of him in a charge, and how near he comes to the middle of a trunk. */
    static final double REACHES = 3.4, BUTTS = Lair.TRUNK + 2.6;
    /** A trunk whose middle is no farther than this from the middle of his lane is in his way. */
    private static final double MEETS = Lair.TRUNK + .4;
    /** How far a trunk that falls reaches. */
    static final double LONG = 12.5;

    /** Ticks a trunk takes to fall. */
    static final int TOPPLES = 24;

    /** He does not come nearer than this to the wall or to the middle of a trunk. */
    private static final double SHY = 3.6, KEEPS = Lair.TRUNK + 1.5;

    /** A blow that lands on him while nothing is wrong with him: his hide is thick. */
    static final double HIDE = .75;

    /** Where he is and which way he looks: 0 is south, a quarter turn east. */
    double x, z = THRONE, faces;
    /** Where the act or the step under way began. */
    double fromX, fromZ = THRONE, fromFaces;

    final List<Trunk> trunks =
            Arrays.stream(Lair.TRUNKS).map(at -> new Trunk(at[0], at[1])).toList();
    final List<Drum> drums = new ArrayList<>();
    final List<Boulder> boulders = new ArrayList<>();
    /** The charge under way, or null while nobody knows yet where it goes. */
    Rush rush;

    private final boolean lesson;

    /**
     * @param threshold the share of health at which the second phase begins
     * @param awakened the fight goes on in the second phase
     * @param lesson the fight of the tutorial: one feat, and he never gets to his second phase
     */
    WarlordFight(RandomGenerator random, double threshold, boolean awakened, boolean lesson) {
        super(CAMP, random, awakened, Act.ENTER, Act.WATCH, Act.STUN, ENTRANCE);
        this.lesson = lesson;
        if (lesson) {
            gate(.6, Act.BULL);
            return;
        }
        if (!awakened) {
            gate(threshold + (1 - threshold) * .6, Act.BULL);
            gate(threshold, Act.DRUMS);
        }
        gate(threshold * .64, Act.SIEGE);
        gate(threshold * .28, Act.BULL);
    }

    // ---------------------------------------------------------------- what the others ask

    /** Everything that hits him hits all of him: he has no other parts than {@link Part#HEAD}. */
    @Override
    double share(Part part) {
        if (part != Part.HEAD) return 0;
        return switch (act()) {
            case ENTER, DRUMS, SIEGE, RAGE -> 0;
            case STUN -> dazed;
            case BULL -> sticks() ? 1.5 : 0;
            case RUSH, CHOP, SWEEP, WHIRL -> sticks() ? 1.5 : HIDE;
            default -> HIDE;
        };
    }

    /** Whether his horns or his axe are stuck now. */
    boolean sticks() {
        return switch (act()) {
            case RUSH, BULL -> rush != null && rush.into != null && stuck(impact);
            case CHOP -> chopped == chops && stuck(impact);
            case SWEEP, WHIRL -> stuck(impact);
            default -> false;
        };
    }

    @Override
    boolean immune() {
        return act() == Act.RAGE || super.immune() && !sticks();
    }

    private int standing() {
        return (int) trunks.stream().filter(Trunk::stands).count();
    }

    /** Whether the party has to lead him to one of the trunks now. */
    boolean leads() {
        return switch (act()) {
            case BULL -> leapt < 0 && crashes < needs && !sticks();
            case RUSH -> lesson && !sticks();
            case WHIRL -> at < impact;
            default -> false;
        };
    }

    /** Whether he is up at his throne, where nobody gets. */
    boolean enthroned() {
        return z < CAMP.north - 1;
    }

    @Override
    boolean threatens(double px, double pz) {
        return super.threatens(px, pz) || whirling() && Math.hypot(px - x, pz - z) < WHIRLS + 1.2;
    }

    @Override
    String hint() {
        return switch (act()) {
            case RUSH, BULL -> {
                if (sticks()) yield "ROGI UTKNĘŁY W PNIU • bij";
                if (leapt >= 0) yield null;
                String says = "SZARŻA • stań przed pniem i odskocz";
                yield act() == Act.RUSH ? lesson ? says : null : needs > 1 ? says + " " + crashes + "/" + needs : says;
            }
            case LEAP -> rings.isEmpty() ? null : "WSTRZĄS • podskocz";
            case WHIRL -> whirling() ? "WIRUJĄCY TOPÓR • zwab go na pień" : null;
            case DRUMS ->
                at < BEGINS || at >= TIME
                        ? null
                        : "BĘBNY WOJENNE • podskocz nad falą i rozbij "
                                + drums.stream().filter(drum -> !drum.whole()).count() + "/" + drums.size();
            case SIEGE -> at < OPENS || at >= LAST ? null : "KATAPULTY • stań tam, gdzie właśnie spadło";
            case STUN -> dazed > 1.4 ? "OGŁUSZONY • bij" : null;
            default -> null;
        };
    }

    @Override
    double clock() {
        return act() == Act.DRUMS && at >= BEGINS ? Math.clamp((TIME - at) / (double) (TIME - BEGINS), 0, 1) : -1;
    }

    // ---------------------------------------------------------------- the clock

    @Override
    void play() {
        for (Trunk trunk : trunks)
            if (trunk.fell >= 0 && now == trunk.fell + TOPPLES)
                strike(trunk::crushes, FALLS_HURTS, true, trunk.x, trunk.z);
        switch (act()) {
            case ENTER -> glide(JUMPS, ALIGHTS, 0, -9.5, 0);
            case WATCH -> strolls();
            case CHOP -> chops();
            case SWEEP -> {
                if (at == impact) strike((px, pz) -> swept(px, pz, faces), SWEEP_HURTS, true, x, z);
            }
            case WHIRL -> whirls();
            case RUSH -> rushes();
            case LEAP -> leaps();
            case BOMBS -> hurls();
            case BULL -> bull();
            case DRUMS -> drums();
            case SIEGE -> siege();
            case RAGE -> awakened |= at == BURST;
            default -> {}
        }
    }

    @Override
    void clear() {
        rings.clear();
        drums.clear();
        boulders.clear();
        rush = null;
        leapt = -1;
    }

    @Override
    Act after(Act feat) {
        return feat == Act.DRUMS && !awakened ? Act.RAGE : null;
    }

    @Override
    boolean repeats(Act feat) {
        return switch (feat) {
            case BULL -> standing() > 2;
            case SIEGE -> true;
            default -> false;
        };
    }

    /** He uses the time to come closer. */
    @Override
    int rests() {
        return enthroned() ? 6 : turn == 0 ? 10 : 46;
    }

    @Override
    Act choose() {
        if (enthroned()) return Act.LEAP;
        Act[] turns = lesson
                ? new Act[] {Act.RUSH, Act.CHOP, Act.LEAP, Act.SWEEP}
                : awakened
                        ? new Act[] {Act.RUSH, Act.CHOP, Act.WHIRL, Act.LEAP, Act.BOMBS, Act.SWEEP}
                        : new Act[] {Act.RUSH, Act.CHOP, Act.LEAP, Act.SWEEP, Act.BOMBS};
        Act what = turns[turn++ % turns.length];
        // An axe does not get to those who keep away from him, but he does.
        boolean far = far(prey()) > AXE + 1.5;
        return far && (what == Act.CHOP || what == Act.SWEEP) ? turn % 2 == 0 ? Act.LEAP : Act.RUSH : what;
    }

    @Override
    void start(Act what) {
        switch (what) {
            case CHOP, SWEEP, WHIRL, RUSH, BOMBS, BULL -> z = Math.max(z, FOOT);
            default -> {}
        }
        fromX = x;
        fromZ = z;
        fromFaces = faces;
        rush = null;
        leapt = again = -1;
        impact = NEVER;
        length = 1000;
        switch (what) {
            case CHOP -> {
                chops = awakened ? 3 : 2;
                chopped = 0;
                open = awakened ? 42 : 52;
                lifts(awakened ? 19 : 24);
            }
            case SWEEP -> {
                impact = awakened ? 22 : 27;
                open = awakened ? 34 : 42;
                faces = way(prey());
                marks.add(new Mark(
                        (px, pz) -> CAMP.inside(px, pz) && swept(px, pz, faces),
                        (px, pz) -> Math.hypot(px - x, pz - z),
                        now,
                        now + impact));
                length = impact + open + 12;
            }
            case RUSH -> {
                rushing = awakened ? 2 : 1;
                sets(16, awakened ? 18 : 25);
            }
            case LEAP -> {
                impact = awakened || enthroned() ? 32 : 36;
                double[] goal = free(prey().x(), prey().z());
                goalX = goal[0];
                goalZ = goal[1];
                circle(goalX, goalZ, STOMPS, impact);
                length = impact + 30;
            }
            case WHIRL -> {
                bitten = null;
                // He makes room for the axe first.
                double[] goal = roomy();
                goalX = goal[0];
                goalZ = goal[1];
                aim = Math.atan2(prey().x() - goalX, prey().z() - goalZ);
                circle(goalX, goalZ, WHIRLS, SPINS);
            }
            case BOMBS -> length = FIRST + (awakened ? 6 : 4) * EACH + (awakened ? 14 : FUSE - 6);
            case BULL -> {
                crashes = tried = 0;
                needs = Math.min(awakened ? 2 : 1, standing());
                sets(46, 25);
            }
            case RAGE -> length = 56;
            default -> {}
        }
    }

    /** Longer than any act takes. */
    private static final int NEVER = 100000;

    // ---------------------------------------------------------------- how he gets about

    private double far(Prey prey) {
        return Math.hypot(prey.x() - x, prey.z() - z);
    }

    private double way(Prey prey) {
        return far(prey) < .1 ? faces : Math.atan2(prey.x() - x, prey.z() - z);
    }

    private static double between(double from, double to) {
        return Math.IEEEremainder(to - from, 2 * Math.PI);
    }

    private void turns(double goal, double fast) {
        faces += Math.clamp(between(faces, goal), -fast, fast);
    }

    /** Which way to go so as not to run into a trunk. */
    private double around(double goal) {
        for (Trunk trunk : trunks) {
            double far = Math.hypot(trunk.x - x, trunk.z - z);
            if (far > 8) continue;
            double off = between(Math.atan2(trunk.x - x, trunk.z - z), goal);
            double half = Math.asin(Math.min(1, KEEPS / far));
            if (Math.abs(off) < half) return goal + (off < 0 ? -1 : 1) * (half - Math.abs(off));
        }
        return goal;
    }

    /** A step of so many blocks, as good as he can turn. */
    private void walks(double goal, double step, double fast) {
        goal = around(goal);
        turns(goal, fast);
        double k = Math.max(0, Math.cos(between(faces, goal)));
        moves(faces, step * k, step);
    }

    /** Goes so many blocks one way, or as near to that as he has room, but never faster than that. */
    private void moves(double way, double step, double most) {
        double[] to = free(x + step * Math.sin(way), z + step * Math.cos(way));
        double far = Math.hypot(to[0] - x, to[1] - z), k = far > 1.2 * most ? 1.2 * most / far : 1;
        x += (to[0] - x) * k;
        z += (to[1] - z) * k;
    }

    /** The nearest place where he has room to stand. */
    private double[] free(double px, double pz) {
        for (Trunk trunk : trunks) {
            double dx = px - trunk.x, dz = pz - trunk.z, far = Math.hypot(dx, dz);
            if (far >= KEEPS) continue;
            if (far < .05) {
                dx = -trunk.x;
                dz = -trunk.z;
                far = Math.hypot(dx, dz);
            }
            px = trunk.x + dx / far * KEEPS;
            pz = trunk.z + dz / far * KEEPS;
        }
        double out = Math.hypot(px, pz), most = CAMP.side - SHY;
        return out <= most ? new double[] {px, pz} : new double[] {px / out * most, pz / out * most};
    }

    /** He is on his way from where the act began to somewhere, and turns meanwhile. */
    private void glide(int from, int to, double goalX, double goalZ, double goalFaces) {
        if (at < from || at > to) return;
        double k = (at - from) / (double) (to - from);
        x = fromX + (goalX - fromX) * k;
        z = fromZ + (goalZ - fromZ) * k;
        faces = fromFaces + between(fromFaces, goalFaces) * Math.min(1, 1.4 * k);
    }

    /** So near he comes to somebody before he strikes, and blocks he walks in a tick. */
    private static final double NEAR = 4.4, WALKS = .165, STRIDES = .2;

    private void strolls() {
        if (enthroned()) return;
        double far = far(prey());
        if (far > NEAR) walks(way(prey()), awakened ? STRIDES : WALKS, .09);
        else turns(way(prey()), .09);
        // Near enough to strike: he does not wait any longer than he must.
        if (far < NEAR + .8 && at >= (awakened ? 9 : 16)) length = at;
    }

    // ---------------------------------------------------------------- the axe

    /** How far the axe reaches from where he stands, and half the width of the ground it splits. */
    static final double AXE = 7.6, SPLITS = 1.8;

    /** How many times he strikes, and how many times he has. */
    int chops, chopped;
    /** The tick of the act in which he began to lift the axe, and which way he will look when it comes down. */
    int lifted;

    private double aim;

    private void lifts(int warn) {
        lifted = at;
        impact = at + warn;
        // Whoever gets round him in time is safe there.
        double goal = faces + Math.clamp(between(faces, way(prey())), -1.5, 1.5);
        fromFaces = faces;
        fromX = x;
        fromZ = z;
        double step = Math.clamp(far(prey()) - NEAR, 0, 2.4);
        double[] to = free(x + step * Math.sin(goal), z + step * Math.cos(goal));
        goalX = to[0];
        goalZ = to[1];
        aim = goal;
        marks.add(new Mark(
                (px, pz) -> CAMP.inside(px, pz) && split(px, pz, to[0], to[1], goal),
                (px, pz) -> Math.hypot(px - to[0], pz - to[1]),
                now,
                now + warn));
    }

    private static boolean split(double px, double pz, double x, double z, double way) {
        double dx = px - x, dz = pz - z, ahead = dx * Math.sin(way) + dz * Math.cos(way);
        return ahead > -.4 && ahead <= AXE && Math.abs(dx * Math.cos(way) - dz * Math.sin(way)) <= SPLITS;
    }

    private void chops() {
        if (at <= lifted + 9) glide(lifted, lifted + 9, goalX, goalZ, aim);
        if (at != impact) return;
        strike((px, pz) -> split(px, pz, x, z, faces), CHOP_HURTS, true, x, z);
        if (++chopped < chops) lifts(awakened ? 17 : 21);
        else length = impact + open + 12;
    }

    /** How far the axe reaches when he swings it round, and how far to either side of where he looks. */
    static final double SWEEPS = 7, ROUND = 2.2;

    private boolean swept(double px, double pz, double way) {
        double dx = px - x, dz = pz - z, far = Math.hypot(dx, dz);
        return far <= SWEEPS && (far < 1.6 || Math.abs(between(way, Math.atan2(dx, dz))) <= ROUND);
    }

    /** Whirling with the axe: how far it reaches, blocks he moves in a tick, and how far he can turn in one. */
    static final double WHIRLS = 5;

    private static final double DRIFTS = .19, VEERS = .055;
    /** So near to the middle of a trunk his axe bites into it. */
    private static final double BITES = Lair.TRUNK + WHIRLS - 1.6;
    /** The tick in which he begins to whirl, and for how long he can. */
    static final int SPINS = 24, WHIRLING = 96;

    /** The nearest place where he can swing the axe round without biting into a trunk at once. */
    private double[] roomy() {
        double[] best = {0, 0};
        for (double px = -17; px <= 17; px += .5)
            for (double pz = -17; pz <= 17; pz += .5) {
                double far = Math.hypot(px, pz);
                for (Trunk trunk : trunks)
                    if (trunk.stands() && Math.hypot(px - trunk.x, pz - trunk.z) < BITES + .4) far = NEVER;
                if (far <= CAMP.side - SHY && Math.hypot(px - x, pz - z) < Math.hypot(best[0] - x, best[1] - z))
                    best = free(px, pz);
            }
        return best;
    }

    /** The trunk his axe is stuck in, or null when he only got dizzy. */
    Trunk bitten;

    private double drifts;

    boolean whirling() {
        return act() == Act.WHIRL && at >= SPINS && at < impact;
    }

    private void whirls() {
        if (at < SPINS) {
            glide(2, 16, goalX, goalZ, aim);
            drifts = faces;
            return;
        }
        if (at >= impact) return;
        drifts += Math.clamp(between(drifts, way(prey())), -VEERS, VEERS);
        moves(drifts, DRIFTS, DRIFTS);
        if ((at - SPINS) % 16 == 0) caught.clear();
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (prey.up() && far(prey) <= WHIRLS && caught.add(i)) hit(i, WHIRL_HURTS, true, x, z);
        }
        for (Trunk trunk : trunks)
            if (trunk.stands() && Math.hypot(trunk.x - x, trunk.z - z) < BITES) {
                bitten = trunk;
                trunk.struck = now;
                faces = Math.atan2(trunk.x - x, trunk.z - z);
            }
        if (bitten == null && at < SPINS + WHIRLING) return;
        impact = at;
        open = bitten != null ? 64 : 38;
        length = at + open + 12;
    }

    // ---------------------------------------------------------------- the charge

    /** The ticks of the act in which this charge began and in which it is clear where it goes, and how long he waits. */
    int set, fixes;

    private int waits;
    /** How many charges are left of a common blow. */
    private int rushing;
    /** Trunks he has to run into, those he has run into, and how many charges he has made in a feat. */
    int needs, crashes;

    private int tried;
    /** The tick of the act in which the next charge begins, or -1. */
    private int again = -1;
    /** The tick of the act in which he leapt up in rage because no trunk would stop him, or -1. */
    int leapt = -1;

    /** He is to charge: he turns to somebody for {@code aims} ticks, then the lane is seen for {@code warns} more. */
    private void sets(int aims, int warns) {
        set = at;
        fixes = at + aims;
        waits = warns;
        again = -1;
        rush = null;
        impact = NEVER;
        caught.clear();
    }

    /** The way to somebody, but he never only brushes past a trunk: either it is in his way or it is not. */
    private double heads(Prey prey) {
        double way = way(prey);
        for (Trunk trunk : trunks) {
            double off = between(way, Math.atan2(trunk.x - x, trunk.z - z)), far = Math.hypot(trunk.x - x, trunk.z - z);
            double aside = far * Math.sin(Math.abs(off));
            if (trunk.stands() && Math.abs(off) < .6 && aside > MEETS && aside < MEETS + 1.4)
                return way + Math.signum(off) * (Math.abs(off) - Math.asin(MEETS / far));
        }
        return way;
    }

    /** The lane through somebody, as far as he can run. */
    Rush lane(Prey prey) {
        double way = heads(prey), wayX = Math.sin(way), wayZ = Math.cos(way);
        double far = Math.max(.2, room(wayX, wayZ, CAMP.side - REACHES - .2));
        Trunk into = null;
        for (Trunk trunk : trunks) {
            double along = (trunk.x - x) * wayX + (trunk.z - z) * wayZ;
            double aside = Math.abs((trunk.x - x) * wayZ - (trunk.z - z) * wayX);
            if (!trunk.stands() || along < 1 || aside > MEETS + .01) continue;
            double stops = Math.max(.5, along - Math.sqrt(BUTTS * BUTTS - aside * aside));
            if (stops > far) continue;
            far = stops;
            into = trunk;
        }
        int leaves = now + waits;
        return new Rush(x, z, wayX, wayZ, far, into, leaves, leaves + Rush.takes(far));
    }

    /** How far it is from him to a circle round the middle of the yard, going one way. */
    private double room(double wayX, double wayZ, double radius) {
        double in = -(x * wayX + z * wayZ);
        return Math.max(0, in + Math.sqrt(Math.max(0, in * in + radius * radius - x * x - z * z)));
    }

    /** Blocks he slides on at most when nothing has stopped him, and for how long. */
    private static final double SLIDES = 1.6;

    private static final int SLIDING = 10;
    /** How far he slides this time. */
    private double slides;

    private void charges(int hurts, boolean dodge) {
        if (at == again) sets(act() == Act.BULL ? 26 : 12, act() == Act.BULL ? 24 : 18);
        if (at < fixes) {
            turns(way(prey()), .2);
            return;
        }
        if (at == fixes) {
            Rush lane = lane(prey());
            rush = lane;
            faces = Math.atan2(lane.wayX, lane.wayZ);
            impact = at + lane.ends - now;
            marks.add(new Mark((px, pz) -> CAMP.inside(px, pz) && lane.covers(px, pz), lane::along, now, lane.ends));
        }
        if (now <= rush.leaves) return;
        double run = rush.run(now), slid = 0;
        if (now == rush.ends)
            slides = rush.into != null ? 0 : Math.min(SLIDES, room(rush.wayX, rush.wayZ, CAMP.side - 2));
        if (now > rush.ends) {
            double k = Math.min(1, (now - rush.ends) / (double) SLIDING);
            slid = slides * k * (2 - k);
        }
        x = rush.x + (run + slid) * rush.wayX;
        z = rush.z + (run + slid) * rush.wayZ;
        if (now > rush.ends) return;
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            double ahead = rush.along(prey.x(), prey.z()) - run, aside = rush.aside(prey.x(), prey.z());
            if (!prey.up() || ahead < -1.4 || ahead > REACHES || Math.abs(aside) > Rush.HALF || !caught.add(i))
                continue;
            // Off the horns to one side, and a little on with him.
            double out = aside < 0 ? -1 : 1,
                    wayX = out * rush.wayZ + .5 * rush.wayX,
                    wayZ = .5 * rush.wayZ - out * rush.wayX;
            hit(new Blow(i, hurts, dodge, wayX, wayZ, .5));
        }
    }

    private void rushes() {
        charges(RUSH_HURTS, true);
        if (at != impact) return;
        if (rush.into != null) {
            rush.into.struck = now;
            open = awakened ? 58 : 72;
            length = at + open + 12;
        } else if (--rushing > 0) again = at + SLIDING + 2;
        else length = at + 26;
    }

    private void bull() {
        if (leapt >= 0) {
            rages();
            return;
        }
        charges(BULL_HURTS, false);
        if (at == length - 1 && crashes == needs) {
            tire();
            return;
        }
        if (at != impact) return;
        tried++;
        if (rush.into != null) {
            crashes++;
            open = 44;
            fells(rush.into, rush.wayX, rush.wayZ);
            if (crashes == needs) length = at + 34;
            else again = at + open + 2;
        } else if (tried < 2 * needs + 2) again = at + SLIDING + 2;
        else leapt = at + SLIDING + 2;
    }

    private void fells(Trunk trunk, double wayX, double wayZ) {
        trunk.struck = trunk.fell = now;
        trunk.wayX = wayX;
        trunk.wayZ = wayZ;
        marks.add(new Mark(
                (px, pz) -> CAMP.inside(px, pz) && trunk.crushes(px, pz),
                (px, pz) -> Math.hypot(px - trunk.x, pz - trunk.z),
                now,
                now + TOPPLES));
    }

    /** Ticks he is in the air before he comes down on the whole yard at once. */
    static final int NOVA = 38;

    /** Nobody has stopped him: he leaps up in rage and shakes the whole yard. */
    private void rages() {
        if (at < leapt) {
            charges(BULL_HURTS, false);
            return;
        }
        if (at == leapt) {
            fromX = x;
            fromZ = z;
            fromFaces = faces;
            impact = at + NOVA;
            everywhere(NOVA);
        }
        glide(leapt + 10, impact, 0, 0, 0);
        if (at != impact) return;
        strike((px, pz) -> true, NOVA_HURTS, false, x, z);
        heals(.06);
        length = at + 20;
    }

    private void everywhere(int warn) {
        marks.add(new Mark(CAMP::inside, Math::hypot, now, now + warn));
    }

    // ---------------------------------------------------------------- the leap

    /** How far around him the ground is hit where he comes down. */
    static final double STOMPS = 4.3;
    /** The tick in which he leaves the ground. */
    static final int CROUCHES = 13;

    private static final double QUAKES = .5;

    private void leaps() {
        if (at < CROUCHES) turns(Math.atan2(goalX - x, goalZ - z), .16);
        if (at == CROUCHES) fromFaces = faces;
        glide(CROUCHES, impact, goalX, goalZ, faces);
        if (at != impact) return;
        strike((px, pz) -> Math.hypot(px - x, pz - z) <= STOMPS, LEAP_HURTS, true, x, z);
        if (awakened) rings.add(new Ring(x, z, QUAKES, now, now + 26, QUAKE_HURTS));
    }

    // ---------------------------------------------------------------- the bombs

    /** The tick of the first bomb, ticks between two of them, and until one has landed and until it bursts. */
    static final int FIRST = 14, EACH = 6, FLIES = 14, FUSE = 46;

    static final double BLAST = 2.5;

    private void hurls() {
        turns(way(prey()), .1);
        int i = (at - FIRST) / EACH;
        if (at < FIRST || (at - FIRST) % EACH != 0 || i >= (awakened ? 6 : 4)) return;
        // One for everybody, the others round them.
        Prey prey = party.get(i % party.size());
        for (int tries = 0; tries < 12; tries++) {
            double far = i < party.size() && tries == 0 ? 0 : 3.4 + 4.6 * random.nextDouble();
            double angle = 2 * Math.PI * random.nextDouble();
            double px = prey.x() + far * Math.sin(angle), pz = prey.z() + far * Math.cos(angle);
            if (CAMP.edge(px, pz) > -.8 || crowded(px, pz, 1.7 * BLAST)) continue;
            falls.add(new Fall(px, pz, BLAST, now, now + FUSE, false));
            return;
        }
    }

    @Override
    int hurts(Fall fall) {
        return BOMB_HURTS;
    }

    // ---------------------------------------------------------------- the war drums

    /** Ticks: he sets out for his throne and is there, and the horn is heard. */
    static final int SETS_OUT = 10, SITS = 32, HORN = 38;
    /** Where the drums come down and when, when the first beat falls, ticks between two, and when time is up. */
    static final double[][] DRUMS = {{-14, .5}, {14, .5}, {0, 13}};

    static final int LANDS = 74, NEXT = 7, BEGINS = 104, PULSE = 40, TIME = BEGINS + 11 * PULSE + 30;
    /** Ticks in which the wave of a beat rises round the drum before it runs. */
    static final int RISES = 10;

    private static final int WARNS = 26;
    private static final double BEATS = .42;

    private void drums() {
        glide(SETS_OUT, SITS, 0, THRONE, 0);
        for (int i = 0; i < DRUMS.length; i++) {
            double px = DRUMS[i][0], pz = DRUMS[i][1];
            int lands = LANDS + i * NEXT;
            if (at == lands - WARNS) circle(px, pz, 2.6, WARNS);
            if (at != lands) continue;
            strike((ox, oz) -> Math.hypot(ox - px, oz - pz) <= 2.6, LANDS_HURTS, false, px, pz);
            drums.add(new Drum(px, pz, now));
        }
        if (at < BEGINS) return;
        if (at < TIME) {
            if (drums.stream().noneMatch(Drum::whole)) {
                tumbles();
                return;
            }
            if ((at - BEGINS) % PULSE == 0)
                for (Drum drum : drums)
                    if (drum.whole())
                        rings.add(new Ring(drum.x, drum.z, BEATS, now + RISES, now + RISES + 20, BEAT_HURTS));
            return;
        }
        if (at == TIME) {
            rings.clear();
            impact = at + 30;
            everywhere(30);
        }
        if (at != impact) return;
        strike((px, pz) -> true, NOVA_HURTS, false, 0, THRONE);
        heals(.06);
        drums.clear();
        length = at + 16;
    }

    /** Somebody hits a drum with a blow worth this share of its whole health. */
    void cracks(Drum drum, double share) {
        // Whatever the weapon is, it takes some blows.
        drum.health = Math.max(0, drum.health - Math.min(share, .26));
        // A broken one takes the wave with it that has only risen round it.
        if (!drum.whole()) rings.removeIf(ring -> ring.born > now && ring.x == drum.x && ring.z == drum.z);
    }

    /** He falls from his throne into the yard and lies there. Nothing hits anybody any more. */
    private void tumbles() {
        rings.clear();
        x = 0;
        z = FOOT;
        faces = 0;
        tire();
    }

    /** The tick of his rage in which it breaks out of him. */
    static final int BURST = 24;

    // ---------------------------------------------------------------- the catapults

    /** Ticks: the first salvo is announced, from one to the next, from the red to the blow; the last boulder of all. */
    static final int OPENS = 44, SALVO = 38, HEEDS = 36, SALVOS = 7, LAST = OPENS + SALVOS * SALVO + 8;

    static final int GREAT = 40;
    /** The width of the strips and squares, and how far apart the boulders come down in them. */
    private static final double STRIP = 5.4, APART = 5;

    static final int CATAPULTS = 4;

    /** The ground a salvo hits: strips one way, then the other, squares, rings. Every second one hits what was safe. */
    static boolean pounded(int salvo, double x, double z) {
        double half = STRIP / 2;
        long column = (long) Math.floor((x + half) / STRIP), row = (long) Math.floor((z + half) / STRIP);
        long field = switch (salvo / 2) {
            case 0 -> column;
            case 1 -> row;
            case 2 -> column + row;
            default -> (long) Math.floor((Math.hypot(x, z) + half) / STRIP);
        };
        return Math.floorMod(field, 2) == salvo % 2;
    }

    private void siege() {
        glide(SETS_OUT, SITS, 0, THRONE, 0);
        for (int i = 0; i < SALVOS; i++) {
            int salvo = i, born = OPENS + i * SALVO;
            Ground ground = (px, pz) -> CAMP.inside(px, pz) && pounded(salvo, px, pz);
            if (at == born) {
                marks.add(new Mark(ground, Math::hypot, now, now + HEEDS));
                aims(ground, now + HEEDS);
            }
            if (at == born + HEEDS) strike(ground, BOULDER_HURTS, false, 0, 0);
        }
        boulders.removeIf(boulder -> now > boulder.hit);
        // Goblins are no gunners: the last and greatest one comes down on their king.
        if (at == LAST) boulders.add(new Boulder(0, THRONE, CATAPULTS, now, now + GREAT));
        if (at == LAST + GREAT) tumbles();
    }

    /** Spreads the boulders of a salvo over the ground it hits. */
    private void aims(Ground ground, int hit) {
        int from = random.nextInt(CATAPULTS);
        for (double px = -4 * APART; px <= 4 * APART; px += APART)
            for (double pz = -4 * APART; pz <= 4 * APART; pz += APART) {
                double tx = px + 1.6 * (random.nextDouble() - .5), tz = pz + 1.6 * (random.nextDouble() - .5);
                if (CAMP.edge(tx, tz) > -1.2 || !ground.hits(tx, tz)) continue;
                int late = random.nextInt(3);
                boulders.add(new Boulder(tx, tz, from++ % CATAPULTS, now, hit - late));
            }
    }
}
