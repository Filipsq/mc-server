package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.SHRINE;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.random.RandomGenerator;

/**
 * The fight with the jade kitsune in the courtyard of her shrine, {@link Lair#SHRINE}. She is quick and never where one
 * looks for her: she dissolves into leaves and leaps out of them somewhere else, and in the second phase out of any of
 * the six gates.
 *
 * <p>Between her blows she has three great feats: nine of her, of whom only one casts a shadow, nine flames that guard
 * her until somebody has run through each of them, and a dance from lantern to lantern that has to be danced after her.
 *
 * <p>{@link VixenStage} shows it and {@link VixenMotion} moves her.
 */
final class VixenFight extends FootFight<VixenFight.Act> {
    /** What she is doing. */
    enum Act implements Step {
        ENTER,
        WATCH,
        STALK,
        FAN,
        SWIRL,
        CHARMS,
        GATES,
        MIRRORS("odbicia"),
        FLAMES("plomienie"),
        LANTERNS("lampiony"),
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

    /**
     * The way of a leap over the floor: whoever stands on it is run down.
     *
     * @param reach blocks from where it begins to where it ends
     */
    record Lane(double x, double z, double way, double reach) {
        double x(double along) {
            return x + along * Math.sin(way);
        }

        double z(double along) {
            return z + along * Math.cos(way);
        }

        /** How far along it somebody is, and how far beside it. */
        double along(double px, double pz) {
            return (px - x) * Math.sin(way) + (pz - z) * Math.cos(way);
        }

        double aside(double px, double pz) {
            return (px - x) * Math.cos(way) - (pz - z) * Math.sin(way);
        }

        boolean covers(double px, double pz) {
            double along = along(px, pz);
            return along >= 0 && along <= reach && Math.abs(aside(px, pz)) <= LANE;
        }
    }

    /**
     * One of the flames that fly off her when she whirls about: away from her, and round her a little.
     *
     * @param born when it lets go of her; until then it goes round her, so that everybody sees where it will fly
     */
    record Wisp(double x, double z, double way, int turns, int born) {
        double far(double now) {
            return SPRINGS + FLIES * Math.max(0, now - born);
        }

        private double angle(double now) {
            return way + turns * CIRCLES * (now - born);
        }

        double x(double now) {
            return x + far(now) * Math.sin(angle(now));
        }

        double z(double now) {
            return z + far(now) * Math.cos(angle(now));
        }

        boolean touches(double px, double pz, double now) {
            return now >= born && Math.hypot(px - x(now), pz - z(now)) <= WISP;
        }
    }

    /** Nine paper charms around somebody, with threads of light between them. One thread is missing. */
    record Cage(double x, double z, double turn, int door, int cast) {
        /** Where a charm sticks in the floor. */
        double x(int charm) {
            return x + CAGE * Math.sin(turn + charm * NINTH);
        }

        double z(int charm) {
            return z + CAGE * Math.cos(turn + charm * NINTH);
        }

        /** Whether the threads of it hurt already. */
        boolean hot(int now) {
            return now >= cast + HOT && now <= cast + HOT + SEALED;
        }

        /** Whether somebody at this spot touches the thread from one charm to the next. */
        boolean zaps(double px, double pz) {
            for (int i = 0; i < NINE; i++) {
                if (i == door) continue;
                double dx = x(i + 1) - x(i), dz = z(i + 1) - z(i);
                double k = Math.clamp(((px - x(i)) * dx + (pz - z(i)) * dz) / (dx * dx + dz * dz), 0, 1);
                if (Math.hypot(px - x(i) - k * dx, pz - z(i) - k * dz) < THREAD) return true;
            }
            return false;
        }
    }

    /** One of the nine foxes of whom only one is she. */
    static final class Fox {
        double x, z;
        /** Where it was before its last leap, and the tick in which that began. */
        double fromX, fromZ;

        int leapt = -NEVER;
        /** The tick in which it burst, or -1. */
        int gone = -1;

        Fox(double x, double z) {
            this.x = fromX = x;
            this.z = fromZ = z;
        }

        /** How far its last leap has come, 0 to 1. */
        double leaps(double now) {
            return Math.clamp((now - leapt) / SWAPS, 0, 1);
        }

        double x(double now) {
            return fromX + (x - fromX) * leaps(now);
        }

        double z(double now) {
            return fromZ + (z - fromZ) * leaps(now);
        }

        /** Where the seat of its last leap was goes to somebody else. */
        private void leap(double toX, double toZ, int now) {
            fromX = x;
            fromZ = z;
            x = toX;
            z = toZ;
            leapt = now;
        }

        boolean whole() {
            return gone < 0;
        }
    }

    /** One of the nine flames that guard her: it goes round her until somebody runs through it. */
    static final class Flame {
        final double far, way, pace;
        final int born;
        /** The tick in which it was put out, or -1. */
        int out = -1;

        Flame(double far, double way, double pace, int born) {
            this.far = far;
            this.way = way;
            this.pace = pace;
            this.born = born;
        }

        private double angle(double now) {
            return way + pace / far * (now - born);
        }

        double x(double now) {
            return far * Math.sin(angle(now));
        }

        double z(double now) {
            return far * Math.cos(angle(now));
        }

        boolean burns() {
            return out < 0;
        }
    }

    /** One of the lanterns she dances on, over a plate in the floor. */
    static final class Lantern {
        final double x, z;
        /** The ticks in which it was lit last, in which the party did that, and in which it burst last. */
        int lit = -NEVER, burst = -NEVER;

        private int taken = -NEVER;

        Lantern(double x, double z) {
            this.x = x;
            this.z = z;
        }

        boolean holds(double px, double pz) {
            return Math.hypot(px - x, pz - z) <= PLATE;
        }

        /** Whoever comes to one that the other has just lit does nothing wrong. */
        private boolean spares(int now) {
            return now <= taken + FADED;
        }
    }

    private static final int POUNCE_HURTS = 22, TAILS_HURT = 20, WHIRL_HURTS = 18, WISP_HURTS = 14;
    private static final int CHARMS_HURT = 22, THREAD_HURTS = 6, DASH_HURTS = 20;
    private static final int FALSE_HURTS = 16, PACK_HURTS = 30, RING_HURTS = 12, DOOM_HURTS = 40;
    private static final int WRONG_HURTS = 14, SHATTER_HURTS = 30;

    /** She does everything in nines. */
    static final int NINE = 9;

    static final double NINTH = 2 * Math.PI / NINE;

    /** Where she waits on the beam of the northern gate, and where she comes down from it. */
    static final double RIDGE = -21.2, ALIGHTS_AT = -8;
    /** Ticks: the entrance, when her tails begin to open, when she leaps off the beam, and when she comes down. */
    static final int ENTRANCE = 122, OPENS = 16, JUMPS = 74, ALIGHTS = 92;

    /** She does not come nearer to the wall than this. */
    static final double SHY = 2.7;

    /** The ticks of the act in which nothing is left of her but leaves, and in which she is there again. */
    private int fades, shows;
    /** The tick of the act in which she runs out of breath. */
    private int weary;
    /** What she does next between her feats. */
    private final List<Act> upcoming = new ArrayList<>();

    /**
     * @param threshold the share of health at which the second phase begins
     * @param awakened the fight goes on in the second phase
     */
    VixenFight(RandomGenerator random, double threshold, boolean awakened) {
        super(SHRINE, random, awakened, Act.ENTER, Act.WATCH, Act.STUN, ENTRANCE, SHY, List.of(), 0, RIDGE);
        fades = shows = weary = NEVER;
        if (!awakened) {
            gate(threshold + (1 - threshold) * .6, Act.MIRRORS);
            gate(threshold, Act.FLAMES);
        }
        gate(threshold * .64, Act.LANTERNS);
        gate(threshold * .28, Act.MIRRORS);
    }

    // ---------------------------------------------------------------- what the others ask

    @Override
    double share(Part part) {
        if (immune() || hidden()) return 0;
        if (act() == Act.STUN) return dazed;
        return tired() ? 1.5 : 1;
    }

    /** Whether nothing of her is to be seen. */
    boolean hidden() {
        return at >= fades && at < shows;
    }

    /** Ticks since she began to dissolve or to come back, whichever is later; negative as long as she does neither. */
    int fading() {
        return at - fades + FADES;
    }

    /** The tick of the act in which she is there again. */
    int shows() {
        return shows;
    }

    /** Whether she is out of breath now and lies open. */
    boolean tired() {
        return at >= weary && at < weary + open;
    }

    @Override
    boolean immune() {
        return act() == Act.RAGE || super.immune();
    }

    @Override
    boolean threatens(double px, double pz) {
        if (super.threatens(px, pz)) return true;
        for (Wisp wisp : wisps) if (wisp.touches(px, pz, now + 1)) return true;
        if (cage != null && cage.hot(now + 1) && cage.zaps(px, pz)) return true;
        if (!asks()) return false;
        for (Lantern lantern : lanterns)
            if (lantern != lanterns.get(dance[danced]) && !lantern.spares(now + 1) && lantern.holds(px, pz))
                return true;
        return false;
    }

    @Override
    String hint() {
        return switch (act()) {
            case STALK -> tired() ? "ZARYŁA ŁAPAMI • bij" : null;
            case FAN -> tired() ? "OGONY UTKNĘŁY • bij" : null;
            case SWIRL -> tired() ? "KRĘCI JEJ SIĘ W GŁOWIE • bij" : null;
            case CHARMS -> tired() ? "CZAR JĄ ZMĘCZYŁ • bij" : cage == null ? null : "TALIZMANY • wyjdź przerwą";
            case GATES -> tired() ? "ZADYSZKA • bij" : null;
            case MIRRORS ->
                at < GATHERS || round >= rounds
                        ? null
                        : "ODBICIA • uderz tę, która rzuca cień " + (round + 1) + "/" + rounds;
            case FLAMES ->
                at < GUARDS || at >= TIME ? null : "STRAŻ OGNI • przebiegnij przez każdy " + out() + "/" + NINE;
            case LANTERNS ->
                dance == null || at < DESCENDS || verse >= verses
                        ? null
                        : asks()
                                ? "TANIEC LAMPIONÓW • powtórz po niej " + danced + "/" + dance.length
                                : "TANIEC LAMPIONÓW • patrz, które zapala";
            case STUN -> dazed > 1.4 ? "OSŁABŁA • bij" : null;
            default -> null;
        };
    }

    @Override
    double clock() {
        return switch (act()) {
            case MIRRORS ->
                searching() ? Math.clamp((limit - since()) / (double) (limit - APPEARS - SETTLES), 0, 1) : -1;
            case FLAMES -> at < GUARDS ? -1 : Math.clamp((TIME - at) / (double) (TIME - GUARDS), 0, 1);
            case LANTERNS -> asks() ? Math.clamp((ripe - now) / (double) (ripe - asked), 0, 1) : -1;
            default -> -1;
        };
    }

    // ---------------------------------------------------------------- the clock

    @Override
    void play() {
        burns();
        switch (act()) {
            case ENTER -> glide(JUMPS, ALIGHTS, 0, ALIGHTS_AT, 0);
            case WATCH -> circles(6.5, awakened ? .24 : .19);
            case STALK -> stalks();
            case FAN -> fans();
            case SWIRL -> swirls();
            case CHARMS -> charms();
            case GATES -> gates();
            case MIRRORS -> mirrors();
            case FLAMES -> flames();
            case LANTERNS -> dances();
            case RAGE -> {
                if (at != BURST) break;
                awakened = true;
                upcoming.clear();
            }
            default -> {}
        }
    }

    @Override
    void clear() {
        cage = null;
        lane = null;
        dashes.clear();
        foxes.clear();
        flames.clear();
        lanterns.clear();
        rings.clear();
        dance = null;
        ripe = 0;
    }

    @Override
    Act after(Act feat) {
        return feat == Act.FLAMES && !awakened ? Act.RAGE : null;
    }

    @Override
    boolean repeats(Act feat) {
        return feat != Act.FLAMES;
    }

    @Override
    int rests() {
        return turn == 0 ? 8 : awakened ? 14 : 22;
    }

    /** She opens each phase with what reaches everybody; what follows comes in another order in every fight. */
    @Override
    Act choose() {
        turn++;
        if (upcoming.isEmpty()) {
            upcoming.addAll(List.of(Act.FAN, Act.CHARMS, Act.SWIRL));
            if (awakened) upcoming.add(Act.STALK);
            Collections.shuffle(upcoming, random);
            upcoming.addFirst(awakened ? Act.GATES : Act.STALK);
        }
        return upcoming.removeFirst();
    }

    @Override
    void start(Act what) {
        setsOut();
        impact = NEVER;
        length = 1000;
        fades = shows = weary = NEVER;
        if (what.feat() || what == Act.RAGE) wisps.clear();
        switch (what) {
            case STALK -> {
                leaps = awakened ? 1 : 0;
                hides();
            }
            case FAN -> comes(6.2);
            case SWIRL -> comes(4.4);
            case CHARMS -> {
                cages = awakened ? 1 : 0;
                casts();
            }
            case GATES -> {
                run = 0;
                double[] gate = Arrays.stream(GATEWAYS)
                        .min((a, b) -> Double.compare(Math.hypot(a[0] - x, a[1] - z), Math.hypot(b[0] - x, b[1] - z)))
                        .orElseThrow();
                goalX = gate[0];
                goalZ = gate[1];
                fades = LEAVES;
            }
            case MIRRORS -> {
                rounds = 3;
                round = failed = 0;
                began = GATHERS;
                fades = GATHERS;
            }
            case LANTERNS -> {
                verses = 2;
                verse = failed = 0;
                began = DESCENDS;
                perched = false;
                hop = -NEVER;
                for (int i = 0; i < LAMPS; i++)
                    lanterns.add(new Lantern(ROUND * Math.sin(lamp(i)), ROUND * Math.cos(lamp(i))));
            }
            case RAGE -> length = 66;
            default -> {}
        }
    }

    /** She runs or leaps to a spot so far from somebody, on her side of them. */
    private void comes(double keeps) {
        Prey prey = prey();
        double way = far(prey) < .1 ? faces + Math.PI : way(prey) + Math.PI;
        double[] to = free(prey.x() + keeps * Math.sin(way), prey.z() + keeps * Math.cos(way));
        if (Math.hypot(to[0] - prey.x(), to[1] - prey.z()) < keeps - 1.5) {
            // Behind her is the wall: from the other side then, where the middle of the courtyard is.
            way = Math.atan2(-prey.x(), -prey.z());
            to = free(prey.x() + keeps * Math.sin(way), prey.z() + keeps * Math.cos(way));
        }
        goalX = to[0];
        goalZ = to[1];
    }

    /** What burns somebody does not throw them anywhere. */
    private void stings(int who, int damage) {
        hit(new Blow(who, damage, false, 0, 0, 0));
    }

    /** Whoever stands on the way of a leap is thrown off it to their side. */
    private void rams(Lane lane, int damage) {
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up() || !lane.covers(prey.x(), prey.z()) || !caught.add(i)) continue;
            double out = lane.aside(prey.x(), prey.z()) < 0 ? -1 : 1;
            double sin = Math.sin(lane.way), cos = Math.cos(lane.way);
            hit(new Blow(i, damage, true, .8 * out * cos + .5 * sin, .5 * cos - .8 * out * sin, .4));
        }
    }

    private void marks(Lane lane, int warn) {
        marks.add(new Mark((px, pz) -> SHRINE.inside(px, pz) && lane.covers(px, pz), lane::along, now, now + warn));
    }

    // ---------------------------------------------------------------- she stalks somebody

    /** Ticks: she dissolves, her tracks run round somebody, and the way of her leap is marked. */
    static final int FADES = 8, TRACKS = 28, WARNS = 28;
    /** Ticks of a leap, and how many of them are over when it hits. */
    static final int LEAPS = 9, HITS = 4;
    /** Half the width of what she runs down, and how far beyond somebody her leap goes. */
    static final double LANE = 1.9;

    private static final double PAST = 6.5;

    /** Leaps that are still to come after the one under way, and the tick of the act in which she vanished for it. */
    int leaps, hid;
    /** The way of the leap under way, or null. */
    Lane lane;

    private void hides() {
        hid = at;
        fades = at + FADES;
        impact = fades + (awakened ? 20 : TRACKS) + WARNS;
        shows = impact - HITS;
        lane = null;
    }

    private void stalks() {
        if (lane == null) {
            // Nobody sees her, only where her paws tread.
            if (at < fades) turns(way(prey()), .2);
            else if (at < impact - WARNS) circles(9, .8);
            else {
                Prey prey = prey();
                faces = way(prey);
                double sin = Math.sin(faces), cos = Math.cos(faces);
                lane = new Lane(x, z, faces, Math.min(far(prey) + PAST, room(x, z, sin, cos, .2)));
                double[] to = free(lane.x(lane.reach), lane.z(lane.reach));
                goalX = to[0];
                goalZ = to[1];
                caught.clear();
                marks(lane, WARNS);
                setsOut();
            }
            return;
        }
        glide(shows, shows + LEAPS, goalX, goalZ, faces);
        if (at == impact) {
            rams(lane, POUNCE_HURTS);
            if (leaps > 0) return;
            weary = shows + LEAPS;
            open = awakened ? 48 : 56;
            length = weary + open + 8;
        }
        if (leaps > 0 && at == impact + 16) {
            leaps--;
            focus();
            hides();
        }
    }

    // ---------------------------------------------------------------- the fan of her tails

    /** Ticks: she gets near somebody, raises her tails, and from one stroke of them to the next. */
    static final int COMES = 14, RAISES = 32, NEXT = 32;
    /** Half the width of what a tail hits, how far the fire runs from it, and the angle from one to the next but one. */
    static final double RAY = 1.2, BURNS = 14, APART = Math.toRadians(40);

    /** Which way the middle of the fan points; she turns her back on it. */
    double fan;

    /** How many tails strike at once: five, and in the second phase the four between them after that. */
    static int rays(boolean second) {
        return second ? 4 : 5;
    }

    static double ray(boolean second, int i) {
        return (i - (rays(second) - 1) / 2.0) * APART;
    }

    private boolean rayed(double px, double pz, boolean second) {
        for (int i = 0; i < rays(second); i++) {
            double way = fan + ray(second, i), dx = px - x, dz = pz - z;
            double along = dx * Math.sin(way) + dz * Math.cos(way);
            if (along > 0 && along <= BURNS && Math.abs(dx * Math.cos(way) - dz * Math.sin(way)) <= RAY) return true;
        }
        return false;
    }

    private void raises(boolean second, int warn) {
        double px = x, pz = z;
        impact = at + warn;
        marks.add(new Mark(
                (mx, mz) -> SHRINE.inside(mx, mz) && rayed(mx, mz, second),
                (mx, mz) -> Math.hypot(mx - px, mz - pz),
                now,
                now + warn));
    }

    private void fans() {
        if (at <= COMES) {
            // The last thing one sees of her is her back.
            double back = Math.atan2(goalX - prey().x(), goalZ - prey().z());
            glide(2, COMES, goalX, goalZ, back);
            if (at < COMES) return;
            faces = back;
            fan = back + Math.PI;
            second = false;
            raises(false, RAISES);
            return;
        }
        if (at != impact) return;
        boolean last = second || !awakened;
        strike((px, pz) -> rayed(px, pz, second), TAILS_HURT, true, x, z);
        if (!last) {
            second = true;
            raises(true, NEXT);
            return;
        }
        weary = at + 2;
        open = awakened ? 48 : 56;
        length = weary + open + 10;
    }

    /** Whether the four tails strike that were left over the first time. */
    boolean second;

    // ---------------------------------------------------------------- she whirls about

    /** How far around her everything burns when she whirls about, and for how many ticks that is marked. */
    static final double WHIRL = 4.8;

    static final int CURLS = 30;
    /** How far from her the flames set out, how fast they go away from her and round her, and how wide they are. */
    static final double SPRINGS = 3.6, FLIES = .15, CIRCLES = .013, WISP = .95;
    /** Ticks from one wave of flames to the next. */
    static final int WAVES = 26;

    final List<Wisp> wisps = new ArrayList<>();
    /** The tick in which a flame burnt somebody last. */
    private final int[] burnt = new int[8];

    private void swirls() {
        if (at <= COMES) {
            glide(2, COMES, goalX, goalZ, Math.atan2(prey().x() - goalX, prey().z() - goalZ));
            if (at < COMES) return;
            impact = at + CURLS;
            circle(x, z, WHIRL, CURLS);
            return;
        }
        if (at == COMES + 6) wave(1, CURLS - 6);
        if (at != impact) return;
        strike((px, pz) -> Math.hypot(px - x, pz - z) <= WHIRL, WHIRL_HURTS, true, x, z);
        if (awakened) wave(-1, WAVES);
        weary = at + (awakened ? WAVES : 0) + 10;
        open = awakened ? 50 : 58;
        length = weary + open + 8;
    }

    /** Nine more flames, which let go of her in so many ticks. */
    private void wave(int turns, int later) {
        double first = random.nextDouble() * NINTH;
        for (int i = 0; i < NINE; i++) wisps.add(new Wisp(x, z, first + i * NINTH, turns, now + later));
    }

    private void burns() {
        wisps.removeIf(wisp -> SHRINE.edge(wisp.x(now), wisp.z(now)) > .4);
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up() || now < burnt[i]) continue;
            for (Wisp wisp : wisps) {
                if (!wisp.touches(prey.x(), prey.z(), now)) continue;
                hit(i, WISP_HURTS, true, wisp.x(now - 4), wisp.z(now - 4));
                burnt[i] = now + 20;
                break;
            }
        }
    }

    // ---------------------------------------------------------------- the cage of charms

    /** How far around somebody the charms come down, and how near one has to be to a thread to feel it. */
    static final double CAGE = 4.4, THREAD = .45;
    /** Ticks: until then they follow somebody, until the threads burn, and from then on until they all burst. */
    static final int FOLLOWS = 8, HOT = 22, SEALED = 52;

    /** Cages that are still to come after the one under way. */
    private int cages;
    /** The one there is now, or null. */
    Cage cage;

    private void casts() {
        cage = null;
        impact = at + HOT + SEALED;
        // Not too near, or she would sit in her own trap.
        double way = far(prey()) < .1 ? faces + Math.PI : way(prey()) + Math.PI, keeps = Math.max(9.5, far(prey()));
        double[] to = free(prey().x() + keeps * Math.sin(way), prey().z() + keeps * Math.cos(way));
        if (Math.hypot(to[0] - prey().x(), to[1] - prey().z()) < 8) {
            way = Math.atan2(-prey().x(), -prey().z());
            to = free(prey().x() + 9.5 * Math.sin(way), prey().z() + 9.5 * Math.cos(way));
        }
        goalX = to[0];
        goalZ = to[1];
        setsOut();
    }

    private void charms() {
        int t = at - impact + HOT + SEALED;
        if (t <= COMES && t > 0) {
            int from = impact - HOT - SEALED;
            glide(from + 2, from + COMES, goalX, goalZ, Math.atan2(prey().x() - goalX, prey().z() - goalZ));
        } else if (at < impact) turns(way(prey()), .08);
        if (t <= FOLLOWS && t >= 0) wraps(t == FOLLOWS);
        if (cage == null) return;
        if (t == HOT - 2) circle(cage.x, cage.z, CAGE - .1, SEALED + 2);
        if (cage.hot(now))
            for (int i = 0; i < party.size(); i++) {
                Prey prey = party.get(i);
                if (!prey.up() || prey.y() > 2.2 || now < zapped[i] || !cage.zaps(prey.x(), prey.z())) continue;
                stings(i, THREAD_HURTS);
                zapped[i] = now + 10;
            }
        if (at != impact) return;
        double fromX = cage.x, fromZ = cage.z;
        strike((px, pz) -> Math.hypot(px - fromX, pz - fromZ) <= CAGE - .1, CHARMS_HURT, true, fromX, fromZ);
        if (cages > 0) {
            cages--;
            focus();
            casts();
            return;
        }
        weary = at + 4;
        open = awakened ? 48 : 56;
        length = weary + open + 8;
    }

    private final int[] zapped = new int[8];

    /** The charms fly round somebody; where they are in the end they come down. */
    private void wraps(boolean last) {
        double[] middle = SHRINE.within(prey().x(), prey().z(), CAGE + .5);
        if (cage != null && !last) {
            cage = new Cage(middle[0], middle[1], cage.turn, cage.door, cage.cast);
            return;
        }
        double turn = cage == null ? random.nextDouble() * NINTH : cage.turn;
        int cast = cage == null ? now : cage.cast;
        // The way out must lead somewhere.
        List<Integer> doors = new ArrayList<>();
        for (int i = 0; i < NINE; i++) {
            double way = turn + (i + .5) * NINTH;
            if (SHRINE.edge(middle[0] + (CAGE + 2.4) * Math.sin(way), middle[1] + (CAGE + 2.4) * Math.cos(way)) < -.6)
                doors.add(i);
        }
        int door = doors.isEmpty() ? 0 : doors.get(random.nextInt(doors.size()));
        cage = new Cage(middle[0], middle[1], turn, door, cast);
    }

    // ---------------------------------------------------------------- through the gates

    /** The middles of the six gates, the one in the south first and from there towards the east. */
    static final double[][] GATEWAYS = new double[6][];

    static {
        for (int i = 0; i < 6; i++)
            GATEWAYS[i] =
                    new double[] {SHRINE.south * Math.sin(i * Math.PI / 3), SHRINE.south * Math.cos(i * Math.PI / 3)};
    }

    /** Ticks: she runs through a gate, and from one run across the courtyard to the next. */
    static final int LEAVES = 20, RUNS = 40;
    /** For how many ticks a run is marked, and how many it takes. */
    static final int LURKS = 33, CROSSES = 11;

    /** Which of three runs comes next. */
    private int run;
    /** The ways of the run under way; the last one is hers, the others belong to her reflections. */
    final List<Lane> dashes = new ArrayList<>();

    private void gates() {
        if (at <= LEAVES) glide(2, LEAVES, goalX, goalZ, Math.atan2(goalX - fromX, goalZ - fromZ));
        if (run < 3 && at == LEAVES + 6 + run * RUNS) lurks();
        if (dashes.isEmpty()) return;
        if (at < impact - HITS) {
            Lane hers = dashes.getLast();
            x = fromX = hers.x;
            z = fromZ = hers.z;
            faces = fromFaces = hers.way;
        }
        glide(impact - HITS, impact - HITS + CROSSES, goalX, goalZ, dashes.getLast().way);
        if (at == impact) for (Lane dash : dashes) rams(dash, DASH_HURTS);
        if (at != impact || run < 3) return;
        weary = impact - HITS + CROSSES;
        open = 58;
        length = weary + open + 8;
    }

    /** She stands in a gate and looks at somebody, and so does a reflection of her in another one or in two. */
    private void lurks() {
        if (run > 0) focus();
        caught.clear();
        dashes.clear();
        Prey prey = prey();
        List<double[]> gates = new ArrayList<>(List.of(GATEWAYS));
        while (dashes.size() <= run && !gates.isEmpty()) {
            double[] gate = gates.remove(random.nextInt(gates.size()));
            double way = Math.atan2(prey.x() - gate[0], prey.z() - gate[1]);
            if (Math.hypot(prey.x() - gate[0], prey.z() - gate[1]) < 8) continue;
            // Two that cross under a small angle would leave no room between them.
            if (dashes.stream().anyMatch(dash -> Math.abs(Math.sin(dash.way - way)) < .6)) continue;
            dashes.add(new Lane(gate[0], gate[1], way, room(gate[0], gate[1], Math.sin(way), Math.cos(way), .1)));
        }
        run++;
        impact = at + LURKS;
        Lane hers = dashes.getLast();
        double[] to = free(hers.x(hers.reach), hers.z(hers.reach));
        goalX = to[0];
        goalZ = to[1];
        fades = at;
        shows = impact - HITS;
        List<Lane> all = List.copyOf(dashes);
        marks.add(new Mark(
                (px, pz) -> SHRINE.inside(px, pz) && all.stream().anyMatch(dash -> dash.covers(px, pz)),
                (px, pz) -> all.stream()
                        .filter(dash -> dash.covers(px, pz))
                        .mapToDouble(dash -> dash.along(px, pz))
                        .min()
                        .orElse(0),
                now,
                now + LURKS));
    }

    // ---------------------------------------------------------------- nine of her

    /** Ticks: she leaps into the middle and falls apart into nine, who come out of the leaves in so many. */
    static final int GATHERS = 26, APPEARS = 14;
    /** And so many until they can be hit: whatever somebody has struck before that does not count. */
    private static final int SETTLES = 10;
    /** How far from the middle they sit, and how wide and how tall they are for a weapon. */
    static final double CIRCLE = 10;
    /** Ticks of a leap from one seat to another. */
    static final int SWAPS = 14;
    /** Ticks from one round to the next, and those of the last warning when nobody has found her. */
    static final int FOUND = 26, POUNCES = 24;
    /** How far around a false one its fire reaches. */
    private static final double FALSE = 6;

    final List<Fox> foxes = new ArrayList<>();
    /** The one that is she. */
    int real;
    /** How many times one has to find her, how many times that is over, and how many of them nobody did. */
    int rounds, round, failed;
    /** The tick of the act in which this round or verse began, and the one of it in which time is up. */
    private int began, limit;
    /** The tick of the act in which she was found in this round or time was up, or -1. */
    private int found = -1;
    /** Whether somebody has found her then. */
    boolean seen;

    private final Set<Integer> touched = new TreeSet<>();
    /** Until this tick no other false one bursts: a blow may well hit two. */
    private int spared;

    /** Ticks since the round or the verse began. */
    int since() {
        return at - began;
    }

    boolean searching() {
        int since = since();
        return act() == Act.MIRRORS && !foxes.isEmpty() && found < 0 && since >= APPEARS + SETTLES && since < limit;
    }

    /** How this round goes: the moon shines, or it comes and goes, or they leap about once it has gone. */
    private int trick() {
        return Math.min(2, awakened ? round + 1 : round);
    }

    /** In how many leaps they change their seats, and in which tick of the round the first of them begins. */
    private int swaps() {
        return trick() < 2 ? 0 : awakened ? 2 + round * 2 : 3;
    }

    private static final int SHELL = 52, EACH = 18;

    /** Whether the moon shines: then she casts a shadow, and no other. */
    boolean moonlit() {
        if (act() != Act.MIRRORS || foxes.isEmpty()) return true;
        int t = since() - APPEARS;
        if (t < 0) return false;
        return switch (trick()) {
            case 0 -> true;
            case 1 -> t % 66 < 30;
            default -> {
                int over = SHELL + swaps() * EACH + 40;
                yield t < SHELL - 8 || t >= over && (t - over) % 60 < 16;
            }
        };
    }

    /** Ticks since this round was decided, by a blow or because time was up; negative as long as it is not. */
    int decided() {
        return found < 0 ? -1 : at - found;
    }

    /** Somebody has struck one of them. */
    void strikes(int fox) {
        if (searching() && foxes.get(fox).whole()) touched.add(fox);
    }

    private void mirrors() {
        if (at <= GATHERS) glide(4, GATHERS - 4, 0, 0, 0);
        if (round >= rounds) return;
        int t = since();
        if (t == 0) sits();
        if (foxes.isEmpty()) return;
        Fox her = foxes.get(real);
        x = her.x(now);
        z = her.z(now);
        faces = Math.atan2(-x, -z);
        if (found >= 0) {
            touched.clear();
            if (at == found + FOUND) goesOn();
            return;
        }
        swap(t - APPEARS - SHELL);
        if (touched.contains(real)) {
            seen = true;
            found = at;
            if (round == rounds - 1) shows = at + 1;
        } else if (!touched.isEmpty() && now >= spared)
            bursts(foxes.get(touched.iterator().next()));
        touched.clear();
        if (found >= 0) return;
        if (t == limit) {
            marks.add(new Mark(SHRINE::inside, (px, pz) -> -Math.hypot(px, pz), now, now + POUNCES));
            impact = at + POUNCES;
        }
        if (at != impact) return;
        strike((px, pz) -> true, PACK_HURTS, false, 0, 0);
        failed++;
        seen = false;
        found = at;
        if (round == rounds - 1) shows = at + 1;
    }

    /** All nine sit down in a circle, she in another place than last time. */
    private void sits() {
        double first = random.nextDouble() * NINTH;
        int last = real;
        while (real == last) real = random.nextInt(NINE);
        foxes.clear();
        for (int i = 0; i < NINE; i++)
            foxes.add(new Fox(CIRCLE * Math.sin(first + i * NINTH), CIRCLE * Math.cos(first + i * NINTH)));
        limit = switch (trick()) {
            case 0 -> 170;
            case 1 -> 210;
            default -> SHELL + swaps() * EACH + 190;
        };
        found = -1;
        impact = NEVER;
        touched.clear();
    }

    /** They change their seats, she always being one of the two. */
    private void swap(int t) {
        if (t < 0 || t % EACH != 0 || t / EACH >= swaps()) return;
        List<Integer> others = new ArrayList<>();
        for (int i = 0; i < NINE; i++) if (i != real && foxes.get(i).whole()) others.add(i);
        if (others.isEmpty()) return;
        int first = others.remove(random.nextInt(others.size()));
        changes(foxes.get(real), foxes.get(first));
        // Two more, so that one has to look closely.
        if (!awakened || others.size() < 2) return;
        int second = others.remove(random.nextInt(others.size()));
        changes(foxes.get(second), foxes.get(others.get(random.nextInt(others.size()))));
    }

    private void changes(Fox one, Fox other) {
        double toX = other.x, toZ = other.z;
        other.leap(one.x, one.z, now);
        one.leap(toX, toZ, now);
    }

    /** A false one goes up in flames, and they leap at whoever has struck it. */
    private void bursts(Fox fox) {
        fox.gone = now;
        spared = now + 9;
        int nearest = -1;
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (prey.up() && (nearest < 0 || far(fox, prey) < far(fox, party.get(nearest)))) nearest = i;
        }
        for (int i = 0; i < party.size(); i++)
            if (party.get(i).up() && (i == nearest || far(fox, party.get(i)) < FALSE))
                hit(i, FALSE_HURTS, false, fox.x, fox.z);
    }

    private static double far(Fox fox, Prey prey) {
        return Math.hypot(prey.x() - fox.x, prey.z() - fox.z);
    }

    private void goesOn() {
        round++;
        began = at;
        foxes.clear();
        found = -1;
        if (round < rounds) {
            sits();
            return;
        }
        if (failed < rounds) {
            tire();
            return;
        }
        heals(.03);
        length = at;
    }

    // ---------------------------------------------------------------- the flames that guard her

    /** Ticks: her flames are lit and nothing hurts her any more, and time is up. */
    static final int GUARDS = 30, TIME = GUARDS + 540;
    /** How far from her the flames go round, and how fast; three of them on each of these ways. */
    private static final double[] WAYS = {4.8, 7.8, 10.8}, PACES = {.09, -.11, .12};
    /** How near to the middle of a flame one has to come to put it out. */
    static final double TOUCHES = 1.4;

    /** Ticks from one ring of fire to the next, how fast it runs, and for how long. */
    private static final int BEATS = 78, RISES = 14;

    private static final double RUSHES = .48;

    final List<Flame> flames = new ArrayList<>();

    /** How many of the flames are out. */
    int out() {
        return NINE - (int) flames.stream().filter(Flame::burns).count();
    }

    private void flames() {
        if (at <= GUARDS) glide(4, GUARDS - 8, 0, 0, 0);
        if (at == GUARDS) {
            double first = random.nextDouble() * 2 * Math.PI;
            for (int i = 0; i < NINE; i++) flames.add(new Flame(WAYS[i % 3], first + i * NINTH, PACES[i % 3], now));
        }
        if (at < GUARDS) return;
        if (at >= TIME) {
            doom();
            return;
        }
        for (Prey prey : party)
            for (Flame flame : flames)
                if (prey.up()
                        && flame.burns()
                        && Math.hypot(prey.x() - flame.x(now), prey.z() - flame.z(now)) <= TOUCHES) flame.out = now;
        if ((at - GUARDS) % BEATS == 34 && at < TIME - 60)
            rings.add(new Ring(0, 0, RUSHES, now + RISES, now + RISES + 42, RING_HURTS));
        if (flames.stream().anyMatch(Flame::burns)) return;
        shown(act());
        stun(124, 1.6);
    }

    /** Nobody has put them all out. */
    private void doom() {
        if (at == TIME) {
            impact = at + 34;
            rings.clear();
            marks.clear();
            marks.add(new Mark(SHRINE::inside, Math::hypot, now, now + 34));
        }
        if (at != impact) return;
        strike((px, pz) -> true, DOOM_HURTS, false, 0, 0);
        heals(.06);
        length = at + 18;
    }

    /** The tick of her rage in which her fire changes its colour. */
    static final int BURST = 34;

    // ---------------------------------------------------------------- the dance of the lanterns

    /** How many lanterns there are, how far from the middle, and how large the plate under each is. */
    static final int LAMPS = 7;

    static final double ROUND = 6, PLATE = 1.35;
    /** Ticks: the lanterns come down, she leaps from one to the next, and from one verse to the next. */
    static final int DESCENDS = 26, NOTE = 13, VERSE = 20;
    /** The tick of a note in which its lantern is lit. */
    static final int LIGHTS = 7;
    /** Ticks of a leap out of the ring on to her gate, where she is in nobody's way, or back into the ring. */
    static final int HOPS = 14;
    /** Ticks a block of the way takes somebody who walks, with something to spare, and those they need to notice. */
    private static final double STEP = 6;

    private static final int NOTICES = 44;
    /** Ticks after which the next lantern shows itself to whoever does not know on, and for how long one stays lit. */
    private static final int HELPS = 110, FADED = 50;

    final List<Lantern> lanterns = new ArrayList<>();
    /** Which lanterns she lights, one after another, or null. */
    int[] dance;
    /** How many of them the party has lit after her. */
    int danced;

    /** Whether she is on her gate or on the way there, and the tick of the act in which she last set out. */
    boolean perched;

    int hop;

    private int verse, verses;
    /** The ticks in which the party was asked to dance, in which its time is up, and of its last right step. */
    private int asked, ripe, stepped;
    /** The plate everybody stands on, or -1. */
    private final int[] stands = new int[8];

    static double lamp(int i) {
        return i * 2 * Math.PI / LAMPS;
    }

    /** Whether it is up to the party to dance now. */
    boolean asks() {
        return act() == Act.LANTERNS && dance != null && danced < dance.length && ripe > 0 && now <= ripe;
    }

    /** The tick of the act in which she asked for that. */
    int asked() {
        return at - now + asked;
    }

    /** The lantern that shows itself because nobody finds it, or null. */
    Lantern helps() {
        return asks() && now > stepped + HELPS ? lanterns.get(dance[danced]) : null;
    }

    private void dances() {
        if (at <= DESCENDS) glide(4, DESCENDS - 6, 0, 0, 0);
        glide(hop, hop + HOPS, 0, perched ? RIDGE : 0, 0);
        if (verse >= verses) {
            // She has come down to them, and has no breath left.
            if (failed < verses && at >= hop + HOPS) tire();
            return;
        }
        if (at < began) return;
        int t = since();
        if (t == 0) writes();
        int show = dance.length * NOTE;
        if (t <= show) {
            leads(t);
            if (t == show) hops(true);
            return;
        }
        if (t == show + 4) asks(now);
        if (asks()) follow();
        if (now == ripe) {
            marks.add(new Mark(SHRINE::inside, (px, pz) -> -Math.hypot(px, pz), now, now + POUNCES));
            impact = at + POUNCES;
        }
        if (at == impact - HOPS) hops(false);
        if (at != impact) return;
        for (Lantern lantern : lanterns) lantern.burst = now;
        strike((px, pz) -> true, SHATTER_HURTS, false, 0, 0);
        failed++;
        sings();
    }

    /** Her dance: from every lantern to another one, but not to the one across the circle too often. */
    private void writes() {
        dance = new int[verse == 0 ? 3 : 5];
        danced = 0;
        ripe = 0;
        impact = NEVER;
        dance[0] = random.nextInt(LAMPS);
        for (int i = 1; i < dance.length; i++) {
            int step = 1 + random.nextInt(random.nextInt(3) == 0 ? 3 : 2);
            dance[i] = Math.floorMod(dance[i - 1] + (random.nextBoolean() ? step : -step), LAMPS);
        }
        setsOut();
    }

    /** She leaps from one to the next, and each is lit when she comes down on it. */
    private void leads(int t) {
        int note = Math.min(t / NOTE, dance.length - 1), into = t - note * NOTE;
        Lantern lantern = lanterns.get(dance[note]);
        if (into == 0) setsOut();
        int from = began + note * NOTE;
        glide(from, from + LIGHTS, lantern.x, lantern.z, Math.atan2(lantern.x - fromX, lantern.z - fromZ));
        if (into == LIGHTS) lantern.lit = now;
    }

    private void hops(boolean up) {
        if (perched == up) return;
        perched = up;
        hop = at;
        setsOut();
    }

    private void asks(int now) {
        Lantern first = lanterns.get(dance[0]);
        double far = 2
                + party.stream()
                        .filter(Prey::up)
                        .mapToDouble(prey -> Math.hypot(prey.x() - first.x, prey.z() - first.z))
                        .max()
                        .orElse(0);
        for (int i = 1; i < dance.length; i++) {
            Lantern from = lanterns.get(dance[i - 1]), to = lanterns.get(dance[i]);
            far += Math.hypot(to.x - from.x, to.z - from.z);
        }
        asked = stepped = now;
        ripe = now + NOTICES + (int) (STEP * far);
        for (int i = 0; i < party.size(); i++) stands[i] = plate(party.get(i));
    }

    /** The plate somebody stands on, or -1. */
    private int plate(Prey prey) {
        for (int i = 0; i < LAMPS; i++) if (prey.up() && lanterns.get(i).holds(prey.x(), prey.z())) return i;
        return -1;
    }

    /** Whoever steps on a plate lights its lantern, or it bursts. */
    private void follow() {
        for (int i = 0; i < party.size() && danced < dance.length; i++) {
            int was = stands[i], is = stands[i] = plate(party.get(i));
            // Whoever stood on the right one from the start only has to stay there.
            boolean waits = is == dance[danced] && now == asked + 10;
            if (is < 0 || is == was && !waits) continue;
            Lantern lantern = lanterns.get(is);
            if (is == dance[danced]) {
                lantern.lit = lantern.taken = stepped = now;
                danced++;
            } else if (!lantern.spares(now)) {
                lantern.burst = now;
                // From now on the right one shows itself.
                stepped = now - HELPS + 20;
                hit(i, WRONG_HURTS, false, lantern.x, lantern.z);
            }
        }
        if (danced == dance.length) {
            ripe = 0;
            sings();
        }
    }

    /** The next verse, or the end of the dance. */
    private void sings() {
        verse++;
        began = at + VERSE;
        hops(false);
        if (verse < verses || failed < verses) return;
        heals(.03);
        length = at + VERSE;
    }

    @Override
    int hurts(Fall fall) {
        return 0;
    }
}
