package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.SHELF;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * The fight with Skeld on his {@link Lair#SHELF}. He stands in the abyss, so nobody walks up to him: he comes to the
 * party. A paw or a jaw that missed stays stuck in the ice for a moment, and that is when he is hit.
 *
 * <p>Between those blows he has four great feats: hide from the breath behind a rock, stand in the gap of the avalanche,
 * break the hearts that keep his armour of ice whole, stay by a fire while the blizzard blows.
 *
 * <p>{@link WyrmStage} shows it and {@link WyrmMotion} moves the dragon.
 */
final class WyrmFight extends DuelFight<WyrmFight.Act> {
    /** What he is doing. */
    enum Act implements Step {
        ENTER,
        WATCH,
        SLAM,
        SWEEP,
        BITE,
        SHARDS,
        BREATH("oddech"),
        AVALANCHE("lawina"),
        RAGE,
        ARMOUR("pancerz"),
        BLIZZARD("zamiec"),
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

    /** A rock to hide behind. */
    static final class Rock {
        static final double RADIUS = 1.7;
        final double x, z;
        /** The breath has gone over it once. */
        boolean cracked;

        Rock(double x, double z) {
            this.x = x;
            this.z = z;
        }

        /** Whether somebody at a spot is behind it, seen from his mouth. */
        boolean shades(double px, double pz) {
            double ax = x - MOUTH_X, az = z - MOUTH_Z, far = Math.hypot(ax, az);
            double bx = px - MOUTH_X, bz = pz - MOUTH_Z;
            double along = (bx * ax + bz * az) / far, aside = Math.abs(bx * az - bz * ax) / far;
            // The shadow widens with the distance, as shadows do.
            return along > far && aside < RADIUS * along / far;
        }
    }

    /** A wall of snow that rolls across the arena, with one gap in it. */
    static final class Wave {
        static final double GAP = 2.4;
        /** The way it goes: 1 to the east. */
        final int way;
        /** The middle of the gap. */
        final double gap;
        /** When it is marked, when it comes over the edge and when it has passed. */
        final int born, start, end;

        private final Set<Integer> struck = new java.util.HashSet<>();

        Wave(int way, double gap, int born, int start, int end) {
            this.way = way;
            this.gap = gap;
            this.born = born;
            this.start = start;
            this.end = end;
        }

        double x(double now) {
            return way * (-SPAN + 2 * SPAN * (now - start) / (end - start));
        }

        boolean hits(double z) {
            return Math.abs(z - gap) > GAP;
        }
    }

    /** One of the hearts that feed the armour. */
    static final class Heart {
        final double x, z;
        /** What is left of it, 1 to 0. */
        double health = 1;

        Heart(double x, double z) {
            this.x = x;
            this.z = z;
        }

        boolean whole() {
            return health > 0;
        }
    }

    /** A fire that keeps the cold away. */
    static final class Fire {
        static final double WARM = 3.3;
        final double x, z;
        boolean lit = true;

        Fire(double x, double z) {
            this.x = x;
            this.z = z;
        }

        boolean warms(double px, double pz) {
            return lit && Math.hypot(px - x, pz - z) <= WARM;
        }
    }

    /** The middle between the two rows of fires. */
    private static final double FIRE_Z = 2.5;

    /** He flies low over the arena along a line through {@code x}, {@code z}. */
    record Swoop(double x, double z, double wayX, double wayZ, int born, int hit) {
        static final double HALF = 3.4;
        /** Ticks from the edge of the arena to the other. */
        static final int PASS = 22;

        private static final double REACH = 24;

        boolean hits(double px, double pz) {
            return Math.abs((px - x) * wayZ - (pz - z) * wayX) <= HALF;
        }

        /** Where he is along his way: at the fire half a pass after {@code hit}. */
        double flown(double now) {
            return REACH * (2 * (now - hit) / PASS - 1);
        }

        /** How far along his way a spot lies. */
        double along(double px, double pz) {
            return (px - x) * wayX + (pz - z) * wayZ;
        }
    }

    /** The nape his head turns on while he breathes: every line of the breath comes from there. */
    static final double MOUTH_X = 0, MOUTH_Z = -12;
    /** Half the way of an avalanche: from outside one cliff to outside the other. */
    static final double SPAN = 23.5;
    /** The root of his neck: where a bite comes from. */
    static final double NECK_Z = -13;

    static final double PAW = 3.4, JAW = 2.7, REACH_Z = 2, SHARD = 1.8;
    /** The longest bite, from the root of the neck to the nose. */
    static final double BITE = 21.5;

    private static final int SLAM_HURTS = 22, SWEEP_HURTS = 18, BITE_HURTS = 24, SHARD_HURTS = 12, ROCK_HURTS = 14;
    private static final int WAVE_HURTS = 26, BREATH_HURTS = 34, NOVA_HURTS = 40, SWOOP_HURTS = 26, COLD_HURTS = 5;

    /** Ticks: the entrance and its roar, the change into the second phase and its roar. */
    static final int ENTRANCE = 84, ROAR = 58, CHANGE = 64, BURST = 30;
    /** How long the armour holds, and its last moment before the burst. */
    static final int ARMOUR = 320;
    /** Ticks of lifting off, of cold before it hurts and between two swoops. */
    static final int LIFT = 44, GRACE = 50, SWOOPS = 92;
    /** Ticks he takes to come down again after the blizzard. */
    static final int LANDING = 40;
    /** The second paw of a double slam: where it aims; its blow comes {@link #ECHO} ticks after the first. */
    private boolean twice;

    private double secondX, secondZ;
    static final int ECHO = 18;
    /** How long before the first paw comes down the second is marked. */
    static final int EARLY = 8;

    final List<Rock> rocks = new ArrayList<>();
    final List<Heart> hearts = new ArrayList<>();
    final List<Fire> fires = new ArrayList<>();
    Wave wave;
    Swoop swoop;
    /** The way his breath goes in this moment (0 is south, positive to the east), or NaN. */
    double breath = Double.NaN;

    private int sweeps, sweepAt, sweepWay;
    /** How long everybody has been in the cold. */
    private final int[] cold = new int[8];

    /**
     * @param threshold the share of health at which the second phase begins
     * @param awakened the fight goes on in the second phase
     */
    WyrmFight(RandomGenerator random, double threshold, boolean awakened) {
        super(SHELF, random, awakened, Act.ENTER, Act.WATCH, Act.STUN, ENTRANCE);
        if (!awakened) {
            gate(threshold + (1 - threshold) * .6, Act.BREATH);
            gate(threshold, Act.RAGE);
        }
        gate(threshold * .64, Act.BLIZZARD);
        gate(threshold * .28, Act.AVALANCHE);
    }

    // ---------------------------------------------------------------- what the others ask

    double secondX() {
        return secondX;
    }

    double secondZ() {
        return secondZ;
    }

    boolean twice() {
        return twice;
    }

    @Override
    boolean immune() {
        return super.immune() || act() == Act.RAGE;
    }

    @Override
    double share(Part part) {
        return switch (act()) {
            case STUN -> part == Part.HEAD ? dazed : 1;
            case SLAM -> {
                boolean first = part == arm(side), second = twice && part == arm(-side);
                if (first && stuck(impact) || second && stuck(impact + ECHO)) yield 1.5;
                yield part == Part.HEAD || first || second ? 0 : RESTING;
            }
            case SWEEP -> part == arm(side) ? stuck(impact + ACROSS) ? 1.5 : 0 : 0;
            case BITE -> part == Part.HEAD ? stuck(impact) ? 1.5 : 0 : RESTING;
            case WATCH, SHARDS -> part == Part.HEAD ? 0 : RESTING;
            default -> 0;
        };
    }

    /** A paw that only rests on the edge is hard to hurt. */
    static final double RESTING = .7;

    /** Ticks a sweep takes from one side to the other. */
    static final int ACROSS = 14;

    @Override
    boolean threatens(double x, double z) {
        if (super.threatens(x, z)) return true;
        // A paw that sweeps takes a moment to get to the other side.
        if (act() == Act.SWEEP && at >= impact && at < impact + ACROSS && swept(side, x, z))
            if (side * x < side * sweeping(side, at - impact) + 1.6) return true;
        if (wave != null && wave.hits(z) && (wave.x(now) - x) * wave.way < 1) return true;
        return swoop != null && now <= swoop.hit + Swoop.PASS / 2 && swoop.hits(x, z);
    }

    @Override
    String hint() {
        return switch (act()) {
            case BREATH -> rocks.isEmpty() ? "LODOWY ODDECH" : "LODOWY ODDECH • schowaj się za skałą";
            case AVALANCHE -> "LAWINA • stań w przerwie";
            case ARMOUR ->
                "LODOWY PANCERZ • rozbij serca "
                        + hearts.stream().filter(h -> !h.whole()).count() + "/" + hearts.size();
            case BLIZZARD -> "ZAMIEĆ • trzymaj się ognia";
            case STUN -> dazed > 1.5 ? "OGŁUSZONY • bij w głowę" : null;
            default -> null;
        };
    }

    @Override
    double clock() {
        return act() == Act.ARMOUR ? Math.clamp(1 - at / (double) ARMOUR, 0, 1) : -1;
    }

    // ---------------------------------------------------------------- the clock

    @Override
    void play() {
        switch (act()) {
            case SLAM -> slam();
            case SWEEP -> sweep();
            case BITE -> bite();
            case SHARDS -> shards();
            case BREATH -> breathe();
            case AVALANCHE -> avalanche();
            case RAGE -> awakened |= at >= BURST;
            case ARMOUR -> armour();
            case BLIZZARD -> blizzard();
            default -> {}
        }
    }

    @Override
    void clear() {
        rocks.clear();
        hearts.clear();
        fires.clear();
        wave = null;
        swoop = null;
        breath = Double.NaN;
        twice = false;
    }

    /** The armour is what he does in the middle of the fight, as soon as he has changed. */
    @Override
    Act after(Act feat) {
        return feat == Act.RAGE ? Act.ARMOUR : null;
    }

    @Override
    boolean repeats(Act feat) {
        return feat != Act.ARMOUR;
    }

    @Override
    Act choose() {
        Prey prey = prey();
        Act[] turns = awakened
                ? new Act[] {Act.SLAM, Act.BITE, Act.SWEEP, Act.SHARDS, Act.BITE}
                : new Act[] {Act.SLAM, Act.BITE, Act.SHARDS, Act.SLAM, Act.SWEEP, Act.BITE};
        Act what = turns[turn++ % turns.length];
        // A paw does not reach those who keep their distance.
        if (what == Act.SLAM && prey.z() > REACH_Z + 2.4 || what == Act.SWEEP && prey.z() > 1) what = Act.BITE;
        // Nor do his jaws reach the far end: from there one only waits for the next shards.
        if (what == Act.BITE && turn % 2 == 0 && Math.hypot(prey.x(), prey.z() - NECK_Z) > BITE + 1) what = Act.SHARDS;
        return what;
    }

    @Override
    void start(Act what) {
        Prey prey = prey();
        switch (what) {
            case SLAM -> {
                side = Math.abs(prey.x()) < 1.5 ? (turn % 2 == 0 ? 1 : -1) : prey.x() > 0 ? 1 : -1;
                goalX = pawX(side, prey.x());
                goalZ = Math.clamp(prey.z(), -7, REACH_Z);
                impact = awakened ? 21 : 27;
                open = awakened ? 46 : 62;
                twice = awakened;
                circle(goalX, goalZ, PAW, impact);
                length = impact + (twice ? ECHO : 0) + open + 14;
            }
            case SWEEP -> {
                side = prey.x() > 0 ? 1 : -1;
                impact = awakened ? 22 : 28;
                open = awakened ? 34 : 44;
                int from = side;
                marks.add(new Mark(
                        (x, z) -> SHELF.inside(x, z) && swept(from, x, z), (x, z) -> -from * x, now, now + impact));
                length = impact + ACROSS + open + 16;
            }
            case BITE -> {
                double angle = Math.clamp(Math.atan2(prey.x(), prey.z() - NECK_Z), -.72, .72);
                double far = Math.clamp(Math.hypot(prey.x(), prey.z() - NECK_Z) + 3, 13, BITE);
                goalX = far * Math.sin(angle);
                goalZ = NECK_Z + far * Math.cos(angle);
                impact = awakened ? 23 : 30;
                open = awakened ? 44 : 58;
                double gx = goalX, gz = goalZ;
                marks.add(new Mark(
                        (x, z) -> SHELF.inside(x, z) && lane(gx, gz, x, z),
                        (x, z) -> Math.hypot(x, z - NECK_Z),
                        now,
                        now + impact));
                length = impact + open + 16;
            }
            case SHARDS -> length = 22 + 16 * (awakened ? 4 : 3) + 14;
            case BREATH -> {
                sweeps = awakened ? 2 : 1;
                sweepWay = random.nextBoolean() ? 1 : -1;
                sweepAt = ROCKS + INHALE;
                for (int i = -1; i <= 1; i++)
                    falls.add(new Fall(
                            // The middle one never lies where everybody comes in, or nobody would have to move.
                            i == 0 ? sweepWay * (3 + 2 * random.nextDouble()) : i * 13 + 3 * (random.nextDouble() - .5),
                            (i == 0 ? 6 : 2.5) + 2.5 * (random.nextDouble() - .5),
                            Rock.RADIUS + .7,
                            now,
                            now + ROCKS - 4,
                            true));
                length = sweepAt + sweeps * SWEEP + (sweeps - 1) * AGAIN + 12;
            }
            case AVALANCHE -> {
                sweeps = awakened ? 4 : 3;
                sweepWay = random.nextBoolean() ? 1 : -1;
                length = 34 + sweeps * (crossing() + warning()) + 10;
            }
            case RAGE -> length = CHANGE;
            case ARMOUR -> {
                for (int i = -1; i <= 1; i++)
                    hearts.add(new Heart(
                            i * 13 + 3 * (random.nextDouble() - .5),
                            (i == 0 ? 10 : 3) + 4 * (random.nextDouble() - .5)));
                length = ARMOUR + NOVA + 20;
            }
            case BLIZZARD -> {
                java.util.Arrays.fill(cold, 0);
                for (int x = -1; x <= 1; x += 2)
                    for (int z = -1; z <= 1; z += 2)
                        fires.add(new Fire(x * (8.5 + random.nextDouble()), FIRE_Z + z * 5.5));
                length = LIFT + SWOOPS * 3 + 40 + LANDING;
            }
            default -> length = 20;
        }
    }

    // ---------------------------------------------------------------- blows

    /** Where across the arena a paw can come down. */
    private static double pawX(int side, double x) {
        return side * Math.clamp(side * x, -2, 14.5);
    }

    private void slam() {
        if (twice && at == impact - EARLY) {
            Prey prey = prey();
            secondX = pawX(-side, prey.x());
            secondZ = Math.clamp(prey.z(), -7, REACH_Z);
            // Two paws need two places.
            if (Math.hypot(secondX - goalX, secondZ - goalZ) < 5) secondX = goalX - side * 5;
            circle(secondX, secondZ, PAW, ECHO + EARLY);
        }
        if (at == impact) strike((x, z) -> Math.hypot(x - goalX, z - goalZ) <= PAW, SLAM_HURTS, true, goalX, goalZ - 2);
        if (twice && at == impact + ECHO)
            strike((x, z) -> Math.hypot(x - secondX, z - secondZ) <= PAW, SLAM_HURTS, true, secondX, secondZ - 2);
    }

    /** The ground in front of the edge that the paw of a side reaches when it sweeps. */
    private static boolean swept(int side, double x, double z) {
        return z < -.6 && side * x > -10;
    }

    /** Where the paw is in a sweep, {@code t} ticks after it started. */
    static double sweeping(int side, double t) {
        return side * (20 - 28 * Math.clamp(t / ACROSS, 0, 1));
    }

    private void sweep() {
        if (at < impact || at >= impact + ACROSS) return;
        double from = sweeping(side, at - impact), to = sweeping(side, at - impact + 1);
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up() || caught.contains(i) || !swept(side, prey.x(), prey.z())) continue;
            if (side * prey.x() > side * from + 1.6 || side * prey.x() < side * to - 1.6) continue;
            caught.add(i);
            hit(i, SWEEP_HURTS, true, prey.x() + side, prey.z() - .5);
        }
    }

    private static boolean lane(double goalX, double goalZ, double x, double z) {
        double wx = goalX, wz = goalZ - NECK_Z, far = Math.hypot(wx, wz);
        double along = (x * wx + (z - NECK_Z) * wz) / far, aside = Math.abs(x * wz - (z - NECK_Z) * wx) / far;
        return along <= far && aside <= JAW;
    }

    private void bite() {
        if (at == impact) strike((x, z) -> lane(goalX, goalZ, x, z), BITE_HURTS, true, goalX * .5, goalZ - 4);
    }

    private void shards() {
        int volleys = awakened ? 4 : 3;
        if (at % 16 == 1 && at / 16 < volleys) volley(awakened ? 6 : 4, 24, SHARD);
    }

    @Override
    int hurts(Fall fall) {
        return fall.big() ? ROCK_HURTS : SHARD_HURTS;
    }

    @Override
    void landed(Fall fall) {
        if (fall.big() && act() == Act.BREATH) rocks.add(new Rock(fall.x(), fall.z()));
    }

    // ---------------------------------------------------------------- feats

    /** Ticks: the rocks come down, he draws breath, one sweep of it and the breath before the second. */
    static final int ROCKS = 32, INHALE = 54, SWEEP = 58, AGAIN = 56;
    /** How far to both sides the breath goes, and half its width. */
    static final double WIDE = 1.56, BEAM = .13;

    private boolean shaded(double x, double z) {
        for (Rock rock : rocks) if (rock.shades(x, z)) return true;
        return false;
    }

    private static double angle(double x, double z) {
        return Math.atan2(x - MOUTH_X, z - MOUTH_Z);
    }

    /** How far the breath gets that way, counted from the nape: to the first rock or to the end of the arena. */
    double reach(double way) {
        Rock rock = stopping(way);
        if (rock != null) return Math.hypot(rock.x - MOUTH_X, rock.z - MOUTH_Z) - Rock.RADIUS * .6;
        double sin = Math.abs(Math.sin(way)), cos = Math.cos(way);
        return Math.min((SHELF.side + 1) / Math.max(1e-6, sin), (SHELF.south + 1 - MOUTH_Z) / Math.max(1e-6, cos));
    }

    /** The first rock that stands in the middle of the breath when it goes that way, or null. */
    Rock stopping(double way) {
        Rock first = null;
        double least = Double.MAX_VALUE;
        for (Rock rock : rocks) {
            double away = Math.hypot(rock.x - MOUTH_X, rock.z - MOUTH_Z);
            if (away >= least || Math.abs(angle(rock.x, rock.z) - way) >= Math.asin(Rock.RADIUS / away)) continue;
            first = rock;
            least = away;
        }
        return first;
    }

    /** The start of the inhale before the breath under way or the next one, in ticks of the act. */
    int inhale() {
        return sweepAt - (sweeps == 1 && awakened ? AGAIN : INHALE);
    }

    /** The way his head is turned: in good time he looks to the side from which the next breath starts. */
    double facing() {
        if (!Double.isNaN(breath)) return breath;
        double start = -sweepWay * WIDE;
        return sweeps == 1 && awakened ? start : start * Math.clamp((at - sweepAt + 24) / 18.0, 0, 1);
    }

    private void breathe() {
        if (at == inhale() + 1) {
            List<Rock> shelter = List.copyOf(rocks);
            int way = sweepWay;
            marks.add(new Mark(
                    (x, z) -> SHELF.inside(x, z) && shelter.stream().noneMatch(rock -> rock.shades(x, z)),
                    (x, z) -> way * angle(x, z),
                    now,
                    now + sweepAt - at));
        }
        if (at < sweepAt) return;
        int t = at - sweepAt;
        breath = sweepWay * (-WIDE + 2 * WIDE * t / SWEEP);
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up() || caught.contains(i) || Math.abs(angle(prey.x(), prey.z()) - breath) > BEAM) continue;
            if (shaded(prey.x(), prey.z())) continue;
            caught.add(i);
            hit(i, BREATH_HURTS, false, MOUTH_X, MOUTH_Z);
        }
        if (t < SWEEP) return;
        breath = Double.NaN;
        // A rock that saved somebody is gone; the others only crack.
        boolean used =
                rocks.removeIf(rock -> party.stream().anyMatch(prey -> prey.up() && rock.shades(prey.x(), prey.z())));
        if (!used && !rocks.isEmpty()) rocks.remove(random.nextInt(rocks.size()));
        rocks.forEach(rock -> rock.cracked = true);
        caught.clear();
        sweeps--;
        if (sweeps == 0) {
            rocks.clear();
            tire();
            return;
        }
        sweepWay = -sweepWay;
        sweepAt = at + AGAIN;
    }

    private int warning() {
        return awakened ? 32 : 42;
    }

    private int crossing() {
        return awakened ? 52 : 62;
    }

    private void avalanche() {
        int each = warning() + crossing(), k = (at - 34) / each, t = (at - 34) % each;
        if (at < 34) return;
        if (k >= sweeps) {
            wave = null;
            if (at == 34 + sweeps * each + 1) tire();
            return;
        }
        if (t == 0) {
            double before = wave == null ? prey().z() : wave.gap;
            double gap;
            int tries = 0;
            do gap = -7 + 19 * random.nextDouble();
            while (tries++ < 40 && (Math.abs(gap - before) < 5 || Math.abs(gap - before) > 11));
            sweepWay = -sweepWay;
            wave = new Wave(sweepWay, gap, now, now + warning(), now + each);
        }
        if (wave == null || now < wave.start) return;
        double from = wave.x(now - 1), to = wave.x(now);
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up() || wave.struck.contains(i) || !wave.hits(prey.z())) continue;
            double ahead = (prey.x() - from) * wave.way, behind = (prey.x() - to) * wave.way;
            if (behind > .9 || ahead < -.4) continue;
            wave.struck.add(i);
            hit(i, WAVE_HURTS, false, prey.x() - wave.way, prey.z());
        }
    }

    static final int NOVA = 26;

    private void armour() {
        if (hearts.stream().noneMatch(Heart::whole)) {
            falls.clear();
            shown(act());
            hearts.clear();
            stun(120, 2);
            return;
        }
        if (at < ARMOUR) {
            if (at > 50 && at % 44 == 0) volley(1, 26, SHARD);
            return;
        }
        if (at == ARMOUR) marks.add(new Mark(SHELF::inside, Math::hypot, now, now + NOVA));
        if (at == ARMOUR + NOVA) {
            strike((x, z) -> true, NOVA_HURTS, false, 0, NECK_Z);
            heals(.06);
            hearts.clear();
            shown(act());
            watch(30);
        }
    }

    /** Somebody hits a heart with a blow worth this share of its whole health. */
    void crack(Heart heart, double share) {
        // Three good blows at least, however strong the weapon is.
        heart.health = Math.max(0, heart.health - Math.min(share, .34));
    }

    private void blizzard() {
        if (at >= LIFT + 20 && at < length - LANDING) freeze();
        int t = at - LIFT, k = t / SWOOPS;
        if (t < 0 || k >= 3) {
            if (at == length - 1) {
                fires.clear();
                tire();
            }
            return;
        }
        if (t % SWOOPS == 24) {
            Prey prey = prey();
            Fire goal = fires.stream()
                    .filter(fire -> fire.lit)
                    .min(java.util.Comparator.comparingDouble(fire -> Math.hypot(fire.x - prey.x(), fire.z - prey.z())))
                    .orElseThrow();
            // Slanted away from the middle, so he takes this fire and no other.
            double angle = .25 + .2 * random.nextDouble(), out = goal.z > FIRE_Z ? 1 : -1;
            int way = goal.x > 0 ? 1 : -1;
            // The line runs from the cliff behind the fire to the other side, or back along it.
            double wayX = -way * Math.cos(angle), wayZ = out * Math.sin(angle);
            int back = random.nextBoolean() ? 1 : -1;
            swoop = new Swoop(goal.x, goal.z, back * wayX, back * wayZ, now, now + 48);
            Swoop s = swoop;
            caught.clear();
            marks.add(
                    new Mark((x, z) -> SHELF.inside(x, z) && s.hits(x, z), s::along, now, s.hit + Swoop.PASS / 2 - 1));
        }
        if (swoop == null) return;
        Swoop s = swoop;
        for (int i = 0; now > s.hit && i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up() || caught.contains(i) || !s.hits(prey.x(), prey.z())) continue;
            if (s.along(prey.x(), prey.z()) > s.flown(now) + 2) continue;
            caught.add(i);
            if (s.along(prey.x(), prey.z()) > s.flown(now) - 4)
                hit(i, SWOOP_HURTS, true, prey.x() - s.wayX, prey.z() - s.wayZ);
        }
        if (now == s.hit + Swoop.PASS / 2) {
            for (Fire fire : fires) if (s.hits(fire.x, fire.z)) fire.lit = false;
            // One always burns on, so nobody is lost.
            if (fires.stream().noneMatch(fire -> fire.lit))
                fires.stream()
                        .max(java.util.Comparator.comparingDouble(fire -> Math.hypot(fire.x - s.x, fire.z - s.z)))
                        .orElseThrow()
                        .lit = true;
            focus();
        }
        if (now > s.hit + 2 * Swoop.PASS) swoop = null;
    }

    private void freeze() {
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            boolean warm = !prey.up() || fires.stream().anyMatch(fire -> fire.warms(prey.x(), prey.z()));
            cold[i] = warm ? 0 : cold[i] + 1;
            if (cold[i] > GRACE && cold[i] % 10 == 0) {
                hit(new Blow(i, COLD_HURTS, false, 0, 0, 0));
            }
        }
    }

    /** How cold somebody is, 0 to 1: at 1 it begins to hurt. */
    double chill(int who) {
        return act() == Act.BLIZZARD ? Math.min(1, cold[who] / (double) GRACE) : 0;
    }
}
