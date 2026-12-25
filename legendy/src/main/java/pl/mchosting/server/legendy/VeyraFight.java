package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.SUMMIT;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.random.RandomGenerator;
import org.joml.Vector3f;

/**
 * The fight with Veyra on her {@link Lair#SUMMIT}. She sits on its rim and strikes with her beak and her wings; what has
 * struck is stuck for a moment, and that is when she is hit. After a few blows she takes off, flies round the island and
 * comes down on another side of it, as near to somebody as she can.
 *
 * <p>Between those blows she has three great feats: run against her storm from rock to rock, lead the lightning that is
 * after somebody into three masts, get out of the lanes along which she flies over the summit.
 *
 * <p>{@link VeyraStage} shows it and {@link VeyraMotion} moves her.
 */
final class VeyraFight extends DuelFight<VeyraFight.Act> {
    /** What she is doing. */
    enum Act implements Step {
        ENTER,
        WATCH,
        PECK,
        WING,
        QUILLS,
        DIVE,
        GALE("huragan"),
        THUNDER("piorun"),
        PASSES("przelot"),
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

    /** A place on the rim, by the way there from the middle: 0 is south, a quarter turn east. She faces the middle. */
    static final double RIM = SUMMIT.side;

    /** How far to the right of the middle a spot is for somebody who looks at her place on the rim: to her left. */
    static double aside(double perch, double x, double z) {
        return z * Math.sin(perch) - x * Math.cos(perch);
    }

    /** How far from the rim a spot is, in the direction she looks. */
    static double ahead(double perch, double x, double z) {
        return RIM - x * Math.sin(perch) - z * Math.cos(perch);
    }

    static double east(double perch, double aside, double ahead) {
        return (RIM - ahead) * Math.sin(perch) - aside * Math.cos(perch);
    }

    static double south(double perch, double aside, double ahead) {
        return (RIM - ahead) * Math.cos(perch) + aside * Math.sin(perch);
    }

    /** A feather that sticks in the floor until the lightning jumps from one to the next. */
    record Quill(double x, double z) {}

    /** The way of the lightning over the feathers. */
    record Chain(List<Quill> quills, int born, int hit) {
        static final double HALF = 1;

        boolean hits(double x, double z) {
            for (int i = 1; i < quills.size(); i++) {
                Quill a = quills.get(i - 1), b = quills.get(i);
                double dx = b.x - a.x, dz = b.z - a.z, all = dx * dx + dz * dz;
                double k = all < .01 ? 0 : Math.clamp(((x - a.x) * dx + (z - a.z) * dz) / all, 0, 1);
                if (Math.hypot(x - a.x - k * dx, z - a.z - k * dz) <= HALF) return true;
            }
            return false;
        }
    }

    /** A rock that somebody can hide behind from the storm. */
    static final class Rock {
        static final double RADIUS = 1.4;
        /** How far behind it the storm is not felt, and how wide its lee is to either side. */
        static final double LEE = 5.2, HALF = 1.7;

        final double x, z;

        Rock(double x, double z) {
            this.x = x;
            this.z = z;
        }
    }

    /** A gust that takes everybody who has no rock before them. */
    record Gust(int born, int hit) {}

    static final class Mast {
        /** So near to it the ball of lightning jumps over. */
        static final double REACH = 2.4;

        final double x, z;
        boolean charged;

        Mast(double x, double z) {
            this.x = x;
            this.z = z;
        }

        double far(double px, double pz) {
            return Math.hypot(px - x, pz - z);
        }
    }

    /** A ball of lightning that is after one of the party. It is heavy and cannot turn on the spot. */
    static final class Orb {
        static final double REACH = 1.15;

        /** Whom it is after. */
        final int who;

        double x, z;
        private double fastX, fastZ;
        /** Ticks until it is there again; it is seen to come down for the last ones of them. */
        int away;
        /** Ticks since it was there. */
        int age;

        Orb(int who, int away) {
            this.who = who;
            this.away = away;
        }

        boolean there() {
            return away <= 0;
        }
    }

    /** A straight way over the summit through {@code x}, {@code z}; she flies along it or lightning does. */
    record Lane(double x, double z, double wayX, double wayZ, boolean flown, int born, int hit, int ends) {
        /** Half its width for the blow, and half of what stays charged afterwards. */
        static final double HALF = 3.2, CHARGED = 2.4;
        /** Blocks she flies in a tick. */
        static final double FAST = 2.5;

        double across(double px, double pz) {
            return Math.abs((px - x) * wayZ - (pz - z) * wayX);
        }

        boolean hits(double px, double pz) {
            return across(px, pz) <= HALF;
        }

        /** How far along the way a spot lies. */
        double along(double px, double pz) {
            return (px - x) * wayX + (pz - z) * wayZ;
        }

        /** Where she is along it: at {@code x}, {@code z} in tick {@code hit}. */
        double flown(double now) {
            return (now - hit) * FAST;
        }
    }

    private static final int PECK_HURTS = 14, WING_HURTS = 24, SPARK_HURTS = 16, QUILL_HURTS = 12, DIVE_HURTS = 26;
    private static final int DROP_HURTS = 12, GUST_HURTS = 24, FENCE_HURTS = 6, ORB_HURTS = 18, NOVA_HURTS = 40;
    private static final int PASS_HURTS = 26, LANE_HURTS = 5, ROCK_HURTS = 14;

    /** Ticks: the entrance, its landing and its roar. */
    static final int ENTRANCE = 116, ALIGHTS = 62, ROAR = 76;

    /** Where she sits, or where she is going to; and where she was before. */
    double perch = Math.PI, left = Math.PI;
    /** Which way round she flies to get there, 1 against the clock seen from above, and how far. */
    int way = 1;

    double round;
    /** The tick of the act in which she comes down, or -1 as long as nobody knows. */
    int lands = -1;

    final List<Quill> quills = new ArrayList<>();
    final List<Rock> rocks = new ArrayList<>();
    final List<Mast> masts = new ArrayList<>();
    final List<Orb> orbs = new ArrayList<>();
    final List<Lane> lanes = new ArrayList<>();
    Chain chain;
    Gust gust;

    /**
     * @param threshold the share of health at which the second phase begins
     * @param awakened the fight goes on in the second phase
     */
    VeyraFight(RandomGenerator random, double threshold, boolean awakened) {
        super(SUMMIT, random, awakened, Act.ENTER, Act.WATCH, Act.STUN, ENTRANCE);
        if (!awakened) {
            gate(threshold + (1 - threshold) * .6, Act.GALE);
            gate(threshold, Act.THUNDER);
        }
        gate(threshold * .64, Act.PASSES);
        gate(threshold * .28, Act.GALE);
    }

    // ---------------------------------------------------------------- what the others ask

    /** A hand that only rests on the rim is hard to hurt. */
    static final double RESTING = .7;

    @Override
    double share(Part part) {
        boolean head = part == Part.HEAD;
        return switch (act()) {
            case STUN -> head ? dazed : 1;
            case PECK -> !head ? RESTING : pecked == pecks && stuck(impact) ? 1.5 : 0;
            case WING -> head ? 0 : part != arm(side) ? RESTING : stuck(impact) ? 1.5 : 0;
            case DIVE -> stuck(impact) ? head ? 1.5 : 1 : head || airborne() ? 0 : RESTING;
            case WATCH, QUILLS -> head ? 0 : RESTING;
            default -> 0;
        };
    }

    /** Whether she is in the air now, where nothing reaches her. */
    boolean airborne() {
        return switch (act()) {
            case ENTER -> at < ALIGHTS;
            case DIVE -> at >= CROUCHES && at < impact;
            case GALE, THUNDER, PASSES -> at >= CROUCHES && (lands < 0 || at < lands);
            default -> false;
        };
    }

    @Override
    boolean threatens(double x, double z) {
        if (super.threatens(x, z) || fenced(x, z)) return true;
        for (Lane lane : lanes)
            if (now >= lane.hit && now < lane.ends && lane.across(x, z) <= Lane.CHARGED + .3) return true;
        for (Orb orb : orbs) if (orb.there() && Math.hypot(x - orb.x, z - orb.z) < Orb.REACH + 1.2) return true;
        return false;
    }

    @Override
    String hint() {
        return switch (act()) {
            case QUILLS -> chain == null ? null : "PIÓRA • zejdź z drogi pioruna";
            case GALE -> lands >= 0 || at < BLOWS - 14 ? null : "HURAGAN • schowaj się za skałą";
            case THUNDER ->
                lands >= 0 || at > TIME
                        ? null
                        : "PIORUN CIĘ GONI • zaprowadź go do masztu "
                                + masts.stream().filter(mast -> mast.charged).count() + "/" + masts.size();
            case PASSES -> lands >= 0 ? null : "PRZELOT • zejdź ze świecącego pasa";
            case STUN -> dazed > 1.5 ? "OGŁUSZONA • bij w głowę" : null;
            default -> null;
        };
    }

    @Override
    double clock() {
        return act() == Act.THUNDER && lands < 0 ? Math.clamp(1 - at / (double) TIME, 0, 1) : -1;
    }

    // ---------------------------------------------------------------- the clock

    @Override
    void play() {
        burn();
        switch (act()) {
            case PECK -> peck();
            case WING -> wing();
            case QUILLS -> quills();
            case DIVE -> dive();
            case GALE -> gale();
            case THUNDER -> thunder();
            case PASSES -> passes();
            default -> {}
        }
    }

    @Override
    void clear() {
        quills.clear();
        rocks.clear();
        masts.clear();
        orbs.clear();
        chain = null;
        gust = null;
        lands = -1;
    }

    /** What is charged stays charged, whatever she does. */
    private void burn() {
        lanes.removeIf(lane -> now >= lane.ends);
        if (now % 10 != 0) return;
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up()) continue;
            boolean burns = false;
            for (Lane lane : lanes)
                burns |= now > lane.hit + 6 && lane.across(prey.x(), prey.z()) <= Lane.CHARGED && prey.y() < .4;
            if (burns) hit(new Blow(i, LANE_HURTS, false, 0, 0, 0));
        }
    }

    @Override
    boolean repeats(Act feat) {
        return feat != Act.THUNDER;
    }

    @Override
    Act choose() {
        // The first dive takes her to whoever has just come in; from there her beak and her wings reach them.
        Act[] turns = awakened
                ? new Act[] {Act.WING, Act.PECK, Act.DIVE, Act.QUILLS}
                : new Act[] {Act.DIVE, Act.PECK, Act.WING, Act.QUILLS};
        Act what = turns[turn++ % turns.length];
        // Whoever keeps their distance is not safe either: she comes to them.
        Prey prey = prey();
        boolean far = ahead(perch, prey.x(), prey.z()) > (what == Act.PECK ? LONGEST + 2 : 24)
                || Math.abs(aside(perch, prey.x(), prey.z())) > 15;
        return far && (what == Act.PECK || what == Act.WING) ? turn % 2 == 0 ? Act.QUILLS : Act.DIVE : what;
    }

    @Override
    void start(Act what) {
        Prey prey = prey();
        lands = -1;
        switch (what) {
            case PECK -> {
                pecks = awakened ? 4 : 3;
                pecked = 0;
                open = awakened ? 46 : 58;
                pecks(FIRST);
            }
            case WING -> {
                double x = aside(perch, prey.x(), prey.z()), z = ahead(perch, prey.x(), prey.z());
                side = Math.abs(x) < 1.5 ? (turn % 2 == 0 ? 1 : -1) : x > 0 ? 1 : -1;
                lean = Math.clamp(Math.atan2(x - side * SHOULDER, z + BEHIND), -.66, .66);
                goalX = east(perch, falls(WRIST), reaches(WRIST));
                goalZ = south(perch, falls(WRIST), reaches(WRIST));
                impact = awakened ? 26 : 31;
                open = awakened ? 46 : 58;
                lane(-INNER, OUTER, impact);
                length = impact + open + 16;
            }
            case QUILLS -> length = CHAINS + CHAIN + 26;
            case DIVE -> {
                goes(place(prey, false));
                double least = awakened ? 1.2 : 1.7;
                if (round < least || !awakened && round < 2.8 && random.nextBoolean()) {
                    way = -way;
                    round = 2 * Math.PI - round;
                }
                impact = CROUCHES + (int) (SETS_OUT + Math.max(0, round - 1.3) / TURNS);
                lands = impact;
                open = awakened ? 48 : 60;
                length = impact + open + 14;
            }
            case GALE -> {
                // From the side that is farthest from everybody: they have the whole summit to cross.
                double x = 0, z = 0;
                for (Prey one : party)
                    if (one.up()) {
                        x -= one.x();
                        z -= one.z();
                    }
                goes(Math.hypot(x, z) < 3 ? perch + Math.PI : nearest(Math.atan2(x, z)));
                gusts = 0;
                strews();
                length = 1000;
            }
            case THUNDER -> {
                raises();
                length = 1000;
            }
            case PASSES -> {
                passed = 0;
                length = 1000;
            }
            default -> length = 20;
        }
    }

    // ---------------------------------------------------------------- where she sits

    static final int PLACES = SummitLair.PLACES;

    /** The one of her places that is nearest to a direction. */
    private static double nearest(double angle) {
        double step = 2 * Math.PI / PLACES;
        return Math.IEEEremainder(Math.round(angle / step) * step, 2 * Math.PI);
    }

    /**
     * Where she comes down to be near somebody.
     *
     * @param same whether she may come down where she has been before
     */
    private double place(Prey prey, boolean same) {
        double angle =
                Math.hypot(prey.x(), prey.z()) < 4 ? 2 * Math.PI * random.nextDouble() : Math.atan2(prey.x(), prey.z());
        double step = 2 * Math.PI / PLACES, best = perch, value = Double.MAX_VALUE;
        for (int i = 0; i < PLACES; i++) {
            double there = Math.IEEEremainder(i * step, 2 * Math.PI);
            if (!same && Math.abs(Math.IEEEremainder(there - perch, 2 * Math.PI)) < step / 2) continue;
            double off = Math.abs(Math.IEEEremainder(there - angle, 2 * Math.PI));
            if (off >= value) continue;
            value = off;
            best = there;
        }
        return best;
    }

    /** The place she jumps off when she takes to the air: where she goes from there may be known before. */
    double leaves() {
        return act() == Act.DIVE || act() == Act.GALE ? left : perch;
    }

    private void goes(double to) {
        left = perch;
        perch = Math.IEEEremainder(to, 2 * Math.PI);
        double turn = Math.IEEEremainder(perch - left, 2 * Math.PI);
        way = turn < 0 ? -1 : 1;
        round = Math.abs(turn);
    }

    /** She comes down near somebody after a feat, in so many ticks. */
    private void comes(int ticks) {
        focus();
        goes(place(prey(), true));
        lands = at + ticks;
    }

    // ---------------------------------------------------------------- blows

    static final double BEAK = 2.2, LAST = 2.8;
    /** The nearest and the farthest her beak reaches from the rim. */
    static final double SHORTEST = 5, LONGEST = 17;
    /** Ticks until she pecks, from one peck to the next, and to the last and hardest one. */
    static final int FIRST = 24, STEP = 19, HARDEST = 26;

    /** How often she pecks, and how often she has. */
    int pecks, pecked;
    /** The tick of the act in which the peck under way began. */
    int aimed;

    private void pecks(int warn) {
        Prey prey = prey();
        double x = Math.clamp(aside(perch, prey.x(), prey.z()), -13, 13);
        double z = Math.clamp(ahead(perch, prey.x(), prey.z()), SHORTEST, LONGEST);
        // Along the rim her place is not a straight line.
        while (Math.abs(x) > 1 && SUMMIT.edge(east(perch, x, z), south(perch, x, z)) > -1.6) x *= .95;
        goalX = east(perch, x, z);
        goalZ = south(perch, x, z);
        side = x > 0 ? 1 : -1;
        aimed = at;
        impact = at + warn;
        circle(goalX, goalZ, pecked == pecks - 1 ? LAST : BEAK, warn);
        length = pecked == pecks - 1 ? impact + open + 16 : 1000;
    }

    private void peck() {
        if (at != impact || pecked == pecks) return;
        double gx = goalX, gz = goalZ, wide = pecked == pecks - 1 ? LAST : BEAK;
        double x = east(perch, 0, -2), z = south(perch, 0, -2);
        strike((px, pz) -> Math.hypot(px - gx, pz - gz) <= wide, PECK_HURTS, true, x, z);
        if (++pecked < pecks) pecks(pecked == pecks - 1 ? HARDEST : STEP);
    }

    /** Where a wing falls from, how far down its lane her hand strikes, and how far its feathers reach. */
    static final double SHOULDER = 3.2, BEHIND = 3, WRIST = 14.5, WING = 28;
    /** How far it covers the floor on the side of her head, and on the other one, where its feathers are. */
    static final double INNER = 2.7, OUTER = 5.7;
    /** Lightning runs along the wing that has fallen, where people have got out of its way. */
    static final double SPARK = 1.35, BESIDE = 5.9, FARTHER = 10.7;

    static final int SPARKS = 22;

    /** The way of the wing seen from the rim: 0 is straight ahead. */
    double lean;

    /** A spot on the way of the wing: so far to the side of her and so far from the rim. */
    private double falls(double along) {
        return side * SHOULDER + along * Math.sin(lean);
    }

    private double reaches(double along) {
        return along * Math.cos(lean) - BEHIND;
    }

    /** How far a spot lies from the arm of the wing, on the side of her head it is less than 0. */
    private double off(double x, double z) {
        double dx = aside(perch, x, z) - side * SHOULDER, dz = ahead(perch, x, z) + BEHIND;
        return side * (dx * Math.cos(lean) - dz * Math.sin(lean));
    }

    /** A spot beside the arm of the wing, so far away from it and so far down its lane. */
    Vector3f beside(double off, double along) {
        double x = falls(along) + side * off * Math.cos(lean), z = reaches(along) - side * off * Math.sin(lean);
        return new Vector3f((float) east(perch, x, z), 0, (float) south(perch, x, z));
    }

    private boolean under(double x, double z, double from, double to) {
        double dx = aside(perch, x, z) - side * SHOULDER, dz = ahead(perch, x, z) + BEHIND;
        double along = dx * Math.sin(lean) + dz * Math.cos(lean), off = off(x, z);
        return along > 2 && along < WING && off >= from && off <= to;
    }

    private void lane(double from, double to, int warn) {
        marks.add(new Mark(
                (x, z) -> SUMMIT.inside(x, z) && under(x, z, from, to), (x, z) -> ahead(perch, x, z), now, now + warn));
    }

    private void wing() {
        double x = east(perch, side * SHOULDER, -2), z = south(perch, side * SHOULDER, -2);
        if (at == impact) {
            strike((px, pz) -> under(px, pz, -INNER, OUTER), WING_HURTS, true, x, z);
            if (awakened) {
                lane(-BESIDE - SPARK, -BESIDE + SPARK, SPARKS);
                lane(-FARTHER - SPARK, -FARTHER + SPARK, SPARKS);
            }
        }
        if (awakened && at == impact + SPARKS) strike((px, pz) -> sparks(px, pz), SPARK_HURTS, true, x, z);
    }

    private boolean sparks(double x, double z) {
        return under(x, z, -BESIDE - SPARK, -BESIDE + SPARK) || under(x, z, -FARTHER - SPARK, -FARTHER + SPARK);
    }

    static final double QUILL = 1.5;
    /** Ticks: her feathers are in the air, the lightning shows its way, and it jumps. */
    static final int FLINGS = 22, FLIES = 28, CHAINS = 60, CHAIN = 30;

    private void quills() {
        if (at == FLINGS) volley(awakened ? 7 : 5, FLIES, QUILL);
        if (at == CHAINS && quills.size() > 1) {
            chain = new Chain(chained(), now, now + CHAIN);
            Chain c = chain;
            marks.add(new Mark(
                    (x, z) -> SUMMIT.inside(x, z) && c.hits(x, z),
                    (x, z) -> Math.hypot(x - c.quills.getFirst().x, z - c.quills.getFirst().z),
                    now,
                    c.hit));
        }
        if (chain == null || now != chain.hit) return;
        strike(chain::hits, SPARK_HURTS, true, 0, 0);
        chain = null;
        quills.clear();
    }

    /** From every feather to the nearest one that is left. */
    private List<Quill> chained() {
        List<Quill> open = new ArrayList<>(quills), out = new ArrayList<>();
        out.add(open.removeFirst());
        while (!open.isEmpty()) {
            Quill last = out.getLast();
            Quill next = open.stream()
                    .min(Comparator.comparingDouble(q -> Math.hypot(q.x - last.x, q.z - last.z)))
                    .orElseThrow();
            open.remove(next);
            out.add(next);
        }
        return out;
    }

    /** Ticks until she jumps, how long it takes to get on her way and to come down from it, and how fast she circles. */
    static final int CROUCHES = 9, SETS_OUT = 46;

    static final double TURNS = .072;
    /** Where she comes down on somebody: how far from the rim, and how wide around it. */
    static final double CRASH_Z = 6, CRASH = 6.4, DROP = 1.9;
    /** Ticks that spot is marked. */
    static final int CRASHES = 38;

    private void dive() {
        int t = at - CROUCHES - 16;
        if (t >= 0 && t % 17 == 0 && at < impact - CRASHES) volley(awakened ? 3 : 1, 26, DROP);
        double x = east(perch, 0, CRASH_Z), z = south(perch, 0, CRASH_Z);
        if (at == impact - CRASHES) circle(x, z, CRASH, CRASHES);
        if (at == impact)
            strike(
                    (px, pz) -> Math.hypot(px - x, pz - z) <= CRASH,
                    DIVE_HURTS,
                    true,
                    east(perch, 0, -2),
                    south(perch, 0, -2));
    }

    @Override
    int hurts(Fall fall) {
        return fall.big() ? ROCK_HURTS : act() == Act.QUILLS ? QUILL_HURTS : DROP_HURTS;
    }

    @Override
    void landed(Fall fall) {
        if (fall.big()) rocks.add(new Rock(fall.x(), fall.z()));
        else if (act() == Act.QUILLS) quills.add(new Quill(fall.x(), fall.z()));
    }

    // ---------------------------------------------------------------- feat: the storm

    /** Ticks until her wings raise the storm, until the first gust, and from one to the next. */
    static final int BLOWS = 46, GUST = 124, EACH = 84;
    /** Ticks a gust is marked, those she needs to come down after the last one, and how long before the storm its fence stands. */
    static final int WARNS = 52, SINKS = 36, FENCE = 26;
    /** Rows of rocks from the lee to her, by how far from her rim they stand, and how far apart those of a row are. */
    private static final double[] ROWS = {31, 24, 17, 10};

    private static final double APART = 5.6;
    /** So near a rock has to be that somebody gets there against the storm. */
    private static final double NEAR = 8;

    private int gusts;

    /** The tick of the act in which a gust comes. */
    private static int gust(int k) {
        return GUST + EACH * k;
    }

    private int storms() {
        return awakened ? 4 : 3;
    }

    private void strews() {
        int slant = random.nextBoolean() ? 1 : -1;
        for (int row = 0; row < ROWS.length; row++)
            for (int s = -1; s <= 1; s += 2) {
                double x = slant * (row % 2 == 0 ? 2.8 : -2.8) + s * APART + 1.6 * (random.nextDouble() - .5);
                rock(x, ROWS[row] + 1.2 * (random.nextDouble() - .5), 24 + 4 * row + (s > 0 ? 2 : 0));
            }
    }

    private void rock(double aside, double ahead, int warn) {
        double x = east(perch, aside, ahead), z = south(perch, aside, ahead);
        while (SUMMIT.edge(x, z) > -2.6) {
            x *= .96;
            z *= .96;
        }
        falls.add(new Fall(x, z, 1.8, now, now + warn, true));
    }

    /** Whether the storm is not felt there: a rock stands on the side it comes from. */
    boolean sheltered(double x, double z) {
        return rocks.stream().anyMatch(rock -> lee(rock, x, z));
    }

    private boolean lee(Rock rock, double x, double z) {
        double behind = ahead(perch, x, z) - ahead(perch, rock.x, rock.z);
        double off = Math.abs(aside(perch, x, z) - aside(perch, rock.x, rock.z));
        return behind > .2 && behind <= Rock.LEE && off <= Rock.HALF;
    }

    /** Whether the storm blows now; it pushes away from her whoever stands in it. */
    boolean storming() {
        return act() == Act.GALE && at >= BLOWS && lands < 0;
    }

    /** Which way it blows. */
    double windX() {
        return -Math.sin(perch);
    }

    double windZ() {
        return -Math.cos(perch);
    }

    /** Whether lightning runs along the rim on the side to which the storm blows everybody. */
    boolean fenced() {
        return act() == Act.GALE && at >= BLOWS - FENCE && lands < 0;
    }

    /** The same for one spot. */
    boolean fenced(double x, double z) {
        return fenced() && SUMMIT.edge(x, z) > -1.7 && ahead(perch, x, z) > RIM + 5;
    }

    private void gale() {
        if (lands >= 0) {
            if (at >= lands) tire();
            return;
        }
        if (at < BLOWS) return;
        for (int i = 0; at > BLOWS + 6 && at % 10 == 0 && i < party.size(); i++) {
            Prey prey = party.get(i);
            if (prey.up() && fenced(prey.x(), prey.z()))
                hit(new Blow(i, FENCE_HURTS, false, -.7 * windX(), -.7 * windZ(), .2));
        }
        int next = gust(gusts);
        if (at == next - WARNS) {
            gust = new Gust(now, now + WARNS);
            marks.add(new Mark(
                    (x, z) -> SUMMIT.inside(x, z) && !sheltered(x, z), (x, z) -> ahead(perch, x, z), now, gust.hit));
        }
        if (at != next) return;
        gust = null;
        List<Rock> used = new ArrayList<>();
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up()) continue;
            Rock before = rocks.stream()
                    .filter(rock -> lee(rock, prey.x(), prey.z()))
                    .findFirst()
                    .orElse(null);
            if (before != null) used.add(before);
            else hit(new Blow(i, GUST_HURTS, false, 1.7 * windX(), 1.7 * windZ(), .42));
        }
        if (++gusts >= storms()) {
            rocks.clear();
            comes(SINKS);
            return;
        }
        // What has stood in the way is worn out, and what stands farthest from her is swept away.
        rocks.removeAll(used);
        rocks.removeIf(rock -> ahead(perch, rock.x, rock.z) > ROWS[gusts - 1] - 3);
        for (Prey prey : party) if (prey.up()) offers(prey);
    }

    /** There is always a rock that somebody can get to before the next gust. */
    private void offers(Prey prey) {
        if (rocks.stream().anyMatch(rock -> behind(rock, prey) < NEAR)) return;
        double x = aside(perch, prey.x(), prey.z()), z = ahead(perch, prey.x(), prey.z());
        double off = (x > 0 ? -1 : 1) * (2 + 2 * random.nextDouble());
        rock(x + off, Math.clamp(z - 6.5, 8, 28), 22);
    }

    /** How far somebody has to go to be behind a rock. */
    private double behind(Rock rock, Prey prey) {
        double x = rock.x + 2.6 * windX(), z = rock.z + 2.6 * windZ();
        return Math.hypot(x - prey.x(), z - prey.z());
    }

    // ---------------------------------------------------------------- feat: the lightning

    /** Ticks until the masts stand, until the lightning is there, how long she stays up, and the last warning. */
    static final int RISE = 30, SPAWNS = 54, TIME = 520, NOVA = 30;
    /** Ticks until another one comes, and those one sees it come down. */
    static final int AGAIN = 28, COMES = 16;
    /** Ticks she falls when she is struck, and those she takes to come down when she is not. */
    static final int PLUNGES = 40, RETURNS = 44;

    private static final double MAST = 8.8;
    /** Blocks the lightning moves in a tick, at first and after a while, and how well it turns. Far away it is faster. */
    private static final double SLOW = .175, SWIFT = .215, AGILE = .085;

    private void raises() {
        double angle = 0, value = -1;
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 18, near = Double.MAX_VALUE;
            for (int k = 0; k < 3; k++)
                for (Prey prey : party) {
                    double b = a + k * 2 * Math.PI / 3;
                    near = Math.min(near, Math.hypot(MAST * Math.sin(b) - prey.x(), MAST * Math.cos(b) - prey.z()));
                }
            if (near <= value) continue;
            value = near;
            angle = a;
        }
        for (int k = 0; k < 3; k++) {
            double b = angle + k * 2 * Math.PI / 3;
            masts.add(new Mast(MAST * Math.sin(b), MAST * Math.cos(b)));
        }
    }

    private void thunder() {
        if (lands >= 0) {
            if (at < lands) return;
            if (dazes) stun(120, 2);
            else watch(24);
            return;
        }
        if (at >= TIME) {
            orbs.clear();
            if (at == TIME) marks.add(new Mark(SUMMIT::inside, (x, z) -> Math.hypot(x, z), now, now + NOVA));
            if (at < TIME + NOVA) return;
            strike((x, z) -> true, NOVA_HURTS, false, 0, 0);
            heals(.06);
            leaves(false, RETURNS);
            return;
        }
        if (at == SPAWNS)
            for (int i = 0; i < party.size(); i++) if (party.get(i).up()) orbs.add(new Orb(i, COMES));
        for (Orb orb : orbs) chases(orb);
        if (!masts.isEmpty() && masts.stream().allMatch(mast -> mast.charged)) leaves(true, PLUNGES);
    }

    /** Whether the lightning of the masts has struck her down. */
    private boolean dazes;

    boolean struck() {
        return act() == Act.THUNDER && lands >= 0 && dazes;
    }

    /** The storm is in her now, whether it has struck her or not: the second phase. */
    private void leaves(boolean struck, int ticks) {
        shown(act());
        dazes = struck;
        awakened = true;
        orbs.clear();
        comes(ticks);
    }

    private void chases(Orb orb) {
        Prey prey = party.get(orb.who);
        if (!orb.there()) {
            if (--orb.away == COMES || orb.age == 0 && orb.away == COMES - 1) appears(orb, prey);
            if (orb.there()) orb.age = 0;
            return;
        }
        orb.age++;
        // It waits for somebody who has fallen.
        double dx = prey.x() - orb.x, dz = prey.z() - orb.z, far = Math.max(.1, Math.hypot(dx, dz));
        double fast = Math.min(SWIFT, SLOW + .0005 * orb.age) + Math.clamp((far - 6) * .02, 0, .1);
        if (!prey.up()) fast = 0;
        orb.fastX += (dx / far * fast - orb.fastX) * AGILE;
        orb.fastZ += (dz / far * fast - orb.fastZ) * AGILE;
        double speed = Math.hypot(orb.fastX, orb.fastZ);
        if (speed > 1e-4 && fast > 0) {
            orb.fastX *= fast / speed;
            orb.fastZ *= fast / speed;
        }
        orb.x += orb.fastX;
        orb.z += orb.fastZ;
        for (Mast mast : masts)
            if (!mast.charged && mast.far(orb.x, orb.z) <= Mast.REACH) {
                mast.charged = true;
                orb.away = AGAIN;
                return;
            }
        for (int i = 0; i < party.size(); i++) {
            Prey one = party.get(i);
            if (!one.up() || one.y() > 2.2 || Math.hypot(one.x() - orb.x, one.z() - orb.z) > Orb.REACH) continue;
            hit(i, ORB_HURTS, true, orb.x, orb.z);
            orb.away = AGAIN;
            return;
        }
    }

    /** Chooses where it comes down: far enough from whom it is after, and not beside a mast. */
    private void appears(Orb orb, Prey prey) {
        double best = -Double.MAX_VALUE;
        for (int i = 0; i < 24; i++) {
            double angle = 2 * Math.PI * random.nextDouble(), far = 16 * Math.sqrt(random.nextDouble());
            double x = far * Math.sin(angle), z = far * Math.cos(angle);
            double value = -Math.abs(Math.hypot(x - prey.x(), z - prey.z()) - 9);
            for (Mast mast : masts) value += Math.min(0, mast.far(x, z) - 5);
            if (value <= best) continue;
            best = value;
            orb.x = x;
            orb.z = z;
        }
        orb.fastX = orb.fastZ = 0;
        orb.age = 1;
    }

    // ---------------------------------------------------------------- feat: over the summit

    /** Ticks until she has dived under the clouds, from one pass to the next, and how long its lane is marked. */
    static final int DIVES = 34, PASS = 66, MARKED = 44;
    /** Ticks a lane stays charged, and those until she is back from the last pass. */
    static final int STAYS = 32, BACK = 54;

    static final int TIMES = 4;

    private int passed;
    private double heading;

    /** The lane she is on now or next, or null. */
    Lane pass() {
        for (Lane lane : lanes.reversed()) if (lane.flown) return lane;
        return null;
    }

    private void passes() {
        if (lands >= 0) {
            if (at >= lands) tire();
            return;
        }
        int t = at - DIVES;
        if (t >= 0 && t % PASS == 0) {
            if (passed == TIMES) {
                comes(BACK - 20);
                return;
            }
            Prey prey = prey();
            heading += Math.PI / 180 * (55 + 70 * random.nextDouble());
            double turned = heading + Math.PI / 180 * (62 + 56 * random.nextDouble());
            adds(prey, heading, true);
            // Towards the end lightning crosses her way.
            if (passed >= TIMES - 2) {
                focus();
                adds(prey(), turned, false);
            }
            passed++;
            caught.clear();
            focus();
        }
        for (Lane lane : lanes) {
            if (lane.flown) flies(lane);
            else if (now == lane.hit) strike(lane::hits, PASS_HURTS, true, lane.x, lane.z);
        }
    }

    private void adds(Prey prey, double angle, boolean flown) {
        double wayX = Math.sin(angle), wayZ = Math.cos(angle);
        // Through whoever it is meant for; counted from the middle of the way over the summit.
        double along = prey.x() * wayX + prey.z() * wayZ;
        Lane lane = new Lane(
                prey.x() - along * wayX,
                prey.z() - along * wayZ,
                wayX,
                wayZ,
                flown,
                now,
                now + MARKED,
                now + MARKED + STAYS);
        lanes.add(lane);
        marks.add(new Mark(
                (x, z) -> SUMMIT.inside(x, z) && lane.hits(x, z), lane::along, now, flown ? lane.hit + 6 : lane.hit));
    }

    /** Hits whoever she flies over. */
    private void flies(Lane lane) {
        double from = lane.flown(now - 1), to = lane.flown(now);
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            double along = lane.along(prey.x(), prey.z());
            if (!prey.up() || caught.contains(i) || !lane.hits(prey.x(), prey.z())) continue;
            if (along <= from || along > to) continue;
            caught.add(i);
            hit(i, PASS_HURTS, true, prey.x() - lane.wayX, prey.z() - lane.wayZ);
        }
    }
}
