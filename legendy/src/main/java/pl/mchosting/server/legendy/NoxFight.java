package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.RUINS;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * The fight with Nox in the ruins of a temple among the stars, {@link Lair#RUINS}, under a sun that the moon has covered.
 * He is an assassin and nothing but a shadow: he melts into the floor, slides under whoever he looks at and rises behind
 * them. In the second phase he shows his other two faces, and they strike along with him.
 *
 * <p>Between his blows he has three great feats: a darkness in which nothing is safe but the light of one wandering star,
 * a shape of mere shadow that no weapon hurts until three braziers burn, and an eye in the sky whose ray has to be lured
 * on to the pillars.
 *
 * <p>{@link NoxStage} shows it and {@link NoxMotion} moves him.
 */
final class NoxFight extends FootFight<NoxFight.Act> {
    /** What he is doing. */
    enum Act implements Step {
        ENTER,
        WATCH,
        BACKSTAB,
        KNIVES,
        SICKLES,
        STAR,
        BOARD,
        DARKNESS("ciemnica"),
        BRAZIERS("znicze"),
        EYE("oko"),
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
     * A cut with both daggers: it reaches everything in the half circle before whoever makes it.
     *
     * @param who 0 for himself, else one of his other two faces
     * @param hit the tick in which it lands
     */
    record Cut(double x, double z, double way, int who, int hit) {
        boolean covers(double px, double pz) {
            double dx = px - x, dz = pz - z;
            return Math.hypot(dx, dz) <= CUT && dx * Math.sin(way) + dz * Math.cos(way) >= -.4;
        }
    }

    /**
     * A strip of the floor.
     *
     * @param half half its width
     */
    record Lane(double x, double z, double way, double reach, double half) {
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
            return along >= 0 && along <= reach && Math.abs(aside(px, pz)) <= half;
        }
    }

    /**
     * A knife that flies along a lane and sticks in the floor at its end.
     *
     * @param flies the tick in which it is let go
     */
    record Knife(Lane lane, int flies) {
        /** How far it has come, 0 to 1. */
        double flown(double now) {
            return Math.clamp((now - flies) / FLIES, 0, 1);
        }
    }

    /** A crescent of moonlight that glides over the floor. Whoever is in the air lets it pass. */
    static final class Sickle {
        final double x, z;
        /** Who has thrown it, and the tick in which it sets out; until then it only grows where it is. */
        final int who, born;

        double way;
        /** For how long it has touched everybody; -1 once it has hurt them. */
        private final int[] touches = new int[8];

        Sickle(double x, double z, double way, int who, int born) {
            this.x = x;
            this.z = z;
            this.way = way;
            this.who = who;
            this.born = born;
        }

        /** How far from where it was thrown its middle is. */
        double along(double now) {
            return SETS_OUT + GLIDES * Math.max(0, now - born);
        }

        /** How far before its edge a spot is; its horns hang back. */
        double ahead(double px, double pz, double now) {
            double aside = (px - x) * Math.cos(way) - (pz - z) * Math.sin(way);
            if (Math.abs(aside) > HORNS) return NEVER;
            double along = (px - x) * Math.sin(way) + (pz - z) * Math.cos(way);
            return along - along(now) + BENDS * (aside / HORNS) * (aside / HORNS);
        }

        private boolean touches(int who, Prey prey, int now) {
            if (touches[who] < 0 || now < born) return false;
            boolean touched = prey.y() < OVER && Math.abs(ahead(prey.x(), prey.z(), now)) < BAND;
            touches[who] = touched ? touches[who] + 1 : 0;
            // Whoever leaps a moment too late or lands a moment too early gets away with it.
            if (touches[who] < 2) return false;
            touches[who] = -1;
            return true;
        }
    }

    /**
     * Five cuts that make a star around somebody, drawn without lifting the blade. The middle of it is spared.
     *
     * @param first the tick of the first cut, {@code every} the ticks from one to the next
     * @param who 0 when he draws it, 1 when his other faces do
     */
    record Star(double x, double z, double turn, int first, int every, int who) {
        /** Where a cut begins; the one before ends there. */
        double x(int cut) {
            return x + TIPS * Math.sin(turn + cut * 4 * Math.PI / CUTS);
        }

        double z(int cut) {
            return z + TIPS * Math.cos(turn + cut * 4 * Math.PI / CUTS);
        }

        Lane lane(int cut) {
            double dx = x(cut + 1) - x(cut), dz = z(cut + 1) - z(cut);
            return new Lane(x(cut), z(cut), Math.atan2(dx, dz), Math.hypot(dx, dz), STROKE);
        }

        int hits(int cut) {
            return first + cut * every;
        }

        int ends() {
            return first + CUTS * every;
        }
    }

    /** The floor as a chessboard: whoever stands on a black square when it closes is hurt. */
    record Board(double x, double z, double turn) {
        boolean black(double px, double pz) {
            double u = px * Math.cos(turn) - pz * Math.sin(turn) + x, v = px * Math.sin(turn) + pz * Math.cos(turn) + z;
            return Math.floorMod((int) Math.floor(u / SQUARE) + (int) Math.floor(v / SQUARE), 2) == 0;
        }
    }

    /** One of the braziers. */
    static final class Hearth {
        final double x, z;
        /** The tick in which somebody lit it, or -1. */
        int lit = -1;

        Hearth(double x, double z) {
            this.x = x;
            this.z = z;
        }

        boolean burns() {
            return lit >= 0;
        }
    }

    /** One of the pillars that come down when the eye opens. */
    static final class Column {
        final double x, z;
        /** The tick in which it is there. */
        final int lands;
        /** The ticks in which the ray has split it and in which it bursts, or -1. */
        int split = -1, bursts = -1;

        Column(double x, double z, int lands) {
            this.x = x;
            this.z = z;
            this.lands = lands;
        }

        boolean stands(int now) {
            return now >= lands && (bursts < 0 || now < bursts);
        }
    }

    private static final int CUT_HURTS = 24, KNIFE_HURTS = 16, SICKLE_HURTS = 14, STROKE_HURTS = 14, DROP_HURTS = 24;
    private static final int BOARD_HURTS = 18, DARK_HURTS = 14, DASH_HURTS = 18, SNUFF_HURTS = 30;
    private static final int TOUCH_HURTS = 10, LUNGE_HURTS = 16, DOOM_HURTS = 40;
    private static final int RAY_HURTS = 6, BURST_HURTS = 16, STARE_HURTS = 36;

    /** Where he rises from the floor when the party comes. */
    static final double RISES_AT = -7;
    /** Ticks: the entrance, when the shadows run together, when he begins to rise from them, and when he stands there. */
    static final int ENTRANCE = 126, GATHERS = 34, RISES = 66, STANDS_AT = 92;

    /** He does not come nearer to the wall than this. */
    static final double SHY = 1.7;
    /** Ticks in which he melts into the floor, and in which he rises from it again. */
    static final int SINKS = 8, GROWS = 12;

    /** The ticks of the act in which nothing is left of him but a shadow on the floor, and in which he is whole again. */
    private int gone, back;
    /** The tick of the act in which he runs out of breath. */
    private int weary;
    /** What he does next between his feats. */
    private final List<Act> upcoming = new ArrayList<>();

    /**
     * @param threshold the share of health at which the second phase begins
     * @param awakened the fight goes on in the second phase
     */
    NoxFight(RandomGenerator random, double threshold, boolean awakened) {
        super(
                RUINS,
                random,
                awakened,
                Act.ENTER,
                Act.WATCH,
                Act.STUN,
                ENTRANCE,
                SHY,
                Arrays.stream(Lair.HEARTHS)
                        .map(at -> new Pillar(at[0], at[1], Lair.HEARTH + 1.2))
                        .toList(),
                0,
                RISES_AT);
        gone = back = weary = NEVER;
        if (!awakened) {
            gate(threshold + (1 - threshold) * .6, Act.DARKNESS);
            gate(threshold, Act.BRAZIERS);
        }
        gate(threshold * .64, Act.EYE);
        gate(threshold * .28, Act.DARKNESS);
        for (double[] at : Lair.HEARTHS) hearths.add(new Hearth(at[0], at[1]));
    }

    // ---------------------------------------------------------------- what the others ask

    @Override
    double share(Part part) {
        if (immune() || hidden()) return 0;
        if (act() == Act.STUN) return dazed;
        return tired() ? 1.5 : 1;
    }

    /** He looks around or lies there: what his last blow had to do with the floor is over. */
    private boolean idle() {
        return act() == Act.WATCH || act() == Act.STUN;
    }

    /** Whether nothing of him is to be seen but a shadow on the floor. */
    boolean hidden() {
        return !idle() && at >= gone && at < back - GROWS;
    }

    /** How deep he is in the floor, 0 to 1. */
    double sunk(double at) {
        if (idle() || at >= back) return 0;
        if (at >= gone) return Math.clamp((back - at) / GROWS, 0, 1);
        return Math.clamp((at - gone + SINKS) / SINKS, 0, 1);
    }

    /** The tick of the act in which he is whole again. */
    int back() {
        return back;
    }

    /** Whether he is out of breath now and lies open. */
    boolean tired() {
        return !idle() && at >= weary && at < weary + open;
    }

    /** The tick of the act in which he runs out of breath. */
    int weary() {
        return weary;
    }

    @Override
    boolean immune() {
        return act() == Act.RAGE || super.immune();
    }

    @Override
    boolean steady() {
        return act() == Act.SICKLES || super.steady();
    }

    @Override
    boolean leaping() {
        return !sickles.isEmpty();
    }

    @Override
    int between() {
        return 1;
    }

    @Override
    boolean threatens(double px, double pz) {
        if (super.threatens(px, pz)) return true;
        for (Sickle sickle : sickles) {
            double ahead = sickle.ahead(px, pz, now);
            if (now >= sickle.born - 6 && ahead > -BAND && ahead < 6) return true;
        }
        return switch (act()) {
            case DARKNESS -> bites() && !shines(px, pz);
            case BRAZIERS -> at >= GUARDS && at < TIME && Math.hypot(px - x, pz - z) < TOUCHES + .8;
            case EYE ->
                since() >= HEATS - 1 && !shaded(px, pz) && Math.hypot(px - aimX, pz - aimZ) < RAY + SWINGS + .05;
            default -> false;
        };
    }

    @Override
    String hint() {
        return switch (act()) {
            case BACKSTAB -> tired() ? "OSTRZA UTKNĘŁY • bij" : null;
            case KNIVES ->
                tired()
                        ? awakened ? "ZOSTAŁ BEZ NOŻY • bij" : "ŁAPIE ODDECH • bij"
                        : flight % 2 == 1 ? "NOŻE WRACAJĄ • zejdź im z drogi" : null;
            case SICKLES -> tired() ? "ZACHWIAŁ SIĘ • bij" : at < COMES ? null : "SIERPY KSIĘŻYCA • przeskocz";
            case STAR ->
                tired()
                        ? "OSTRZA UTKNĘŁY • bij"
                        : star == null
                                ? null
                                : now < star.ends() ? "GWIAZDA CIĘĆ • środek jest cały" : "SPADA • uciekaj ze środka";
            case BOARD -> tired() ? "OPADŁ Z SIŁ • bij" : null;
            case DARKNESS -> at < SETTLES - 30 ? null : "CIEMNICA • trzymaj się światła gwiazdy";
            case BRAZIERS ->
                at < GUARDS || at >= TIME ? null : "CIEŃ • zanieś płomień do zniczy " + lit() + "/" + hearths.size();
            case EYE -> at < LOOKS ? null : "OKO NOCY • zwab promień na filar " + blinded + "/" + BLINDS;
            case STUN -> dazed > 1.4 ? "OŚLEPIONY • bij" : null;
            default -> null;
        };
    }

    @Override
    double clock() {
        return switch (act()) {
            case DARKNESS -> at < SETTLES ? -1 : Math.clamp((ends - at) / (double) (ends - SETTLES), 0, 1);
            case BRAZIERS -> at < GUARDS ? -1 : Math.clamp((TIME - at) / (double) (TIME - GUARDS), 0, 1);
            case EYE -> at < LOOKS || stares() ? -1 : (GLANCES - look) / (double) GLANCES;
            default -> -1;
        };
    }

    // ---------------------------------------------------------------- the clock

    @Override
    void play() {
        glides();
        switch (act()) {
            case WATCH -> circles(7.5, awakened ? .24 : .2);
            case BACKSTAB -> stabs();
            case KNIVES -> juggles();
            case SICKLES -> reaps();
            case STAR -> draws();
            case BOARD -> plays();
            case DARKNESS -> darkens();
            case BRAZIERS -> prowls();
            case EYE -> stares(at);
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
        cut = null;
        star = null;
        board = null;
        knives.clear();
        dashes.clear();
        columns.clear();
        held = null;
        path = null;
        Arrays.fill(bears, false);
    }

    @Override
    Act after(Act feat) {
        return feat == Act.BRAZIERS && !awakened ? Act.RAGE : null;
    }

    @Override
    boolean repeats(Act feat) {
        return feat != Act.BRAZIERS;
    }

    @Override
    int rests() {
        return turn == 0 ? 8 : awakened ? 14 : 22;
    }

    /** He opens each phase with what reaches everybody; what follows comes in another order in every fight. */
    @Override
    Act choose() {
        turn++;
        if (upcoming.isEmpty()) {
            upcoming.addAll(List.of(Act.KNIVES, Act.SICKLES, Act.STAR));
            if (awakened) upcoming.add(Act.BACKSTAB);
            Collections.shuffle(upcoming, random);
            upcoming.addFirst(awakened ? Act.BOARD : Act.BACKSTAB);
        }
        return upcoming.removeFirst();
    }

    @Override
    void start(Act what) {
        setsOut();
        impact = NEVER;
        length = 1000;
        gone = back = weary = NEVER;
        if (what.feat() || what == Act.RAGE) sickles.clear();
        switch (what) {
            case BACKSTAB -> {
                cuts = awakened ? 2 : 0;
                gone = SINKS;
                back = NEVER;
                shadeX = x;
                shadeZ = z;
                sets(SINKS);
            }
            case KNIVES -> {
                flight = -1;
                comes(10.5);
            }
            case SICKLES -> {
                thrown = 0;
                comes(8.5);
            }
            case STAR -> {
                stars = awakened ? 1 : 0;
                gone = SINKS;
                back = NEVER;
            }
            case BOARD -> beat = 0;
            case DARKNESS -> dims();
            case BRAZIERS -> {
                gone = GUARDS - 12;
                back = NEVER;
                lane = null;
                for (Hearth hearth : hearths) hearth.lit = -1;
            }
            case EYE -> {
                gone = CLIMBS;
                back = NEVER;
                look = -1;
                blinded = 0;
                looked = NEVER;
            }
            case RAGE -> length = 66;
            default -> {}
        }
    }

    /** He goes to a spot so far from somebody, on his side of them. */
    private void comes(double keeps) {
        Prey prey = prey();
        double way = far(prey) < .1 ? faces + Math.PI : way(prey) + Math.PI;
        double[] to = beside(prey, way, keeps);
        if (Math.hypot(to[0] - prey.x(), to[1] - prey.z()) < keeps - 1.5)
            // Behind him is the wall: from the other side then, where the middle of the temple is.
            to = beside(prey, Math.atan2(-prey.x(), -prey.z()), keeps);
        goalX = to[0];
        goalZ = to[1];
    }

    /** Where he has room to stand, so far from somebody and in that direction. */
    private double[] beside(Prey prey, double way, double keeps) {
        return free(prey.x() + keeps * Math.sin(way), prey.z() + keeps * Math.cos(way));
    }

    /** Whoever stands on a lane is thrown off it to their side. */
    private void rams(Lane lane, int damage) {
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up() || !lane.covers(prey.x(), prey.z()) || !caught.add(i)) continue;
            double out = lane.aside(prey.x(), prey.z()) < 0 ? -1 : 1;
            double sin = Math.sin(lane.way), cos = Math.cos(lane.way);
            hit(new Blow(i, damage, true, .8 * out * cos + .5 * sin, .5 * cos - .8 * out * sin, .36));
        }
    }

    /** What burns somebody does not throw them anywhere. */
    private void stings(int who, int damage) {
        hit(new Blow(who, damage, false, 0, 0, 0));
    }

    private void breathes(int from, int first, int second) {
        weary = from;
        open = awakened ? second : first;
        length = weary + open + 8;
    }

    // ---------------------------------------------------------------- from behind

    /** How far a cut reaches, and how far behind somebody he rises. */
    static final double CUT = 5.6, BEHIND = 3.2;
    /** Ticks a cut is marked. */
    private static final int WARNS = 27;

    /** The cut that is marked, or null. */
    Cut cut;
    /** Where the shadow is that slides under somebody now: his own or that of one of his faces. */
    double shadeX, shadeZ;
    /** Cuts that are still to come after the one under way; the last one is his. */
    int cuts;
    /** The ticks of the act in which the shadow sets out, and in which it is behind them. */
    private int slides, there;

    private double seenX, seenZ;

    /** Whose shadow slides: 0 is his own, 1 and 2 are those of his faces. */
    int stalker() {
        return act() == Act.BACKSTAB && cut == null ? cuts : -1;
    }

    /** The tick of the act in which the shadow sets out. */
    int slides() {
        return slides;
    }

    private void sets(int from) {
        cut = null;
        seenX = shadeX;
        seenZ = shadeZ;
        slides = from;
        there = from + (int) Math.clamp(Math.hypot(prey().x() - shadeX, prey().z() - shadeZ) / 1.1, 14, 28);
        impact = there + WARNS;
        if (cuts == 0) back = impact - 5;
    }

    private void stabs() {
        if (at > slides && at <= there) {
            double[] to = behind(prey());
            double left = there - at + 1;
            shadeX += (to[0] - shadeX) / left;
            shadeZ += (to[1] - shadeZ) / left;
        }
        if (at > slides && cuts == 0) {
            x = shadeX;
            z = shadeZ;
            if (cut == null) faces = way(prey());
        }
        if (at == there) {
            double way = Math.atan2(prey().x() - shadeX, prey().z() - shadeZ);
            Cut next = new Cut(shadeX, shadeZ, way, cuts, now + WARNS);
            cut = next;
            faces = cuts == 0 ? way : faces;
            marks.add(new Mark(
                    (px, pz) -> RUINS.inside(px, pz) && next.covers(px, pz),
                    (px, pz) -> Math.hypot(px - next.x, pz - next.z),
                    now,
                    now + WARNS));
        }
        if (at != impact) return;
        Cut last = cut;
        strike(last::covers, CUT_HURTS, true, last.x, last.z);
        if (cuts > 0) {
            cuts--;
            focus();
            sets(at + 2);
            return;
        }
        breathes(at + 3, 58, 50);
    }

    /** On the other side of somebody, as seen from where the shadow has set out, or as near to that as there is floor. */
    private double[] behind(Prey prey) {
        double way = Math.atan2(prey.x() - seenX, prey.z() - seenZ);
        for (int i = 0; i < 12; i++) {
            double turned = way + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 6;
            double px = prey.x() + BEHIND * Math.sin(turned), pz = prey.z() + BEHIND * Math.cos(turned);
            double[] to = free(px, pz);
            if (Math.hypot(to[0] - px, to[1] - pz) < .1) return to;
        }
        return beside(prey, way + Math.PI, BEHIND);
    }

    // ---------------------------------------------------------------- the knives that come back

    /** Ticks: he gets to where he throws from, a knife is on its way, and those a throw and the way back are marked. */
    static final int COMES = 14, FLIES = 5, AIMS = 28, CALLS = 33;
    /** Half the width of what a knife hits. */
    static final double KNIFE = .8;

    /** The knives he has thrown or calls back, each on its way or where it sticks. */
    final List<Knife> knives = new ArrayList<>();
    /** Which flight it is: they fly away from him, back to him, and in the second phase away once more. */
    int flight;
    /** The tick of the act in which he throws or calls. */
    private int throwing;

    /** The tick of the act in which the marks of this flight came. */
    int throwing() {
        return throwing;
    }

    private void juggles() {
        if (at <= COMES) glide(2, COMES, goalX, goalZ, Math.atan2(prey().x() - goalX, prey().z() - goalZ));
        if (at == COMES) {
            throwing = at + 2;
            flight = 0;
        }
        if (at == throwing) {
            if (flight == 1) calls();
            else fans();
        }
        if (at > throwing && at < impact - 8 && flight != 1) turns(way(prey()), .02);
        if (at != impact) return;
        for (Knife knife : knives) rams(knife.lane, KNIFE_HURTS);
        if (flight == (awakened ? 2 : 1)) {
            breathes(at + 8, 56, 52);
            return;
        }
        if (flight++ == 0) {
            // He is somewhere else before the last one has stopped trembling.
            gone = at + 4 + SINKS;
            throwing = gone + 6;
            back = throwing + GROWS + 4;
        } else throwing = at + 8;
    }

    private void fans() {
        faces = way(prey());
        focusOn(faces);
        int many = awakened ? 7 : 5;
        double apart = Math.toRadians(awakened ? 14 : 17);
        knives.clear();
        for (int i = 0; i < many; i++) {
            double way = faces + (i - (many - 1) / 2.0) * apart;
            double reach = Math.min(room(x, z, Math.sin(way), Math.cos(way), .5), 17 + (i % 2) * 1.5);
            knives.add(new Knife(new Lane(x, z, way, reach, KNIFE), now + AIMS - 3));
        }
        flies(AIMS);
    }

    private void focusOn(double way) {
        fromFaces = way;
        setsOut();
    }

    /** They fly back to him, from where they stick to where he is now. */
    private void calls() {
        Prey prey = prey();
        double old = way(prey) + Math.PI;
        double[] to = {x, z};
        double best = -NEVER;
        for (int i = 0; i < 9; i++) {
            double[] spot = beside(prey, old + (i % 2 == 0 ? 1 : -1) * Math.toRadians(80 + 12 * i), 9.5);
            // Not so near that the lanes would run together where they stand.
            double score = Math.min(9, Math.hypot(spot[0] - prey.x(), spot[1] - prey.z())) + random.nextDouble();
            if (score <= best) continue;
            best = score;
            to = spot;
        }
        x = to[0];
        z = to[1];
        faces = way(prey);
        setsOut();
        List<Knife> stuck = List.copyOf(knives);
        knives.clear();
        for (Knife knife : stuck) {
            double sx = knife.lane.x(knife.lane.reach), sz = knife.lane.z(knife.lane.reach);
            double far = Math.hypot(x - sx, z - sz);
            knives.add(new Knife(new Lane(sx, sz, Math.atan2(x - sx, z - sz), far, KNIFE), now + CALLS - 3));
        }
        flies(CALLS);
    }

    private void flies(int warn) {
        impact = at + warn;
        caught.clear();
        List<Knife> all = List.copyOf(knives);
        marks.add(new Mark(
                (px, pz) -> RUINS.inside(px, pz) && all.stream().anyMatch(knife -> knife.lane.covers(px, pz)),
                (px, pz) -> all.stream()
                        .filter(knife -> knife.lane.covers(px, pz))
                        .mapToDouble(knife -> knife.lane.along(px, pz))
                        .min()
                        .orElse(0),
                now,
                now + warn));
    }

    // ---------------------------------------------------------------- the sickles of the moon

    /** Half the width of a sickle, how far its horns hang back, and half of how thick it is. */
    static final double HORNS = 4.4, BENDS = 2.4, BAND = .85;
    /** How high over the floor the feet of somebody are who has leapt over it. */
    private static final double OVER = .42;
    /** How far from him a sickle sets out, and blocks it glides in a tick. */
    static final double SETS_OUT = 2.2, GLIDES = .5;
    /** Ticks a sickle grows before it sets out, and from one to the next. */
    static final int WAXES = 24;

    final List<Sickle> sickles = new ArrayList<>();
    /** How many of them he has thrown or lets grow. */
    int thrown;

    /** From one sickle to the next: somebody who has leapt over one must be able to leap over the next. */
    private int every() {
        return awakened ? 25 : 28;
    }

    private void glides() {
        sickles.removeIf(sickle -> sickle.along(now) > 44);
        for (Sickle sickle : sickles)
            for (int i = 0; i < party.size(); i++)
                if (party.get(i).up() && sickle.touches(i, party.get(i), now))
                    hit(new Blow(i, SICKLE_HURTS, true, Math.sin(sickle.way), Math.cos(sickle.way), .3));
    }

    private void reaps() {
        if (at <= COMES) glide(2, COMES, goalX, goalZ, Math.atan2(prey().x() - goalX, prey().z() - goalZ));
        else turns(way(prey()), .09);
        int many = awakened ? 5 : 3;
        if (thrown < many && at == COMES + 4 + thrown * every()) {
            if (thrown > 0) focus();
            waxes(awakened ? thrown % 3 : 0);
            thrown++;
        }
        if (sickles.isEmpty()) return;
        Sickle last = sickles.getLast();
        // It follows them until it is let go.
        if (now < last.born - 9) last.way = Math.atan2(prey().x() - last.x, prey().z() - last.z);
        if (thrown == many && now == last.born) breathes(at + 14, 56, 52);
    }

    /** A new one grows, before him or before one of his faces. */
    private void waxes(int who) {
        Prey prey = prey();
        double[] from = {x, z};
        for (int i = 0; who > 0 && i < 8; i++) {
            double way = way(prey) + Math.PI + (who == 1 ? 1 : -1) * (Math.toRadians(120) - i * .3);
            from = RUINS.within(prey.x() + 9 * Math.sin(way), prey.z() + 9 * Math.cos(way), .8);
            if (Math.hypot(from[0] - prey.x(), from[1] - prey.z()) > 6.5) break;
        }
        double way = Math.atan2(prey.x() - from[0], prey.z() - from[1]);
        sickles.add(new Sickle(from[0], from[1], way, who, now + WAXES));
    }

    // ---------------------------------------------------------------- a star of five cuts

    static final int CUTS = 5;
    /** How far the points of the star are from its middle, and half the width of a cut. */
    static final double TIPS = 8.4, STROKE = 1.05;
    /** How far around the middle he hits everything when he comes down there, and for how long that is marked. */
    static final double DROP = 4.3;

    static final int DROPS = 29;

    /** The star that is marked or drawn, or null. */
    Star star;
    /** Stars that are still to come after this one. */
    private int stars;

    private void draws() {
        if (star == null) {
            if (at == SINKS + 4) spans(0);
            return;
        }
        if (now < star.first) {
            if (star.who == 0) {
                x = star.x(0);
                z = star.z(0);
                faces = star.lane(0).way;
            }
            return;
        }
        int done = now - star.first, cut = done / star.every, into = done % star.every;
        if (cut < CUTS) {
            Lane lane = star.lane(cut);
            if (into == 0) {
                caught.clear();
                rams(lane, STROKE_HURTS);
            }
            if (star.who == 0) {
                double k = into / (double) star.every;
                x = lane.x(k * lane.reach);
                z = lane.z(k * lane.reach);
                faces = lane.way;
            }
            return;
        }
        if (now == star.ends()) {
            if (stars > 0) {
                stars--;
                focus();
                spans(1);
                return;
            }
            setsOut();
            circle(star.x, star.z, DROP, DROPS);
            impact = at + DROPS;
        }
        glide(impact - 18, impact, star.x, star.z, faces);
        if (at != impact) return;
        double fromX = star.x, fromZ = star.z;
        strike((px, pz) -> Math.hypot(px - fromX, pz - fromZ) <= DROP, DROP_HURTS, true, fromX, fromZ);
        breathes(at + 3, 58, 50);
    }

    /** The cuts of a star are marked around somebody. */
    private void spans(int who) {
        double[] middle = RUINS.within(prey().x(), prey().z(), 2);
        int every = awakened ? 5 : 6;
        Star next = new Star(
                middle[0], middle[1], random.nextDouble() * 2 * Math.PI, now + (awakened ? 27 : 31), every, who);
        star = next;
        if (who == 0) back = at + next.first - now - 2;
        for (int i = 0; i < CUTS; i++) {
            Lane lane = next.lane(i);
            marks.add(
                    new Mark((px, pz) -> RUINS.inside(px, pz) && lane.covers(px, pz), lane::along, now, next.hits(i)));
        }
    }

    // ---------------------------------------------------------------- the chessboard of the void

    /** The side of a square. */
    static final double SQUARE = 5.4;
    /** Ticks: he rises over the middle, and from one time the squares close to the next. */
    static final int HOVERS = 22, BEATS = 29;

    private static final int CLOSES = 4;

    /** The squares that close next, or null; how many times they have closed. */
    Board board;

    int beat;

    private void plays() {
        glide(2, HOVERS - 2, 0, 0, way(prey()));
        if (at > HOVERS) turns(way(prey()), .06);
        if (at == HOVERS) deals();
        if (at != impact) return;
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (prey.up() && board.black(prey.x(), prey.z())) hit(new Blow(i, BOARD_HURTS, true, 0, 0, .4));
        }
        if (++beat < CLOSES) deals();
        else breathes(at + 6, 56, 56);
    }

    /** Other squares are black now, and close in a while; the last board lies askew. */
    private void deals() {
        Board next = new Board(
                random.nextDouble() * 2 * SQUARE,
                random.nextDouble() * 2 * SQUARE,
                beat == CLOSES - 1 ? Math.PI / 4 : 0);
        board = next;
        impact = at + BEATS;
        marks.add(new Mark((px, pz) -> RUINS.inside(px, pz) && next.black(px, pz), Math::hypot, now, now + BEATS));
    }

    // ---------------------------------------------------------------- darkness

    /** How far around the star its light reaches. */
    static final double LIGHT = 4.6;
    /** Ticks: the star begins to fall and its light shows where to, it is there, and the darkness begins to bite. */
    static final int FALLS = 22, LOWERS = 44, SETTLES = 78;
    /** Ticks from one dash to the next. */
    static final int STRIKES = 44;
    /** Ticks a dash is marked, and how fast the star drifts before the next one is. */
    static final int LURKS = 31;

    private static final double DRIFTS = .17;
    /** Half the width of a dash, and how far from the star it is marked. */
    static final double DASH = 1.25, SEEN = 9;
    /** Ticks somebody may be in the dark before something cuts them from behind. */
    private static final int BLIND = 22;

    /** Where the star is in every tick of the feat; it is known beforehand, so that he can aim at it. */
    private double[][] path;
    /** The dashes that are marked or under way; who makes the first of them is he himself, the others are his faces. */
    final List<Lane> dashes = new ArrayList<>();
    /** The tick of the act in which it is over, and how many dashes are to come. */
    private int ends, strikes;

    private final int[] dark = new int[8];
    /** The tick in which something came out of the dark and cut somebody, for each of the party. */
    final int[] bitten = new int[8];

    /** Where the star is, or will be in so many ticks. */
    double[] shine(int later) {
        return path[Math.clamp(at + later, 0, path.length - 1)];
    }

    /** Whether somebody at this spot is in the light. */
    boolean shines(double px, double pz) {
        double[] star = shine(0);
        return Math.hypot(px - star[0], pz - star[1]) <= LIGHT;
    }

    /** Whether it is dangerous to be in the dark now. */
    boolean bites() {
        return act() == Act.DARKNESS && at >= SETTLES && at < ends;
    }

    /** The tick of the act in which the last dash runs into the light. */
    int ends() {
        return ends;
    }

    /** Everything goes out but one star; where that will wander is settled now. */
    private void dims() {
        gone = 20;
        back = NEVER;
        strikes = awakened ? 6 : 5;
        ends = SETTLES + 6 + LURKS + (strikes - 1) * STRIKES;
        Arrays.fill(dark, 0);
        Arrays.fill(bitten, -NEVER);
        double sumX = 0, sumZ = 0, up = 0;
        for (Prey prey : party) {
            if (!prey.up()) continue;
            sumX += prey.x();
            sumZ += prey.z();
            up++;
        }
        path = wanders(RUINS.within(sumX / Math.max(1, up), sumZ / Math.max(1, up), 7), ends + 40);
    }

    /** The star drifts from one place to the next, and all but stops while a dash is marked. */
    private double[][] wanders(double[] from, int ticks) {
        double[][] path = new double[ticks][];
        double[] to = from;
        double sx = from[0], sz = from[1], way = random.nextDouble() * 2 * Math.PI, pace = 0;
        for (int i = 0; i < ticks; i++) {
            path[i] = new double[] {sx, sz};
            int beat = i - SETTLES - 6;
            boolean marked = beat >= 0 && beat % STRIKES < LURKS;
            pace += Math.clamp((i < SETTLES - 10 || i > ends - 8 ? 0 : marked ? .05 : DRIFTS) - pace, -.02, .02);
            while (Math.hypot(to[0] - sx, to[1] - sz) < 2.5) {
                double turn = random.nextDouble() * 2 * Math.PI, far = 11 * Math.sqrt(random.nextDouble());
                to = new double[] {far * Math.sin(turn), far * Math.cos(turn)};
                if (Math.hypot(to[0] - sx, to[1] - sz) < 8) to = new double[] {sx, sz};
            }
            way += Math.clamp(between(way, Math.atan2(to[0] - sx, to[1] - sz)), -.06, .06);
            sx += pace * Math.sin(way);
            sz += pace * Math.cos(way);
        }
        return path;
    }

    private void darkens() {
        int t = at - SETTLES - 6;
        if (t >= 0 && t % STRIKES == 0 && t / STRIKES < strikes) lurks(t / STRIKES);
        if (!dashes.isEmpty()) {
            Lane his = dashes.getFirst();
            int from = impact - 4;
            if (at < from) {
                x = his.x;
                z = his.z;
                faces = his.way;
                setsOut();
            }
            glide(from, from + 9, his.x(his.reach), his.z(his.reach), his.way);
        }
        if (at == impact) for (Lane dash : dashes) rams(dash, DASH_HURTS);
        if (bites())
            for (int i = 0; i < party.size(); i++) {
                Prey prey = party.get(i);
                boolean lost = prey.up() && !shines(prey.x(), prey.z());
                dark[i] = lost ? dark[i] + 1 : Math.max(0, dark[i] - 2);
                if (dark[i] < BLIND) continue;
                dark[i] = 0;
                bitten[i] = now;
                stings(i, DARK_HURTS);
            }
        if (at != ends) return;
        // The light catches him if anybody has kept it alive.
        if (party.stream().anyMatch(prey -> prey.up() && shines(prey.x(), prey.z()))) {
            double[] star = shine(0);
            double[] at = free(star[0], star[1]);
            x = at[0];
            z = at[1];
            tire();
            return;
        }
        strike((px, pz) -> true, SNUFF_HURTS, false, x, z);
        heals(.03);
        length = at + 20;
        back = at + 18;
    }

    /** Eyes light up in the dark, and where they look he will dash through the light. */
    private void lurks(int which) {
        double[] star = shine(LURKS);
        boolean last = which == strikes - 1;
        int many = !awakened ? 1 : last ? 3 : 1 + which % 2;
        double turn = random.nextDouble() * 2 * Math.PI;
        dashes.clear();
        caught.clear();
        for (int i = 0; i < many; i++) {
            double way = turn + (many == 3 ? i * Math.PI / 3 : i * (Math.PI / 2 + .3 * (random.nextDouble() - .5)));
            double off = last ? 0 : (random.nextBoolean() ? 1 : -1) * 1.3 * random.nextDouble();
            double cx = star[0] + off * Math.cos(way), cz = star[1] - off * Math.sin(way);
            dashes.add(new Lane(cx - SEEN * Math.sin(way), cz - SEEN * Math.cos(way), way, 2 * SEEN, last ? 1 : DASH));
        }
        impact = at + LURKS;
        List<Lane> all = List.copyOf(dashes);
        marks.add(new Mark(
                (px, pz) -> RUINS.inside(px, pz) && all.stream().anyMatch(dash -> dash.covers(px, pz)),
                (px, pz) -> all.stream()
                        .filter(dash -> dash.covers(px, pz))
                        .mapToDouble(dash -> dash.along(px, pz))
                        .min()
                        .orElse(0),
                now,
                now + LURKS));
    }

    // ---------------------------------------------------------------- three braziers

    /** Ticks: he is nothing but a shadow and the flame burns in the middle, and time is up. */
    static final int GUARDS = 40, TIME = GUARDS + 640;
    /** How near one comes to a flame to take it, and to a brazier to light it. */
    static final double TAKES = 1.7, LIGHTS = 2.9;
    /** How far around the flame in the middle and around a brazier that burns the shadow does not dare to come. */
    static final double CAMPFIRE = 3.4, HALO = 5;
    /** How fast the shadow goes, and how near it has to come to put out a flame. */
    static final double PROWLS = .15, TOUCHES = 1.4;
    /** Ticks: from one leap of the shadow to the next, and for how long each is marked. */
    private static final int LEAPS = 78;

    static final int CROUCHES = 27, POUNCES = 7;

    final List<Hearth> hearths = new ArrayList<>();
    /** Who carries a flame. */
    final boolean[] bears = new boolean[8];
    /** The way of a leap of the shadow, or null. */
    Lane lane;
    /** The tick in which the shadow may move again, and the one in which it may leap. */
    private int rested, leaps;
    /** The ticks in which it touched somebody last. */
    private final int[] touched = new int[8];

    int lit() {
        return (int) hearths.stream().filter(Hearth::burns).count();
    }

    /** Whether the shadow leaps in this act at the moment, and since when. */
    int crouches() {
        return lane == null ? -1 : at - impact + CROUCHES;
    }

    private void prowls() {
        if (at < GUARDS) {
            // The light drives it out of the middle.
            if (at == GUARDS - 12) setsOut();
            double way = Math.atan2(x, z);
            glide(GUARDS - 12, GUARDS, 11 * Math.sin(way), 11 * Math.cos(way), way);
            rested = now;
            leaps = now + 60;
            return;
        }
        if (at >= TIME) {
            doom();
            return;
        }
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up()) bears[i] = false;
            else if (bears[i]) brings(i, prey);
            else if (now > touched[i] + 14) bears[i] = takes(prey);
        }
        if (lit() == hearths.size()) {
            shown(act());
            double[] to = free(x, z);
            x = to[0];
            z = to[1];
            stun(124, 1.6);
            return;
        }
        if (lane != null) leaps();
        else hunts();
    }

    private void brings(int who, Prey prey) {
        for (Hearth hearth : hearths)
            if (!hearth.burns() && Math.hypot(prey.x() - hearth.x, prey.z() - hearth.z) <= LIGHTS) {
                hearth.lit = now;
                bears[who] = false;
                return;
            }
    }

    /** From the middle, or from a brazier that burns already. */
    private boolean takes(Prey prey) {
        if (Math.hypot(prey.x(), prey.z()) <= TAKES) return true;
        return hearths.stream()
                .anyMatch(hearth -> hearth.burns()
                        && now > hearth.lit + 10
                        && Math.hypot(prey.x() - hearth.x, prey.z() - hearth.z) <= LIGHTS);
    }

    /** After whoever carries a flame and is nearest. When nobody does, or only where it is bright, it goes about. */
    private void hunts() {
        int nearest = -1;
        for (int i = 0; i < party.size(); i++)
            if (party.get(i).up()
                    && bears[i]
                    && !bright(party.get(i))
                    && (nearest < 0 || far(party.get(i)) < far(party.get(nearest)))) nearest = i;
        if (now < rested) return;
        if (nearest < 0) {
            double far = Math.hypot(x, z), way = Math.atan2(x, z) + Math.PI / 2 + Math.clamp((far - 10) / 4, -1.2, 1.2);
            goes(way);
            turns(way(prey()), .1);
            return;
        }
        Prey prey = party.get(nearest);
        double way = way(prey);
        turns(way, .16);
        goes(way);
        if (far(prey) <= TOUCHES) snuffs(nearest, TOUCH_HURTS);
        else if (now >= leaps && far(prey) < 13 && far(prey) > 3) {
            double reach = Math.min(far(prey) + 3.5, room(x, z, Math.sin(way), Math.cos(way), .4));
            for (double[] glow : glows()) reach = Math.min(reach, before(way, glow));
            if (reach < 3) return;
            lane = new Lane(x, z, way, reach, 1.4);
            impact = at + CROUCHES;
            caught.clear();
            setsOut();
            Lane marked = lane;
            marks.add(new Mark(
                    (px, pz) -> RUINS.inside(px, pz) && marked.covers(px, pz), marked::along, now, now + CROUCHES));
        }
    }

    private void leaps() {
        faces = lane.way;
        glide(impact - 3, impact - 3 + POUNCES, lane.x(lane.reach), lane.z(lane.reach), lane.way);
        if (at == impact)
            for (int i = 0; i < party.size(); i++)
                if (party.get(i).up()
                        && lane.covers(party.get(i).x(), party.get(i).z())) snuffs(i, LUNGE_HURTS);
        if (at < impact - 3 + POUNCES) return;
        lane = null;
        impact = NEVER;
        rested = now + 16;
        leaps = now + LEAPS;
    }

    /** The shadow has them: their flame goes out. */
    private void snuffs(int who, int damage) {
        if (now < touched[who] + 20) return;
        touched[who] = now;
        bears[who] = false;
        rested = Math.max(rested, now + 26);
        hit(who, damage, false, x, z);
    }

    /** Where it is too bright for the shadow: x, z and how far around. */
    private List<double[]> glows() {
        List<double[]> glows = new ArrayList<>();
        glows.add(new double[] {0, 0, CAMPFIRE});
        for (Hearth hearth : hearths) if (hearth.burns()) glows.add(new double[] {hearth.x, hearth.z, HALO});
        return glows;
    }

    /** Whether somebody stands where the shadow cannot see them for all the light. */
    private boolean bright(Prey prey) {
        return glows().stream().anyMatch(glow -> Math.hypot(prey.x() - glow[0], prey.z() - glow[1]) < glow[2]);
    }

    /** How far it can go one way until a light stops it. */
    private double before(double way, double[] glow) {
        double dx = glow[0] - x, dz = glow[1] - z;
        double along = dx * Math.sin(way) + dz * Math.cos(way), aside = dx * Math.cos(way) - dz * Math.sin(way);
        if (along <= 0 || Math.abs(aside) >= glow[2]) return NEVER;
        return along - Math.sqrt(glow[2] * glow[2] - aside * aside);
    }

    /** One step, round whatever shines. */
    private void goes(double way) {
        moves(around(way), PROWLS, PROWLS);
        for (double[] glow : glows()) {
            double dx = x - glow[0], dz = z - glow[1], far = Math.hypot(dx, dz);
            if (far >= glow[2] || far < .01) continue;
            // Along the rim, towards where it wanted to go.
            double side = Math.signum(dz * Math.sin(way) - dx * Math.cos(way));
            double turned = Math.atan2(dx, dz) + side * PROWLS / glow[2];
            x = glow[0] + glow[2] * Math.sin(turned);
            z = glow[1] + glow[2] * Math.cos(turned);
        }
    }

    /** Nobody has lit them all. */
    private void doom() {
        if (at == TIME) {
            impact = at + 34;
            lane = null;
            marks.clear();
            marks.add(new Mark(RUINS::inside, (px, pz) -> Math.hypot(px - x, pz - z), now, now + 34));
        }
        if (at != impact) return;
        strike((px, pz) -> true, DOOM_HURTS, false, x, z);
        heals(.06);
        back = at + 16;
        length = at + 18;
    }

    /** The tick of his rage in which he shows his other two faces. */
    static final int BURST = 34;

    // ---------------------------------------------------------------- the eye of the night

    /** How high over the floor the eye is, how far from the middle, and how far to a side it moves. */
    static final double HIGH = 19.5, AWAY = 34, WANDERS = .62;
    /** How many times it looks at somebody, and how many times it has to be blinded. */
    static final int GLANCES = 5, BLINDS = 3;
    /** Ticks: he has flown up into it, the pillars are there, and the eye looks down for the first time. */
    static final int CLIMBS = 26, LANDS = 52, LOOKS = 58;
    /** Ticks of a look: the eye opens, its ray gets hot, and it closes again when it has found nobody. */
    static final int OPENS = 12, HEATS = OPENS + 20, TIRES = HEATS + 96;
    /** Ticks: a pillar holds the ray until it splits, it bursts, and the eye stays shut. */
    static final int HOLDS = 12, CRACKS = 27, BLINKS = 24;
    /** How thick and how tall a pillar is, how far around it everything is hit when it bursts, and how wide the ray is. */
    static final double COLUMN = 1.8, TALL = 6.5, SHARDS = 4.4, RAY = 1.3;
    /** How fast the ray goes over the floor, near somebody and far from them. */
    private static final double SWEEPS = .165, SWINGS = .42;

    final List<Column> columns = new ArrayList<>();
    /** Which time the eye looks, how many pillars it has split, and from which side it looks: 0 is the north. */
    int look, blinded;

    double gaze;
    /** Where the ray meets the floor, or would if nothing were in its way, and what is in its way, or null. */
    double aimX, aimZ;

    Column held;
    /** The tick of the act in which this look began. */
    private int looked;

    private int holding;
    private final int[] burnt = new int[8];

    double eyeX() {
        return AWAY * Math.sin(gaze);
    }

    double eyeZ() {
        return -AWAY * Math.cos(gaze);
    }

    /** Ticks since the eye began to open; negative while it is shut. */
    int since() {
        return act() == Act.EYE && look >= 0 && !stares() ? at - looked : -1;
    }

    /** Whether the ray burns what it touches. */
    boolean hot() {
        return since() >= HEATS && since() < TIRES;
    }

    /** Whether the eye has had enough and burns everything. */
    boolean stares() {
        return act() == Act.EYE && look >= GLANCES;
    }

    /** Whether a pillar keeps the ray from a spot on the floor. */
    boolean shades(Column column, double px, double pz) {
        // Only the lowest part of the ray is not over the top of the pillar.
        double dx = (eyeX() - px) * TALL / HIGH, dz = (eyeZ() - pz) * TALL / HIGH;
        double k = Math.clamp(((column.x - px) * dx + (column.z - pz) * dz) / (dx * dx + dz * dz), 0, 1);
        return Math.hypot(px + k * dx - column.x, pz + k * dz - column.z) <= COLUMN;
    }

    /** Whether any pillar at all does. */
    private boolean shaded(double px, double pz) {
        return columns.stream().anyMatch(column -> column.stands(now) && shades(column, px, pz));
    }

    private void stares(int at) {
        if (at == 4) {
            double first = random.nextDouble() * 2 * Math.PI;
            for (int i = 0; i < 5; i++) {
                double way = first + i * 2 * Math.PI / 5, far = 8.6 + 1.2 * random.nextDouble();
                Column column = new Column(far * Math.sin(way), far * Math.cos(way), now + LANDS - at);
                columns.add(column);
                circle(column.x, column.z, 2.5, LANDS - at);
            }
        }
        glide(4, CLIMBS, 0, -12, Math.PI);
        if (at == LANDS)
            for (Column column : columns)
                strike(
                        (px, pz) -> Math.hypot(px - column.x, pz - column.z) <= 2.5,
                        BURST_HURTS,
                        true,
                        column.x,
                        column.z);
        if (at == LOOKS) looks();
        if (stares()) {
            if (at != impact) return;
            strike((px, pz) -> true, STARE_HURTS, false, eyeX(), eyeZ());
            heals(.03);
            back = at + 18;
            length = at + 20;
            return;
        }
        if (at < LOOKS) return;
        if (at == impact) {
            bursts();
            return;
        }
        if (impact != NEVER) return;
        int since = since();
        if (since < OPENS) return;
        sweeps(since);
        if (since >= TIRES) looks();
    }

    /** The eye opens somewhere else and looks at the next one. */
    private void looks() {
        look++;
        looked = at + (look == 0 ? 0 : BLINKS);
        impact = NEVER;
        held = null;
        holding = 0;
        if (look >= GLANCES) {
            impact = at + 34;
            marks.add(new Mark(RUINS::inside, (px, pz) -> Math.hypot(px - eyeX(), pz - eyeZ()), now, now + 34));
            return;
        }
        double last = gaze;
        while (look > 0 && gaze == last) gaze = (random.nextInt(3) - 1) * WANDERS;
        if (look == 0) gaze = 0;
        focus();
        Prey prey = prey();
        double way = Math.atan2(eyeX() - prey.x(), eyeZ() - prey.z());
        aimX = prey.x() + 11 * Math.sin(way);
        aimZ = prey.z() + 11 * Math.cos(way);
    }

    /** The ray creeps after somebody until a pillar is in its way for long enough. */
    private void sweeps(int since) {
        Prey prey = prey();
        double dx = prey.x() - aimX, dz = prey.z() - aimZ, far = Math.hypot(dx, dz);
        double pace = Math.min(far, far > 6 ? SWINGS : since < HEATS ? 0 : SWEEPS);
        if (far > 1e-6) {
            aimX += dx / far * pace;
            aimZ += dz / far * pace;
        }
        Column before = held;
        held = null;
        for (Column column : columns)
            if (column.stands(now) && shades(column, aimX, aimZ) && (held == null || column == before)) held = column;
        if (since < HEATS) return;
        // Only a pillar behind which somebody hides makes the eye angry: past the others the ray just slides.
        boolean hides = held != null && held == before && shades(held, prey.x(), prey.z());
        holding = hides ? holding + 1 : 0;
        if (held != null) {
            if (holding < HOLDS) return;
            held.split = now;
            held.bursts = now + CRACKS;
            impact = at + CRACKS;
            circle(held.x, held.z, SHARDS, CRACKS);
            return;
        }
        for (int i = 0; i < party.size(); i++) {
            Prey other = party.get(i);
            if (!other.up() || now < burnt[i] || Math.hypot(other.x() - aimX, other.z() - aimZ) > RAY) continue;
            // The ray may have slid past the pillar, but whoever is behind it still is.
            if (shaded(other.x(), other.z())) continue;
            burnt[i] = now + 10;
            stings(i, RAY_HURTS);
        }
    }

    /** The pillar flies apart, and the light of it dazzles the eye. */
    private void bursts() {
        Column column = held;
        strike((px, pz) -> Math.hypot(px - column.x, pz - column.z) <= SHARDS, BURST_HURTS, true, column.x, column.z);
        if (++blinded < BLINDS) {
            looks();
            return;
        }
        x = 0;
        z = -5;
        faces = 0;
        tire();
    }

    @Override
    int hurts(Fall fall) {
        return 0;
    }
}
