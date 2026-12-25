package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.CAVERN;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;

/**
 * The fight with the guardian of the geode in his cavern, {@link Lair#CAVERN}. He is a fortress that lives. Shut he is a
 * boulder that rolls about and bounces off the walls, and nothing hurts him. Open he shoots beams of light, and then his
 * heart lies bare.
 *
 * <p>Between his blows he has three great feats: a beam that goes from crystal to crystal until the whole cavern is a
 * labyrinth of light, a shell that only bursts when three crystals are smashed in the order in which they sing, and a
 * cave-in after which only what has come down from the ceiling gives shelter from his cannon.
 *
 * <p>{@link CitadelStage} shows it and {@link CitadelMotion} moves him.
 */
final class CitadelFight extends FootFight<CitadelFight.Act> {
    /** What he is doing. */
    enum Act implements Step {
        ENTER,
        WATCH,
        ROLL,
        EYE,
        VOLLEY,
        STARS,
        CROSS,
        MAZE("labirynt"),
        GEODE("geoda"),
        COLLAPSE("zawal"),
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
     * A straight stretch of the way the boulder rolls, from one wall to the next.
     *
     * @param before how many blocks he has rolled when he gets to its beginning
     */
    record Leg(double x, double z, double way, double reach, double before) {
        double x(double along) {
            return x + along * Math.sin(way);
        }

        double z(double along) {
            return z + along * Math.cos(way);
        }

        double along(double px, double pz) {
            return (px - x) * Math.sin(way) + (pz - z) * Math.cos(way);
        }

        double aside(double px, double pz) {
            return (px - x) * Math.cos(way) - (pz - z) * Math.sin(way);
        }

        /** Whether the boulder rolls over this spot. */
        boolean covers(double px, double pz) {
            double k = Math.clamp(along(px, pz), 0, reach);
            return Math.hypot(px - x(k), pz - z(k)) <= BALL;
        }
    }

    /**
     * A crystal that shoots up out of the floor and bursts into beams, which go off it to all sides like a star.
     *
     * @param warns the tick from which one sees where they will go
     */
    record Star(double x, double z, double turn, int beams, int born, int warns, int hit) {
        boolean covers(double px, double pz) {
            double dx = px - x, dz = pz - z;
            for (int i = 0; i < beams; i++) {
                double way = turn + i * 2 * Math.PI / beams, along = dx * Math.sin(way) + dz * Math.cos(way);
                if (along >= 0 && along <= SHINES && Math.abs(dx * Math.cos(way) - dz * Math.sin(way)) <= RAY)
                    return true;
            }
            return false;
        }
    }

    /** The way of a beam from one crystal of the wall to another. */
    record Chord(int from, int to) {
        double x(double k) {
            return prismX(from) + (prismX(to) - prismX(from)) * k;
        }

        double z(double k) {
            return prismZ(from) + (prismZ(to) - prismZ(from)) * k;
        }

        /** How far from it a spot is. */
        double away(double px, double pz) {
            double dx = x(1) - x(0), dz = z(1) - z(0);
            double k = Math.clamp(((px - x(0)) * dx + (pz - z(0)) * dz) / (dx * dx + dz * dz), 0, 1);
            return Math.hypot(px - x(k), pz - z(k));
        }

        private boolean same(Chord other) {
            return from == other.from && to == other.to || from == other.to && to == other.from;
        }
    }

    /** One of the three crystals that sing while he is shut. */
    static final class Crystal {
        final double x, z;
        /** 0 for the large one with the deep voice, 2 for the small one with the high voice. */
        final int voice;

        private double health = 1;
        /** The ticks in which somebody has hit it last, and in which it was smashed or -1. */
        int struck = -NEVER, broke = -1;

        Crystal(double x, double z, int voice) {
            this.x = x;
            this.z = z;
            this.voice = voice;
        }

        boolean whole() {
            return broke < 0;
        }
    }

    /** A spike that has come down from the ceiling and stuck in the floor. */
    static final class Spike {
        final double x, z;
        final int fell;
        /** The tick in which his cannon has broken it, or -1. */
        int broke = -1;

        Spike(double x, double z, int fell) {
            this.x = x;
            this.z = z;
            this.fell = fell;
        }

        boolean stands() {
            return broke < 0;
        }

        /** How far from the middle of the cavern it is, on the way from there to a spot. */
        private double along(double way) {
            return x * Math.sin(way) + z * Math.cos(way);
        }

        /** Whether it stops a beam that is shot from the middle of the cavern one way. */
        private boolean stops(double way) {
            return stands() && along(way) > 0 && Math.abs(x * Math.cos(way) - z * Math.sin(way)) <= SPIKE;
        }
    }

    private static final int ROLL_HURTS = 22, EYE_HURTS = 16, RAY_HURTS = 16, FIST_HURTS = 18, STAR_HURTS = 18;
    private static final int CROSS_HURTS = 14, MAZE_HURTS = 26, SINGES = 10, CRASH_HURTS = 22, RING_HURTS = 12;
    private static final int SHOT_HURTS = 16, WRONG_HURTS = 14, DOOM_HURTS = 40, SPIKE_HURTS = 20, CANNON_HURTS = 34;

    /** How far the boulder reaches around its middle; open he keeps a little farther from the wall. */
    static final double BALL = 2.9;

    private static final double SHY = 3.5;
    /** Where the boulder lies when the party comes in. */
    static final double WAITS = -6;
    /** Ticks: the entrance, when the boulder cracks, when it bursts open, and when he is up in the air. */
    static final int ENTRANCE = 116, CRACKS = 24, UNFOLDS = 46, RISES = 78;

    /** How much of a blow his walls let through as long as they turn round him. */
    static final double WALLS = .75;

    /** The tick of the act in which he has to cool down. */
    private int weary;
    /** What he does next between his feats. */
    private final List<Act> upcoming = new ArrayList<>();
    /** Which way round something turns: 1 or -1. */
    int spins = 1;

    /**
     * @param threshold the share of health at which the second phase begins
     * @param awakened the fight goes on in the second phase
     */
    CitadelFight(RandomGenerator random, double threshold, boolean awakened) {
        super(CAVERN, random, awakened, Act.ENTER, Act.WATCH, Act.STUN, ENTRANCE, SHY, List.of(), 0, WAITS);
        weary = NEVER;
        if (!awakened) {
            gate(threshold + (1 - threshold) * .6, Act.MAZE);
            gate(threshold, Act.GEODE);
        }
        gate(threshold * .64, Act.COLLAPSE);
        gate(threshold * .28, Act.MAZE);
    }

    // ---------------------------------------------------------------- what the others ask

    @Override
    double share(Part part) {
        if (immune() || shut()) return 0;
        if (act() == Act.STUN) return dazed;
        if (tired()) return 1.5;
        if (sticks()) return part == Part.HEAD ? 1 : 1.5;
        return opens() ? 1 : WALLS;
    }

    /** Whether he is a boulder now, on which every blow glances off. */
    boolean shut() {
        return act() == Act.ROLL && at >= SHUTS && at < weary;
    }

    /** Whether his walls stand open because he shoots. */
    boolean opens() {
        return switch (act()) {
            case EYE, VOLLEY, CROSS -> at >= AIMS;
            case STARS -> at >= impact;
            default -> false;
        };
    }

    /** The tick of the act from which he lies open to cool down, or {@link #NEVER} as long as that is not sure. */
    int weary() {
        return weary;
    }

    /** Whether he has to cool down now and lies open. */
    boolean tired() {
        return at >= weary && at < weary + open;
    }

    /** Whether his fists are stuck in the floor. */
    boolean sticks() {
        return act() == Act.STARS && stuck(impact + 2);
    }

    @Override
    boolean immune() {
        return act() == Act.RAGE || super.immune();
    }

    @Override
    boolean steady() {
        return act() == Act.EYE || act() == Act.CROSS || super.steady();
    }

    @Override
    boolean leaping() {
        return beams() > 0 || super.leaping();
    }

    @Override
    boolean threatens(double px, double pz) {
        if (super.threatens(px, pz)) return true;
        return switch (act()) {
            case EYE, CROSS -> beams() > 0 && lashes(points(at), points(at + 6), px, pz);
            case MAZE -> burns(px, pz);
            case COLLAPSE -> at >= charges && at < impact && shot(px, pz);
            default -> false;
        };
    }

    @Override
    String hint() {
        return switch (act()) {
            case ROLL -> tired() ? "ZAKRĘCIŁO MU SIĘ W GŁOWIE • bij" : null;
            case EYE -> tired() ? "OKO PRZYGASŁO • bij" : at < AIMS ? null : "PROMIEŃ PRZY ZIEMI • przeskocz go";
            case VOLLEY -> tired() ? "DZIAŁA STYGNĄ • bij" : null;
            case STARS -> sticks() ? "PIĘŚCI UTKNĘŁY • bij" : null;
            case CROSS -> tired() ? "PRZEGRZANY • bij" : at < THERE ? null : "KRZYŻ PROMIENI • przeskakuj je";
            case MAZE ->
                round >= rounds || at < LIGHTS
                        ? null
                        : "LABIRYNT PROMIENI • stań między pasami " + (round + 1) + "/" + rounds;
            case GEODE ->
                song == null || at >= time
                        ? null
                        : sung == 0 && now < sings + SONG
                                ? "GEODA • słuchaj, w jakiej kolejności grają kryształy"
                                : "GEODA • rozbij je w tej kolejności, w jakiej grały " + sung + "/" + VOICES;
            case COLLAPSE ->
                at < BREAKS || round >= rounds
                        ? null
                        : at < charges ? "ZAWAŁ • uważaj na głowę" : "DZIAŁO • schowaj się za kolcem";
            case STUN -> dazed > 1.4 ? "PĘKNIĘTY • bij" : null;
            default -> null;
        };
    }

    @Override
    double clock() {
        return act() == Act.GEODE && song != null ? Math.clamp((time - at) / (double) TIME, 0, 1) : -1;
    }

    // ---------------------------------------------------------------- the clock

    @Override
    void play() {
        switch (act()) {
            case WATCH -> circles(7.5, awakened ? .17 : .13);
            case ROLL -> rolls();
            case EYE -> looks();
            case VOLLEY -> salvos(awakened ? 5 : 3);
            case STARS -> stars();
            case CROSS -> crosses();
            case MAZE -> mazes();
            case GEODE -> sings();
            case COLLAPSE -> collapses();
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
        legs.clear();
        stars.clear();
        path = burning = List.of();
        crystals.clear();
        song = null;
        spoilt = null;
        shots.clear();
        spikes.clear();
    }

    @Override
    Act after(Act feat) {
        return feat == Act.GEODE && !awakened ? Act.RAGE : null;
    }

    @Override
    boolean repeats(Act feat) {
        return feat != Act.GEODE;
    }

    @Override
    int between() {
        return 1;
    }

    @Override
    int rests() {
        return turn == 0 ? 8 : awakened ? 16 : 24;
    }

    /** He opens each phase with what reaches everybody; what follows comes in another order in every fight. */
    @Override
    Act choose() {
        turn++;
        if (upcoming.isEmpty()) {
            upcoming.addAll(List.of(Act.EYE, Act.VOLLEY, Act.STARS));
            if (awakened) upcoming.add(Act.ROLL);
            Collections.shuffle(upcoming, random);
            upcoming.addFirst(awakened ? Act.CROSS : Act.ROLL);
        }
        return upcoming.removeFirst();
    }

    @Override
    void start(Act what) {
        setsOut();
        impact = weary = NEVER;
        length = 1000;
        round = 0;
        switch (what) {
            case ROLL -> {
                leaves = awakened ? 36 : 44;
                plans(awakened ? 2 : 1);
            }
            case EYE -> spins = random.nextBoolean() ? 1 : -1;
            case VOLLEY -> first = random.nextInt(2);
            case STARS -> impact = awakened ? 24 : 28;
            case MAZE -> {
                rounds = awakened ? 4 : 3;
                began = LIGHTS;
                blazes = -NEVER;
            }
            case COLLAPSE -> {
                rounds = 3;
                charges = NEVER;
            }
            case GEODE -> sung = 0;
            case RAGE -> length = 66;
            default -> {}
        }
    }

    @Override
    int hurts(Fall fall) {
        return SPIKE_HURTS;
    }

    /** He has done all of a common blow and lies open until he has cooled down. */
    private void cools(int from, int calm, int angry) {
        weary = from;
        open = awakened ? angry : calm;
        length = weary + open + 10;
    }

    // ---------------------------------------------------------------- he rolls

    /** Ticks: his walls close round him. */
    static final int SHUTS = 12;
    /** From so many blocks before he comes to rest he gets slower. */
    private static final double SLOWS = 5;

    /** The tick of the act in which he sets out. */
    int leaves;
    /** All of his way, and which stretch of it he is on. */
    final List<Leg> legs = new ArrayList<>();

    int leg;

    /** How far he rolls in a tick. */
    private double fast() {
        return awakened ? .95 : .8;
    }

    /** How far he has rolled so many ticks after he has set out. */
    double rolled(double t) {
        double all = legs.getLast().before + legs.getLast().reach, until = (all - SLOWS) / fast();
        if (t <= until) return fast() * Math.max(0, t);
        double left = Math.max(0, 1 - (t - until) * fast() / (2 * SLOWS));
        return all - SLOWS * left * left;
    }

    /** After so many ticks he has rolled that far. */
    private int takes(double blocks) {
        double all = legs.getLast().before + legs.getLast().reach, slow = blocks - all + SLOWS;
        if (slow <= 0) return (int) Math.ceil(blocks / fast());
        double left = Math.sqrt(Math.max(0, 1 - slow / SLOWS));
        return (int) Math.ceil((all - SLOWS + 2 * SLOWS * (1 - left)) / fast());
    }

    /** Through whoever he looks at and off every wall like light off a mirror. Half way to the last one he comes to rest. */
    private void plans(int bounces) {
        leg = 0;
        double px = x, pz = z, way = way(prey()), before = 0;
        for (int i = 0; i <= bounces; i++) {
            double sin = Math.sin(way), cos = Math.cos(way), reach = room(px, pz, sin, cos, BALL);
            if (i == bounces) reach /= 2;
            legs.add(new Leg(px, pz, way, reach, before));
            before += reach;
            px += reach * sin;
            pz += reach * cos;
            double outX = CAVERN.wall(px + .01, pz) - CAVERN.wall(px - .01, pz);
            double outZ = CAVERN.wall(px, pz + .01) - CAVERN.wall(px, pz - .01);
            double off = 2 * (sin * outX + cos * outZ) / Math.max(1e-9, outX * outX + outZ * outZ);
            way = Math.atan2(sin - off * outX, cos - off * outZ);
        }
        for (Leg each : legs)
            marks.add(new Mark(
                    (mx, mz) -> CAVERN.inside(mx, mz) && each.covers(mx, mz),
                    each::along,
                    now,
                    now + leaves + takes(each.before + each.reach)));
    }

    private void rolls() {
        if (at <= leaves) {
            turns(legs.getFirst().way, .16);
            return;
        }
        if (at >= weary) {
            turns(way(prey()), .08);
            return;
        }
        double gone = rolled(at - leaves);
        while (leg < legs.size() - 1 && gone > legs.get(leg).before + legs.get(leg).reach) {
            leg++;
            caught.clear();
        }
        Leg on = legs.get(leg);
        x = on.x(gone - on.before);
        z = on.z(gone - on.before);
        faces = on.way;
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up() || Math.hypot(prey.x() - x, prey.z() - z) > BALL || !caught.add(i)) continue;
            double out = on.aside(prey.x(), prey.z()) < 0 ? -1 : 1, sin = Math.sin(on.way), cos = Math.cos(on.way);
            hit(new Blow(i, ROLL_HURTS, true, .8 * out * cos + .5 * sin, .5 * cos - .8 * out * sin, .4));
        }
        Leg last = legs.getLast();
        if (gone >= last.before + last.reach - 1e-6) cools(at, 58, 50);
    }

    // ---------------------------------------------------------------- beams that turn round him

    /**
     * Half the width of the beam of his eye and of each beam of the cross. They sweep over the floor, and so slowly near
     * him that only thin ones can be leapt over there.
     */
    static final double GAZE = .5, ARM = .36;
    /** How high the feet of somebody are who has leapt over one. */
    private static final double OVER = .42;
    /** Ticks until he has turned to somebody and stands still. */
    static final int AIMS = 14;
    /** How far to each side his eye looks, and the ticks between a look one way and the look back. */
    static final double ARC = Math.toRadians(105);

    private static final int BACK = 14;
    /** For how many ticks a beam has touched everybody, and until when none hurts them. */
    private final int[] grazed = new int[8], spared = new int[8];

    /** The tick of the act in which the beams begin to turn. */
    int sets() {
        return act() == Act.CROSS ? TURNS : awakened ? 36 : 44;
    }

    /** How long his eye needs from one side to the other. */
    private int sweeps() {
        return awakened ? 50 : 56;
    }

    /** How many beams go round him now; before {@link #sets} they only show where they will begin. */
    int beams() {
        return switch (act()) {
            case EYE -> at >= AIMS && at < weary - 2 ? 1 : 0;
            case CROSS -> at >= THERE && at < weary - 2 ? 4 : 0;
            default -> 0;
        };
    }

    /** Which way the first of his beams points in a tick of the act. */
    double points(double at) {
        double t = at - sets();
        if (act() == Act.CROSS) return cross + spins * TURNING * (swings(t, ONCE) - swings(t - ONCE - HALTS, AGAIN));
        double k = Math.clamp(t / sweeps(), 0, 1);
        if (awakened) k -= Math.clamp((t - sweeps() - BACK) / sweeps(), 0, 1);
        return faces + spins * ARC * (2 * k - 1);
    }

    /** Whether a beam that turns from one way to another touches a spot on its way. */
    private boolean lashes(double from, double to, double px, double pz) {
        double wide = act() == Act.EYE ? GAZE : ARM;
        double far = Math.hypot(px - x, pz - z), way = Math.atan2(px - x, pz - z);
        for (int i = 0; i < beams(); i++) {
            double off = Math.abs(between((from + to) / 2 + i * Math.PI / 2, way)) - Math.abs(to - from) / 2;
            if (off < Math.PI / 2 && far * Math.sin(Math.max(0, off)) <= wide) return true;
        }
        return false;
    }

    private void lashes(int damage) {
        if (waits() > 0) {
            Arrays.fill(grazed, 0);
            return;
        }
        double from = points(at - 1), to = points(at);
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            boolean touched = prey.up() && now >= spared[i] && prey.y() < OVER && lashes(from, to, prey.x(), prey.z());
            grazed[i] = touched ? grazed[i] + 1 : 0;
            if (grazed[i] == 0 || grazed[i] < spares(Math.hypot(prey.x() - x, prey.z() - z) * Math.abs(to - from)))
                continue;
            double way = Math.atan2(prey.x() - x, prey.z() - z), turns = Math.signum(to - from);
            hit(new Blow(i, damage, true, .7 * turns * Math.cos(way), -.7 * turns * Math.sin(way), .3));
            spared[i] = now + 24;
        }
    }

    /**
     * After how many ticks a beam hurts that moves so fast: whoever leaps a moment too late or lands a moment too early
     * gets away with it, and close to him, where it is slow, with a little more.
     */
    private int spares(double fast) {
        double passes = 2 * (act() == Act.EYE ? GAZE : ARM) / Math.max(.01, fast);
        return Math.clamp(Math.round(1 + .35 * passes), 1, 3);
    }

    /** His eye sweeps over the floor from one side to the other. */
    private void looks() {
        if (at <= AIMS) turns(way(prey()), .2);
        if (at <= sets() || at >= weary) return;
        lashes(EYE_HURTS);
        if (at == sets() + sweeps() + (awakened ? BACK + sweeps() : 0)) cools(at + 4, 54, 48);
    }

    /** Ticks: he is in the middle of the cavern, and the four beams of the cross begin to turn. */
    static final int THERE = 20;

    private static final int TURNS = 50;
    /** For how many ticks they turn one way, stand still, and turn back, and how fast. */
    private static final int ONCE = 80, HALTS = 16, AGAIN = 66;

    private static final double TURNING = .0215, EASES = 12;

    /** Which way the first beam of the cross points before it turns. */
    private double cross;

    /** For how many ticks something has turned that gets going and stops softly. */
    private static double swings(double t, double lasts) {
        double on = Math.clamp(t, 0, lasts), starts = Math.min(on, EASES), stops = Math.max(0, on - lasts + EASES);
        return on - starts + starts * starts / (2 * EASES) - stops * stops / (2 * EASES);
    }

    /** From so many ticks before it stops and until so many ticks after it has set out again the cross only creeps. */
    private static final int CREEPS = 5;

    /** Whether the cross stands still before it turns back. */
    boolean halts() {
        return act() == Act.CROSS && at >= TURNS + ONCE - CREEPS && waits() > 0;
    }

    /**
     * In how many ticks his beams go round, 0 while they do. As long as they stand still they only glimmer and hurt
     * nobody: whoever has just leapt over one does not land in it because it stops there.
     */
    int waits() {
        int t = at - sets();
        if (t <= 0) return Math.max(1, -t);
        int stops = act() == Act.CROSS ? ONCE - CREEPS : sweeps();
        int goesOn = act() == Act.CROSS ? ONCE + HALTS + CREEPS : awakened ? sweeps() + BACK : NEVER;
        return t > stops && t <= goesOn ? goesOn - t + 1 : 0;
    }

    private void crosses() {
        rounds(2, THERE, 0, 0, fromFaces);
        if (at == THERE) {
            cross = way(prey()) + Math.PI / 4;
            spins = random.nextBoolean() ? 1 : -1;
        }
        if (at <= TURNS || at >= weary) return;
        lashes(CROSS_HURTS);
        if (at == TURNS + ONCE + HALTS + AGAIN) cools(at + 4, 58, 58);
    }

    // ---------------------------------------------------------------- his shards shoot side by side

    /** How many shards he has, how wide the lane is that each of them shoots along. */
    static final int SHARDS = 6;

    static final double LANE = 2.3;
    /** Where they stand and which way they shoot. */
    double rowX, rowZ, rowWay;
    /** Whether the shards with even numbers begin or the others, and how many salvos are over. */
    private int first;

    int shot;

    /** How far to the side the lane of a shard is: whoever he looks at stands in the middle of one that shoots first. */
    double lane(int shard) {
        return (shard - 2 - first) * LANE;
    }

    /** Whether a shard is one of those that shoot next. */
    boolean loads(int shard) {
        return (shard + first + shot) % 2 == 0;
    }

    private void aims(int warn) {
        int odd = (first + shot) % 2;
        impact = at + warn;
        marks.add(new Mark(
                (px, pz) -> CAVERN.inside(px, pz) && rayed(px, pz, odd),
                (px, pz) -> (px - rowX) * Math.sin(rowWay) + (pz - rowZ) * Math.cos(rowWay),
                now,
                now + warn));
    }

    private boolean rayed(double px, double pz, int odd) {
        double dx = px - rowX, dz = pz - rowZ, sin = Math.sin(rowWay), cos = Math.cos(rowWay);
        if (dx * sin + dz * cos < 0) return false;
        for (int i = odd; i < SHARDS; i += 2) if (Math.abs(dx * cos - dz * sin - lane(i)) <= LANE / 2) return true;
        return false;
    }

    private void salvos(int all) {
        if (at < AIMS) {
            turns(way(prey()), .2);
            return;
        }
        if (at == AIMS) {
            rowX = x;
            rowZ = z;
            rowWay = faces;
            shot = 0;
            aims(awakened ? 26 : 32);
        }
        if (at != impact) return;
        int odd = (first + shot) % 2;
        for (int i = 0; i < party.size(); i++)
            if (party.get(i).up() && rayed(party.get(i).x(), party.get(i).z(), odd))
                hit(new Blow(i, RAY_HURTS, true, Math.sin(rowWay), Math.cos(rowWay), .3));
        shot++;
        if (shot < all) aims(awakened ? 18 : 24);
        else cools(at + 6, 54, 48);
    }

    // ---------------------------------------------------------------- crystals that burst into stars

    /** Where his fists come down beside him, and how far around them it hurts. */
    static final double FISTS = 4.3, AHEAD = 1.4, KNUCKLES = 2.5;
    /** Half the width of the beams of a star, and how long they are. */
    static final double RAY = .85, SHINES = 9;

    /** Ticks until he aims his fists, and how long before it bursts one sees where the beams of a star will go. */
    private static final int LIFTS = 6, LEADS = 29;

    final List<Star> stars = new ArrayList<>();

    double fistX(int side) {
        return x + side * FISTS * Math.cos(faces) + AHEAD * Math.sin(faces);
    }

    double fistZ(int side) {
        return z - side * FISTS * Math.sin(faces) + AHEAD * Math.cos(faces);
    }

    private void stars() {
        if (at < LIFTS) turns(way(prey()), .3);
        if (at == LIFTS)
            for (int side = -1; side < 2; side += 2) circle(fistX(side), fistZ(side), KNUCKLES, impact - at);
        if (at == impact) {
            strike(
                    (px, pz) -> Math.hypot(px - fistX(1), pz - fistZ(1)) <= KNUCKLES
                            || Math.hypot(px - fistX(-1), pz - fistZ(-1)) <= KNUCKLES,
                    FIST_HURTS,
                    true,
                    x,
                    z);
            sprout(awakened ? 4 : 3, awakened ? 38 : 46, awakened ? 14 : 16);
            open = stars.getLast().hit() - now - 4;
            length = at + open + 16;
        }
        for (Star star : stars) {
            if (star.warns() == now) warns(star);
            if (star.hit() == now) strike(star::covers, STAR_HURTS, true, star.x(), star.z());
        }
        stars.removeIf(star -> now > star.hit());
    }

    /** One where each of them stands and the others around them, and they burst one after another. */
    private void sprout(int many, int warn, int apart) {
        for (Prey prey : party) if (prey.up() && stars.size() < many) sprout(prey.x(), prey.z(), warn);
        for (int i = 0; i < 60 && stars.size() < many; i++) {
            Prey prey = party.get(random.nextInt(party.size()));
            double way = random.nextDouble() * 2 * Math.PI, far = 4.5 + 4.5 * random.nextDouble();
            double px = prey.x() + far * Math.sin(way), pz = prey.z() + far * Math.cos(way);
            boolean near = stars.stream().anyMatch(star -> Math.hypot(star.x() - px, star.z() - pz) < 4.4);
            if (near || CAVERN.edge(px, pz) > -1.5 || Math.hypot(px - x, pz - z) < 3.4) continue;
            sprout(px, pz, warn + stars.size() * apart);
        }
    }

    private void sprout(double px, double pz, int warn) {
        // Not all of them at once, or there would be nothing but red. Whoever stands in one has to know that at once.
        int warns = stars.size() < party.size() ? 0 : Math.max(0, warn - LEADS);
        stars.add(new Star(px, pz, random.nextDouble() * Math.PI, awakened ? 6 : 4, now, now + warns, now + warn));
    }

    private void warns(Star star) {
        marks.add(new Mark(
                (mx, mz) -> CAVERN.inside(mx, mz) && star.covers(mx, mz),
                (mx, mz) -> Math.hypot(mx - star.x(), mz - star.z()),
                now,
                star.hit()));
    }

    // ---------------------------------------------------------------- the labyrinth of light

    /** The crystals in the wall that throw a beam on, and how far from the middle they are. */
    static final int PRISMS = 12;

    static final double RIM = 21.4;
    /** Half the width of such a beam when it strikes, and of what is left of it while it burns on. */
    static final double BEAM = .95, GLOWS = .7;
    /** Ticks: he hangs under the ceiling and the crystals are lit; and until he has come down again at the end. */
    static final int LIGHTS = 38, FALLS = 32;
    /** How far around him the floor breaks when he comes down. */
    static final double CRASH = 5.5;
    /** For how many ticks the beams burn on once they have struck. */
    static final int BLAZES = 22;

    /** Which one of so many rounds of a feat it is. */
    int round, rounds;
    /** The tick of the act in which the way of the beam begins to show, and that until which the last one burns. */
    int began, blazes;
    /** The way it will take, and the one it burns along now. */
    List<Chord> path = List.of(), burning = List.of();

    /** All stretches there may be: from each crystal to every other one but its neighbours. */
    private static final List<Chord> CHORDS = new ArrayList<>();

    static {
        for (int from = 0; from < PRISMS; from++)
            for (int apart = 2; apart < PRISMS - 1; apart++) CHORDS.add(new Chord(from, (from + apart) % PRISMS));
    }

    static double prismX(int i) {
        return RIM * Math.sin((i + .5) * 2 * Math.PI / PRISMS);
    }

    static double prismZ(int i) {
        return RIM * Math.cos((i + .5) * 2 * Math.PI / PRISMS);
    }

    /** Ticks from one crystal to the next while the way is shown. */
    int runs() {
        return awakened ? 5 : 6;
    }

    /** Ticks from when all of it is shown until the beam strikes. */
    private int announced() {
        return awakened ? 18 : 22;
    }

    /** How many stretches of the way are to be seen by now. */
    int traced() {
        return Math.clamp((at - began) / runs() + 1, 0, path.size());
    }

    private boolean burns(double px, double pz) {
        return at < blazes && burning.stream().anyMatch(chord -> chord.away(px, pz) <= GLOWS);
    }

    private void mazes() {
        rounds(2, THERE, 0, 0, fromFaces);
        if (at < blazes) singes();
        if (at == impact) {
            if (round < rounds) strikes();
            else crashes();
            return;
        }
        if (at < began) return;
        if (at == began) path = weaves(3 + round + (awakened ? 1 : 0));
        int next = at - began;
        if (next % runs() != 0 || next / runs() >= path.size()) return;
        Chord chord = path.get(next / runs());
        int hit = began + path.size() * runs() + announced();
        impact = hit;
        marks.add(new Mark(
                (px, pz) -> CAVERN.inside(px, pz) && chord.away(px, pz) <= BEAM,
                (px, pz) -> Math.hypot(px - chord.x(0), pz - chord.z(0)),
                now,
                now + hit - at));
    }

    /** The beam goes all the way at once. */
    private void strikes() {
        burning = path;
        path = List.of();
        blazes = at + BLAZES;
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up() || burning.stream().noneMatch(chord -> chord.away(prey.x(), prey.z()) <= BEAM)) continue;
            hit(new Blow(i, MAZE_HURTS, false, 0, 0, .3));
            spared[i] = now + 16;
        }
        round++;
        if (round < rounds) {
            began = at + (awakened ? 12 : BLAZES);
            return;
        }
        began = NEVER;
        impact = at + FALLS;
        circle(0, 0, CRASH, FALLS);
    }

    /** What is left of the beams burns whoever walks into them. */
    private void singes() {
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up() || now < spared[i] || !burns(prey.x(), prey.z())) continue;
            hit(new Blow(i, SINGES, false, 0, 0, 0));
            spared[i] = now + 14;
        }
    }

    private void crashes() {
        strike((px, pz) -> Math.hypot(px, pz) <= CRASH, CRASH_HURTS, false, 0, 0);
        rings.add(new Ring(0, 0, .36, now, now + 58, RING_HURTS));
        tire();
    }

    /** A way for the beam that goes through where they stand and leaves everybody a spot they can walk to. */
    private List<Chord> weaves(int many) {
        // Nobody knows where to go before all of the way is to be seen.
        double reach = .21 * (announced() + runs() - 8);
        List<Chord> best = List.of();
        double most = -1;
        for (int i = 0; i < 120; i++) {
            List<Chord> way = weave(many);
            double good = 0, all = 0;
            for (Prey prey : party) {
                if (!prey.up()) continue;
                all += 4;
                if (way.stream().anyMatch(chord -> chord.away(prey.x(), prey.z()) <= BEAM)) good++;
                if (escapes(way, prey, reach)) good += 3;
            }
            if (good > most) {
                best = way;
                most = good;
            }
            if (good >= all) break;
        }
        return best;
    }

    /** Any way from crystal to crystal that leads through everybody first, if that can be. */
    private List<Chord> weave(int many) {
        List<Chord> way = new ArrayList<>();
        for (Prey prey : party) {
            List<Chord> through = CHORDS.stream()
                    .filter(chord -> prey.up() && chord.away(prey.x(), prey.z()) <= .6 * BEAM)
                    .toList();
            if (through.isEmpty()) continue;
            Chord next = through.get(random.nextInt(through.size()));
            if (!way.isEmpty()) goes(way, new Chord(way.getLast().to, next.from));
            if (way.isEmpty() || way.getLast().to == next.from) goes(way, next);
        }
        for (int i = 0; i < 200 && way.size() < many; i++)
            goes(way, new Chord(way.isEmpty() ? i % PRISMS : way.getLast().to, random.nextInt(PRISMS)));
        return way;
    }

    /** The way goes on, though never along the wall and never twice between the same two. */
    private static void goes(List<Chord> way, Chord next) {
        if (CHORDS.contains(next) && way.stream().noneMatch(next::same)) way.add(next);
    }

    /** Whether somebody can walk to where none of these beams will be. */
    private static boolean escapes(List<Chord> way, Prey prey, double reach) {
        for (double far = 0; far <= reach; far += .8)
            for (int i = 0; i < (far == 0 ? 1 : 16); i++) {
                double px = prey.x() + far * Math.sin(i * Math.PI / 8), pz = prey.z() + far * Math.cos(i * Math.PI / 8);
                if (CAVERN.edge(px, pz) < -.8 && way.stream().allMatch(chord -> chord.away(px, pz) > BEAM + .5))
                    return true;
            }
        return false;
    }

    // ---------------------------------------------------------------- the shell and the song of the crystals

    static final int VOICES = 3;
    /** Ticks: the crystals come out of the floor, they begin to sing, from one note to the next, and one whole song. */
    static final int GROWS = 28, SINGS = 50, NOTE = 15, SONG = VOICES * NOTE + 12;

    private static final int PAUSE = 22, TIME = 520;
    /** From one shot out of the slits of the shell to the next, and how long one is announced. */
    private static final int PULSE = 60, WARNS = 28;
    /** Half the width of such a shot. */
    static final double SLIT = 1;

    final List<Crystal> crystals = new ArrayList<>();
    /** The order in which they sing, or null as long as they do not. */
    private int[] song;
    /** How many have been smashed in the right order, and the tick of the fight in which the song began last. */
    int sung, sings;
    /** The tick of the act in which it is too late. */
    int time;
    /** Which ways he shoots next, or has just shot. */
    final List<Double> shots = new ArrayList<>();

    /** The crystal that sings now, or null. */
    Crystal sounds() {
        if (song == null || sung > 0 || now < sings) return null;
        int t = (now - sings) % (SONG + PAUSE);
        return t / NOTE < VOICES ? crystals.get(song[t / NOTE]) : null;
    }

    /** Ticks since the crystal that sings now began to. */
    int sounding() {
        return (now - sings) % (SONG + PAUSE) % NOTE;
    }

    /** Which one has to be smashed next, for the test. */
    Crystal due() {
        return song == null || sung >= VOICES ? null : crystals.get(song[sung]);
    }

    private void sings() {
        rounds(2, THERE, 0, 0, fromFaces);
        if (at == GROWS) {
            double way = random.nextDouble() * 2 * Math.PI;
            List<Integer> voices = new ArrayList<>(List.of(0, 1, 2));
            Collections.shuffle(voices, random);
            for (int voice : voices) {
                double far = 9 + random.nextDouble() * 1.5;
                crystals.add(new Crystal(far * Math.sin(way), far * Math.cos(way), voice));
                way += 2 * Math.PI / VOICES + (random.nextDouble() - .5) * .3;
            }
        }
        if (at < SINGS) return;
        if (at == SINGS) {
            List<Integer> order = new ArrayList<>(List.of(0, 1, 2));
            Collections.shuffle(order, random);
            song = order.stream().mapToInt(i -> i).toArray();
            sung = 0;
            sings = now + 1;
            time = at + TIME;
        }
        if (at < time) {
            if (spoilt != null) spoils();
            if (sung == VOICES) {
                if (length == 1000) {
                    length = at + 12;
                    marks.clear();
                    shots.clear();
                    impact = NEVER;
                }
                if (at < length - 1) return;
                shown(act());
                stun(124, 1.6);
                return;
            }
            slits();
            return;
        }
        if (at == time) {
            marks.clear();
            shots.clear();
            impact = at + 34;
            marks.add(new Mark(CAVERN::inside, Math::hypot, now, now + 34));
        }
        if (at != impact) return;
        strike((px, pz) -> true, DOOM_HURTS, false, 0, 0);
        heals(.06);
        length = at + 18;
    }

    /** Nobody gets the time to stand still: every now and then he shoots out of his shell at each of them. */
    private void slits() {
        if (at == impact) {
            strike((px, pz) -> shots.stream().anyMatch(way -> slit(way, px, pz)), SHOT_HURTS, true, 0, 0);
            impact = NEVER;
        }
        // The first song belongs to the crystals alone.
        int since = at - SINGS - SONG - 6;
        if (since < 0 || since % PULSE != 0 || at + WARNS >= time) return;
        shots.clear();
        for (Prey prey : party) if (prey.up()) shots.add(Math.atan2(prey.x(), prey.z()));
        List<Double> ways = List.copyOf(shots);
        impact = at + WARNS;
        marks.add(new Mark(
                (px, pz) -> CAVERN.inside(px, pz) && ways.stream().anyMatch(way -> slit(way, px, pz)),
                Math::hypot,
                now,
                now + WARNS));
    }

    private static boolean slit(double way, double px, double pz) {
        return px * Math.sin(way) + pz * Math.cos(way) > 0 && Math.abs(px * Math.cos(way) - pz * Math.sin(way)) <= SLIT;
    }

    /** The one that has just been hit out of turn, or null. */
    private Crystal spoilt;

    /** Somebody has hit one of the crystals. */
    void smashes(Crystal crystal, double share) {
        if (song == null || !crystal.whole() || spoilt != null || at >= time || now < sings) return;
        if (crystal != due()) {
            // The hail of blows that has just smashed the right one may still go on.
            if (sung == 0 || now > crystals.get(song[sung - 1]).broke + 12) spoilt = crystal;
            return;
        }
        crystal.struck = now;
        crystal.health -= Math.min(share, .34);
        if (crystal.health > 1e-6) return;
        crystal.broke = now;
        sung++;
    }

    /** The song is spoilt: whoever is nearest pays for it, all of them are whole again and sing from the beginning. */
    private void spoils() {
        Crystal wrong = spoilt;
        spoilt = null;
        IntStream.range(0, party.size())
                .filter(i -> party.get(i).up())
                .boxed()
                .min(Comparator.comparingDouble(
                        i -> Math.hypot(party.get(i).x() - wrong.x, party.get(i).z() - wrong.z)))
                .ifPresent(i -> hit(i, WRONG_HURTS, false, wrong.x, wrong.z));
        for (Crystal each : crystals) {
            each.health = 1;
            each.broke = -1;
        }
        wrong.struck = now;
        sung = 0;
        sings = now + 24;
    }

    /** The tick of his rage in which his new shell is there. */
    static final int BURST = 28;

    // ---------------------------------------------------------------- the cave-in and the cannon

    /** Ticks: his fists hit the ceiling, and how long the first spikes and the later ones fall. */
    static final int BREAKS = 30, DROPS = 34;
    /** How far around it a spike hurts whom it comes down on, and half the width of what it shelters from the cannon. */
    static final double POINT = 1.9, SPIKE = 1.25;
    /** So far behind the middle of a spike one stands well. */
    static final double SHADE = 2.4;
    /** Half the width of what he shoots with his cannon, and for how many ticks that is to be seen. */
    static final double CANNON = 1.1;

    static final int FIRES = 14;
    /** So long before he shoots his aim no longer follows anybody. */
    static final int LOCKS = 9;

    final List<Spike> spikes = new ArrayList<>();
    /** The tick of the act in which his cannon begins to glow. */
    int charges;
    /** Which way he aims at each of them, or shot last. */
    final double[] aims = new double[8];

    /** The spike that stops a shot from the middle of the cavern one way, or null. */
    Spike stops(double way) {
        return spikes.stream()
                .filter(spike -> spike.stops(way))
                .min(Comparator.comparingDouble(spike -> spike.along(way)))
                .orElse(null);
    }

    /** How far from the middle of the cavern a shot gets one way. */
    double reaches(double way) {
        Spike spike = stops(way);
        return spike == null ? room(0, 0, Math.sin(way), Math.cos(way), 0) : spike.along(way);
    }

    /** The spike that stands between the middle of the cavern and a spot, or null. */
    Spike shelter(double px, double pz) {
        double way = Math.atan2(px, pz);
        Spike spike = stops(way);
        return spike != null && spike.along(way) < Math.hypot(px, pz) ? spike : null;
    }

    /** Whether one of his shots will reach somebody at this spot. */
    private boolean shot(double px, double pz) {
        // His aim may be a little off by the time he shoots, but whoever is behind a spike is safe.
        if (shelter(px, pz) != null) return false;
        for (int i = 0; i < party.size(); i++) {
            if (!party.get(i).up()) continue;
            double along = px * Math.sin(aims[i]) + pz * Math.cos(aims[i]);
            double aside = Math.abs(px * Math.cos(aims[i]) - pz * Math.sin(aims[i]));
            if (along > 0 && aside <= CANNON && along <= reaches(aims[i])) return true;
        }
        return false;
    }

    private void collapses() {
        rounds(2, THERE, 0, 0, fromFaces);
        if (at == BREAKS) {
            double way = random.nextDouble() * 2 * Math.PI;
            for (int i = 0; i < 5; i++) {
                double far = 9 + 2.5 * random.nextDouble(),
                        turn = way + (i + .3 * random.nextDouble()) * 2 * Math.PI / 5;
                spike(far * Math.sin(turn), far * Math.cos(turn), DROPS + 2 * i, true);
            }
            rains(5);
            charges = at + DROPS + 12;
            impact = charges + 64;
        }
        if (at >= charges && at < impact) {
            if (at < impact - LOCKS)
                for (int i = 0; i < party.size(); i++)
                    aims[i] = Math.atan2(party.get(i).x(), party.get(i).z());
            turns(way(prey()), .1);
        }
        if (at == impact) fires();
        if (round > 0 && at == impact + FIRES) {
            if (round == rounds) {
                tire();
                return;
            }
            rains(2);
            charges = at;
            impact = at + 62;
        }
    }

    private void fires() {
        List<Spike> hit = new ArrayList<>();
        for (int i = 0; i < party.size(); i++) {
            Prey prey = party.get(i);
            if (!prey.up()) continue;
            Spike spike = stops(aims[i]);
            hit.add(spike == null ? shelter(prey.x(), prey.z()) : spike);
        }
        strike(this::shot, CANNON_HURTS, false, 0, 0);
        for (Spike spike : hit) if (spike != null) spike.broke = now;
        round++;
    }

    /** One where each of them stands, some more, and another shelter for whoever has none left nearby. */
    private void rains(int more) {
        for (Prey prey : party) if (prey.up()) spike(prey.x(), prey.z(), DROPS, false);
        for (Prey prey : party)
            for (int i = 0; i < 60 && prey.up() && !shelters(prey); i++) {
                double way = Math.atan2(prey.x(), prey.z()) + (random.nextDouble() - .5) * 1.6;
                double far = 8 + 4.5 * random.nextDouble(), px = far * Math.sin(way), pz = far * Math.cos(way);
                if (Math.hypot(px - prey.x(), pz - prey.z()) > 3.6 && near(prey, px, pz)) spike(px, pz, DROPS, true);
            }
        for (int i = 0; i < 40 && more > 0; i++) {
            double way = random.nextDouble() * 2 * Math.PI, far = 6 + 12.5 * Math.sqrt(random.nextDouble());
            if (spike(far * Math.sin(way), far * Math.cos(way), DROPS + random.nextInt(10), false)) more--;
        }
    }

    /** Whether a spike stands or is about to that somebody can get behind in time. */
    private boolean shelters(Prey prey) {
        for (Spike spike : spikes) if (spike.stands() && near(prey, spike.x, spike.z)) return true;
        for (Fall fall : falls) if (fall.big() && near(prey, fall.x(), fall.z())) return true;
        return false;
    }

    private static boolean near(Prey prey, double px, double pz) {
        return behind(px, pz, prey.x(), prey.z()) < 9;
    }

    /** How far a spot is from where one stands well behind a spike. */
    private static double behind(double spikeX, double spikeZ, double px, double pz) {
        double far = 1 + SHADE / Math.hypot(spikeX, spikeZ);
        return Math.hypot(spikeX * far - px, spikeZ * far - pz);
    }

    private boolean spike(double px, double pz, int warn, boolean stays) {
        if (CAVERN.edge(px, pz) > -.8 || Math.hypot(px, pz) < 3.2 || crowded(px, pz, 2 * POINT)) return false;
        for (Spike spike : spikes) {
            if (!spike.stands()) continue;
            if (Math.hypot(spike.x - px, spike.z - pz) < 2 * POINT) return false;
            // Where one is to shelter nothing comes down: red and green in one place would say two things at once.
            if (behind(spike.x, spike.z, px, pz) < POINT + 1) return false;
        }
        for (Fall fall : falls) {
            if (fall.big() && behind(fall.x(), fall.z(), px, pz) < POINT + 1) return false;
            if (stays && behind(px, pz, fall.x(), fall.z()) < POINT + 1) return false;
        }
        falls.add(new Fall(px, pz, POINT, now, now + warn, stays));
        return true;
    }

    @Override
    void landed(Fall fall) {
        if (fall.big() && act() == Act.COLLAPSE) spikes.add(new Spike(fall.x(), fall.z(), now));
    }
}
