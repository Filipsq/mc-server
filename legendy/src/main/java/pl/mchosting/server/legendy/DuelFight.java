package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.random.RandomGenerator;
import pl.mchosting.server.legendy.DangerShape.Ground;
import pl.mchosting.server.legendy.DangerShape.Order;

/**
 * What the fights in the lairs have in common, tick by tick: the boss watches, strikes, watches again, and whenever his
 * health falls to the next gate he shows one of his great feats, so no weapon is strong enough to skip one. Every feat
 * asks for something else than running out of the red, and whoever does it finds him tired and open afterwards.
 *
 * <p>Spots are local to the middle of the arena, x east and z south. Pure logic without Bukkit: a {@link DuelStage}
 * shows it and a {@link DuelMotion} moves him.
 *
 * @param <A> what this boss can do
 */
abstract class DuelFight<A extends Enum<A> & DuelFight.Step> {
    /** Something a boss does for a while. */
    interface Step {
        /** What the test command calls it, if it is one of his great feats; else null. */
        String word();

        /** One of the great feats: his health holds while it lasts. */
        default boolean feat() {
            return word() != null;
        }
    }

    /** The parts of a giant that weapons reach. */
    enum Part {
        HEAD,
        RIGHT,
        LEFT
    }

    /**
     * Somebody of the party.
     *
     * @param y how high over the floor of the arena their feet are
     * @param up whether they fight, and do not lie there waiting for help
     */
    record Prey(double x, double y, double z, boolean up) {
        Prey(double x, double z, boolean up) {
            this(x, 0, z, up);
        }
    }

    /**
     * A blow that reaches somebody.
     *
     * @param who the index in the party
     * @param dodge whether a well timed roll goes under it; the great feats cannot be rolled through
     * @param pushX which way it throws them
     * @param lift how fast it throws them up
     */
    record Blow(int who, int damage, boolean dodge, double pushX, double pushZ, double lift) {}

    /**
     * Dangerous ground that is marked on the floor from tick {@code born} until the blow in tick {@code hit}.
     *
     * @param high how high over the floor of the arena it lies
     */
    record Mark(Ground ground, Order order, double high, int born, int hit) {
        Mark(Ground ground, Order order, int born, int hit) {
            this(ground, order, 0, born, hit);
        }
    }

    /** Something on its way down; what a big one does where it lands is up to the boss. */
    record Fall(double x, double z, double radius, int born, int hit, boolean big) {}

    /** A ring that runs over the floor, away from where something has struck it: whoever is in the air lets it pass. */
    static final class Ring {
        /** Half its width, and how high over the floor the feet of somebody are who has leapt over it. */
        private static final double BAND = .9, OVER = .42;

        final double x, z;
        final int born;
        private final int ends, hurts;
        private final double speed;
        /** For how long it has touched everybody; -1 once it has hurt them. */
        private final int[] touches = new int[8];

        /**
         * @param speed blocks it runs in a tick
         * @param born when it sets out; until then it only rises where it is
         */
        Ring(double x, double z, double speed, int born, int ends, int hurts) {
            this.x = x;
            this.z = z;
            this.speed = speed;
            this.born = born;
            this.ends = ends;
            this.hurts = hurts;
        }

        double radius(double now) {
            return 1.5 + speed * Math.max(0, now - born);
        }

        private boolean touches(int who, Prey prey, int now) {
            if (touches[who] < 0 || now < born) return false;
            boolean touched = prey.y < OVER && Math.abs(Math.hypot(prey.x - x, prey.z - z) - radius(now)) < BAND;
            touches[who] = touched ? touches[who] + 1 : 0;
            // Whoever leaps a moment too late or lands a moment too early gets away with it.
            if (touches[who] < 2) return false;
            touches[who] = -1;
            return true;
        }
    }

    /** A feat and the share of health at which it comes. */
    private record Gate<A>(double share, A feat) {}

    /** The longest time without a feat once he has shown one. */
    private static final int PATIENCE = 900;
    /** How fast a common blow throws somebody up. */
    private static final double LIFT = .36;

    final Lair lair;
    final RandomGenerator random;
    private final A enter, watch, stun;
    private final List<Gate<A>> gates = new ArrayList<>();
    /** How many common blows have to come before the next feat, and whether he does one of them now. */
    private int owes;

    private boolean common;
    private final Set<A> shown = new TreeSet<>();

    /** Ticks of the whole fight and of the act under way, and how long that act takes. */
    int now, at, length;

    private A act;
    /** What he does next, whatever his health is, or null. */
    private A then;

    boolean awakened;
    /** How many blows he has chosen so far. */
    int turn;

    private int focus, lastFeat;

    /** The arm or side of the act, 1 for the one at +x; where it aims. */
    int side = 1;

    double goalX, goalZ;
    /** Ticks from the start of the act to its blow, and how long he stays open after it. */
    int impact, open;

    /** How much his head is hurt while he lies stunned. */
    double dazed;

    /** Whether nobody was hurt in the act under way. */
    private boolean clean;

    private double healed;

    final List<Mark> marks = new ArrayList<>();
    final List<Fall> falls = new ArrayList<>();
    final List<Ring> rings = new ArrayList<>();
    /** Whom the blow under way has hit already. */
    final Set<Integer> caught = new HashSet<>();

    List<Prey> party = List.of();
    private final List<Blow> blows = new ArrayList<>();

    /**
     * @param awakened the fight goes on in the second phase
     * @param entrance ticks until he has come
     */
    DuelFight(Lair lair, RandomGenerator random, boolean awakened, A enter, A watch, A stun, int entrance) {
        this.lair = lair;
        this.random = random;
        this.awakened = awakened;
        this.enter = enter;
        this.watch = watch;
        this.stun = stun;
        act = enter;
        length = entrance;
    }

    /** He shows a feat when his health falls to this share; call it in the order in which they come. */
    final void gate(double share, A feat) {
        gates.add(new Gate<>(share, feat));
    }

    // ---------------------------------------------------------------- what the others ask

    final A act() {
        return act;
    }

    /** Ticks since this act began. */
    final int at() {
        return at;
    }

    final int now() {
        return now;
    }

    final int length() {
        return length;
    }

    final int side() {
        return side;
    }

    final double goalX() {
        return goalX;
    }

    final double goalZ() {
        return goalZ;
    }

    /** Ticks from the start of the act to its blow. */
    final int impact() {
        return impact;
    }

    final int open() {
        return open;
    }

    final boolean awakened() {
        return awakened;
    }

    /** Whom he looks at. */
    final Prey prey() {
        return party.isEmpty() ? new Prey(0, 0, true) : party.get(Math.min(focus, party.size() - 1));
    }

    /** The share of health he does not fall below now. */
    final double hold() {
        return gates.isEmpty() ? 0 : gates.getFirst().share;
    }

    /** He shows this as soon as he can, whatever his health is (tests). */
    final void next(A feat) {
        then = feat;
    }

    /** The same by the word of the test command; nothing happens when he knows no such feat. */
    final void next(String word) {
        for (A feat : watch.getDeclaringClass().getEnumConstants())
            if (feat.feat() && feat.word().equals(word)) then = feat;
    }

    /** The words of all feats of a boss, for the test command. */
    static <A extends Enum<A> & Step> List<String> words(Class<A> acts) {
        return Arrays.stream(acts.getEnumConstants())
                .filter(Step::feat)
                .map(Step::word)
                .toList();
    }

    /** Whether nothing hurts him now, whatever hits him. */
    boolean immune() {
        return act == enter || act.feat();
    }

    /**
     * Whether frost cannot hold him now. It holds him in his common blows, but one that has to be leapt over as it comes
     * round must not stop halfway and start again: nobody could tell when to leap.
     */
    boolean steady() {
        return immune();
    }

    /** Whether something goes over the floor now that everybody has to leap over. */
    boolean leaping() {
        return !rings.isEmpty();
    }

    /** The share of health the last failure gave back to him; asking for it takes it. */
    final double healed() {
        double got = healed;
        healed = 0;
        return got;
    }

    /** How much of a blow a part takes: 0 when it cannot be reached at all. */
    abstract double share(Part part);

    static Part arm(int side) {
        return side > 0 ? Part.RIGHT : Part.LEFT;
    }

    /** Whether what hit the floor {@code from} ticks into the act is still stuck there. */
    final boolean stuck(int from) {
        return at >= from && at < from + open;
    }

    /** Whether somebody at this spot will be hurt if they stay. */
    boolean threatens(double x, double z) {
        for (Mark mark : marks) if (now <= mark.hit && mark.ground.hits(x, z)) return true;
        for (Fall fall : falls) if (now <= fall.hit && Math.hypot(x - fall.x, z - fall.z) <= fall.radius) return true;
        return false;
    }

    /** What the bar over the fight says, or null when it only needs his name. */
    abstract String hint();

    /** How much time is left to do what a feat asks for, 1 to 0; negative when there is no such clock. */
    double clock() {
        return -1;
    }

    // ---------------------------------------------------------------- the clock

    /**
     * One tick of the fight.
     *
     * @param party everybody, always in the same order
     * @param health the share of health he has left
     * @return who was hit
     */
    final List<Blow> tick(List<Prey> party, double health) {
        this.party = party;
        blows.clear();
        now++;
        at++;
        marks.removeIf(mark -> now > mark.hit);
        fall();
        roll();
        play();
        if (at >= length) next(health);
        return List.copyOf(blows);
    }

    /** What happens in this tick of the act under way. */
    abstract void play();

    /** An act begins: where it aims, its marks and its {@link #length}. */
    abstract void start(A what);

    /** Which blow comes next, for the one he looks at. */
    abstract A choose();

    /** Takes away what the last act has left on the floor. */
    abstract void clear();

    /** For how long he only watches between two acts. */
    int rests() {
        return awakened ? 9 : 16;
    }

    /** What follows at once after a feat that has just begun, or null. */
    A after(A feat) {
        return null;
    }

    /** Whether he shows a feat again when the fight takes long. */
    boolean repeats(A feat) {
        return true;
    }

    /** How many common blows come at least between two feats: whoever is very strong would see nothing but feats. */
    int between() {
        return 0;
    }

    /** What he does now. */
    private void next(double health) {
        if (act.feat()) shown(act);
        if (common) owes--;
        common = false;
        clear();
        if (then != null) {
            A what = then;
            then = null;
            begin(what);
            return;
        }
        if (!gates.isEmpty() && owes <= 0 && health <= gates.getFirst().share + 1e-9) {
            A feat = gates.removeFirst().feat;
            // Whoever comes back into a fight that was nearly over does not see everything at once.
            while (!gates.isEmpty() && health < gates.getFirst().share - 1e-9) feat = gates.removeFirst().feat;
            then = after(feat);
            begin(feat);
            return;
        }
        if (act != watch && act != stun) {
            watch(rests());
            return;
        }
        if (now - lastFeat > PATIENCE && !shown.isEmpty()) {
            List<A> known = shown.stream().filter(this::repeats).toList();
            if (!known.isEmpty()) {
                begin(known.get(random.nextInt(known.size())));
                return;
            }
        }
        focus();
        begin(choose());
        common = true;
    }

    /** From now on he looks at the next one of the party who is up. */
    final void focus() {
        for (int i = 0; i < party.size(); i++) {
            focus = (focus + 1) % party.size();
            if (prey().up) return;
        }
    }

    final void watch(int ticks) {
        act = watch;
        at = 0;
        length = ticks;
    }

    /** He falls and lies there. */
    final void stun(int ticks, double share) {
        act = stun;
        at = 0;
        length = ticks;
        dazed = share;
    }

    final void begin(A what) {
        act = what;
        at = 0;
        clean = true;
        caught.clear();
        start(what);
    }

    /** He has shown a feat: the time until he may show one again begins. */
    final void shown(A feat) {
        lastFeat = now;
        owes = between();
        shown.add(feat);
    }

    /** A feat took a lot out of him: the longer the better the party did. */
    final void tire() {
        shown(act);
        stun(clean ? 84 : 50, 1.5);
    }

    /** Nobody did what the feat asked for: he gathers strength. */
    final void heals(double share) {
        healed = share;
    }

    // ---------------------------------------------------------------- blows

    /** Marks a circle for a blow that comes in so many ticks. */
    final void circle(double x, double z, double radius, int warn) {
        marks.add(new Mark(
                (px, pz) -> lair.inside(px, pz) && Math.hypot(px - x, pz - z) <= radius,
                (px, pz) -> Math.hypot(px - x, pz - z),
                now,
                now + warn));
    }

    final void hit(int who, int damage, boolean dodge, double fromX, double fromZ) {
        Prey prey = party.get(who);
        double x = prey.x - fromX, z = prey.z - fromZ, far = Math.max(.1, Math.hypot(x, z));
        hit(new Blow(who, damage, dodge, x / far, z / far, LIFT));
    }

    final void hit(Blow blow) {
        blows.add(blow);
        clean = false;
    }

    final void strike(Ground ground, int damage, boolean dodge, double fromX, double fromZ) {
        for (int i = 0; i < party.size(); i++)
            if (party.get(i).up && ground.hits(party.get(i).x, party.get(i).z)) hit(i, damage, dodge, fromX, fromZ);
    }

    /** One small thing falls on everybody and some more around them. */
    final void volley(int more, int warn, double radius) {
        for (Prey prey : party) if (prey.up()) drop(prey.x(), prey.z(), warn, radius);
        for (int i = 0; i < more; i++) {
            Prey prey = party.get(random.nextInt(party.size()));
            double angle = random.nextDouble() * 2 * Math.PI, far = 3.4 + 5 * random.nextDouble();
            drop(prey.x() + far * Math.cos(angle), prey.z() + far * Math.sin(angle), warn, radius);
        }
    }

    private void drop(double x, double z, int warn, double radius) {
        if (lair.edge(x, z) > -.8 || crowded(x, z, 2 * radius)) return;
        falls.add(new Fall(x, z, radius, now, now + warn, false));
    }

    /** Whether something is on its way down so close that two circles would touch. */
    final boolean crowded(double x, double z, double apart) {
        for (Fall fall : falls) if (now < fall.hit && Math.hypot(fall.x - x, fall.z - z) < apart) return true;
        return false;
    }

    private void fall() {
        for (Fall fall : List.copyOf(falls)) {
            if (fall.hit != now) continue;
            strike((x, z) -> Math.hypot(x - fall.x, z - fall.z) <= fall.radius, hurts(fall), true, fall.x, fall.z);
            landed(fall);
        }
        falls.removeIf(fall -> now > fall.hit + 1);
    }

    /** All rings run on and hurt whoever stands where they are. */
    private void roll() {
        rings.removeIf(ring -> now > ring.ends);
        for (Ring ring : rings)
            for (int i = 0; i < party.size(); i++)
                if (party.get(i).up && ring.touches(i, party.get(i), now)) hit(i, ring.hurts, true, ring.x, ring.z);
    }

    /** The damage of something that falls on somebody. */
    abstract int hurts(Fall fall);

    /** What becomes of it where it has landed. */
    void landed(Fall fall) {}
}
