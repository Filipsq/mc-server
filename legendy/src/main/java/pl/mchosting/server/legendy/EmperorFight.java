package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.REEF;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;
import java.util.random.RandomGenerator;

/**
 * The fight with the crowned crab on the beach of his lagoon, {@link Lair#REEF}. He goes sideways, as crabs do, and as
 * fast as that lets him: he shuts his pincers behind whoever keeps away from him, runs them over with his side first, and
 * goes after them under the sand, where only his crown is to be seen.
 *
 * <p>Between his blows he has three great feats: waves that go over the whole beach and spare only those who stand on a
 * rock, which holds one wave and no more, a shell that nothing opens but a geyser right under him, and a whirlpool that
 * draws everybody to his claws.
 *
 * <p>{@link EmperorStage} shows it and {@link EmperorMotion} moves him.
 */
final class EmperorFight extends FootFight<EmperorFight.Act> {
    /** What he is doing. */
    enum Act implements Step {
        ENTER,
        WATCH,
        CLOSE,
        SLAM,
        DASH,
        BURROW,
        BUBBLES,
        TIDE("przyplyw"),
        SHELL("skorupa"),
        WHIRL("wir"),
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

    /** A place where water shoots out of the ground. */
    static final class Vent {
        final double x, z;
        /** The ticks in which it has begun to bubble, and in which it blows; or -1. */
        int woke = -1, blows = -1;

        Vent(double x, double z) {
            this.x = x;
            this.z = z;
        }

        boolean near(double px, double pz, double far) {
            return Math.hypot(px - x, pz - z) <= far;
        }

        /** Whether it bubbles now. */
        boolean wakes(int now) {
            return woke >= 0 && now < blows;
        }
    }

    /** A rock of coral that grows out of the sand when the tide comes. Whatever wave it has held breaks it. */
    static final class Rock {
        /** How far its three steps reach from its middle, the highest one first. */
        private static final double[] REACH = {1.9, 2.8, 3.7};

        static final int HIGH = REACH.length;

        final int x, z;
        /** The tick in which it begins to grow. */
        final int born;
        /** The tick in which a wave has cracked it, or -1. */
        int cracked = -1;

        Rock(int x, int z, int born) {
            this.x = x;
            this.z = z;
            this.born = born;
        }

        /** How many blocks stand so far from its middle. */
        static int high(int dx, int dz) {
            double far = Math.hypot(dx, dz);
            for (int i = 0; i < HIGH; i++) if (far < REACH[i]) return HIGH - i;
            return 0;
        }

        /** The same for any spot of the beach. */
        int over(double px, double pz) {
            return high((int) Math.rint(px - x), (int) Math.rint(pz - z));
        }

        double far(double px, double pz) {
            return Math.hypot(px - x, pz - z);
        }

        boolean whole() {
            return cracked < 0;
        }

        /** Whether one can stand on it now. */
        boolean stands(int now) {
            return now >= born + GROWS && (cracked < 0 || now < cracked + CRUMBLES);
        }
    }

    /** A wave that goes over the beach from the sea to the cliffs. */
    static final class Wave {
        /** The ticks in which one sees it rise, and in which it sets out. */
        final int born, leaves;

        private final double fast;
        private final Set<Integer> hit = new HashSet<>();

        Wave(int born, int leaves, double fast) {
            this.born = born;
            this.leaves = leaves;
            this.fast = fast;
        }

        /** How far south it is. */
        double at(double now) {
            return STARTS + fast * Math.max(0, now - leaves);
        }
    }

    /** Something out of a sunken ship, on its way round and round to the middle of the whirlpool. */
    static final class Wreck {
        final int born;
        private final double far, begins;
        private final int spins;
        /** The tick in which it has struck somebody and is no more, or -1. */
        int broke = -1;

        Wreck(int born, double far, double begins, int spins) {
            this.born = born;
            this.far = far;
            this.begins = begins;
            this.spins = spins;
        }

        double radius(double now) {
            return Math.max(.5, far - DRAWN * (now - born));
        }

        /** Which way from the middle it is. */
        double way(double now) {
            return begins + spins * CARRIED / DRAWN * Math.log(far / radius(now));
        }

        double x(double now) {
            return radius(now) * Math.sin(way(now));
        }

        double z(double now) {
            return EYE + radius(now) * Math.cos(way(now));
        }

        /** It comes up out of the water first. */
        boolean floats(int now) {
            return broke < 0 && now >= born + BOBS && radius(now) > CLAWS - 1;
        }

        boolean touches(double px, double pz, double now) {
            return Math.hypot(px - x(now), pz - z(now)) <= BULK;
        }
    }

    /** A bubble that floats after somebody until it bursts. */
    static final class Bubble {
        double x, z, way;
        final int born, ends;
        /** Whom it is after. */
        final int after;
        /** The tick in which it has burst, or -1. */
        int burst = -1;

        Bubble(double x, double z, double way, int born, int ends, int after) {
            this.x = x;
            this.z = z;
            this.way = way;
            this.born = born;
            this.ends = ends;
            this.after = after;
        }

        /** It turns slowly, so whoever goes on walking leaves it behind. */
        void floats(Prey goal, int now) {
            if (goal.up()) way += Math.clamp(between(way, Math.atan2(goal.x() - x, goal.z() - z)), -.055, .055);
            double fast = FLOATS + BLOWN * Math.max(0, 1 - (now - born) / 14.0);
            x += fast * Math.sin(way);
            z += fast * Math.cos(way);
        }
    }

    /**
     * A run across the beach with his side first.
     *
     * @param length blocks from where he sets out to the tip of his claw when he is there, of which he goes {@code run}
     * @param leaves the tick in which he sets out, {@code ends} the one in which he is there
     */
    record Dash(double x, double z, double wayX, double wayZ, double length, double run, int leaves, int ends) {
        /** How far he has come. */
        double gone(double now) {
            double k = Math.clamp((now - leaves) / (ends - leaves), 0, 1);
            return run * k * (1.4 - .4 * k * k);
        }

        double along(double px, double pz) {
            return (px - x) * wayX + (pz - z) * wayZ;
        }

        /** How far to the side of its middle a spot is. */
        double aside(double px, double pz) {
            return (px - x) * wayZ - (pz - z) * wayX;
        }

        boolean covers(double px, double pz) {
            double along = along(px, pz);
            return along >= -BACK && along <= length && Math.abs(aside(px, pz)) <= LANE;
        }
    }

    private static final int CLOSE_HURTS = 20, DRAG_HURTS = 16, SLAM_HURTS = 22, SPLASH_HURTS = 12, VENT_HURTS = 16;
    private static final int DASH_HURTS = 20, BURST_HURTS = 22, BUBBLE_HURTS = 12, WAVE_HURTS = 26, WRECK_HURTS = 14;
    private static final int CLAW_HURTS = 18, BUMP_HURTS = 14, DOOM_HURTS = 40;

    /** Ticks: the entrance, when his eyes come out of the sand, and when all of him does. */
    static final int ENTRANCE = 116, PEEKS = 14, BREAKS = 62;
    /** Where he lies in wait. */
    static final double WAITS = -4;

    /** He does not come nearer than this to the edge of the beach. */
    private static final double SHY = 4.2;

    /** A blow that lands on his shell or on a claw that is not stuck. */
    static final double HARD = .75;

    final List<Vent> vents =
            Arrays.stream(VENTS).map(at -> new Vent(at[0], at[1])).toList();
    final List<Bubble> bubbles = new ArrayList<>();
    final List<Rock> rocks = new ArrayList<>();
    final List<Wave> waves = new ArrayList<>();
    final List<Wreck> wrecks = new ArrayList<>();
    /** The run under way, or null while nobody knows yet where it goes. */
    Dash dash;

    /**
     * @param threshold the share of health at which the second phase begins
     * @param awakened the fight goes on in the second phase
     */
    EmperorFight(RandomGenerator random, double threshold, boolean awakened) {
        super(REEF, random, awakened, Act.ENTER, Act.WATCH, Act.STUN, ENTRANCE, SHY, List.of(), 0, WAITS);
        if (!awakened) {
            gate(threshold + (1 - threshold) * .6, Act.TIDE);
            gate(threshold, Act.SHELL);
        }
        gate(threshold * .64, Act.WHIRL);
        gate(threshold * .28, Act.TIDE);
    }

    // ---------------------------------------------------------------- what the others ask

    @Override
    double share(Part part) {
        if (immune() || buried()) return 0;
        if (act() == Act.STUN) return part == Part.HEAD ? dazed : 1;
        return sticks(part) ? 1.5 : HARD;
    }

    /** Whether nothing but his crown is to be seen of him. */
    boolean buried() {
        return act() == Act.BURROW && at >= DIGS && at < impact;
    }

    /** Whether this part of him is stuck in the sand now. */
    boolean sticks(Part part) {
        return switch (act()) {
            case CLOSE -> part != Part.HEAD && drags == 0 && stuck(impact);
            case SLAM -> part != Part.HEAD && stuck(impact);
            case DASH -> part == arm(side) && runs == 0 && stuck(impact);
            case BURROW -> part == Part.HEAD && stuck(impact);
            default -> false;
        };
    }

    private boolean sticks() {
        for (Part part : Part.values()) if (sticks(part)) return true;
        return false;
    }

    @Override
    boolean immune() {
        return act() == Act.RAGE || super.immune();
    }

    @Override
    boolean threatens(double px, double pz) {
        if (super.threatens(px, pz)) return true;
        for (Bubble bubble : bubbles)
            if (bubble.burst < 0 && Math.hypot(px - bubble.x, pz - bubble.z) < TOUCH + .4) return true;
        return switch (act()) {
            case TIDE -> waves.stream().anyMatch(wave -> wave.at(now) - pz < THICK) && ground(px, pz) < DRY;
            case WHIRL ->
                at >= SWIRLS - WARNS && at < OVER && eye(px, pz) < CLAWS + 1
                        || wrecks.stream().anyMatch(wreck -> comes(wreck, px, pz));
            default -> false;
        };
    }

    @Override
    String hint() {
        return switch (act()) {
            case CLOSE, SLAM, DASH -> sticks() ? "SZCZYPCE UTKNĘŁY • bij" : null;
            case BURROW -> sticks() ? "ZASAPANY • bij" : null;
            case TIDE -> at < 10 || going() ? null : "PRZYPŁYW • wskocz na skałę, każda wytrzyma jedną falę";
            case SHELL ->
                at < CLOSES || impact != NEVER
                        ? null
                        : tossed > 0 ? "SKORUPA • jeszcze jeden złoty gejzer" : "SKORUPA • zwab kraba nad złoty gejzer";
            case WHIRL -> at >= OVER ? null : "WIR • biegnij pod prąd, omijaj wraki i szczypce";
            case STUN -> flipped ? "NA PLECACH • bij" : dazed > 1.4 ? "OSZOŁOMIONY • bij" : null;
            default -> null;
        };
    }

    @Override
    double clock() {
        return act() == Act.SHELL && at >= CLOSES ? Math.clamp((TIME - at) / (double) (TIME - CLOSES), 0, 1) : -1;
    }

    // ---------------------------------------------------------------- the clock

    @Override
    void play() {
        for (Vent vent : vents) if (vent.blows == now) erupts(vent);
        floats();
        switch (act()) {
            case WATCH -> scuttles();
            case CLOSE -> closes();
            case SLAM -> slams();
            case DASH -> dashes();
            case BURROW -> burrows();
            case BUBBLES -> blows();
            case TIDE -> tide();
            case SHELL -> shell();
            case WHIRL -> whirl();
            case RAGE -> awakened |= at == BURST;
            default -> {}
        }
    }

    @Override
    void clear() {
        flipped = false;
        rocks.clear();
        waves.clear();
        wrecks.clear();
        rings.clear();
        dash = null;
    }

    @Override
    Act after(Act feat) {
        return feat == Act.SHELL && !awakened ? Act.RAGE : null;
    }

    @Override
    boolean repeats(Act feat) {
        return feat != Act.SHELL;
    }

    /** He uses the time to get where he can strike from. */
    @Override
    int rests() {
        return turn == 0 ? 10 : awakened ? 24 : 34;
    }

    @Override
    Act choose() {
        Act[] turns = awakened
                ? new Act[] {Act.DASH, Act.BUBBLES, Act.CLOSE, Act.BURROW, Act.SLAM}
                : new Act[] {Act.DASH, Act.CLOSE, Act.SLAM, Act.BURROW, Act.CLOSE};
        Act what = turns[turn++ % turns.length];
        return (what == Act.CLOSE || what == Act.SLAM) && far(prey()) > FAR ? Act.DASH : what;
    }

    @Override
    void start(Act what) {
        setsOut();
        impact = NEVER;
        length = 1000;
        if (what.feat()) for (Bubble bubble : bubbles) if (bubble.burst < 0) bubble.burst = now;
        switch (what) {
            case CLOSE -> {
                faces = way(prey());
                drags = awakened ? 1 : 0;
                impact = awakened ? 26 : 32;
                shuts(false, impact);
            }
            case SLAM -> {
                faces = way(prey());
                impact = awakened ? 24 : 30;
                marks.add(new Mark(
                        (px, pz) -> REEF.inside(px, pz) && under(px, pz),
                        (px, pz) -> Math.hypot(px - x, pz - z),
                        now,
                        now + impact));
            }
            case DASH -> {
                runs = awakened ? 3 : 2;
                aims(awakened ? 8 : 12, awakened ? 21 : 24);
            }
            case BUBBLES -> length = FIRST + EACH * MANY + 26;
            case TIDE -> came = 0;
            case SHELL -> {
                vents.forEach(vent -> vent.woke = vent.blows = -1);
                gold = null;
                tossed = 0;
                covered = lifted = bumps = NEVER;
            }
            case WHIRL -> {
                spins = random.nextBoolean() ? 1 : -1;
                turnedIn = -1;
            }
            case RAGE -> length = 62;
            default -> {}
        }
    }

    // ---------------------------------------------------------------- how he gets about

    /** So far from somebody he likes to be: just out of their reach and well within his. */
    private static final double KEEPS = 8;

    private static final double WALKS = .19, HURRIES = .24;

    /** He faces whoever is near; to those who are not he runs with his side first, as every crab does. */
    private void scuttles() {
        double fast = awakened ? HURRIES : WALKS, off = far(prey()) - KEEPS;
        if (off < 4) {
            circles(KEEPS, fast);
            return;
        }
        double way = way(prey());
        turns(way + (between(way, faces) < 0 ? -1 : 1) * 1.3, .16);
        moves(way, 1.7 * fast, 1.7 * fast);
    }

    /** A spot so far ahead of him and to his right side. */
    private double ahead(double far, double aside, boolean south) {
        double sin = Math.sin(faces), cos = Math.cos(faces);
        return south ? z + far * cos - aside * sin : x + far * sin + aside * cos;
    }

    // ---------------------------------------------------------------- the pincers shut

    /** How near to him and how far his claws come down when they shut, and how far round him to each side. */
    static final double NEAR = 5.2, FAR = 10.6, WIDE = 1.3;
    /** Ticks from his claws shutting to them dragging everything between them to him. */
    static final int DRAGS = 22;

    /** Whether he will still drag them to him. */
    int drags;

    /** Whether a spot is where the claws shut, or between them and him. */
    private boolean shut(double px, double pz, boolean within) {
        double far = Math.hypot(px - x, pz - z);
        if (within ? far >= NEAR + .3 : far < NEAR || far > FAR) return false;
        return Math.abs(between(faces, Math.atan2(px - x, pz - z))) <= WIDE;
    }

    private void shuts(boolean within, int warn) {
        marks.add(new Mark(
                (px, pz) -> REEF.inside(px, pz) && shut(px, pz, within),
                // From both sides to the middle, the way his claws go.
                (px, pz) -> within
                        ? -Math.hypot(px - x, pz - z)
                        : -Math.abs(between(faces, Math.atan2(px - x, pz - z))) * NEAR,
                now,
                now + warn));
    }

    private void closes() {
        if (at != impact) return;
        boolean within = awakened && drags == 0;
        strike((px, pz) -> shut(px, pz, within), within ? DRAG_HURTS : CLOSE_HURTS, true, x, z);
        if (drags > 0) {
            drags--;
            caught.clear();
            impact = at + DRAGS;
            shuts(true, DRAGS);
            return;
        }
        open = awakened ? 46 : 52;
        length = at + open + 12;
    }

    // ---------------------------------------------------------------- both claws on the sand

    /** How far ahead of him and to each side his claws come down, and how much each of them crushes. */
    static final double LANDS = 7.4, APART = 2.7, CRUSHES = 3.2;

    /** How fast the water runs away from there, and for how long. */
    private static final double SPLASH = .36;

    private static final int RUNS_ON = 62;
    /** From the tick in which the ground shakes to the one in which water shoots out of it. */
    static final int SHAKES = 30;

    double landsX(int claw) {
        return ahead(LANDS, claw * APART, false);
    }

    double landsZ(int claw) {
        return ahead(LANDS, claw * APART, true);
    }

    private boolean under(double px, double pz) {
        for (int claw = -1; claw <= 1; claw += 2)
            if (Math.hypot(px - landsX(claw), pz - landsZ(claw)) <= CRUSHES) return true;
        return false;
    }

    private void slams() {
        int k = at - impact;
        double px = ahead(LANDS, 0, false), pz = ahead(LANDS, 0, true);
        if (k == 0) {
            strike(this::under, SLAM_HURTS, true, x, z);
            open = awakened ? 48 : 54;
            length = at + open + 12;
            vents.stream()
                    .sorted(Comparator.comparingDouble(vent -> Math.hypot(vent.x - px, vent.z - pz)))
                    .limit(3)
                    .forEach(vent -> bubbles(vent, SHAKES));
        }
        if (k == 0 || k == 18 && awakened)
            rings.add(new Ring(px, pz, SPLASH, now + 5, now + 5 + RUNS_ON, SPLASH_HURTS));
    }

    // ---------------------------------------------------------------- the geysers

    /** The middles of the geysers: each lies as far as it can from every {@link #CORALS rock}. */
    static final double[][] VENTS = {{-10.5, -3}, {0, -3}, {10.5, -3}, {-10.5, 9}, {0, 9}, {10.5, 9}};
    /** How far from its middle one of them scalds. */
    static final double SCALDS = 2.6;

    private void bubbles(Vent vent, int warn) {
        vent.woke = now;
        vent.blows = now + warn;
        circle(vent.x, vent.z, SCALDS, warn);
    }

    private void erupts(Vent vent) {
        // Under him it has to get out at the sides.
        double reach = vent == gold ? BUMPS : SCALDS;
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up() || !vent.near(prey.x(), prey.z(), reach)) continue;
            double far = Math.max(.3, Math.hypot(prey.x() - vent.x, prey.z() - vent.z));
            hit(new Blow(i, VENT_HURTS, true, (prey.x() - vent.x) / far * .5, (prey.z() - vent.z) / far * .5, .85));
        }
    }

    // ---------------------------------------------------------------- his side first

    /** How far his claw reaches before him and his legs behind him, and half the width of the lane. */
    static final double RAMS = 7.2, BACK = 3, LANE = 2.7;

    private static final double PAST = 4.5, FAST = 1.2;

    /** Runs that are still to come after the one under way. */
    int runs;
    /** The ticks of the act in which he began to aim, and in which it is clear where he goes. */
    int aimed, fixes;

    private int waits;

    private void aims(int ticks, int warns) {
        aimed = at;
        fixes = at + ticks;
        waits = warns;
        impact = NEVER;
        dash = null;
        runs--;
        caught.clear();
    }

    private void dashes() {
        if (at < fixes) {
            // He need not turn round to run back: whichever side is nearer to them goes first.
            double way = way(prey());
            turns(way + (between(way, faces) < 0 ? -1 : 1) * Math.PI / 2, .3);
            return;
        }
        if (at == fixes) {
            double way = way(prey()), wayX = Math.sin(way), wayZ = Math.cos(way);
            side = between(way, faces) < 0 ? 1 : -1;
            faces = way - side * Math.PI / 2;
            double run = Math.clamp(room(x, z, wayX, wayZ, SHY), 1, Math.max(7, far(prey()) + PAST));
            int leaves = now + waits, ends = leaves + Math.max(5, (int) Math.ceil(run / FAST));
            dash = new Dash(x, z, wayX, wayZ, run + RAMS, run, leaves, ends);
            Dash lane = dash;
            impact = at + ends - now;
            marks.add(new Mark((px, pz) -> REEF.inside(px, pz) && lane.covers(px, pz), lane::along, now, ends));
        }
        if (now <= dash.leaves || at > impact) return;
        double gone = dash.gone(now), before = dash.gone(now - 1);
        x = dash.x + gone * dash.wayX;
        z = dash.z + gone * dash.wayZ;
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            double along = dash.along(prey.x(), prey.z()), out = dash.aside(prey.x(), prey.z()) < 0 ? -1 : 1;
            if (!prey.up() || !dash.covers(prey.x(), prey.z())) continue;
            if (along < before - BACK || along > gone + RAMS || !caught.add(i)) continue;
            hit(new Blow(
                    i,
                    DASH_HURTS,
                    true,
                    .6 * dash.wayX + 1.1 * out * dash.wayZ,
                    .6 * dash.wayZ - 1.1 * out * dash.wayX,
                    .4));
        }
        if (at != impact) return;
        if (runs > 0) {
            aims(11, awakened ? 20 : 22);
            return;
        }
        open = awakened ? 46 : 54;
        length = at + open + 12;
    }

    // ---------------------------------------------------------------- under the sand

    /** Ticks: he is gone, and how long he is after them at most. */
    static final int DIGS = 20, HUNTS = 74;
    /** How far around him everything flies when he comes up again. */
    static final double BURSTS = 4.4;

    private static final double SWIMS = .185, NEARER = 3.4;

    private void burrows() {
        if (at < DIGS) return;
        if (impact == NEVER) {
            Prey prey = prey();
            turns(way(prey), .11);
            // The sand is deep enough also where he would not get with his legs.
            double[] to = REEF.within(x + SWIMS * Math.sin(faces), z + SWIMS * Math.cos(faces), NEARER);
            x = to[0];
            z = to[1];
            if (at >= DIGS + HUNTS || at >= DIGS + 14 && far(prey) < 1.3) {
                int warn = awakened ? 23 : 26;
                impact = at + warn;
                circle(x, z, BURSTS, warn);
            }
            return;
        }
        if (at != impact) return;
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            double far = far(prey), dx = (prey.x() - x) / Math.max(.1, far), dz = (prey.z() - z) / Math.max(.1, far);
            if (prey.up() && far <= BURSTS) hit(new Blow(i, BURST_HURTS, true, dx, dz, .62));
        }
        faces = way(prey());
        open = awakened ? 44 : 50;
        length = at + open + 12;
        if (awakened) rings.add(new Ring(x, z, SPLASH, now + 7, now + 7 + RUNS_ON, SPLASH_HURTS));
    }

    // ---------------------------------------------------------------- bubbles

    /** Ticks: the first one leaves his mouth, from one to the next, and how long one floats. */
    static final int FIRST = 18, EACH = 7, LASTS = 150, MANY = 5;
    /** Ticks in which a new one hurts nobody. */
    private static final int SHY_FOR = 14;
    /** How near to somebody one bursts, and how high somebody has to be who is over it. */
    static final double TOUCH = 1.35;

    private static final double FLOATS = .115, BLOWN = .26;

    private void blows() {
        turns(way(prey()), .1);
        int k = at - FIRST;
        if (k < 0 || k % EACH != 0 || k / EACH >= MANY) return;
        int i = k / EACH;
        // One to the left, one to the right: they come from all sides.
        double way = faces + (i % 2 == 0 ? 1 : -1) * (1.2 - .25 * i);
        bubbles.add(
                new Bubble(ahead(3.6, 0, false), ahead(3.6, 0, true), way, now, now + LASTS + 5 * i, i % party.size()));
    }

    /** Whatever he does, they float on. */
    private void floats() {
        bubbles.removeIf(bubble -> bubble.burst >= 0 && now > bubble.burst + 1);
        for (Bubble bubble : bubbles) {
            if (bubble.burst >= 0) continue;
            bubble.floats(party.get(Math.min(bubble.after, party.size() - 1)), now);
            if (now >= bubble.ends || REEF.edge(bubble.x, bubble.z) > 0) bubble.burst = now;
            else if (now > bubble.born + SHY_FOR) bursts(bubble);
        }
    }

    private void bursts(Bubble bubble) {
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up() || prey.y() > 2.2 || Math.hypot(prey.x() - bubble.x, prey.z() - bubble.z) > TOUCH) continue;
            bubble.burst = now;
            hit(new Blow(i, BUBBLE_HURTS, true, .5 * Math.sin(bubble.way), .5 * Math.cos(bubble.way), .5));
        }
    }

    // ---------------------------------------------------------------- the tide

    /** Where the waves come from, how thick one is, and how high somebody has to stand to stay dry. */
    static final double STARTS = -26, THICK = 1.1, DRY = 2.4;
    /** Where he stands meanwhile: in the sea; and where the tide leaves him. */
    static final double SEA = -20.5, STRANDS = -5;
    /**
     * Ticks: he is there, the rocks begin to grow, how long they do, the first wave is seen, how long before it sets out,
     * and how long a rock still stands that a wave has cracked.
     */
    static final int GETS_OUT = 26, RISES = 16, GROWS = 20, SWELLS = 36, SEEN = 30, CRUMBLES = 24;
    /** Ticks he takes back to the beach. */
    static final int RETURNS = 34;
    /** Where the rocks grow: in a ring, and one in its middle, and from each it is as far to all that are next to it. */
    static final int[][] CORALS = {{0, 3}, {-11, 3}, {11, 3}, {-5, -6}, {5, -6}, {-5, 12}, {5, 12}};
    /** How far from its middle a rock pushes everybody away as long as it grows. */
    static final double SPREADS = 3.9;
    /** Nobody may stand where one begins to, and no farther than this is it from one to the next. */
    private static final double CLEARS = 4.4, NEXT = 11.5;

    /** How many waves have come, and the tick of the act in which he began to go back; or 0. */
    private int came;

    private int goes;

    /** Whether the tide goes out again. */
    boolean going() {
        return act() == Act.TIDE && goes > 0;
    }

    /** How high the ground is there now, or in another tick. */
    int ground(double px, double pz) {
        return ground(px, pz, now);
    }

    int ground(double px, double pz, int tick) {
        int high = 0;
        for (Rock rock : rocks) if (rock.stands(tick)) high = Math.max(high, rock.over(px, pz));
        return high;
    }

    private long whole() {
        return rocks.stream().filter(Rock::whole).count();
    }

    private void tide() {
        int every = awakened ? 78 : 84, waves = awakened ? 4 : 3;
        if (at == 1) goes = 0;
        glide(3, GETS_OUT, 0, SEA, 0);
        if (at == RISES) for (int[] spot : CORALS) if (clear(spot)) rocks.add(new Rock(spot[0], spot[1], now));
        int since = at - SWELLS;
        if (since >= 0 && since % every == 0 && came < waves) {
            came++;
            this.waves.add(new Wave(now, now + SEEN, awakened ? .5 : .46));
            // There is always one more rock than there are people to save.
            while (whole() <= party.stream().filter(Prey::up).count() && grow()) {}
        }
        this.waves.forEach(this::sweeps);
        rocks.removeIf(rock -> rock.cracked >= 0 && now >= rock.cracked + CRUMBLES);
        if (goes == 0 && came == waves && this.waves.stream().allMatch(wave -> wave.at(now) > REEF.south + 1)) {
            goes = at;
            this.waves.clear();
            rocks.clear();
            setsOut();
        }
        if (goes == 0) return;
        glide(goes, goes + RETURNS, 0, STRANDS, 0);
        if (at == goes + RETURNS) length = at + 4;
        if (at == length - 1) tire();
    }

    private boolean clear(int[] spot) {
        return party.stream().noneMatch(prey -> Math.hypot(prey.x() - spot[0], prey.z() - spot[1]) < CLEARS);
    }

    /** One more, as near as possible to somebody who needs it. */
    private boolean grow() {
        return grow(spot -> party.stream()
                .filter(Prey::up)
                .mapToDouble(prey -> Math.hypot(prey.x() - spot[0], prey.z() - spot[1]))
                .min()
                .orElse(0));
    }

    private boolean grow(ToDoubleFunction<int[]> far) {
        return Arrays.stream(CORALS)
                .filter(spot -> clear(spot) && rocks.stream().noneMatch(rock -> rock.x == spot[0] && rock.z == spot[1]))
                .min(Comparator.comparingDouble(far))
                .map(spot -> rocks.add(new Rock(spot[0], spot[1], now)))
                .orElse(false);
    }

    /** A rock has held a wave. Whoever stands on it gets to another one before the next wave comes. */
    private void cracks(Rock rock) {
        rock.cracked = now;
        if (rocks.stream().noneMatch(other -> other.whole() && other.far(rock.x, rock.z) < NEXT))
            grow(spot -> rock.far(spot[0], spot[1]));
    }

    private void sweeps(Wave wave) {
        if (now <= wave.leaves) return;
        double at = wave.at(now);
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up() || Math.abs(prey.z() - at) > THICK || wave.hit.contains(i)) continue;
            Rock under = null;
            for (Rock rock : rocks) if (rock.stands(now) && rock.over(prey.x(), prey.z()) > 0) under = rock;
            if (prey.y() >= DRY) {
                // It holds this one, but no other.
                if (under != null && under.whole()) cracks(under);
                wave.hit.add(i);
            } else if (wave.hit.add(i)) hit(new Blow(i, WAVE_HURTS, false, 0, 1.3, .5));
        }
    }

    // ---------------------------------------------------------------- the shell and the geysers

    /** Ticks: he has shut himself in, from him covering a geyser to it throwing him up, how long he flies, and time is up. */
    static final int CLOSES = 34, PLUGS = 16, FLIES = 22, TIME = CLOSES + 460;
    /** How near to the middle of a geyser he covers it, and how many of them it takes to turn him over. */
    static final double COVERS = 2.3;

    static final int TOSSES = 2;
    /** How far around him he crushes whoever stays too near, and how long that is announced. */
    static final double BUMPS = 4.8;

    private static final int BUMP = 24, BETWEEN = 34;
    /** How fast he is without his legs, and how near he comes to somebody. */
    private static final double CREEPS = .165, STOPS = 3.6;

    /** The geyser that waits for him, or null. */
    Vent gold;
    /** How many have thrown him up already. */
    int tossed;
    /** The ticks of the act in which he has covered one, in which one has thrown him up, and in which he bumps; or NEVER. */
    int covered, lifted, bumps;
    /** Whether he lies on his back. */
    boolean flipped;

    private void shell() {
        if (at < CLOSES) return;
        if (covered != NEVER) {
            glide(covered, covered + 6, gold.x, gold.z, faces);
            if (at == covered + PLUGS) tosses();
            return;
        }
        if (lifted != NEVER) {
            if (at == lifted + FLIES) strike(this::near, BUMP_HURTS, true, x, z);
            if (at >= lifted + FLIES + 14) lifted = NEVER;
            return;
        }
        if (at >= TIME) {
            doom();
            return;
        }
        if (gold == null) gold = wakes();
        if (gold.near(x, z, COVERS)) covers();
        else creeps();
    }

    private boolean near(double px, double pz) {
        return Math.hypot(px - x, pz - z) <= BUMPS;
    }

    /** One that he can be led to in time, but does not get to by himself. */
    private Vent wakes() {
        return vents.stream()
                .min(Comparator.comparingDouble(vent -> Math.abs(Math.hypot(vent.x - x, vent.z - z) - 10)))
                .orElseThrow();
    }

    /** He lies on it, and nothing gets out any more. */
    private void covers() {
        marks.clear();
        covered = at;
        bumps = NEVER;
        setsOut();
        gold.woke = now;
        gold.blows = now + PLUGS;
        circle(gold.x, gold.z, BUMPS, PLUGS);
    }

    private void tosses() {
        tossed++;
        covered = NEVER;
        gold = null;
        if (tossed == TOSSES) {
            shown(act());
            flipped = true;
            stun(120, 1.6);
            return;
        }
        lifted = at;
        circle(x, z, BUMPS, FLIES);
    }

    private void creeps() {
        Prey prey = prey();
        turns(way(prey), .09);
        if (bumps == NEVER && far(prey) < BUMPS) {
            bumps = at + BUMP;
            circle(x, z, BUMPS, BUMP);
        }
        // He stands still for a blow, and afterwards he needs a moment.
        if (bumps != NEVER) {
            if (at == bumps) strike(this::near, BUMP_HURTS, true, x, z);
            if (at >= bumps + BETWEEN) bumps = NEVER;
            if (at < bumps + 8) return;
        }
        if (far(prey) > STOPS) moves(way(prey), CREEPS, CREEPS);
    }

    private void doom() {
        if (at == TIME) {
            marks.clear();
            gold = null;
            vents.forEach(vent -> vent.woke = vent.blows = -1);
            impact = at + 34;
            marks.add(new Mark(REEF::inside, (px, pz) -> Math.hypot(px - x, pz - z), now, now + 34));
        }
        if (at != impact) return;
        strike((px, pz) -> true, DOOM_HURTS, false, x, z);
        heals(.06);
        length = at + 18;
    }

    /** The tick of his rage in which the crown of the deep shines. */
    static final int BURST = 30;

    // ---------------------------------------------------------------- the whirlpool

    /** The middle of the whirlpool is a little south of the middle of the beach. */
    static final double EYE = 2;
    /** Ticks: he is there, the water begins to pull, and when it stops. */
    static final int GETS_THERE = 18, SWIRLS = 52, OVER = SWIRLS + 230;

    private static final int WARNS = 30;
    /** How far from the middle his claws reach, half the width of one, and how fast they go round. */
    static final double CLAWS = 8.8, CLAW = 1.3, ROUND = .05;
    /** How much the water pulls everybody to the middle in a tick, and how much it carries them round it. */
    private static final double PULLS = .085, CARRIES = .07;
    /** It runs back from the shore: so far from the middle that begins, and it gets so much stronger with every block. */
    private static final double SHORE = 17, UNDERTOW = .11;
    /** The same for what floats in it, how large that is, and how long it comes up. */
    private static final double DRAWN = .062, CARRIED = .25;

    static final double BULK = 1.5;
    static final int BOBS = 12;

    /** Which way round it goes. */
    int spins = 1;

    private int turnedIn;

    /** How far a spot is from the middle of the whirlpool. */
    static double eye(double px, double pz) {
        return Math.hypot(px, pz - EYE);
    }

    /** How strong the current is now, 0 to 1. */
    double current() {
        return act() != Act.WHIRL ? 0 : Math.clamp(Math.min((at - SWIRLS) / 24.0, (OVER - at) / 10.0), 0, 1);
    }

    /** Where the water carries somebody in a tick who stands there: to the east, and to the south. */
    double flowsX(double px, double pz) {
        double far = Math.max(1, eye(px, pz));
        return current() * (-pulls(far) * px + CARRIES * spins * (pz - EYE)) / far;
    }

    double flowsZ(double px, double pz) {
        double far = Math.max(1, eye(px, pz));
        return current() * (-pulls(far) * (pz - EYE) - CARRIES * spins * px) / far;
    }

    /** Nobody gets so near to the shore that nothing that floats would reach him there. */
    private static double pulls(double far) {
        return PULLS + UNDERTOW * Math.max(0, far - SHORE);
    }

    /** Whether something that floats comes over a spot in the next moment. */
    private boolean comes(Wreck wreck, double px, double pz) {
        for (int i = 0; i <= 10; i++) if (wreck.floats(now + i) && wreck.touches(px, pz, now + i)) return true;
        return false;
    }

    /** Which way one of his claws points. */
    double points(int claw) {
        return faces + claw * Math.PI / 2;
    }

    private void whirl() {
        glide(3, GETS_THERE, 0, EYE, fromFaces);
        if (at == SWIRLS - WARNS) circle(0, EYE, CLAWS, WARNS);
        if (at < SWIRLS) return;
        if (at < OVER) {
            faces += spins * ROUND * current();
            int every = awakened ? 24 : 28;
            if ((at - SWIRLS) % every == 0 && at < OVER - 60) sends();
            pinches();
        }
        wrecks.removeIf(
                wreck -> wreck.broke >= 0 && now > wreck.broke + 1 || wreck.broke < 0 && wreck.radius(now) < CLAWS - 1);
        for (Wreck wreck : wrecks) strikes(wreck);
        if (at == OVER) {
            wrecks.forEach(wreck -> wreck.broke = wreck.broke < 0 ? now : wreck.broke);
            length = at + 16;
        }
        if (at == length - 1) tire();
    }

    /** One more thing comes up, so far ahead of somebody that it meets them if they stay where they are. */
    private void sends() {
        focus();
        Prey prey = prey();
        int later = 46 + random.nextInt(16);
        double meets = Math.clamp(eye(prey.x(), prey.z()), CLAWS + 1.5, SHORE + .5), far = meets + DRAWN * later;
        double turns = CARRIED / DRAWN * Math.log(far / meets), way = Math.atan2(prey.x(), prey.z() - EYE);
        wrecks.add(new Wreck(now, far, way - spins * turns + .3 * (random.nextDouble() - .5), spins));
    }

    private void strikes(Wreck wreck) {
        if (!wreck.floats(now)) return;
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up() || prey.y() > 1.6 || !wreck.touches(prey.x(), prey.z(), now)) continue;
            wreck.broke = now;
            double far = Math.max(1, eye(prey.x(), prey.z()));
            hit(new Blow(i, WRECK_HURTS, false, -.5 * prey.x() / far, -.5 * (prey.z() - EYE) / far, .4));
        }
    }

    /** Whoever the water has carried to his claws. */
    private void pinches() {
        // Each of them may hurt somebody again when it comes round the next time.
        int half = (int) Math.floor((at - SWIRLS) * ROUND / Math.PI);
        if (half != turnedIn) {
            turnedIn = half;
            caught.clear();
        }
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            double dx = prey.x(), dz = prey.z() - EYE, far = Math.max(.1, Math.hypot(dx, dz));
            if (!prey.up() || far > CLAWS) continue;
            for (int claw = -1; claw <= 1; claw += 2) {
                double wayX = Math.sin(points(claw)), wayZ = Math.cos(points(claw));
                if (dx * wayX + dz * wayZ < 0 || Math.abs(dx * wayZ - dz * wayX) > CLAW || !caught.add(i)) continue;
                hit(new Blow(i, CLAW_HURTS, false, 1.2 * dx / far, 1.2 * dz / far, .45));
            }
        }
    }

    @Override
    int hurts(Fall fall) {
        return 0;
    }
}
