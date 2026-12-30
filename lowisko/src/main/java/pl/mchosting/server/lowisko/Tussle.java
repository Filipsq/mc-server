package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * The fight with a better fish. It swims up and down, and the angler holds it in their green field: the space bar lifts the field, and
 * without it the field sinks. That is the {@link Reel} of the easy fish on end. Every few seconds the fish jerks at the line: then
 * everything else stands still, and the keys on the screen have to be pressed one after the other, or the mouse has to be moved the way
 * its picture goes. Both tires the fish out, and one last pull takes it out of the water. What is done well climbs the
 * {@link #LADDER}.
 *
 * <p>One {@link #tick} is one tick of the server. The angler sees everything a little later and their answer needs a little time
 * to arrive, so every key is judged by {@link Hand#late}.
 *
 * <p>An order the angler has never followed waits for them ({@link #stands}): time goes on when the hand has found the way.
 */
final class Tussle {

    enum State {
        FIGHTING,
        CAUGHT,
        LOST
    }

    /** How a jerk was answered. */
    enum Grade {
        PERFECT,
        GOOD,
        MISSED
    }

    enum Phase {
        /** The camera flies behind the angler. */
        OPENS,
        /** The fish swims up and down, and the angler holds it in the field. */
        HOLDS,
        /** It jerks at the line, and keys wait to be pressed, or the mouse to be moved. */
        JERKS,
        /** Everybody sees what came of it. */
        ANSWERS,
        /** It is tired out and has to be pulled out of the water. */
        LANDS
    }

    /**
     * What the hands of the angler did in one tick.
     *
     * @param lifts the space bar is down
     * @param sinks the key is down that lets the field sink faster
     * @param pressed the keys that went down in this very tick, in their order; the space bar is {@link Order#LAND}. After them the
     *     swing that the mouse has completed, see {@link Wrist}
     * @param reeled the right button was clicked
     * @param late how many ticks lie between what the angler sees and what the server hears of them
     * @param steers the mouse moves at all, however slowly
     */
    record Hand(boolean lifts, boolean sinks, List<Order> pressed, boolean reeled, int late, boolean steers) {

        static final Hand STILL = new Hand(false, false, List.of(), false, 0);

        /** One that leaves the mouse alone. */
        Hand(boolean lifts, boolean sinks, List<Order> pressed, boolean reeled, int late) {
            this(lifts, sinks, pressed, reeled, late, false);
        }

        /** Whether anybody is there at all. */
        private boolean moves() {
            return lifts || sinks || reeled || !pressed.isEmpty();
        }
    }

    /** What the fish is worth on every step, in percent. Who does everything perfectly reaches the top with any fish. */
    static final int[] LADDER = {100, 110, 120, 135, 150, 175, 200};

    static final int TOP = LADDER[LADDER.length - 1];

    /** Ticks until the fight begins: so long the eyes fly behind the double, which comes running and gets hold of the ground. */
    static final int OPENING = 30;

    static final int ANSWER = 9;

    /** How the fish swim, from a rare one on, before their {@link Temper} makes something of it. */
    private static final Rarity.Fight[] SWIMS = {
        new Rarity.Fight(0.0110, 22, 46, 0.16, 0.44, 0.72, 0.98, 0),
        new Rarity.Fight(0.0120, 21, 43, 0.17, 0.48, 0.68, 1.09, 0),
        new Rarity.Fight(0.0130, 19, 40, 0.18, 0.52, 0.64, 1.20, 0),
        new Rarity.Fight(0.0142, 18, 36, 0.20, 0.56, 0.60, 1.31, 0),
        new Rarity.Fight(0.0155, 16, 33, 0.22, 0.61, 0.56, 1.43, 0),
        new Rarity.Fight(0.0168, 15, 30, 0.24, 0.66, 0.53, 1.50, 0),
        new Rarity.Fight(0.0178, 14, 28, 0.26, 0.70, 0.50, 1.58, 0)
    };

    /** How much narrower the field is with every step of rarity. */
    private static final double NARROWER = 0.03;

    /** Ticks of swimming between two jerks. */
    private static final int[] CALM = {44, 44, 42, 42, 40, 40, 40};

    /** The fewest and the most keys that one jerk asks for. */
    private static final int[] FEWEST = {1, 1, 2, 2, 3, 3, 4};

    private static final int[] MOST = {1, 2, 2, 3, 3, 4, 4};

    /** From this step of rarity on a fish does not only jerk to the sides. */
    private static final int WILD = 1;

    /** Of a hundred jerks so many ask for the mouse. With 0 there are only keys, and nothing else has to be changed for that. */
    private static final int MOUSE = 40;

    /** So many moves of the mouse one after the other are as hard as the keys of such a fish. */
    private static final int[] SWINGS = {1, 1, 1, 1, 2, 2, 2};

    /** Ticks for the first key or move, for every key after it and for every other move of the mouse. */
    private static final int[] WINDOW = {36, 34, 32, 30, 28, 26, 25};

    private static final int[] NEXT = {22, 22, 21, 20, 19, 18, 18};
    private static final int TURN = 26;

    /** So long after a move of the mouse, right or wrong, the hand may come back from it, and that is no wrong move. */
    private static final int COMES_BACK = 14;

    /** A jerk is answered perfectly in so many ticks, and in so many more for every key after the first or for a second move. */
    private static final int QUICK = 12;

    private static final int BEAT = 8;
    private static final int SWEEP = 18;

    /** What a jerk wins or loses, as a part of the way. */
    private static final double PERFECT = 0.10;

    private static final double GOOD = 0.06;
    private static final double MISSED = -0.10;

    /** The fish has a rest while the angler pulls up a chest. */
    private static final double CHEST = -0.05;

    /** Steps of the {@link #LADDER} for a perfect answer: the fight with a rare fish is short. */
    private static final double[] CLIMB = {0.9, 0.9, 0.8, 0.8, 0.7, 0.7, 0.6};

    /** So much of the way without a slip is a step up. */
    static final double CLEAN = 0.11;

    /** From so many ticks outside of the field on it is a slip, and after so many a step down. */
    private static final int SLIP = 5;

    private static final int FALL = 12;

    /** After an answer nothing moves for so many ticks, unless the space bar is down before; and the fish rests a little then. */
    private static final int BREATH = 10;

    private static final int RESTS = 12;

    /**
     * Ticks after the beginning of a jerk in which nobody can have seen it: no key counts then, or whoever hammers at all of them would
     * be the best angler. A wrong one still belongs to what was before for some ticks more.
     */
    private static final int UNSEEN = 2;

    private static final int BEFORE = 4;

    /** Who holds the space bar all the time pulls the tired fish out after so many ticks, and it comes by itself after so many. */
    private static final int HELD = 14;

    private static final int ITSELF = 44;

    /** Ticks that a new order waits for a hand that does nothing: then nobody is there, and nothing waits any more. */
    static final int WAITS = 200;

    /** A first fight waits for somebody who touches no key at all, but not for ever. */
    static final int PATIENCE = 700;

    /** In a first fight the fish does not jerk before it has been held for so long and so far. */
    private static final int LEARNS = 50;

    private static final double LEARNT = 0.55;

    /** Of a hundred fights so many have a chest on the way. */
    private static final int CHESTS = 8;

    /** So much worse than the first missing point of strength are all others together with it, see {@link Might}. */
    private static final int WEAK = 2;

    /** With so many points missing nobody pulls the fish in any more, see {@link Might#hold}. */
    static final int HOPELESS = 25;

    private final int tough;
    private final Temper temper;
    private final FightLevel level;
    private final Grip grip;
    private final Power power;
    private final boolean lesson;
    private final double ease;
    private final double weak;

    /** What it brings to hold the fish and to answer its jerks: 1 for whoever is strong enough. */
    private final double hold;

    private final Reel reel;
    private final RandomGenerator random;
    private final Set<Order> known;

    private State state = State.FIGHTING;
    private Phase phase = Phase.OPENS;
    private int since;
    private int idle;
    private double rung;

    /** Ticks of swimming until the next jerk, and for how long the angler has held the fish. */
    private int calm;

    private int held;
    private int outside;

    /** Where the last step up was, or the last slip. */
    private double mark;

    private int waits;

    private List<Order> keys = List.of();
    private int key;
    private int began;

    /** The last move of the mouse that counted in this jerk, and when. */
    private Order swing;

    private int swungAt;
    private int wrong;
    private Grade grade = Grade.GOOD;
    private int jerks;
    private int missed;
    private int perfect;
    private int slips;
    private boolean chested;

    /** A chest hangs on the other key of this jerk, and the angler has taken it instead of the fish. */
    private boolean chest;

    private boolean took;

    /** What happened in this very tick. */
    private boolean won;

    private boolean pulled;
    private boolean hit;
    private boolean stumbled;
    private boolean strayed;
    private boolean astray;

    /** The order is new to the angler, and time stands still; for so many ticks already without any hand. */
    private boolean stands;

    private int stood;

    /** Nobody has moved a hand for {@link #WAITS} ticks. */
    private boolean alone;

    /** The space bar has been up since the fish is tired out. */
    private boolean free;

    /**
     * @param lacks how much stronger the fish is than the angler with everything they have, see {@link Might}; 0 for enough
     * @param quick the angler was quick when it bit, which is worth the first step
     * @param lesson the first fight of a player: everything goes slower, and nobody who is there loses it
     * @param known the orders the angler has followed before
     */
    Tussle(
            Fish fish,
            FightLevel level,
            Grip grip,
            Power power,
            int lacks,
            boolean quick,
            boolean lesson,
            Set<Order> known,
            RandomGenerator random) {
        this(
                tough(fish.species().rarity),
                Temper.of(fish.species()),
                level,
                grip,
                power,
                lacks,
                quick,
                lesson,
                random.nextInt(100) < CHESTS,
                known,
                random);
    }

    Tussle(
            int tough,
            Temper temper,
            FightLevel level,
            Grip grip,
            Power power,
            int lacks,
            boolean quick,
            boolean lesson,
            boolean chested,
            Set<Order> known,
            RandomGenerator random) {
        this.tough = tough;
        this.temper = temper;
        this.level = level;
        this.weak = lacks > 0 && !lesson ? lacks + WEAK : 0;
        this.hold = weak > 0 ? Might.hold(lacks, HOPELESS) : 1;
        this.grip = new Grip(
                grip.width() * (1 - NARROWER * tough) * Math.max(0.35, 1 - 0.01 * weak), grip.loss(), grip.yank());
        this.power = power;
        this.lesson = lesson;
        this.chested = chested && !lesson;
        this.random = random;
        this.known = EnumSet.noneOf(Order.class);
        this.known.addAll(known);
        this.ease = Math.clamp(grip.width() / FightLevel.SREDNI.field, 0.85, 1.7) * (lesson ? 1.5 : 1);
        this.reel = new Reel(swims(), level, this.grip, quick, lesson, power, random);
        this.rung = quick ? 1 : 0;
        this.mark = reel.progress();
        this.calm = calm();
    }

    /** Whether the angler is too weak for it, see {@link Might}. */
    boolean stronger() {
        return weak > 0;
    }

    /** Whether a fish of this rarity is fought here and not on the bar of the easy ones. */
    static boolean fights(Rarity rarity) {
        return rarity.compareTo(Rarity.RZADKA) >= 0;
    }

    /** How hard a fish of this rarity fights, from 0 on. */
    static int tough(Rarity rarity) {
        return rarity.ordinal() - Rarity.RZADKA.ordinal();
    }

    /** How this one swims, wilder for somebody who is too weak for it. */
    private Rarity.Fight swims() {
        Rarity.Fight usual = temper.fight(SWIMS[tough]);
        double hurry = 1 + 0.012 * weak;
        int least = Math.max(8, (int) (usual.restMin() / hurry));
        return new Rarity.Fight(
                usual.speed() * (1 + 0.025 * weak),
                least,
                Math.max(least + 6, (int) (usual.restMax() / hurry)),
                usual.dashMin(),
                usual.dashMax(),
                usual.gain() * hold,
                usual.loss() * hurry,
                usual.leans());
    }

    private int calm() {
        return (int) Math.round(CALM[tough] * temper.calm * (0.85 + 0.3 * random.nextDouble()));
    }

    State tick(Hand hand) {
        if (state != State.FIGHTING) {
            return state;
        }
        since++;
        won = false;
        pulled = false;
        hit = false;
        stumbled = false;
        strayed = false;
        astray = false;
        // Whoever only plays with the mouse is not there for a fight that waits for the space bar.
        boolean there = hand.moves() || stands && phase == Phase.JERKS && order().swings() && hand.steers();
        idle = there ? 0 : idle + 1;
        if (there) {
            alone = false;
        }
        if (stands) {
            stood = there ? 0 : stood + 1;
            if (stood >= WAITS) {
                stands = false;
                alone = true;
                began = since;
            }
        }
        switch (phase) {
            case OPENS -> {
                if (since >= OPENING) {
                    turn(Phase.HOLDS);
                    stands = !known.contains(Order.HOLD);
                }
            }
            case HOLDS -> holds(hand);
            case JERKS -> jerks(hand);
            case ANSWERS -> {
                if (since >= ANSWER) {
                    goesOn();
                }
            }
            case LANDS -> lands(hand);
        }
        if (lesson && idle >= PATIENCE) {
            state = State.LOST;
        }
        return state;
    }

    private void turn(Phase next) {
        phase = next;
        since = 0;
        stood = 0;
    }

    private void holds(Hand hand) {
        if (sleeps()) {
            return;
        }
        if (stands) {
            if (!hand.lifts()) {
                return;
            }
            stands = false;
        }
        if (waits > 0 && !hand.lifts()) {
            waits--;
            return;
        }
        waits = 0;
        if (hand.reeled() && reel.yank()) {
            pulled = true;
            climb(1);
        }
        Reel.State now = reel.tick(hand.lifts(), hand.sinks());
        if (reel.begun()) {
            watches();
        }
        if (now != Reel.State.FIGHTING) {
            tired(now);
        } else if (reel.begun() && --calm <= 0 && !reel.frozen() && !learning()) {
            jerk();
        }
    }

    /** Whether the angler still finds out how to hold a fish: then it does not jerk yet. */
    private boolean learning() {
        return lesson && !alone && (held < LEARNS || reel.progress() < LEARNT);
    }

    /** Whoever holds the fish well climbs, and whoever leaves it alone for long falls. */
    private void watches() {
        if (reel.inside()) {
            held++;
            outside = 0;
            while (reel.progress() >= mark + CLEAN) {
                mark += CLEAN;
                climb(1);
            }
            return;
        }
        outside++;
        if (outside >= SLIP) {
            mark = reel.progress();
        }
        if (outside == SLIP) {
            slips++;
        } else if (outside == FALL && !lesson) {
            climb(-1);
        }
    }

    private void tired(Reel.State now) {
        if (now == Reel.State.LOST) {
            state = State.LOST;
            return;
        }
        known.add(Order.HOLD);
        turn(Phase.LANDS);
        stands = !alone && !known.contains(Order.LAND);
        free = false;
    }

    private void jerk() {
        turn(Phase.JERKS);
        jerks++;
        took = false;
        keys = row();
        key = 0;
        began = 0;
        swing = null;
        wrong = 0;
        stands = !alone && !known.contains(keys.getFirst());
        // Never the first time, and nobody learns a key with a chest on the other side.
        chest = chested && jerks > 1 && keys.getFirst().x != 0 && !stands;
        if (chest) {
            chested = false;
            keys = List.of(keys.getFirst());
        }
    }

    /** The keys of the next jerk, or the moves of the mouse, but never both. One that is new to the angler comes alone. */
    private List<Order> row() {
        // A chest is about to come, and it hangs above a key.
        boolean mouse = random.nextInt(100) < MOUSE && (!chested || jerks == 1);
        // A first fight knows two sides only, and the second move is never the way back.
        int many = mouse ? lesson ? 1 : SWINGS[tough] : random.nextInt(FEWEST[tough], MOST[tough] + 1);
        List<Order> row = new ArrayList<>();
        while (row.size() < many) {
            Order one = row.isEmpty()
                    ? next(mouse, keys.isEmpty() ? null : keys.getLast(), false)
                    : next(mouse, row.getLast(), mouse);
            if (!alone && !known.contains(one)) {
                return List.of(one);
            }
            row.add(one);
        }
        return List.copyOf(row);
    }

    /**
     * Never the same one twice in a row.
     *
     * @param back whether it may not be the way back either: there the hand goes by itself
     */
    private Order next(boolean mouse, Order before, boolean back) {
        int all = 0;
        for (Order one : Order.values()) {
            all += likes(one, mouse, before, back);
        }
        int roll = random.nextInt(all);
        for (Order one : Order.values()) {
            roll -= likes(one, mouse, before, back);
            if (roll < 0) {
                return one;
            }
        }
        throw new IllegalStateException("nothing to do for " + temper);
    }

    private int likes(Order one, boolean mouse, Order before, boolean back) {
        if (one == before || one.swings() != mouse || one.y != 0 && (tough < WILD || lesson)) {
            return 0;
        }
        if (back && one == before.opposite()) {
            return 0;
        }
        return temper.likes(one);
    }

    private void jerks(Hand hand) {
        int late = stands ? 0 : hand.late();
        // A mouse may move at any time, also before somebody has seen what to do with it for the first time.
        if (!stands && since <= UNSEEN + late || keys.get(key).swings() && since <= UNSEEN + hand.late()) {
            return;
        }
        for (Order pressed : hand.pressed()) {
            Order wanted = keys.get(key);
            if (pressed == wanted) {
                hit = true;
                known.add(pressed);
                swung(pressed);
                if (++key == keys.size()) {
                    answer(!stands && quick(late) ? Grade.PERFECT : Grade.GOOD);
                    return;
                }
                began = since;
            } else if (chest && key == 0 && pressed == wanted.opposite()) {
                won = true;
                took = true;
                answer(Grade.GOOD);
                return;
            } else if (pressed.swings() != wanted.swings()) {
                // Everybody moves the mouse a little while they press keys. Who presses keys while the mouse waits is
                // told so.
                strayed |= wanted.swings() && pressed.pulls();
            } else if (stands) {
                // Nothing is wrong yet, but the picture alone was not enough; or their game turns the mouse upside
                // down.
                astray |= pressed.swings() && pressed == wanted.opposite();
            } else if (pressed.pulls() && since > BEFORE + late && !back(pressed)) {
                stumbled = true;
                swung(pressed);
                if (++wrong > 1) {
                    answer(Grade.MISSED);
                    return;
                }
            }
        }
        if (!stands && since - began - late >= window()) {
            answer(Grade.MISSED);
        }
    }

    private void swung(Order pressed) {
        if (pressed.swings()) {
            swing = pressed;
            swungAt = since;
        }
    }

    /** Whether the hand only comes back from the last move of the mouse, or that one has not come to its end yet. */
    private boolean back(Order pressed) {
        return swing != null && (pressed == swing || pressed == swing.opposite()) && since - swungAt <= COMES_BACK;
    }

    private boolean quick(int late) {
        int more = keys.getFirst().swings() ? SWEEP : BEAT;
        return wrong == 0 && since - late <= (QUICK + more * (keys.size() - 1)) * softer() + early() / 2.0;
    }

    /** Whether an answer would still be perfect. */
    boolean quick() {
        return quick(0);
    }

    /** Ticks for the key or the move that waits now. */
    private double window() {
        int ticks = key == 0 ? WINDOW[tough] + early() : keys.get(key).swings() ? TURN : NEXT[tough];
        return ticks * softer() / (1 + 0.012 * weak);
    }

    /** A wide field of the rod and a first fight leave more time. */
    private double softer() {
        return (0.5 + 0.5 * ease) / level.speed;
    }

    private int early() {
        return power == Power.SWIATLO ? 10 : 0;
    }

    private void answer(Grade now) {
        grade = now;
        stands = false;
        turn(Phase.ANSWERS);
        if (won) {
            reel.wins(CHEST);
            return;
        }
        switch (now) {
            case PERFECT -> {
                perfect++;
                climb(CLIMB[tough]);
                reel.wins(PERFECT * Math.max(0, hold) * reel.weight());
            }
            case GOOD -> reel.wins(GOOD * Math.max(0, hold) * reel.weight());
            case MISSED -> {
                missed++;
                climb(-1);
                reel.wins(MISSED * level.loss * grip.loss() * reel.weight());
            }
        }
        if (reel.state() == Reel.State.LOST) {
            state = State.LOST;
        }
    }

    private void goesOn() {
        if (reel.state() != Reel.State.FIGHTING) {
            tired(reel.state());
            return;
        }
        turn(Phase.HOLDS);
        reel.calms(RESTS);
        waits = BREATH;
        calm = calm();
        outside = 0;
        mark = Math.min(mark, reel.progress());
    }

    private void lands(Hand hand) {
        free |= !hand.lifts();
        boolean pulls = hand.pressed().contains(Order.LAND) || hand.pressed().contains(Order.UP) || hand.reeled();
        if (pulls || hand.lifts() && !free && since >= HELD || !stands && since >= ITSELF) {
            stands = false;
            known.add(Order.LAND);
            state = State.CAUGHT;
        }
    }

    private void climb(double steps) {
        rung = Math.clamp(rung + steps, 0, LADDER.length - 1);
    }

    State state() {
        return state;
    }

    Phase phase() {
        return phase;
    }

    /** Ticks since this phase began. */
    int since() {
        return since;
    }

    /** What is asked now or was asked last. */
    Order order() {
        return switch (phase) {
            case OPENS, HOLDS -> Order.HOLD;
            case JERKS -> keys.get(key);
            case ANSWERS -> keys.get(Math.min(key, keys.size() - 1));
            case LANDS -> Order.LAND;
        };
    }

    /** The keys of this jerk or of the last one, or the moves of the mouse. */
    List<Order> keys() {
        return keys;
    }

    /** Which of them waits now: so many have been pressed. */
    int key() {
        return key;
    }

    /** Ticks since the last key of this jerk went down, or since it began. */
    int rests() {
        return since - began;
    }

    /** Whether time stands still because the angler has never followed this order. */
    boolean stands() {
        return stands;
    }

    /** How the last jerk was answered. */
    Grade grade() {
        return grade;
    }

    Temper temper() {
        return temper;
    }

    /** How hard this fish fights, see {@link #tough(Rarity)}. */
    int tough() {
        return tough;
    }

    /** Where the fish and the green field are, and how far the angler has come. */
    Reel reel() {
        return reel;
    }

    /** What is left of the fish, from 1 to 0. */
    double strength() {
        return 1 - reel.progress();
    }

    /** The step on the {@link #LADDER}. */
    int rung() {
        // Steps like 1.2 add up a little below a whole one.
        return (int) (rung + 1e-6);
    }

    /** What the fish will be worth, in percent. */
    int pays() {
        return LADDER[rung()];
    }

    /** What is left of the time for the key that waits, from 1 to 0. */
    double left() {
        return stands ? 1 : Math.clamp(1 - (since - began) / window(), 0, 1);
    }

    /** A chest glitters on the other side of this jerk. */
    boolean chest() {
        return chest && phase == Phase.JERKS && key == 0;
    }

    /** The angler has just pulled the chest up, in this very tick. */
    boolean won() {
        return won;
    }

    /** The last jerk was answered with the chest and not with the fish. */
    boolean took() {
        return took;
    }

    /** The hard pull came in this very tick. */
    boolean pulled() {
        return pulled;
    }

    /** A right key went down in this very tick, or the mouse went the right way. */
    boolean hit() {
        return hit;
    }

    /** A wrong one did. */
    boolean stumbled() {
        return stumbled;
    }

    /** One of the keys of a jerk went down in this very tick, but it is the mouse that has to move. */
    boolean strayed() {
        return strayed;
    }

    /** The mouse went the wrong way in this very tick, while the fight still waits for the right one. */
    boolean astray() {
        return astray;
    }

    /** A first fight in which nobody has touched anything for long: nothing moves before the space bar goes down. */
    boolean sleeps() {
        return lesson && phase == Phase.HOLDS && idle >= WAITS;
    }

    /** The hard pull is still to come, see {@link Skill#SZARPNIECIE}. */
    boolean yankable() {
        return reel.yankable();
    }

    /** Nothing was missed, the fish has slipped away once at most, and all answers but one were perfect. */
    boolean perfect() {
        return missed == 0 && slips <= 1 && perfect >= jerks - 1;
    }

    /** How often the fish has jerked so far. */
    int jerked() {
        return jerks;
    }
}
