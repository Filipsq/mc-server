package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.CRATER;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * The fight with Kragor in his {@link Lair#CRATER}. He stands in a bay of lava with the party around it and strikes the
 * rock with his fists; a fist that has struck is stuck for a moment, and that is when he is hit.
 *
 * <p>Between those blows he has three great feats: stand where no bomb of his volcano falls, lure his own fist onto the
 * cracks of the shell he hides in, leap from column to column over the lava that floods the crater.
 *
 * <p>{@link KragorStage} shows it and {@link KragorMotion} moves him.
 */
final class KragorFight extends DuelFight<KragorFight.Act> {
    /** What he is doing. */
    enum Act implements Step {
        ENTER,
        WATCH,
        PUNCH,
        POUND,
        CLAP,
        SPIT,
        RAIN("bomby"),
        SHELL("skorupa"),
        FLOOD("lawa"),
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

    /** A ring of fire that runs over the floor, away from him. */
    static final class Ring {
        final int born;
        /** For how long it has touched everybody; -1 once it has hurt them. */
        private final int[] touches = new int[8];

        Ring(int born) {
            this.born = born;
        }

        double radius(double now) {
            return 1.5 + SPEED * (now - born);
        }
    }

    /** What a small bomb leaves behind. */
    record Puddle(double x, double z, int born, int ends) {
        static final double RADIUS = 1.6;

        boolean burns(double px, double pz) {
            return Math.hypot(px - x, pz - z) <= RADIUS;
        }
    }

    /** Round spots where nothing falls while everything else is hit in tick {@code hit}. */
    record Isle(double x, double z, double radius) {
        boolean covers(double px, double pz) {
            return Math.hypot(px - x, pz - z) <= radius;
        }
    }

    record Salvo(List<Isle> isles, int born, int hit) {
        boolean hits(double x, double z) {
            return isles.stream().noneMatch(isle -> isle.covers(x, z));
        }
    }

    /** A crack in the floor where the fire is so close that a blow lets it out. */
    static final class Crack {
        /** So near to it his fist has to come down. */
        static final double REACH = 2.6;

        final double x, z;
        boolean burst;

        Crack(double x, double z) {
            this.x = x;
            this.z = z;
        }
    }

    /** A column of basalt, three blocks wide, that stands one block out of the floor from tick {@code born} on. */
    static final class Column {
        static final double HALF = 1.5;
        final int x, z, born;
        /** He has struck it and it is gone. */
        boolean sunk;

        Column(int x, int z, int born) {
            this.x = x;
            this.z = z;
            this.born = born;
        }

        /** Whether whoever is there stands on it, or would if they came down. */
        boolean under(double px, double pz) {
            return Math.max(Math.abs(px - x), Math.abs(pz - z)) <= HALF + .3;
        }

        double far(double px, double pz) {
            return Math.hypot(px - x, pz - z);
        }
    }

    /** Where he stands in the bay. */
    static final double HOME = CRATER.north;

    /** What is farther from him than this he strikes with a rock out of the volcano. */
    static final double LONGEST = 20.6;

    static final double FIST = 3.4, BOTH = 4.2, BOMB = 1.9, REACH = 20;
    /** The nearest his fist comes down, from where he stands: just behind the edge of the bay. */
    private static final double NEAR = 12;

    private static final int PUNCH_HURTS = 24, POUND_HURTS = 24, RING_HURTS = 16, CLAP_HURTS = 20, BOMB_HURTS = 12;
    private static final int PUDDLE_HURTS = 4, FISSURE_HURTS = 18, RAIN_HURTS = 26, NOVA_HURTS = 40, SMASH_HURTS = 26;
    private static final int LAVA_HURTS = 10;

    /** Ticks: the entrance and its roar. */
    static final int ENTRANCE = 88, ROAR = 60;

    /** Everything that is stuck, burns or stands on the floor now. */
    final List<Ring> rings = new ArrayList<>();

    final List<Puddle> puddles = new ArrayList<>();
    final List<Crack> cracks = new ArrayList<>();
    final List<Column> columns = new ArrayList<>();
    Salvo salvo;

    /**
     * @param threshold the share of health at which the second phase begins
     * @param awakened the fight goes on in the second phase
     */
    KragorFight(RandomGenerator random, double threshold, boolean awakened) {
        super(CRATER, random, awakened, Act.ENTER, Act.WATCH, Act.STUN, ENTRANCE);
        if (!awakened) {
            gate(threshold + (1 - threshold) * .6, Act.RAIN);
            gate(threshold, Act.SHELL);
        }
        gate(threshold * .64, Act.FLOOD);
        gate(threshold * .28, Act.RAIN);
    }

    // ---------------------------------------------------------------- what the others ask

    /** How far a spot is from him, and which way: 0 is south, positive to the east. */
    static double far(double x, double z) {
        return Math.hypot(x, z - HOME);
    }

    static double way(double x, double z) {
        return Math.atan2(x, z - HOME);
    }

    /** A fist that only rests on the edge is hard to hurt. */
    static final double RESTING = .7;

    @Override
    double share(Part part) {
        boolean head = part == Part.HEAD;
        return switch (act()) {
            case STUN -> head ? dazed : 1;
            case PUNCH -> head ? 0 : part != arm(side) ? RESTING : stuck(impact) ? 1.5 : 0;
            case POUND -> !head && stuck(impact) ? 1.5 : 0;
            case CLAP -> !head && stuck(impact + ACROSS) ? 1.5 : 0;
            case WATCH, SPIT -> head ? 0 : RESTING;
            default -> 0;
        };
    }

    @Override
    boolean threatens(double x, double z) {
        if (super.threatens(x, z)) return true;
        // The fists take a moment to get to the middle.
        if (act() == Act.CLAP && at >= impact && at < impact + ACROSS && clapped(x, z))
            if (Math.abs(way(x, z)) < sweeping(at - impact) + 1.8 / goalX) return true;
        for (Puddle puddle : puddles) if (now < puddle.ends && puddle.burns(x, z)) return true;
        return act() == Act.FLOOD && lava(z) > SCALDS && column(x, z) == null;
    }

    @Override
    String hint() {
        return switch (act()) {
            case POUND -> rings.isEmpty() ? null : "FALA OGNIA • przeskocz ją";
            case RAIN -> "DESZCZ BOMB • stań w zielonym kręgu";
            case SHELL ->
                "SKORUPA • zwab pięść na pęknięcie "
                        + cracks.stream().filter(crack -> crack.burst).count() + "/" + cracks.size();
            case FLOOD ->
                smashed == null ? "LAWA ROŚNIE • wskocz na kolumnę" : "CZERWONA KOLUMNA TONIE • przeskocz na inną";
            case STUN -> dazed > 1.5 ? "OGŁUSZONY • bij w głowę" : null;
            default -> null;
        };
    }

    @Override
    double clock() {
        return act() == Act.SHELL ? Math.clamp(1 - at / (double) SHELL, 0, 1) : -1;
    }

    // ---------------------------------------------------------------- the clock

    @Override
    void play() {
        burn();
        switch (act()) {
            case PUNCH -> punch();
            case POUND -> pound();
            case CLAP -> clap();
            case SPIT -> spit();
            case RAIN -> rain();
            case SHELL -> shell();
            case FLOOD -> flood();
            default -> {}
        }
    }

    @Override
    void clear() {
        rings.clear();
        cracks.clear();
        columns.clear();
        salvo = null;
        flooded = -1;
    }

    /** What burns on the floor burns on, whatever he does. */
    private void burn() {
        puddles.removeIf(puddle -> now >= puddle.ends);
        for (Puddle puddle : puddles)
            for (int i = 0; (now - puddle.born) % 10 == 6 && i < party.size(); i++) {
                Prey prey = party.get(i);
                if (prey.up() && prey.y() < .4 && puddle.burns(prey.x(), prey.z()))
                    hit(new Blow(i, PUDDLE_HURTS, false, 0, 0, 0));
            }
    }

    @Override
    boolean repeats(Act feat) {
        return feat != Act.SHELL;
    }

    @Override
    Act choose() {
        Prey prey = prey();
        Act[] turns = awakened
                ? new Act[] {Act.PUNCH, Act.CLAP, Act.POUND, Act.SPIT, Act.PUNCH}
                : new Act[] {Act.PUNCH, Act.POUND, Act.SPIT, Act.PUNCH, Act.CLAP, Act.POUND};
        Act what = turns[turn++ % turns.length];
        // No fist reaches those who keep their distance, but fire and bombs do.
        double far = far(prey.x(), prey.z());
        if (what == Act.PUNCH && far > REACH + FIST || what == Act.CLAP && far > FARTHEST + WIDE)
            what = turn % 2 == 0 ? Act.SPIT : Act.POUND;
        return what;
    }

    @Override
    void start(Act what) {
        Prey prey = prey();
        switch (what) {
            case PUNCH -> {
                aim(prey);
                impact = awakened ? 23 : 27;
                open = awakened ? 46 : 62;
                circle(goalX, goalZ, FIST, impact);
                length = impact + open + 14;
            }
            case POUND -> {
                impact = awakened ? 26 : 32;
                open = awakened ? 50 : 60;
                marks.add(new Mark(
                        (x, z) -> CRATER.inside(x, z) && pounded(x, z),
                        (x, z) -> Math.hypot(x, z - RING_Z),
                        now,
                        now + impact));
                length = impact + open + 16;
            }
            case CLAP -> {
                // How far from him the fists sweep; both sides at once, so only this counts.
                goalX = Math.clamp(far(prey.x(), prey.z()), NEAREST, FARTHEST);
                goalZ = 0;
                impact = awakened ? 24 : 30;
                open = awakened ? 44 : 56;
                marks.add(new Mark(
                        (x, z) -> CRATER.inside(x, z) && clapped(x, z),
                        (x, z) -> -Math.abs(way(x, z)),
                        now,
                        now + impact + 8));
                length = impact + ACROSS + open + 16;
            }
            case SPIT -> length = SPITS + 16 * (volleys() - 1) + FLIES + 12;
            case RAIN -> length = 1000;
            case SHELL -> {
                for (int i = -1; i <= 1; i++) {
                    double angle = i * 1.02 + .24 * (random.nextDouble() - .5), far = 13.4 + 2.8 * random.nextDouble();
                    cracks.add(new Crack(far * Math.sin(angle), HOME + far * Math.cos(angle)));
                }
                open = 0;
                length = SHELL + NOVA + 20;
            }
            case FLOOD -> {
                flooded = -1;
                smashed = null;
                Arrays.fill(scalded, 0);
                length = 1000;
            }
            default -> length = 20;
        }
    }

    // ---------------------------------------------------------------- blows

    /** Aims a fist at somebody, or as near to them as it gets, and says which one: the one on their side. */
    private void aim(Prey prey) {
        double way = Math.clamp(way(prey.x(), prey.z()), -1.35, 1.35);
        double far = Math.clamp(far(prey.x(), prey.z()), NEAR, REACH);
        while (far > NEAR && CRATER.edge(far * Math.sin(way), HOME + far * Math.cos(way)) > -1.4) far -= .25;
        goalX = far * Math.sin(way);
        goalZ = HOME + far * Math.cos(way);
        side = Math.abs(goalX) < 1.5 ? (turn % 2 == 0 ? 1 : -1) : goalX > 0 ? 1 : -1;
    }

    /** The rock splits behind the fist: a lane from there to the wall, away from him. */
    static boolean split(double goalX, double goalZ, double x, double z) {
        double wx = goalX, wz = goalZ - HOME, far = Math.hypot(wx, wz);
        double along = (x * wx + (z - HOME) * wz) / far, aside = Math.abs(x * wz - (z - HOME) * wx) / far;
        return along > far + 1 && aside <= SPLIT;
    }

    static final double SPLIT = 1.5;
    /** Ticks from the blow until fire comes out of the rock behind it. */
    static final int SPLITS = 24;

    private void punch() {
        double gx = goalX, gz = goalZ;
        if (at == impact) {
            strike((x, z) -> Math.hypot(x - gx, z - gz) <= FIST, PUNCH_HURTS, true, gx, gz - 2);
            if (awakened)
                marks.add(new Mark(
                        (x, z) -> CRATER.inside(x, z) && split(gx, gz, x, z), KragorFight::far, now, now + SPLITS));
        }
        if (awakened && at == impact + SPLITS) strike((x, z) -> split(gx, gz, x, z), FISSURE_HURTS, true, 0, HOME);
    }

    /** Where both fists come down at once, and the middle of the rings of fire they send out. */
    static final double POUND_X = 3.2, POUND_Z = -2, RING_Z = -2;
    /** Blocks a ring runs in a tick, and half its width. */
    static final double SPEED = .5, BAND = .9;
    /** Ticks between two rings, and until the last one has left the crater. */
    static final int AGAIN = 18, RUNS = 48;

    private static boolean pounded(double x, double z) {
        return Math.hypot(Math.abs(x) - POUND_X, z - POUND_Z) <= BOTH;
    }

    private void pound() {
        if (at == impact) strike(KragorFight::pounded, POUND_HURTS, true, 0, POUND_Z - 1);
        if (at == impact || awakened && at == impact + AGAIN) rings.add(new Ring(now));
        rings.removeIf(ring -> now - ring.born > RUNS);
        for (Ring ring : rings)
            for (int i = 0; i < party.size(); i++) {
                Prey prey = party.get(i);
                if (!prey.up() || ring.touches[i] < 0) continue;
                boolean touched =
                        prey.y() < .42 && Math.abs(Math.hypot(prey.x(), prey.z() - RING_Z) - ring.radius(now)) < BAND;
                ring.touches[i] = touched ? ring.touches[i] + 1 : 0;
                // Whoever leaps a moment too late or lands a moment too early gets away with it.
                if (ring.touches[i] < 2) continue;
                ring.touches[i] = -1;
                hit(i, RING_HURTS, true, 0, RING_Z);
            }
    }

    /** How far from him the fists sweep when he claps, and half the width of their way. */
    private static final double NEAREST = 12.5, FARTHEST = 18.5, WIDE = 2.6;
    /** Ticks a clap takes from the walls to the middle, and where it begins. */
    static final int ACROSS = 16;

    static final double OPENS = 1.42;

    private boolean clapped(double x, double z) {
        return Math.abs(far(x, z) - goalX) <= WIDE;
    }

    /** How far to both sides the fists still are, {@code t} ticks after they set off. */
    double sweeping(double t) {
        double ends = 2.7 / goalX;
        return OPENS + (ends - OPENS) * Math.clamp(t / ACROSS, 0, 1);
    }

    private void clap() {
        if (at < impact || at >= impact + ACROSS) return;
        double from = sweeping(at - impact), to = sweeping(at - impact + 1), half = 1.6 / goalX;
        boolean last = at == impact + ACROSS - 1;
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up() || caught.contains(i) || !clapped(prey.x(), prey.z())) continue;
            double way = Math.abs(way(prey.x(), prey.z()));
            if (way > from + half || !last && way < to - half) continue;
            caught.add(i);
            hit(i, CLAP_HURTS, true, prey.x() * .8, HOME);
        }
    }

    /** Ticks until the volcano spits, and how long a bomb is in the air. */
    static final int SPITS = 24, FLIES = 30;

    int volleys() {
        return awakened ? 4 : 3;
    }

    private void spit() {
        int t = at - SPITS;
        if (t >= 0 && t % 16 == 0 && t / 16 < volleys()) volley(awakened ? 5 : 3, FLIES, BOMB);
    }

    @Override
    int hurts(Fall fall) {
        return BOMB_HURTS;
    }

    @Override
    void landed(Fall fall) {
        puddles.add(new Puddle(fall.x(), fall.z(), now, now + (awakened ? 110 : 90)));
    }

    // ---------------------------------------------------------------- feat: the bombs

    /** Ticks until the first bombs are on their way, and how long they warn: the first ones longer. */
    static final int ERUPTS = 28, FIRST = 62;

    private int warning() {
        return awakened ? 42 : 50;
    }

    private void rain() {
        if (at < ERUPTS || salvo != null && now <= salvo.hit) {
            if (salvo != null && now == salvo.hit) strike(salvo::hits, RAIN_HURTS, false, 0, HOME);
            return;
        }
        int warn = salvo == null ? FIRST : warning();
        if (salvo != null && ++salvos >= SALVOS) {
            salvo = null;
            tire();
            return;
        }
        if (salvo == null) salvos = 0;
        salvo = new Salvo(isles(awakened ? 2 : 3, awakened ? 2.4 : 2.6, warn), now, now + warn);
        Salvo s = salvo;
        marks.add(new Mark((x, z) -> CRATER.inside(x, z) && s.hits(x, z), KragorFight::far, s.born, s.hit));
    }

    private static final int SALVOS = 4;
    private int salvos;

    /** Safe spots for a salvo: everybody has one they can reach on foot, and has to move to get there. */
    private List<Isle> isles(int count, double radius, int warn) {
        List<Isle> out = new ArrayList<>();
        // Whoever has seen it needs a moment, and nobody can count on being able to run.
        double most = Math.min(radius + (warn - 16) * .2, 11);
        for (Prey prey : party) {
            if (!prey.up() || out.stream().anyMatch(isle -> Math.hypot(isle.x - prey.x(), isle.z - prey.z()) <= most))
                continue;
            out.add(isle(prey, radius + 2, most, radius, out));
        }
        while (out.size() < count) {
            Prey middle = new Prey(0, 3, true);
            out.add(isle(middle, 0, 17, radius, out));
        }
        return out;
    }

    /** One such spot between two distances from somebody, away from the others and from what burns. */
    private Isle isle(Prey from, double least, double most, double radius, List<Isle> others) {
        Isle best = null;
        double value = -Double.MAX_VALUE;
        for (int i = 0; i < 60; i++) {
            double angle = random.nextDouble() * 2 * Math.PI, far = least + (most - least) * random.nextDouble();
            double x = from.x() + far * Math.cos(angle), z = from.z() + far * Math.sin(angle);
            double good = Math.min(0, -CRATER.edge(x, z) - radius - .4) * 9;
            for (Isle isle : others) good += Math.min(0, Math.hypot(isle.x - x, isle.z - z) - 7);
            for (Puddle puddle : puddles)
                if (Math.hypot(puddle.x - x, puddle.z - z) < radius + Puddle.RADIUS) good -= 3;
            if (good <= value) continue;
            value = good;
            best = new Isle(x, z, radius);
            if (good >= 0) break;
        }
        return best;
    }

    // ---------------------------------------------------------------- feat: the shell

    /** How long the shell holds, and its last moment before it bursts by itself. */
    static final int SHELL = 440, NOVA = 26;
    /** Ticks until he strikes out of it, from one blow to the next, until he has chosen the spot, and until the blow. */
    static final int HIDES = 36, EACH = 50, AIMS = 14, STRIKES = 40;

    /** The tick of the act in which the blow under way began. */
    int blow() {
        return at < HIDES ? HIDES : HIDES + (at - HIDES) / EACH * EACH;
    }

    private void shell() {
        if (at >= SHELL) {
            if (at == SHELL) marks.add(new Mark(CRATER::inside, KragorFight::far, now, now + NOVA));
            if (at < SHELL + NOVA) return;
            strike((x, z) -> true, NOVA_HURTS, false, 0, HOME);
            heals(.06);
            leaves();
            watch(30);
            return;
        }
        // No blow may be under way when it bursts.
        if (at < HIDES || blow() + EACH > SHELL) return;
        int t = at - blow();
        if (t == 0) focus();
        // The fist hangs over whoever he looks at until he has made up his mind; it stays the same fist.
        int same = side;
        if (t <= AIMS) aim(prey());
        if (t > 0) side = same;
        if (t == AIMS) circle(goalX, goalZ, FIST, STRIKES - AIMS);
        if (t != STRIKES) return;
        strike((x, z) -> Math.hypot(x - goalX, z - goalZ) <= FIST, PUNCH_HURTS, true, goalX, goalZ - 2);
        for (Crack crack : cracks)
            if (!crack.burst && Math.hypot(crack.x - goalX, crack.z - goalZ) <= Crack.REACH) {
                crack.burst = true;
                break;
            }
        if (cracks.stream().allMatch(crack -> crack.burst)) {
            leaves();
            stun(120, 2);
        }
    }

    /** His shell is gone and with it his crust: the second phase. */
    private void leaves() {
        shown(act());
        cracks.clear();
        awakened = true;
    }

    // ---------------------------------------------------------------- feat: the lava

    /** Ticks: the columns are up, the lava comes over the edge, he strikes the first column, and from one to the next. */
    static final int GROWS = 22, RISES = 44, SMASHES = 118, NEXT = 52;
    /** Ticks a blow at a column is marked, and those the lava takes to go. */
    static final int WARNS = 36, EBBS = 34;
    /** How high it rises, how fast, and how much lower it is a block farther from the bay while it still rises. */
    static final double HIGH = .75, RISE = .034, SLOPE = .042;
    /** From this depth on it hurts. */
    private static final double SCALDS = .2;

    /** The tick of the act in which the lava began to go, or -1. */
    int flooded = -1;
    /** The column that is struck next. */
    Column smashed;

    private final int[] scalded = new int[8];

    private int smashes() {
        return awakened ? 4 : 3;
    }

    /** How high the lava stands over the floor there; below zero it is not to be seen. */
    double lava(double z) {
        return lava(z, at);
    }

    double lava(double z, double t) {
        if (act() != Act.FLOOD || t < RISES) return -.5;
        double up = Math.min(HIGH, (t - RISES) * RISE - (z - HOME) * SLOPE);
        return flooded < 0 ? up : Math.min(up, HIGH - (t - flooded) * (HIGH + .4) / EBBS);
    }

    /** The column somebody there stands on, or null. */
    Column column(double x, double z) {
        for (Column column : columns) if (!column.sunk && column.under(x, z)) return column;
        return null;
    }

    /** The standing column nearest to a spot, or null. */
    private Column nearest(double x, double z, Column but) {
        return columns.stream()
                .filter(column -> !column.sunk && column != but)
                .min(Comparator.comparingDouble(column -> column.far(x, z)))
                .orElse(null);
    }

    private void flood() {
        if (at == GROWS) rise();
        if (at < GROWS) return;
        scald();
        int t = at - SMASHES, k = Math.floorDiv(t, NEXT);
        t = Math.floorMod(t, NEXT);
        if (flooded >= 0) {
            if (at < flooded + EBBS) return;
            columns.clear();
            tire();
            return;
        }
        if (k < 0) return;
        if (k >= smashes()) {
            flooded = at;
            return;
        }
        if (t == 0) {
            if (k > 0) focus();
            Prey prey = prey();
            smashed = nearest(prey.x(), prey.z(), null);
            // There is always another one to leap to.
            Column other = nearest(smashed.x, smashed.z, smashed);
            if (other == null || other.far(smashed.x, smashed.z) > LEAP) grow(smashed);
            goalX = smashed.x;
            goalZ = smashed.z;
            side = goalX > 0 ? 1 : -1;
            Column c = smashed;
            marks.add(new Mark(
                    (x, z) -> Math.max(Math.abs(x - c.x), Math.abs(z - c.z)) <= Column.HALF,
                    (x, z) -> Math.hypot(x - c.x, z - c.z),
                    1,
                    now,
                    now + WARNS));
        }
        if (t == WARNS) {
            strike(smashed::under, SMASH_HURTS, true, smashed.x, smashed.z - 1);
            smashed.sunk = true;
        }
    }

    /** From one column to the next: a gap of two blocks at most, which everybody clears without a run. */
    static final double LEAP = 5.1;

    /** Where columns may stand: rows that are shifted against each other. */
    private static List<int[]> places() {
        List<int[]> out = new ArrayList<>();
        for (int row = 0; row < 7; row++)
            for (int i = -4; i <= 4; i++) {
                int x = i * 5 + (row % 2 == 0 ? 0 : i < 0 ? 3 : 2), z = -9 + row * 4;
                boolean fits = true;
                for (int dx = -1; dx <= 1; dx += 2)
                    for (int dz = -1; dz <= 1; dz += 2) fits &= CRATER.edge(x + dx, z + dz) < -.6;
                if (fits) out.add(new int[] {x, z});
            }
        return out;
    }

    /** Columns grow around everybody, never under their feet. */
    private void rise() {
        List<int[]> places = places();
        places.removeIf(p -> party.stream().anyMatch(prey -> Math.hypot(prey.x() - p[0], prey.z() - p[1]) < 2.6));
        int each = party.stream().filter(Prey::up).count() > 1 ? 7 : 11;
        for (Prey prey : party) {
            if (!prey.up()) continue;
            // As many as possible where he sees them: within the reach of his fists.
            double cx = prey.x() * .9, cz = prey.z() - Math.clamp(prey.z() / 3, 0, 4);
            places.sort(Comparator.comparingDouble(p -> Math.hypot(p[0] - cx, p[1] - cz)));
            for (int i = 0; i < each && !places.isEmpty(); i++) {
                int[] p = places.removeFirst();
                columns.add(new Column(p[0], p[1], now));
            }
        }
        thin();
    }

    /** Takes some of them away again, as long as nobody is cut off. */
    private void thin() {
        for (int i = columns.size() / 4; i > 0; i--) {
            Column gone = columns.remove(random.nextInt(columns.size()));
            boolean near = party.stream()
                    .allMatch(prey ->
                            !prey.up() || nearest(prey.x(), prey.z(), null).far(prey.x(), prey.z()) < 7);
            if (near && whole()) continue;
            columns.add(gone);
        }
    }

    /** Whether one can leap from every column to every other one, or there are as many groups as players. */
    private boolean whole() {
        Set<Column> left = new HashSet<>(columns);
        int groups = 0;
        while (!left.isEmpty()) {
            groups++;
            List<Column> next = new ArrayList<>(List.of(left.iterator().next()));
            left.removeAll(next);
            while (!next.isEmpty()) {
                Column from = next.removeLast();
                for (Column to : List.copyOf(left))
                    if (from.far(to.x, to.z) <= LEAP) {
                        left.remove(to);
                        next.add(to);
                    }
            }
        }
        return groups <= party.stream().filter(Prey::up).count();
    }

    /** One more column next to another one. */
    private void grow(Column by) {
        places().stream()
                .filter(p -> by.far(p[0], p[1]) > 1
                        && columns.stream().noneMatch(c -> !c.sunk && c.x == p[0] && c.z == p[1]))
                .min(Comparator.comparingDouble(p -> by.far(p[0], p[1])))
                .ifPresent(p -> columns.add(new Column(p[0], p[1], now)));
    }

    /** Whoever stands in the lava is burnt and thrown towards the nearest column. */
    private void scald() {
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            double deep = lava(prey.z());
            if (scalded[i] > 0) scalded[i]--;
            if (!prey.up() || scalded[i] > 0 || deep < SCALDS || prey.y() > deep - .1) continue;
            scalded[i] = 14;
            Column to = nearest(prey.x(), prey.z(), smashed);
            double dx = to == null ? 0 : to.x - prey.x(),
                    dz = to == null ? 0 : to.z - prey.z(),
                    far = Math.hypot(dx, dz);
            double fast = Math.min(1.2, far * .2);
            hit(new Blow(i, LAVA_HURTS, false, far < .1 ? 0 : dx / far * fast, far < .1 ? 0 : dz / far * fast, .72));
        }
    }
}
