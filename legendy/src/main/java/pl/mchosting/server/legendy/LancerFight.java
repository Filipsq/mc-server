package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.COURT;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;

/**
 * The fight with Avar in the court of the temple of the sun, {@link Lair#COURT}. He is a fencer: he goes round whoever
 * he looks at with the lance pointed at them, thrusts three times through where they stand, and after the last thrust the
 * lance is stuck. Whatever shines or thrusts ends at one of the four obelisks.
 *
 * <p>Between his blows he has three great feats: walls of sand that are open only where the floor is green, a shell of
 * light that breaks when three mirrors throw his own rays back at him, and a ray that goes round like the hand of a clock
 * and spares only the shadows of the obelisks, each of them once.
 *
 * <p>{@link LancerStage} shows it and {@link LancerMotion} moves him.
 */
final class LancerFight extends FootFight<LancerFight.Act> {
    /** What he is doing. */
    enum Act implements Step {
        ENTER,
        WATCH,
        LUNGE,
        WHEEL,
        FAN,
        DIVE,
        RAIN,
        STORM("burza"),
        MIRRORS("lustra"),
        BEAM("promien"),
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

    /** One of the obelisks. The one that has shadowed somebody from the great ray falls, away from the middle. */
    static final class Obelisk {
        final double x, z;
        /** Which way it falls. */
        final double wayX, wayZ;
        /** The ticks in which something has hit it last, and in which the great ray has cracked it so that it falls; or -1. */
        int struck = -1, fell = -1;

        Obelisk(double x, double z) {
            this.x = x;
            this.z = z;
            double far = Math.hypot(x, z);
            wayX = x / far;
            wayZ = z / far;
        }

        boolean stands() {
            return fell < 0;
        }

        /** Whether it comes down on this spot. */
        boolean crushes(double px, double pz) {
            double along = (px - x) * wayX + (pz - z) * wayZ;
            return along > 0 && Math.abs((px - x) * wayZ - (pz - z) * wayX) <= Lair.OBELISK - .2;
        }

        /** Whether it is between the middle of the court and this spot; it still is while the ray goes over it. */
        boolean shadows(double px, double pz, int then) {
            if (!stands() && then > fell + PASSES) return false;
            double far = Math.hypot(px, pz), along = (x * px + z * pz) / Math.max(.1, far);
            return along > 0 && along < far && Math.abs(x * pz - z * px) / far <= Lair.OBELISK - .1;
        }
    }

    /**
     * A lane from somewhere to where a wall or an obelisk ends it.
     *
     * @param into the obelisk that ends it, or null
     */
    record Lane(double x, double z, double wayX, double wayZ, double length, Obelisk into) {
        double along(double px, double pz) {
            return (px - x) * wayX + (pz - z) * wayZ;
        }

        /** How far to the side of its middle a spot is. */
        double aside(double px, double pz) {
            return (px - x) * wayZ - (pz - z) * wayX;
        }

        boolean covers(double px, double pz, double half) {
            double along = along(px, pz);
            return along >= -.8 && along <= length && Math.abs(aside(px, pz)) <= half;
        }
    }

    /**
     * A thrust with which he goes all the way himself.
     *
     * @param run blocks he goes; the lane is longer by his lance
     * @param leaves the tick in which he sets out, {@code ends} the one in which he is there
     */
    record Dash(Lane lane, double run, int leaves, int ends) {
        /** How far he has come. */
        double gone(double now) {
            double k = Math.clamp((now - leaves) / (ends - leaves), 0, 1);
            // He is there in no time and only the last steps are slower.
            return run * k * (1.5 - .5 * k * k);
        }
    }

    /** A wall of sand that crosses the court: it goes over everybody who does not stand in one of its gaps. */
    static final class Wall {
        /** Which way it goes, and how far in a tick. */
        final double wayX, wayZ, fast;
        /** The ticks in which it is announced and in which it sets out. */
        final int born, leaves;
        /** How far to the side of its middle the gaps are. */
        final Set<Double> gaps = new TreeSet<>();

        private final Set<Integer> hit = new HashSet<>();

        Wall(double wayX, double wayZ, double fast, int born, int leaves) {
            this.wayX = wayX;
            this.wayZ = wayZ;
            this.fast = fast;
            this.born = born;
            this.leaves = leaves;
        }

        /** How far beyond the middle of the court it is; negative before it gets there. */
        double at(double now) {
            return -STARTS + fast * Math.max(0, now - leaves);
        }

        double along(double px, double pz) {
            return px * wayX + pz * wayZ;
        }

        double aside(double px, double pz) {
            return px * wayZ - pz * wayX;
        }

        /** The tick in which it gets to a spot. */
        double comes(double px, double pz) {
            return leaves + (along(px, pz) + STARTS) / fast;
        }

        boolean open(double px, double pz) {
            for (double gap : gaps) if (Math.abs(aside(px, pz) - gap) <= GAP) return true;
            return false;
        }

        /** Whether it has yet to come to this spot and is closed there. */
        boolean threatens(double px, double pz, int now) {
            return at(now) - along(px, pz) < THICK && !open(px, pz);
        }
    }

    /** A mirror that lost its sun long ago. Whoever stands before it for a moment turns it to him. */
    static final class Mirror {
        final double x, z;
        /** How far it has turned, from 0 to 1, and the tick in which it was there or -1. */
        double turned;

        int shines = -1;

        Mirror(double x, double z) {
            this.x = x;
            this.z = z;
        }

        boolean near(double px, double pz) {
            return Math.hypot(px - x, pz - z) <= BEFORE;
        }
    }

    private static final int LUNGE_HURTS = 18, WHEEL_HURTS = 18, HILT_HURTS = 14, FAN_HURTS = 16, DIVE_HURTS = 22;
    private static final int FEATHER_HURTS = 12, SAND_HURTS = 26, DEVIL_HURTS = 10, RAY_HURTS = 18, BEAM_HURTS = 32;
    private static final int BURNS_HURTS = 10, FALLS_HURTS = 18, NOVA_HURTS = 40;

    /** Ticks: the entrance, his leap from the stairs of the temple, where that ends, and his salute. */
    static final int ENTRANCE = 104, JUMPS = 50, ALIGHTS = 66, SALUTES = 76;
    /** Where his statue stands, outside the court, and where he comes down. */
    static final double PLINTH = -25.5, FOOT = -9.5;

    /** He does not come nearer than this to the wall or to the middle of an obelisk. */
    private static final double SHY = 2.6, KEEPS = Lair.OBELISK + 1.3;

    private static final List<Pillar> PILLARS = Arrays.stream(Lair.OBELISKS)
            .map(at -> new Pillar(at[0], at[1], KEEPS))
            .toList();

    /** A blow that lands on him while nothing is wrong with him: he wears a good breastplate. */
    static final double PLATE = .75;

    final List<Obelisk> obelisks =
            Arrays.stream(Lair.OBELISKS).map(at -> new Obelisk(at[0], at[1])).toList();
    final List<Wall> walls = new ArrayList<>();
    final List<Mirror> mirrors = new ArrayList<>();
    /** The thrust under way, or null while nobody knows yet where it goes. */
    Dash dash;
    /** The rays that are about to be shot or have just been. */
    final List<Lane> rays = new ArrayList<>();

    /**
     * @param threshold the share of health at which the second phase begins
     * @param awakened the fight goes on in the second phase
     */
    LancerFight(RandomGenerator random, double threshold, boolean awakened) {
        super(COURT, random, awakened, Act.ENTER, Act.WATCH, Act.STUN, ENTRANCE, SHY, PILLARS, 0, PLINTH);
        if (!awakened) {
            gate(threshold + (1 - threshold) * .6, Act.STORM);
            gate(threshold, Act.MIRRORS);
        }
        gate(threshold * .64, Act.BEAM);
        gate(threshold * .28, Act.STORM);
    }

    // ---------------------------------------------------------------- what the others ask

    /** Everything that hits him hits all of him: he has no other parts than {@link Part#HEAD}. */
    @Override
    double share(Part part) {
        if (part != Part.HEAD || immune()) return 0;
        return act() == Act.STUN ? dazed : sticks() ? 1.5 : PLATE;
    }

    /** Whether his lance is stuck now. */
    boolean sticks() {
        return switch (act()) {
            case LUNGE -> (thrusts == 0 || dash != null && dash.lane.into != null) && stuck(impact);
            case DIVE -> stuck(impact);
            default -> false;
        };
    }

    @Override
    boolean immune() {
        return act() == Act.RAGE || super.immune();
    }

    private int standing() {
        return (int) obelisks.stream().filter(Obelisk::stands).count();
    }

    /** The obelisk that keeps the great ray from a spot in a tick of the fight, or null. */
    Obelisk shelter(double px, double pz, int then) {
        for (Obelisk obelisk : obelisks) if (obelisk.shadows(px, pz, then)) return obelisk;
        return null;
    }

    @Override
    boolean threatens(double px, double pz) {
        if (super.threatens(px, pz)) return true;
        double far = Math.hypot(px, pz);
        return switch (act()) {
            case STORM ->
                far < DEVIL && at >= RISES && !walls.isEmpty()
                        || walls.stream().anyMatch(wall -> wall.threatens(px, pz, now));
            case BEAM -> at < OVER && (far < BURNS || shelter(px, pz, now + 1) == null && sweeps(px, pz));
            default -> false;
        };
    }

    @Override
    String hint() {
        return switch (act()) {
            case LUNGE, DIVE -> sticks() ? "LANCA UTKNĘŁA • bij" : null;
            case STORM -> walls.isEmpty() ? null : "BURZA PIASKOWA • stań na zielonym pasie";
            case MIRRORS ->
                mirrors.isEmpty() || at >= TIME
                        ? null
                        : "LUSTRA • stań przy lustrze, aż się obróci " + shining() + "/" + mirrors.size();
            case BEAM ->
                at < CHARGES / 3 || at >= OVER ? null : "PROMIEŃ SŁOŃCA • biegnij za nim od obelisku do obelisku";
            case STUN -> dazed > 1.4 ? "OŚLEPIONY • bij" : null;
            default -> null;
        };
    }

    @Override
    double clock() {
        return act() == Act.MIRRORS && at >= WAKES ? Math.clamp((TIME - at) / (double) (TIME - WAKES), 0, 1) : -1;
    }

    // ---------------------------------------------------------------- the clock

    @Override
    void play() {
        for (Obelisk obelisk : obelisks)
            if (obelisk.fell >= 0 && now == obelisk.fell + TOPPLES)
                strike(obelisk::crushes, FALLS_HURTS, true, obelisk.x, obelisk.z);
        rays.removeIf(ray -> now > shot + 6);
        switch (act()) {
            case ENTER -> glide(JUMPS, ALIGHTS, 0, FOOT, 0);
            case WATCH -> circles();
            case LUNGE -> lunges();
            case WHEEL -> wheels();
            case FAN -> fans();
            case DIVE -> dives();
            case RAIN -> rains();
            case STORM -> storms();
            case MIRRORS -> mirrors();
            case BEAM -> beams();
            case RAGE -> awakened |= at == BURST;
            default -> {}
        }
    }

    @Override
    void clear() {
        walls.clear();
        mirrors.clear();
        rays.clear();
        dash = null;
    }

    @Override
    Act after(Act feat) {
        return feat == Act.MIRRORS && !awakened ? Act.RAGE : null;
    }

    @Override
    boolean repeats(Act feat) {
        return feat == Act.STORM || feat == Act.BEAM && standing() > 2;
    }

    /** He uses the time to get where he can thrust from. */
    @Override
    int rests() {
        return turn == 0 ? 10 : awakened ? 26 : 34;
    }

    @Override
    Act choose() {
        Act[] turns = awakened
                ? new Act[] {Act.LUNGE, Act.RAIN, Act.WHEEL, Act.DIVE, Act.FAN}
                : new Act[] {Act.LUNGE, Act.WHEEL, Act.FAN, Act.LUNGE, Act.DIVE};
        Act what = turns[turn++ % turns.length];
        return what == Act.WHEEL && far(prey()) > OUTER ? Act.LUNGE : what;
    }

    @Override
    void start(Act what) {
        setsOut();
        impact = NEVER;
        length = 1000;
        switch (what) {
            case LUNGE -> {
                thrusts = 3;
                aims(awakened ? 8 : 12, awakened ? 18 : 22);
            }
            case WHEEL -> {
                strokes = 0;
                winds(awakened ? 22 : 26);
            }
            case FAN -> {
                volleys = awakened ? 2 : 1;
                double[] goal = backs();
                goalX = goal[0];
                goalZ = goal[1];
            }
            case DIVE -> aim = random.nextDouble() * Math.PI / 2;
            case RAIN -> length = FIRST + 3 * EACH + 30;
            case STORM -> gather();
            case BEAM -> {
                circle(0, 0, BURNS, BLAZES);
                round = -1;
                begins = faces;
            }
            case RAGE -> length = 58;
            default -> {}
        }
    }

    // ---------------------------------------------------------------- how he gets about

    /** So far from somebody he likes to be: just out of their reach and well within his. */
    private static final double KEEPS_AWAY = 6.2;

    private static final double WALKS = .16, GLIDES = .21;

    /** Which way round he goes: 1 or -1. */
    private int circling = 1;

    /** Sideways round whoever he looks at, and never with his back to them. */
    private void circles() {
        Prey prey = prey();
        double far = far(prey), way = way(prey), off = far - KEEPS_AWAY;
        turns(way, .14);
        if (at == 1) circling = random.nextBoolean() ? 1 : -1;
        // The farther he is from where he likes to be, the more directly he goes there or back.
        double goal = way + circling * Math.PI / 2 * (1 - Math.clamp(off / 3, -1, 1));
        double fast = (awakened ? GLIDES : WALKS) * (off > 3 ? 1.5 : 1);
        double beforeX = x, beforeZ = z;
        moves(around(goal), fast, fast);
        // Whatever is in his way, he goes back the way he came.
        if (Math.hypot(x - beforeX, z - beforeZ) < .4 * fast) circling = -circling;
        if (off < 3 && at >= (awakened ? 12 : 18)) length = Math.min(length, rests());
    }

    /** The lane from somewhere one way, as far as light or a lance gets; what is left of an obelisk ends it too. */
    private Lane lane(double fromX, double fromZ, double way, double longest) {
        double wayX = Math.sin(way), wayZ = Math.cos(way);
        double far = Math.min(longest, room(fromX, fromZ, wayX, wayZ, 0));
        Obelisk into = null;
        for (Obelisk obelisk : obelisks) {
            double along = (obelisk.x - fromX) * wayX + (obelisk.z - fromZ) * wayZ;
            double aside = Math.abs((obelisk.x - fromX) * wayZ - (obelisk.z - fromZ) * wayX);
            if (along < 1 || aside > GRAZES) continue;
            double ends = along - Math.sqrt(Lair.OBELISK * Lair.OBELISK - aside * aside);
            if (ends > far) continue;
            far = Math.max(.5, ends);
            into = obelisk;
        }
        return new Lane(fromX, fromZ, wayX, wayZ, far, into);
    }

    // ---------------------------------------------------------------- three thrusts

    /** How far the lance reaches ahead of him, half the width of a thrust, and blocks he goes on past somebody. */
    static final double REACHES = 7.4, THRUST = 1.5;

    private static final double PAST = 3, FLASH = 2;
    /** A lance or a ray that would only graze an obelisk goes by, but he himself needs so much room beside its middle. */
    private static final double GRAZES = Lair.OBELISK - .3, SQUEEZES = Lair.OBELISK + 1.2;

    /** Thrusts that are still to come after the one under way. */
    int thrusts;
    /** The ticks of the act in which he began to aim, and in which it is clear where he goes. */
    int aimed, fixes;

    private int waits;

    private void aims(int ticks, int warns) {
        aimed = at;
        fixes = at + ticks;
        waits = warns;
        impact = NEVER;
        dash = null;
        thrusts--;
        caught.clear();
    }

    /** The lane through somebody, turned a little where it would only brush past an obelisk. */
    private Lane thrust(Prey prey) {
        double way = way(prey), longest = Math.max(8, far(prey) + PAST) + REACHES;
        for (int i = 0; i < 80; i++) {
            Lane lane = lane(x, z, way + (i % 2 == 0 ? .5 : -.5) * (i + i % 2) * .012, longest);
            if (obelisks.stream().allMatch(obelisk -> obelisk == lane.into || clear(lane, obelisk))) return lane;
        }
        return lane(x, z, way, longest);
    }

    /** Whether he gets past an obelisk on his way. */
    private static boolean clear(Lane lane, Obelisk obelisk) {
        double along = lane.along(obelisk.x, obelisk.z);
        return along < 0
                || along > lane.length - REACHES + SQUEEZES
                || Math.abs(lane.aside(obelisk.x, obelisk.z)) > SQUEEZES;
    }

    private void lunges() {
        if (at < fixes) {
            // He is round again before they are.
            if (at > aimed) turns(way(prey()), .42);
            return;
        }
        if (at == fixes) {
            Lane lane = thrust(prey());
            faces = Math.atan2(lane.wayX, lane.wayZ);
            double run = Math.max(.2, lane.length - REACHES);
            int leaves = now + waits;
            dash = new Dash(lane, run, leaves, leaves + Math.max(4, (int) Math.ceil(run / FLASH)));
            impact = at + dash.ends - now;
            marks.add(new Mark(
                    (px, pz) -> COURT.inside(px, pz) && lane.covers(px, pz, THRUST), lane::along, now, dash.ends));
        }
        if (now <= dash.leaves || at > impact) return;
        double gone = dash.gone(now), before = dash.gone(now - 1);
        x = dash.lane.x + gone * dash.lane.wayX;
        z = dash.lane.z + gone * dash.lane.wayZ;
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            double along = dash.lane.along(prey.x(), prey.z()), aside = dash.lane.aside(prey.x(), prey.z());
            if (!prey.up() || !dash.lane.covers(prey.x(), prey.z(), THRUST)) continue;
            if (along < before - .8 || along > gone + REACHES || !caught.add(i)) continue;
            double out = aside < 0 ? -1 : 1;
            hit(new Blow(
                    i,
                    LUNGE_HURTS,
                    true,
                    .7 * dash.lane.wayX + out * dash.lane.wayZ,
                    .7 * dash.lane.wayZ - out * dash.lane.wayX,
                    .36));
        }
        if (at != impact) return;
        if (dash.lane.into != null) dash.lane.into.struck = now;
        else if (thrusts > 0) {
            again();
            return;
        }
        open = dash.lane.into != null ? 64 : awakened ? 44 : 50;
        length = at + open + 12;
    }

    private void again() {
        aimed = at + 3;
        fixes = aimed + 8;
        waits = awakened ? 16 : 18;
        thrusts--;
        impact = NEVER;
        caught.clear();
    }

    // ---------------------------------------------------------------- the lance goes round

    /** The ring the point of the lance hits, and the circle in which the shaft does afterwards. */
    static final double INNER = 3.4, OUTER = 7.6, HILT = 4.6;

    /** How many times it has gone round. */
    int strokes;
    /** The tick of the act in which he began to wind up for the next one. */
    int wound;

    private boolean wheeled(double px, double pz, int stroke) {
        double far = Math.hypot(px - x, pz - z);
        return stroke % 2 == 0 ? far >= INNER && far <= OUTER : far <= HILT;
    }

    private void winds(int warn) {
        wound = at;
        impact = at + warn;
        int stroke = strokes;
        marks.add(new Mark(
                (px, pz) -> COURT.inside(px, pz) && wheeled(px, pz, stroke),
                (px, pz) -> Math.hypot(px - x, pz - z),
                now,
                now + warn));
    }

    private void wheels() {
        if (at != impact) return;
        int stroke = strokes++;
        strike((px, pz) -> wheeled(px, pz, stroke), stroke % 2 == 0 ? WHEEL_HURTS : HILT_HURTS, true, x, z);
        if (strokes < (awakened ? 3 : 2)) winds(awakened ? 18 : 20);
        else length = at + 30;
    }

    // ---------------------------------------------------------------- the fan of light

    /** Half the width of a ray, how many there are, and how far apart. */
    static final double RAY = 1;

    private static final double SPREAD = .46;
    private static final int RAYS = 5;
    /** The tick in which he has leapt back and in which the rays are seen. */
    static final int LANDS = 12, AIMS = 14;
    /** How many times he still shoots, and the tick in which he has shot last. */
    int volleys;

    int shot = -100;

    /** He makes room between him and whoever he looks at. */
    private double[] backs() {
        Prey prey = prey();
        double way = way(prey) + Math.PI, far = Math.clamp(9.5 - far(prey), 0, 6);
        double[] best = free(x, z);
        // Straight back, or where he has more room.
        for (int i = 0; i < 9 && far > 0; i++) {
            double turn = way + (i % 2 == 0 ? 1 : -1) * (i + 1) / 2 * .4;
            double[] to = free(x + far * Math.sin(turn), z + far * Math.cos(turn));
            if (Math.hypot(to[0] - prey.x(), to[1] - prey.z())
                    > Math.hypot(best[0] - prey.x(), best[1] - prey.z()) + .3) best = to;
        }
        return best;
    }

    private void fans() {
        if (at <= LANDS) {
            rounds(2, LANDS, goalX, goalZ, Math.atan2(prey().x() - goalX, prey().z() - goalZ));
            return;
        }
        if (at == AIMS) spreads(RAYS, awakened ? 22 : 26);
        if (at != impact) return;
        shoots(FAN_HURTS, true);
        if (--volleys > 0) {
            spreads(RAYS - 1, 20);
            return;
        }
        length = at + 26;
    }

    /** So many rays, half of them on either side of where he looks. */
    private void spreads(int count, int warn) {
        if (count == RAYS) faces = way(prey());
        double way = faces;
        aims(
                IntStream.range(0, count)
                        .mapToObj(i -> lane(x, z, way + (i - (count - 1) / 2.0) * SPREAD, NEVER))
                        .toList(),
                warn);
    }

    private void aims(List<Lane> lanes, int warn) {
        rays.clear();
        rays.addAll(lanes);
        shot = now + warn;
        impact = at + warn;
        marks.add(new Mark(
                (px, pz) -> COURT.inside(px, pz) && lit(lanes, px, pz),
                (px, pz) -> Math.hypot(px - lanes.getFirst().x, pz - lanes.getFirst().z),
                now,
                now + warn));
    }

    private static boolean lit(List<Lane> lanes, double px, double pz) {
        for (Lane lane : lanes) if (lane.covers(px, pz, RAY)) return true;
        return false;
    }

    private void shoots(int hurts, boolean dodge) {
        List<Lane> lanes = List.copyOf(rays);
        strike((px, pz) -> lit(lanes, px, pz), hurts, dodge, lanes.getFirst().x, lanes.getFirst().z);
        for (Lane lane : lanes) if (lane.into != null) lane.into.struck = now;
    }

    // ---------------------------------------------------------------- out of the sun

    /** The ticks in which he leaps, in which he is out of sight and in which it is seen where he comes down. */
    static final int LEAPS = 8, HIGH = 20, SEEN = 26;
    /** How far he strikes round himself, how far the light runs from there, and half its width. */
    static final double STRIKES = 3.6, RUNS = 12, BRIGHT = 1.1;

    double aim;

    /** Whether light runs over this spot when he comes down, the way it does first or between that. */
    private boolean bright(double px, double pz, double turn) {
        double dx = px - goalX, dz = pz - goalZ, far = Math.hypot(dx, dz);
        if (far <= STRIKES) return true;
        double sin = Math.sin(aim + turn), cos = Math.cos(aim + turn);
        return far <= RUNS && Math.min(Math.abs(dx * sin + dz * cos), Math.abs(dx * cos - dz * sin)) <= BRIGHT;
    }

    private void dawns(double turn, int warn) {
        marks.add(new Mark(
                (px, pz) -> COURT.inside(px, pz) && bright(px, pz, turn),
                (px, pz) -> Math.hypot(px - goalX, pz - goalZ),
                now,
                now + warn));
    }

    private void dives() {
        if (at == SEEN) {
            double[] goal = free(prey().x(), prey().z());
            goalX = goal[0];
            goalZ = goal[1];
            int warn = awakened ? 22 : 26;
            impact = at + warn;
            dawns(0, warn);
            // Nobody sees him up there.
            x = goalX;
            z = goalZ;
            faces = fromFaces;
        }
        if (at == impact) {
            strike((px, pz) -> bright(px, pz, 0), DIVE_HURTS, true, goalX, goalZ);
            open = awakened ? 48 : 52;
            length = at + open + 12;
            if (awakened) dawns(Math.PI / 4, SECOND);
        }
        if (awakened && at == impact + SECOND)
            strike((px, pz) -> bright(px, pz, Math.PI / 4), FAN_HURTS, true, goalX, goalZ);
    }

    /** Ticks from his blow to that of the light which runs between the first one. */
    static final int SECOND = 20;

    // ---------------------------------------------------------------- feathers of light

    static final int FIRST = 12, EACH = 16;

    private static final int FALLING = 26;
    private static final double FEATHER = 1.9;

    private void rains() {
        turns(way(prey()), .1);
        if (at >= FIRST && at < FIRST + 3 * EACH && (at - FIRST) % EACH == 0) volley(5, FALLING, FEATHER);
    }

    @Override
    int hurts(Fall fall) {
        return FEATHER_HURTS;
    }

    // ---------------------------------------------------------------- the storm

    /** How far from the middle the walls rise, half the width of a gap, and how thick a wall is. */
    static final double STARTS = 21.5, GAP = 2.7, THICK = 1;
    /** How far the sand devil on which he stands reaches. */
    static final double DEVIL = 2.8;
    /** Ticks: he is in the middle, the devil has lifted him, and how long before it sets out a wall is announced. */
    static final int GETS_THERE = 14, RISES = 26, ANNOUNCED = 42;
    /** Where the gaps may be: beside the obelisks and the middle, never behind them. */
    private static final double[] GAPS = {-14, -4.7, 4.7, 14};

    /** How many walls there are, how many have come, ticks from one to the next, and how fast they are. */
    private int many, came, every;

    private double sweeps;
    /** Which side the last one has come from. */
    private int from;

    private void gather() {
        many = awakened ? 4 : 3;
        every = awakened ? 56 : 64;
        sweeps = awakened ? .29 : .25;
        came = 0;
        spins = random.nextBoolean() ? 1 : -1;
        circle(0, 0, DEVIL, RISES);
    }

    private void storms() {
        rounds(2, GETS_THERE, 0, 0, fromFaces);
        int since = at - RISES;
        if (since >= 0 && since % every == 0 && came < many) rise();
        for (Wall wall : walls) sweep(wall);
        if (came > 0 && since % 12 == 0) strike((px, pz) -> Math.hypot(px, pz) < DEVIL, DEVIL_HURTS, false, 0, 0);
        if (came < many || walls.stream().anyMatch(this::pending)) return;
        if (length == 1000) length = at + 14;
        if (at == length - 1) tire();
    }

    /** Whether a wall has not yet gone past everybody. */
    private boolean pending(Wall wall) {
        double at = wall.at(now);
        return at < STARTS && party.stream().anyMatch(prey -> prey.up() && wall.along(prey.x(), prey.z()) > at - THICK);
    }

    private void rise() {
        // The first one comes from where they are not. The next ones come from two sides that meet in a corner, by
        // turns: from the opposite side one would be there too soon for whoever has just let the last one pass.
        if (came == 0) {
            Prey prey = prey();
            from = Math.abs(prey.x()) > Math.abs(prey.z()) ? prey.x() > 0 ? 1 : 3 : prey.z() > 0 ? 0 : 2;
        } else from = Math.floorMod(from + (came % 2 == 1 ? spins : -spins), 4);
        came++;
        Wall wall = new Wall(from % 2 * (2 - from), (from + 1) % 2 * (1 - from), sweeps, now, now + ANNOUNCED);
        for (Prey prey : party) if (prey.up()) wall.gaps.add(gap(wall, prey));
        walls.add(wall);
    }

    /** A gap somebody can get to on foot, though not one they stand in already if there is another. */
    private double gap(Wall wall, Prey prey) {
        double aside = wall.aside(prey.x(), prey.z());
        double reach = 2 + .19 * (wall.comes(prey.x(), prey.z()) - now - 12);
        double[] near = Arrays.stream(GAPS)
                .filter(gap -> Math.abs(gap - aside) < Math.min(reach, 15) && Math.abs(gap - aside) > GAP + 1)
                .toArray();
        if (near.length > 0) return near[random.nextInt(near.length)];
        double best = GAPS[0];
        for (double gap : GAPS) if (Math.abs(gap - aside) < Math.abs(best - aside)) best = gap;
        return best;
    }

    private void sweep(Wall wall) {
        double at = wall.at(now);
        if (now <= wall.leaves) return;
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up() || Math.abs(wall.along(prey.x(), prey.z()) - at) > THICK) continue;
            if (wall.open(prey.x(), prey.z()) || !wall.hit.add(i)) continue;
            hit(new Blow(i, SAND_HURTS, false, wall.wayX, wall.wayZ, .45));
        }
    }

    // ---------------------------------------------------------------- the shell of light and the mirrors

    /** Where whoever turns a mirror stands: the mirrors themselves are a little farther out. */
    static final double[][] MIRRORS = {{-13.5, 0}, {13.5, 0}, {0, 13.5}};
    /** How near to that spot is near enough, and for how many ticks. */
    static final double BEFORE = 2.6;

    static final int TURNS = 28;
    /** Ticks: the mirrors rise, everything begins, from one ray to the next, and when time is up. */
    static final int GROWS = 26, WAKES = 46, PULSE = 44, TIME = WAKES + 440;

    private static final int WARNS = 26;

    int shining() {
        return (int) mirrors.stream().filter(mirror -> mirror.shines >= 0).count();
    }

    private void mirrors() {
        rounds(2, GETS_THERE, 0, 0, 0);
        if (at == GROWS) for (double[] spot : MIRRORS) mirrors.add(new Mirror(spot[0], spot[1]));
        if (at < WAKES) return;
        if (at < TIME) {
            if (at > GETS_THERE) turns(way(prey()), .1);
            for (Mirror mirror : mirrors) turn(mirror);
            if (shining() == mirrors.size()) {
                if (length == 1000) {
                    // The last ray needs a moment to get to him.
                    length = at + 10;
                    marks.clear();
                    rays.clear();
                    impact = NEVER;
                }
                if (at == length - 1) tire();
                return;
            }
            if (at == impact) shoots(RAY_HURTS, false);
            if ((at - WAKES) % PULSE == 0 && at + WARNS < TIME)
                aims(
                        party.stream()
                                .filter(Prey::up)
                                .map(prey -> lane(0, 0, Math.atan2(prey.x(), prey.z()), NEVER))
                                .toList(),
                        WARNS);
            return;
        }
        if (at == TIME) {
            impact = at + 34;
            everywhere(34);
        }
        if (at != impact) return;
        strike((px, pz) -> true, NOVA_HURTS, false, 0, 0);
        heals(.06);
        mirrors.clear();
        length = at + 18;
    }

    private void turn(Mirror mirror) {
        if (mirror.shines >= 0) return;
        if (party.stream().anyMatch(prey -> prey.up() && mirror.near(prey.x(), prey.z())))
            mirror.turned = Math.min(1, mirror.turned + 1.0 / TURNS);
        if (mirror.turned >= 1 - 1e-9) mirror.shines = now;
    }

    private void everywhere(int warn) {
        marks.add(new Mark(COURT::inside, Math::hypot, now, now + warn));
    }

    /** The tick of his rage in which his wings open. */
    static final int BURST = 26;

    // ---------------------------------------------------------------- the great ray

    /** Ticks: the ray sets out, how long it takes once round, and when it has gone round for the last time. */
    static final int CHARGES = 66, ROUND = 110, ROUNDS = 3, OVER = CHARGES + ROUNDS * ROUND;
    /** Half the width of the ray, and how near to him the floor burns from which tick on. */
    static final double WIDE = 1, BURNS = 5.6;

    static final int BLAZES = 36;

    /** Ticks an obelisk takes to fall, and for how many of them it is still a shelter. */
    static final int TOPPLES = 34;

    private static final int PASSES = 12;

    /** Which way round, and where the ray begins. */
    int spins = 1;

    private double begins;
    /** How many times it has gone round, and whether it has cracked an obelisk this time. */
    private int round;

    private boolean cracks;

    /** Which way the great ray points in a tick of the act. */
    double points(double at) {
        return begins + spins * 2 * Math.PI * Math.clamp((at - CHARGES) / ROUND, 0, ROUNDS);
    }

    double points() {
        return points(at);
    }

    /** Whether it burns now, and not only shows where it will. */
    boolean burns() {
        return act() == Act.BEAM && at >= CHARGES && at < OVER;
    }

    /** Ticks until the ray points at a spot, for the first time or again. */
    double comes(double px, double pz) {
        return Math.max(0, CHARGES - at) + ahead(points(), spins, px, pz) * ROUND;
    }

    /** The share of a round from where the ray points to a spot. */
    private static double ahead(double points, int spins, double px, double pz) {
        double turn = spins * (Math.atan2(px, pz) - points) / (2 * Math.PI);
        return turn - Math.floor(turn);
    }

    /** Whether it is on a spot now or will soon be. */
    private boolean sweeps(double px, double pz) {
        double wayX = Math.sin(points()), wayZ = Math.cos(points());
        boolean on = px * wayX + pz * wayZ > 0 && Math.abs(px * wayZ - pz * wayX) <= WIDE;
        return at > GETS_THERE && (on || comes(px, pz) < Math.min(ROUND / 5.0, OVER - at));
    }

    /** It begins between two obelisks, where everybody has the most time to get behind one. */
    private void begins() {
        double most = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < 8; i++) {
            double points = i / 2 * Math.PI / 2, least = Double.MAX_VALUE;
            int way = i % 2 == 0 ? 1 : -1;
            for (Prey prey : party) {
                double best = Double.NEGATIVE_INFINITY;
                for (Obelisk obelisk : obelisks)
                    if (obelisk.stands() && prey.up()) {
                        double far = Math.hypot(1.25 * obelisk.x - prey.x(), 1.25 * obelisk.z - prey.z());
                        best = Math.max(best, ROUND * ahead(points, way, obelisk.x, obelisk.z) - far / .2);
                    }
                if (prey.up()) least = Math.min(least, best);
            }
            if (least <= most) continue;
            most = least;
            begins = points;
            spins = way;
        }
    }

    private void beams() {
        rounds(2, GETS_THERE, 0, 0, fromFaces);
        if (at == GETS_THERE) begins();
        if (at > GETS_THERE) turns(points(), at < CHARGES ? .12 : 1);
        if (at >= BLAZES && at < OVER && (at - BLAZES) % 12 == 0)
            strike((px, pz) -> Math.hypot(px, pz) < BURNS, BURNS_HURTS, false, 0, 0);
        if (burns()) {
            int turn = (at - CHARGES) / ROUND;
            if (turn != round) {
                round = turn;
                cracks = false;
                caught.clear();
            }
            shines(Math.sin(points()), Math.cos(points()));
        }
        if (at == OVER) length = at + 16;
        if (at == length - 1) tire();
    }

    private void shines(double wayX, double wayZ) {
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            double along = prey.x() * wayX + prey.z() * wayZ, aside = prey.x() * wayZ - prey.z() * wayX;
            if (!prey.up() || along < BURNS || Math.abs(aside) > WIDE) continue;
            Obelisk before = shelter(prey.x(), prey.z(), now);
            if (before == null) {
                if (caught.add(i)) hit(new Blow(i, BEAM_HURTS, false, -spins * wayZ, spins * wayX, .4));
            } else if (!cracks && before.stands()) {
                cracks = true;
                fells(before);
            }
        }
    }

    private void fells(Obelisk obelisk) {
        obelisk.fell = obelisk.struck = now;
        marks.add(new Mark(
                (px, pz) -> COURT.inside(px, pz) && obelisk.crushes(px, pz),
                (px, pz) -> Math.hypot(px - obelisk.x, pz - obelisk.z),
                now,
                now + TOPPLES));
    }
}
