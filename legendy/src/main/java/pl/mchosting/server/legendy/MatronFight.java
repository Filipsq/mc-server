package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.GLADE;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * The fight with the mother of spores, who has taken root in the middle of her glade, {@link Lair#GLADE}. She never leaves
 * her place, so the party goes round her; but the glade grows smaller. Her daughters hop off her cap and dig themselves
 * in, and around each of them {@link Mold} creeps over the floor until somebody breaks her.
 *
 * <p>Between her blows she has three great feats: a rain of spores that leaves only the ground under the caps of the tall
 * toadstools dry, four roots that feed her for as long as one of them is whole, and a plague that has to be carried to a
 * spring before it bursts.
 *
 * <p>{@link MatronStage} shows it and {@link MatronMotion} moves her.
 */
final class MatronFight extends FootFight<MatronFight.Act> {
    /** What she is doing. */
    enum Act implements Step {
        ENTER,
        WATCH,
        WHIP,
        SPIKES,
        FAIRY,
        BREATH,
        SWARM,
        RAIN("deszcz"),
        ROOTS("korzenie"),
        PLAGUE("zaraza"),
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

    /** One of the tall toadstools whose caps keep the rain off. */
    static final class Parasol {
        final double x, z;
        /** The ticks in which its cap has folded and in which it opens again; -1 as long as it is open. */
        int shut = -1, opens = -1;
        /** Whether somebody has stood under it in this shower. */
        private boolean used;

        Parasol(double x, double z) {
            this.x = x;
            this.z = z;
        }

        boolean open() {
            return shut < 0;
        }

        boolean shelters(double px, double pz) {
            return Math.hypot(px - x, pz - z) <= DRY;
        }
    }

    /** One of the springs at the edge of the glade. */
    record Spring(double x, double z) {
        double far(double px, double pz) {
            return Math.hypot(px - x, pz - z);
        }
    }

    /** One of the roots she drinks through, or rather the knot in it that can be cut. It grows again after a while. */
    static final class Root {
        final double x, z;
        /** From 1 down to 0, when it is cut. */
        double health = 1;
        /** The tick in which it was cut, or -1. */
        int cut = -1;

        Root(double x, double z) {
            this.x = x;
            this.z = z;
        }

        boolean whole() {
            return cut < 0;
        }
    }

    /** One of her daughters: she hops off the cap, goes her way, digs herself in, and the mold spreads around her. */
    static final class Daughter {
        /** Where she lands and where she digs herself in. */
        final double fromX, fromZ, x, z;
        /** The ticks in which she lets go of the cap, in which she lands and in which she has dug herself in. */
        final int born, lands, digs;
        /** From 1 down to 0, when she breaks. */
        double health = 1;
        /** The tick in which she was broken or began to wither, or -1. */
        int gone = -1;

        Daughter(double fromX, double fromZ, double x, double z, int born) {
            this.fromX = fromX;
            this.fromZ = fromZ;
            this.x = x;
            this.z = z;
            this.born = born;
            lands = born + JUMPS;
            digs = lands + (int) Math.ceil(Math.hypot(x - fromX, z - fromZ) / HOPS);
        }

        /** How much of her way she has gone, 0 to 1. */
        private double gone(double now) {
            return Math.clamp((now - lands) / Math.max(1, digs - lands), 0, 1);
        }

        double x(double now) {
            return fromX + (x - fromX) * gone(now);
        }

        double z(double now) {
            return fromZ + (z - fromZ) * gone(now);
        }

        boolean whole() {
            return gone < 0;
        }

        /** How far the mold reaches around her. */
        double reach(double now) {
            double until = whole() ? now : Math.min(now, gone);
            if (until < digs) return 0;
            return Math.min(SPREADS, 1 + CREEPS * (until - digs)) - WITHERS * (now - until);
        }
    }

    /** A blow with one of her vines: from her straight on to where the fist at its end comes down. */
    record Lash(double wayX, double wayZ, double reach, int side, int born, int hit) {
        double x() {
            return reach * wayX;
        }

        double z() {
            return reach * wayZ;
        }

        boolean covers(double px, double pz) {
            double along = px * wayX + pz * wayZ, aside = Math.abs(px * wayZ - pz * wayX);
            return along >= 0 && along <= reach && aside <= LANE || Math.hypot(px - x(), pz - z()) <= FIST;
        }
    }

    private static final int WHIP_HURTS = 20, SPIKES_HURT = 20, FAIRY_HURTS = 18, BREATH_HURTS = 20, MOLD_HURTS = 4;
    private static final int RAIN_HURTS = 8, PUFF_HURTS = 12, PLAGUE_HURTS = 30, PARTNER_HURTS = 15, DOOM_HURTS = 40;

    /** Ticks: the entrance, when the egg cracks, when she shoots up out of it, and when she opens her cap. */
    static final int ENTRANCE = 112, CRACKS = 26, SHOOTS = 46, UNFOLDS = 68;

    /** How thick she is where she stands: nobody gets nearer to the middle of the glade. */
    static final double STALK = 3;

    /** The springs, each as far as it can be from the toadstools, and how wide they are. */
    static final List<Spring> SPRINGS = List.of(
            new Spring(0, -16),
            new Spring(14, -8),
            new Spring(14, 8),
            new Spring(0, 16),
            new Spring(-14, 8),
            new Spring(-14, -8));

    static final double BASIN = 1.7;

    /** A blow that lands on her stalk or on a fist that is not stuck. */
    static final double HARD = .75;

    final List<Parasol> parasols =
            Arrays.stream(Lair.PARASOLS).map(at -> new Parasol(at[0], at[1])).toList();
    final List<Daughter> daughters = new ArrayList<>();
    final List<Root> roots = new ArrayList<>();
    final Mold mold = new Mold();
    /** For how many ticks everybody has stood on mold. */
    private final int[] stands = new int[8];

    /**
     * @param threshold the share of health at which the second phase begins
     * @param awakened the fight goes on in the second phase
     */
    MatronFight(RandomGenerator random, double threshold, boolean awakened) {
        super(
                GLADE,
                random,
                awakened,
                Act.ENTER,
                Act.WATCH,
                Act.STUN,
                ENTRANCE,
                0,
                Arrays.stream(Lair.PARASOLS)
                        .map(at -> new Pillar(at[0], at[1], Lair.STEM))
                        .toList(),
                0,
                0);
        if (!awakened) {
            gate(threshold + (1 - threshold) * .6, Act.RAIN);
            gate(threshold, Act.ROOTS);
        }
        gate(threshold * .64, Act.PLAGUE);
        gate(threshold * .28, Act.RAIN);
    }

    // ---------------------------------------------------------------- what the others ask

    @Override
    double share(Part part) {
        if (immune()) return 0;
        if (act() == Act.STUN) return part == Part.HEAD ? dazed : 1;
        return sticks(part) ? 1.5 : HARD;
    }

    /** Whether one of her fists is stuck in the ground now, or she cannot stop coughing. */
    boolean sticks(Part part) {
        return switch (act()) {
            case WHIP -> lashed == lashes && part == arm(side) && stuck(impact);
            case BREATH -> breaths == 0 && part == Part.HEAD && stuck(impact);
            default -> false;
        };
    }

    @Override
    boolean immune() {
        return act() == Act.RAGE || super.immune();
    }

    @Override
    boolean threatens(double px, double pz) {
        if (super.threatens(px, pz) || mold.covers(px, pz)) return true;
        return switch (act()) {
            case RAIN -> pours() && !dry(px, pz);
            case PLAGUE ->
                ill >= 0
                        && Math.hypot(
                                        px - party.get(ill).x(),
                                        pz - party.get(ill).z())
                                <= INFECTS;
            default -> false;
        };
    }

    @Override
    String hint() {
        return switch (act()) {
            case WHIP -> sticks(arm(side)) ? "PIĘŚĆ UTKNĘŁA • bij" : overgrown();
            case BREATH -> sticks(Part.HEAD) ? "ZAKASŁANA • bij" : overgrown();
            case RAIN ->
                at < 10 || shower >= showers
                        ? null
                        : last()
                                ? "OSTATNI DESZCZ • schowaj się pod jej kapeluszem"
                                : "DESZCZ ZARODNIKÓW • stań pod otwartym grzybem";
            case ROOTS ->
                at < FOLDS || at >= TIME
                        ? null
                        : "KORZENIE • przetnij wszystkie, zanim odrosną "
                                + roots.stream().filter(root -> !root.whole()).count() + "/" + roots.size();
            case PLAGUE -> ill < 0 ? null : "ZARAZA • zanieś zarodnik do tryskającego źródła";
            case STUN -> dazed > 1.4 ? "ZWIĘDŁA • bij" : null;
            case ENTER, RAGE -> null;
            default -> overgrown();
        };
    }

    /** What to do about the mold once there is too much of it, or null. */
    private String overgrown() {
        return daughters.stream()
                                .filter(daughter -> daughter.whole() && now > daughter.digs)
                                .count()
                        > 1
                ? "GRZYBNIA • rozbij jej córki, a uschnie"
                : null;
    }

    @Override
    double clock() {
        return switch (act()) {
            case ROOTS -> at < FOLDS ? -1 : Math.clamp((TIME - at) / (double) (TIME - FOLDS), 0, 1);
            case PLAGUE -> ill < 0 ? -1 : Math.clamp((ripe - now) / (double) (ripe - infected), 0, 1);
            default -> -1;
        };
    }

    // ---------------------------------------------------------------- the clock

    @Override
    void play() {
        tends();
        if (now % 3 == 0) mold.creep(daughters, now);
        burns();
        switch (act()) {
            case WATCH -> turns(way(prey()), .05);
            case WHIP -> whips();
            case SPIKES -> stabs();
            case FAIRY -> dances();
            case BREATH -> breathes();
            case SWARM -> {
                if (at >= 14 && (at - 14) % 8 == 0 && at < 14 + 8 * (awakened ? 3 : 2)) sends();
            }
            case RAIN -> rain();
            case ROOTS -> roots();
            case PLAGUE -> plague();
            case RAGE -> awakened |= at == BURST;
            default -> {}
        }
    }

    @Override
    void clear() {
        roots.clear();
        lash = null;
        ill = -1;
        gush = null;
        steps.clear();
        mold.sweep();
        parasols.forEach(parasol -> parasol.shut = parasol.opens = -1);
    }

    @Override
    Act after(Act feat) {
        return feat == Act.ROOTS && !awakened ? Act.RAGE : null;
    }

    @Override
    boolean repeats(Act feat) {
        return feat != Act.ROOTS;
    }

    @Override
    int rests() {
        return turn == 0 ? 10 : awakened ? 20 : 30;
    }

    @Override
    Act choose() {
        Act[] turns = awakened
                ? new Act[] {Act.WHIP, Act.FAIRY, Act.SPIKES, Act.BREATH, Act.SWARM}
                : new Act[] {Act.WHIP, Act.BREATH, Act.SPIKES, Act.FAIRY};
        Act what = turns[turn++ % turns.length];
        // Roots do not reach those who keep away from her, but her fists do.
        boolean near = party.stream().anyMatch(prey -> prey.up() && far(prey) < rim(awakened ? 1 : 0));
        return what == Act.SPIKES && !near ? Act.WHIP : what;
    }

    @Override
    void start(Act what) {
        setsOut();
        impact = NEVER;
        length = 1000;
        if (what.feat() || what == Act.RAGE) withers();
        switch (what) {
            case WHIP -> {
                lashes = awakened ? 3 : 2;
                lashed = 0;
                lashes(awakened ? 27 : 31);
            }
            case SPIKES -> {
                impact = awakened ? 27 : 31;
                spikes(0);
            }
            case FAIRY -> {
                circleX = prey().x();
                circleZ = prey().z();
                impact = awakened ? 30 : 33;
                circle(circleX, circleZ, CIRCLE, impact);
            }
            case BREATH -> {
                breaths = awakened ? 2 : 1;
                inhales(awakened ? 47 : 48);
            }
            case SWARM -> length = 48;
            case RAIN -> {
                showers = awakened ? 4 : 3;
                shower = 0;
            }
            case PLAGUE -> {
                rounds = party.size() > 1 ? 4 : 3;
                round = failed = 0;
                next = at + COUGHS;
            }
            case RAGE -> length = 62;
            default -> {}
        }
    }

    // ---------------------------------------------------------------- her daughters and the mold

    /** Ticks a daughter is in the air, and blocks she hops in a tick. */
    static final int JUMPS = 18;

    private static final double HOPS = .15;
    /** How far the mold gets round one of them, blocks it creeps in a tick, and how fast it withers. */
    static final double SPREADS = 5.2;

    private static final double CREEPS = .022, WITHERS = .3;
    /** How far from her they land. */
    static final double LANDS = 7;
    /** Ticks a broken daughter is still to be seen. */
    static final int FALLS_APART = 22;
    /** Ticks somebody can stand on mold before it burns, and from then on from one time to the next. */
    private static final int BURNS = 5, AGAIN = 12;

    private int sent = ENTRANCE + 40;

    /** Whether her daughters leave her now: they do not during a feat. */
    private boolean busy() {
        return switch (act()) {
            case ENTER, RAGE, STUN -> true;
            default -> act().feat();
        };
    }

    private void tends() {
        daughters.removeIf(
                daughter -> !daughter.whole() && now > daughter.gone + FALLS_APART && daughter.reach(now) <= 0);
        if (busy() || now < sent) return;
        sends();
        sent = now + (awakened ? 150 : 190);
    }

    /** One more of them goes to a place near somebody, unless there are enough. */
    private void sends() {
        if (daughters.stream().filter(Daughter::whole).count() >= (awakened ? 5 : 4)) return;
        Prey prey = prey();
        for (int tries = 0; tries < 60; tries++) {
            double angle = 2 * Math.PI * random.nextDouble(), far = 4 + (5 + tries * .15) * random.nextDouble();
            double x = prey.x() + far * Math.sin(angle), z = prey.z() + far * Math.cos(angle);
            if (!roomy(x, z)) continue;
            double out = Math.hypot(x, z);
            daughters.add(new Daughter(x / out * LANDS, z / out * LANDS, x, z, now));
            return;
        }
    }

    /** Whether a daughter can dig herself in here, and gets here. */
    private boolean roomy(double x, double z) {
        double out = Math.hypot(x, z);
        if (out < 8.5 || GLADE.wall(x, z) > -2.4) return false;
        for (Spring spring : SPRINGS) if (spring.far(x, z) < BASIN + 1.4) return false;
        for (Parasol parasol : parasols) {
            double along = Math.clamp((parasol.x * x + parasol.z * z) / out, 0, out);
            if (Math.hypot(parasol.x - along * x / out, parasol.z - along * z / out) < Lair.STEM + 1.3) return false;
        }
        return daughters.stream()
                .noneMatch(daughter -> daughter.whole() && Math.hypot(daughter.x - x, daughter.z - z) < 6.5);
    }

    /** Somebody has hit a daughter; one who is still on her way does not stand much. */
    void cracks(Daughter daughter, double share) {
        if (!daughter.whole()) return;
        daughter.health -= Math.min(share, now < daughter.digs ? 1 : .5);
        if (daughter.health < 1e-6) daughter.gone = now;
    }

    /** All the mold dries up. */
    private void withers() {
        for (Daughter daughter : daughters) if (daughter.whole()) daughter.gone = now;
    }

    private void burns() {
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            stands[i] = prey.up() && prey.y() < .7 && mold.covers(prey.x(), prey.z()) ? stands[i] + 1 : 0;
            if (stands[i] >= BURNS && (stands[i] - BURNS) % AGAIN == 0) stings(i, MOLD_HURTS);
        }
    }

    /** What eats somebody away does not throw them anywhere. */
    private void stings(int who, int damage) {
        hit(new Blow(who, damage, false, 0, 0, 0));
    }

    // ---------------------------------------------------------------- her vines

    /** Half the width of what a vine hits, how far around her fist, and how far from her the fist comes down. */
    static final double LANE = 1.4, FIST = 2.2, SHORT = 5.6, LONG = 17.6;

    /** The blow under way, or null. */
    Lash lash;
    /** How many times she strikes, and how many times she has. */
    int lashes, lashed;

    private void lashes(int warn) {
        focus();
        Prey prey = prey();
        double way = way(prey), wayX = Math.sin(way), wayZ = Math.cos(way);
        double reach = Math.clamp(far(prey) + .4, SHORT, LONG);
        // A toadstool in the way stops it.
        for (Parasol parasol : parasols) {
            double along = parasol.x * wayX + parasol.z * wayZ, aside = parasol.x * wayZ - parasol.z * wayX;
            if (along > 0 && Math.abs(aside) < Lair.STEM + 1) reach = Math.min(reach, along - Lair.STEM - 1);
        }
        side = -side;
        impact = at + warn;
        lash = new Lash(wayX, wayZ, reach, side, now, now + warn);
        Lash lane = lash;
        marks.add(new Mark((px, pz) -> GLADE.inside(px, pz) && lane.covers(px, pz), Math::hypot, lane.born, lane.hit));
    }

    private void whips() {
        if (lash != null) turns(Math.atan2(lash.wayX, lash.wayZ), .16);
        if (at != impact) return;
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up() || !lash.covers(prey.x(), prey.z())) continue;
            // To the side of the vine they stand on, and a little on with it.
            double out = prey.x() * lash.wayZ - prey.z() * lash.wayX < 0 ? -1 : 1;
            hit(new Blow(
                    i,
                    WHIP_HURTS,
                    true,
                    .8 * out * lash.wayZ + .5 * lash.wayX,
                    .5 * lash.wayZ - .8 * out * lash.wayX,
                    .4));
        }
        if (++lashed < lashes) {
            lashes(awakened ? 24 : 28);
            return;
        }
        open = awakened ? 48 : 56;
        length = at + open + 14;
    }

    // ---------------------------------------------------------------- roots out of the ground

    /** How far around her the roots burst out: at once in the first phase, in three rings one after another later. */
    private static final double[] RIMS = {4.9, 9, 13.2};

    private static final double RIM = 6.4;
    /** Ticks from one ring to the next, and for how long the later ones are marked. */
    static final int EACH = 26, WARNED = 30;

    double rim(int ring) {
        return awakened ? RIMS[ring] : RIM;
    }

    private boolean spiked(double px, double pz, int ring) {
        double far = Math.hypot(px, pz);
        return far <= rim(ring) && (ring == 0 || far > rim(ring - 1));
    }

    private void spikes(int ring) {
        marks.add(new Mark(
                (px, pz) -> GLADE.inside(px, pz) && spiked(px, pz, ring),
                Math::hypot,
                now,
                now + impact - at + ring * EACH));
    }

    private void stabs() {
        int rings = awakened ? RIMS.length : 1;
        for (int ring = 0; ring < rings; ring++) {
            int hits = impact + ring * EACH;
            // One after another: where the last one has burst out nobody is hurt any more.
            if (ring > 0 && at == hits - WARNED) spikes(ring);
            if (at != hits) continue;
            int burst = ring;
            strike((px, pz) -> spiked(px, pz, burst), SPIKES_HURT, true, 0, 0);
            if (ring == rings - 1) length = at + 34;
        }
    }

    // ---------------------------------------------------------------- the ring of toadstools

    /** How wide a fairy ring is, and how far around it everything bursts when it is the only safe place. */
    static final double CIRCLE = 4.2, AROUND = 11;
    /** Ticks from the blow within to the one around it. */
    static final int TURNS = 32;

    double circleX, circleZ;

    private boolean around(double px, double pz) {
        double far = Math.hypot(px - circleX, pz - circleZ);
        return far > CIRCLE - .3 && far <= AROUND;
    }

    private void dances() {
        turns(way(prey()), .08);
        if (at == impact) {
            strike((px, pz) -> Math.hypot(px - circleX, pz - circleZ) <= CIRCLE, FAIRY_HURTS, true, circleX, circleZ);
            if (awakened)
                marks.add(new Mark(
                        (px, pz) -> GLADE.inside(px, pz) && around(px, pz),
                        (px, pz) -> -Math.hypot(px - circleX, pz - circleZ),
                        now,
                        now + TURNS));
            else length = at + 26;
        }
        if (!awakened || at != impact + TURNS) return;
        strike(this::around, FAIRY_HURTS, true, circleX, circleZ);
        length = at + 26;
    }

    // ---------------------------------------------------------------- her breath

    /** Half the width of her breath right before her, and how much wider it is with every block. */
    private static final double MOUTH = 1.8, WIDER = .25;
    /** Ticks in which she still turns while she breathes in. */
    static final int AIMS = 12;

    /** Breaths that are still to come after the one under way. */
    int breaths;
    /** The tick of the act in which she began to breathe in. */
    int inhaled;

    /** How far to each side her breath reaches so far away from her. */
    static double wide(double along) {
        return MOUTH + WIDER * along;
    }

    private boolean breathed(double px, double pz, double way) {
        double along = px * Math.sin(way) + pz * Math.cos(way);
        return along > 0 && Math.abs(px * Math.cos(way) - pz * Math.sin(way)) <= wide(along);
    }

    private void inhales(int warn) {
        breaths--;
        inhaled = at;
        impact = at + warn;
    }

    private void breathes() {
        if (at < inhaled + AIMS) {
            turns(way(prey()), .3);
            return;
        }
        if (at == inhaled + AIMS) {
            faces = way(prey());
            double way = faces;
            marks.add(new Mark(
                    (px, pz) -> GLADE.inside(px, pz) && breathed(px, pz, way), Math::hypot, now, now + impact - at));
        }
        if (at != impact) return;
        strike((px, pz) -> breathed(px, pz, faces), BREATH_HURTS, true, 0, 0);
        if (breaths > 0) {
            focus();
            inhales(47);
            return;
        }
        open = awakened ? 46 : 54;
        length = at + open + 12;
    }

    // ---------------------------------------------------------------- the rain of spores

    /** How far around the stem of a toadstool the ground stays dry, and how far around her. */
    static final double DRY = 2.9, HERS = 5.4;
    /** Ticks: clouds gather, a shower is announced, it pours, and until the next one is announced. */
    static final int CLOUDS = 26, WARNS = 62, POURS = 40, AFTER = 4;

    static final int SHOWER = WARNS + POURS + AFTER;
    /** Ticks from one time the rain burns somebody to the next. */
    private static final int DRIPS = 10;

    /** How many showers there are, and how many are over. */
    int showers, shower;

    /** Whether this shower is the last one: then only her own cap is left. */
    boolean last() {
        return shower == showers - 1;
    }

    /** Ticks since this shower was announced, or a negative number. */
    int since() {
        return at - CLOUDS - shower * SHOWER;
    }

    boolean pours() {
        return act() == Act.RAIN && shower < showers && since() >= WARNS && since() < WARNS + POURS;
    }

    /** Whether the rain does not get here. */
    boolean dry(double px, double pz) {
        if (last()) return Math.hypot(px, pz) <= HERS;
        return parasols.stream().anyMatch(parasol -> parasol.open() && parasol.shelters(px, pz));
    }

    private void rain() {
        turns(way(prey()), .03);
        if (at < CLOUDS || shower >= showers) {
            if (at == length - 1) tire();
            return;
        }
        int since = since();
        if (since == 0) gathers();
        if (pours() && (since - WARNS) % DRIPS == 0) wets();
        if (since == WARNS + POURS) soaks();
        if (since < SHOWER - 1) return;
        shower++;
        if (shower == showers) length = at + 6;
    }

    private void gathers() {
        for (Parasol parasol : parasols) {
            parasol.used = false;
            if (!last()) continue;
            if (parasol.open()) parasol.shut = now;
            parasol.opens = NEVER;
        }
        List<Parasol> open = parasols.stream().filter(Parasol::open).toList();
        boolean hers = last();
        marks.add(new Mark(
                (px, pz) -> GLADE.inside(px, pz)
                        && (hers
                                ? Math.hypot(px, pz) > HERS
                                : open.stream().noneMatch(parasol -> parasol.shelters(px, pz))),
                (px, pz) -> -Math.hypot(px, pz),
                now,
                now + WARNS));
    }

    private void wets() {
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up()) continue;
            if (!dry(prey.x(), prey.z())) stings(i, RAIN_HURTS);
            for (Parasol parasol : parasols) parasol.used |= parasol.shelters(prey.x(), prey.z());
        }
    }

    /** A cap that has kept somebody dry is full of water: it folds, and those that have folded before open again. */
    private void soaks() {
        if (last()) return;
        for (Parasol parasol : parasols) {
            if (!parasol.open()) parasol.shut = parasol.opens = -1;
            else if (parasol.used) {
                parasol.shut = now;
                parasol.opens = now + SHOWER;
            }
        }
    }

    // ---------------------------------------------------------------- the roots that feed her

    /** Ticks: her cap is folded and nothing hurts her any more, time is up, and how long a cut root takes to grow again. */
    static final int FOLDS = 30, TIME = FOLDS + 520, REGROWS = 340;
    /** How far from her the knots in her roots are. They lead to all springs but those north and south of her. */
    static final double KNOTS = 10;
    /** How large a knot is, and how far around somebody a puffball bursts. */
    static final double KNOT = 1.3, PUFFS = 2.2;

    private static final int EVERY = 54, SWELLS = 26;

    /** The way from her to the root that drinks from a spring. */
    static double drinks(Spring spring) {
        return Math.atan2(spring.x, spring.z);
    }

    private void roots() {
        if (at == FOLDS)
            for (Spring spring : SPRINGS)
                if (spring.x != 0)
                    roots.add(new Root(KNOTS * Math.sin(drinks(spring)), KNOTS * Math.cos(drinks(spring))));
        if (at < FOLDS) return;
        if (at >= TIME) {
            doom();
            return;
        }
        for (Root root : roots) {
            if (root.whole() || now < root.cut + REGROWS) continue;
            root.cut = -1;
            root.health = 1;
        }
        if ((at - FOLDS) % EVERY == 20 && at < TIME - SWELLS)
            for (Prey prey : party)
                if (prey.up() && !crowded(prey.x(), prey.z(), PUFFS))
                    falls.add(new Fall(prey.x(), prey.z(), PUFFS, now, now + SWELLS, false));
        if (roots.stream().anyMatch(Root::whole)) return;
        shown(act());
        stun(124, 1.6);
    }

    /** Somebody has hit the knot in a root. */
    void cuts(Root root, double share) {
        if (!root.whole()) return;
        root.health -= Math.min(share, .34);
        if (root.health < 1e-6) root.cut = now;
    }

    @Override
    int hurts(Fall fall) {
        return PUFF_HURTS;
    }

    /** She has drunk her fill. */
    private void doom() {
        if (at == TIME) {
            impact = at + 34;
            marks.clear();
            marks.add(new Mark(GLADE::inside, Math::hypot, now, now + 34));
        }
        if (at != impact) return;
        strike((px, pz) -> true, DOOM_HURTS, false, 0, 0);
        heals(.06);
        length = at + 18;
    }

    /** The tick of her rage in which her cap bursts open and the plague is in bloom. */
    static final int BURST = 30;

    // ---------------------------------------------------------------- the plague

    /** Ticks: she coughs, and from one who is healed to the next who falls ill. */
    static final int COUGHS = 26, BETWEEN = 22;
    /** How near to somebody whose spore bursts one is hurt too. */
    static final double INFECTS = 4;
    /** Ticks a block of the way takes somebody who walks, with something to spare, and those they need to notice. */
    private static final double STEP = 5.7;

    private static final double FARTHEST = 29;

    private static final int NOTICES = 26;
    /** How many ticks behind somebody who is ill the mold grows, how wide, and how long it stays. */
    private static final int LAGS = 14, STAYS = 440;

    private static final double TRAIL = .95;

    /** How many fall ill, one after another, how many have, and how many of them nobody has healed. */
    int rounds, round, failed;
    /** Who is ill, or -1. */
    int ill = -1;
    /** The ticks in which they fell ill and in which the spore on them bursts. */
    int infected, ripe;
    /** The spring that heals them, or null. */
    Spring gush;
    /** The tick of the act in which the next one falls ill. */
    private int next;

    private record Trace(double x, double z, int tick) {}

    private final Deque<Trace> steps = new ArrayDeque<>();

    private void plague() {
        if (ill < 0) {
            turns(way(prey()), .1);
            if (at < next) return;
            if (round < rounds) infects();
            else if (failed == rounds) length = at;
            else tire();
            return;
        }
        Prey prey = party.get(ill);
        turns(way(prey), .1);
        trails(prey);
        if (!prey.up() || gush.far(prey.x(), prey.z()) <= BASIN + .5) ends();
        else if (now >= ripe) breaks(prey);
    }

    /** The mold grows where they have been. */
    private void trails(Prey prey) {
        steps.add(new Trace(prey.x(), prey.z(), now));
        while (steps.getFirst().tick <= now - LAGS) {
            Trace step = steps.removeFirst();
            if (Math.hypot(step.x - prey.x(), step.z - prey.z()) > TRAIL + .8)
                mold.tread(step.x, step.z, TRAIL, now + STAYS);
        }
    }

    private void infects() {
        focus();
        if (!prey().up()) return;
        ill = party.indexOf(prey());
        infected = now;
        steps.clear();
        double[] ways = mold.ways(prey().x(), prey().z());
        if (within(ways).isEmpty()) {
            // The mold has shut them in.
            mold.sweep();
            mold.creep(daughters, now);
            ways = mold.ways(prey().x(), prey().z());
        }
        List<Spring> near = within(ways);
        gush = near.isEmpty() ? SPRINGS.getFirst() : near.get(random.nextInt(near.size()));
        ripe = now + NOTICES + (int) (STEP * Math.min(way(ways, gush), FARTHEST));
        round++;
    }

    /** How far it is to a spring for somebody who does not tread on mold. */
    private static double way(double[] ways, Spring spring) {
        double least = Double.POSITIVE_INFINITY;
        for (int i = 0; i < ways.length; i++)
            if (spring.far(Mold.x(i), Mold.z(i)) <= BASIN + 1.6) least = Math.min(least, ways[i]);
        return least;
    }

    /** The springs that somebody gets to, but not at once. */
    private static List<Spring> within(double[] ways) {
        return SPRINGS.stream()
                .filter(spring -> way(ways, spring) > 9 && way(ways, spring) < FARTHEST)
                .toList();
    }

    private void breaks(Prey prey) {
        for (int i = 0; i < party.size(); i++) {
            Prey other = party.get(i);
            if (!other.up() || Math.hypot(other.x() - prey.x(), other.z() - prey.z()) > INFECTS) continue;
            if (i == ill) hit(new Blow(i, PLAGUE_HURTS, false, 0, 0, .5));
            else hit(i, PARTNER_HURTS, false, prey.x(), prey.z());
        }
        failed++;
        heals(.02);
        ends();
    }

    private void ends() {
        ill = -1;
        gush = null;
        next = at + BETWEEN;
    }
}
