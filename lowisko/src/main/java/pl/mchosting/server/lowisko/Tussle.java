package pl.mchosting.server.lowisko;

import java.util.EnumSet;
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * The fight with a better fish. It asks for one {@link Order} after another. What is done in time takes strength from the fish, what
 * is done perfectly takes more and climbs a step of the {@link #LADDER}; what is missed goes a step down and strains the line.
 * The last order always pulls the fish out of the water.
 *
 * <p>One {@link #tick} is one tick of the server. The angler sees everything a little later and their answer needs a little time
 * to arrive, so every moment is judged by {@link Hand#late}.
 *
 * <p>An order the angler has never followed waits for them ({@link #stands}): time goes on when the hand has found the way.
 */
final class Tussle {

    enum State {
        FIGHTING,
        CAUGHT,
        LOST
    }

    /** How an order was followed. */
    enum Grade {
        PERFECT,
        GOOD,
        MISSED
    }

    enum Phase {
        /** The camera flies behind the angler. */
        OPENS,
        /** The fish swims about, and nothing is asked. */
        RESTS,
        /** An order waits to be followed. */
        ASKS,
        /** Everybody sees what came of it. */
        ANSWERS
    }

    /**
     * What the hands of the angler did in one tick.
     *
     * @param right degrees that the mouse went to the right
     * @param up degrees that it went up
     * @param held the space bar is down
     * @param struck the left button was clicked
     * @param reeled the right button was clicked
     * @param late how many ticks lie between what the angler sees and what the server hears of them
     */
    record Hand(double right, double up, boolean held, boolean struck, boolean reeled, int late) {

        static final Hand STILL = new Hand(0, 0, false, false, false, 0);

        /** The same without any delay: nothing has to be judged by the clock. */
        private Hand now() {
            return new Hand(right, up, held, struck, reeled, 0);
        }
    }

    /** What the fish is worth on every step, in percent. Who does everything perfectly reaches the top with any fish. */
    static final int[] LADDER = {100, 110, 120, 135, 150, 175, 200};

    static final int TOP = LADDER[LADDER.length - 1];

    /** Ticks until the first order: so long the eyes fly behind the double, which comes running and gets hold of the ground. */
    static final int OPENING = 30;

    static final int ANSWER = 9;

    /** How many good moves tire a fish out, from a rare one on. */
    private static final int[] PARTS = {4, 5, 6, 7, 9, 10, 11};

    /** How often the angler may miss before the line tears. */
    private static final int[] LIVES = {3, 3, 3, 4, 4, 4, 4};

    /** So often in a first fight, or somebody who is not even there would stand in it for ever. */
    static final int PATIENCE = 12;

    private static final int[] REST = {9, 8, 8, 7, 6, 6, 5};

    /** Steps of the {@link #LADDER} for a perfect move: a rare fish is tired after three of them, a secret one after eight. */
    private static final double[] CLIMB = {2, 1.7, 1.4, 1.2, 1, 0.9, 0.8};

    /** A perfect move is worth so many good ones. */
    private static final double PERFECT = 1.5;

    /** What a fish gets back when a move was missed, in good moves. */
    private static final double BREATH = 0.5;

    /** Degrees of the mouse that count as a swing of the rod; what was moved before is soon forgotten. */
    static final double FLICK = 10;

    private static final double FORGETS = 0.86;

    /** Ticks for a swing, and those in which it is perfect. */
    private static final int SWING = 28;

    private static final int QUICK = 10;

    /** Ticks with the space bar down until the line is stretched as far as it goes. */
    static final int FULL = 30;

    /** Where the good and the golden field of the line begin, and how wide the golden one is. */
    static final double STRONG = 0.42;

    static final double GOLD = 0.68;

    private static final double GOLDEN = 0.15;

    /** How long a pull may last, with everything that is tried. */
    private static final int PULL = 74;

    /** Ticks until the first ring closes and between two rings; the game of the angler misses clicks that are nearer. */
    static final int RING = 24;

    static final int BEAT = 15;

    /** Ticks around the closing in which a strike is perfect or good. */
    private static final double SHARP = 2;

    private static final double NEAR = 5.5;

    /** Clicks to reel in a tired fish, and what is enough when the time is over. */
    static final int TURNS = 7;

    private static final int ENOUGH = 4;

    private static final int TIRED = 46;

    /** Ticks between the first and the last click of somebody who is really fast; a held button is slower. */
    private static final int FAST = 22;

    /** The game clicks every four ticks for somebody who only holds the button: that is never perfect. */
    private static final int HELD = 23;

    /** Degrees in one tick below which the hand rests. */
    private static final double CALM = 1.5;

    /** Ticks after an order in which a click still belongs to what was before. */
    private static final int BEFORE = 4;

    /** Ticks that a new order waits for a hand that does nothing: then nobody is there, and nothing waits any more. */
    static final int WAITS = 200;

    /** {@link Power#MROZ}: every so many orders the fish is frozen. */
    private static final int FROST = 3;

    /** Of a hundred fights so many have a chest on the way. */
    private static final int CHESTS = 8;

    private final int tough;
    private final Temper temper;
    private final FightLevel level;
    private final Grip grip;
    private final Power power;
    private final boolean lesson;
    private final double ease;
    private final RandomGenerator random;
    private final Set<Order> known;

    private State state = State.FIGHTING;
    private Phase phase = Phase.OPENS;
    private int since;
    private Order order = Order.HOLD;
    private Grade grade = Grade.GOOD;
    private double strength = 1;
    private int lives;
    private double rung;
    private int asked;
    private int missed;
    private int perfect;
    private int untired;
    private boolean last;
    private boolean yanked;
    private boolean pulled;
    private boolean saved;
    private boolean chested;
    private boolean chest;
    private boolean won;
    private final int most;

    private double x;
    private double y;
    private int wrong;
    /** The last move of the hand, and whether what it does now has begun after the order and after the last wrong swing. */
    private double lastX;

    private double lastY;
    private boolean fresh;
    /** Another button was clicked than the one that is asked for. */
    private boolean fumbles;
    /** A nervous click before the ring was there; the first one is forgiven. */
    private boolean nervous;

    private double gauge;
    private boolean holding;
    private boolean again;
    private int beats;
    private int beat;
    private int turns;
    private int first;

    /** The order is new to the angler, and time stands still; for so many ticks already. */
    private boolean stands;

    private int stood;

    /** Nobody has moved a hand for {@link #WAITS} ticks. */
    private boolean alone;

    /**
     * @param quick the angler was quick when it bit, which is worth the first step
     * @param lesson the first fight of a player: everything goes slower, and only who misses {@link #PATIENCE} times loses it
     * @param known the orders the angler has followed before
     */
    Tussle(
            Fish fish,
            FightLevel level,
            Grip grip,
            Power power,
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
                quick,
                lesson,
                random.nextInt(100) < CHESTS,
                known,
                random);
    }

    /** For somebody who knows all orders. */
    Tussle(Fish fish, FightLevel level, Grip grip, Power power, boolean quick, boolean lesson, RandomGenerator random) {
        this(fish, level, grip, power, quick, lesson, EnumSet.allOf(Order.class), random);
    }

    /** For somebody who knows all orders. */
    Tussle(
            int tough,
            Temper temper,
            FightLevel level,
            Grip grip,
            Power power,
            boolean quick,
            boolean lesson,
            boolean chested,
            RandomGenerator random) {
        this(tough, temper, level, grip, power, quick, lesson, chested, EnumSet.allOf(Order.class), random);
    }

    Tussle(
            int tough,
            Temper temper,
            FightLevel level,
            Grip grip,
            Power power,
            boolean quick,
            boolean lesson,
            boolean chested,
            Set<Order> known,
            RandomGenerator random) {
        this.tough = tough;
        this.temper = temper;
        this.level = level;
        this.grip = grip;
        this.power = power;
        this.lesson = lesson;
        this.chested = chested && !lesson;
        this.random = random;
        this.known = EnumSet.noneOf(Order.class);
        this.known.addAll(known);
        this.ease = Math.clamp(grip.width() / FightLevel.SREDNI.field, 0.85, 1.7) * (lesson ? 1.5 : 1);
        this.most = LIVES[tough] + (grip.loss() < 0.8 ? 1 : 0) + (level == FightLevel.LATWY ? 1 : 0);
        this.lives = most;
        this.rung = quick ? 1 : 0;
    }

    /** Whether a fish of this rarity is fought here and not on the bar of {@link Reel}. */
    static boolean fights(Rarity rarity) {
        return rarity.compareTo(Rarity.RZADKA) >= 0;
    }

    /** How hard a fish of this rarity fights, from 0 on. */
    static int tough(Rarity rarity) {
        return rarity.ordinal() - Rarity.RZADKA.ordinal();
    }

    State tick(Hand hand) {
        if (state != State.FIGHTING) {
            return state;
        }
        since++;
        won = false;
        pulled = false;
        boolean rests = Math.hypot(hand.right(), hand.up()) < CALM || hand.right() * lastX + hand.up() * lastY < 0;
        if (rests && !fresh) {
            // A new swing begins: what the hand did before does not hold it back.
            fresh = true;
            x = 0;
            y = 0;
        }
        lastX = hand.right();
        lastY = hand.up();
        x = x * FORGETS + hand.right();
        y = y * FORGETS + hand.up();
        switch (phase) {
            case OPENS -> {
                if (since >= OPENING) {
                    ask();
                }
            }
            case ASKS -> {
                Grade now = stands ? learn(hand) : follow(hand);
                if (now != null) {
                    answer(now);
                }
            }
            case ANSWERS -> {
                yank(hand);
                if (since >= ANSWER) {
                    turn(Phase.RESTS);
                }
            }
            case RESTS -> {
                yank(hand);
                if (since >= REST[tough]) {
                    ask();
                }
            }
        }
        return state;
    }

    private void turn(Phase next) {
        phase = next;
        since = 0;
    }

    private double part() {
        return 1.0 / PARTS[tough];
    }

    /** One hard pull between two orders ({@link Skill#SZARPNIECIE}), once in a fight. */
    private void yank(Hand hand) {
        if (hand.reeled() && !yanked && grip.yank() > 0 && strength > part() / 2) {
            yanked = true;
            pulled = true;
            strength = Math.max(part() / 2, strength - grip.yank());
            climb(1);
        }
    }

    private void ask() {
        turn(Phase.ASKS);
        last = strength <= part() + 1e-6;
        order = last ? Order.HOLD : next();
        untired = order == Order.REEL ? 0 : untired + 1;
        asked++;
        stands = !alone && !known.contains(order);
        stood = 0;
        // Never in the first moment and never in the last one, and nobody learns an arrow with a chest on the other
        // side.
        chest = chested && asked > 1 && order.x != 0 && !stands;
        if (chest) {
            chested = false;
        }
        x = 0;
        y = 0;
        wrong = 0;
        fresh = Math.hypot(lastX, lastY) < CALM;
        fumbles = false;
        nervous = false;
        gauge = 0;
        holding = false;
        again = false;
        beats = tough == 0 ? 1 : tough < 4 ? 2 : 3;
        beat = 0;
        turns = 0;
        first = 0;
    }

    private Order next() {
        if (asked == 0) {
            return random.nextBoolean() ? Order.LEFT : Order.RIGHT;
        }
        int all = 0;
        for (Order one : Order.values()) {
            all += likes(one);
        }
        int roll = random.nextInt(all);
        for (Order one : Order.values()) {
            roll -= likes(one);
            if (roll < 0) {
                return one;
            }
        }
        throw new IllegalStateException("no order for " + temper);
    }

    /** Never the same twice in a row, and a fish is tired only after it has done something. */
    private int likes(Order one) {
        return one == order || one == Order.REEL && untired < 2 ? 0 : temper.likes(one);
    }

    /**
     * The angler finds out what an order means: nothing is wrong, and time waits where the hand has to do something.
     *
     * @return null as long as nothing is decided
     */
    private Grade learn(Hand hand) {
        boolean moves = hand.held() || hand.struck() || hand.reeled() || Math.hypot(hand.right(), hand.up()) >= CALM;
        stood = moves ? 0 : stood + 1;
        if (stood >= WAITS) {
            stands = false;
            alone = true;
            since = 1;
            return null;
        }
        Grade now = switch (order) {
            case LEFT, RIGHT, UP, DOWN -> {
                since = 1;
                wrong = 0;
                yield swing(hand);
            }
            case HOLD -> {
                since = 1;
                // Stretched as far as it should be, the line waits for the hand to let go.
                gauge = Math.min(gauge, (GOLD + golden()) / 2 - 1.0 / FULL);
                yield hold(hand.now());
            }
            case STRIKE -> {
                // The ring waits where it has closed.
                since = Math.min(since, due());
                yield since < due() ? null : strike(hand.now());
            }
            case REEL -> {
                if (turns == 0) {
                    since = 1;
                }
                yield reel(hand);
            }
        };
        return now == Grade.MISSED ? null : now;
    }

    /** Null as long as nothing is decided. */
    private Grade follow(Hand hand) {
        boolean other = order == Order.STRIKE
                ? hand.reeled()
                : order == Order.REEL ? hand.struck() : hand.struck() || hand.reeled();
        fumbles |= other && since > BEFORE + hand.late();
        return switch (order) {
            case LEFT, RIGHT, UP, DOWN -> swing(hand);
            case HOLD -> hold(hand);
            case STRIKE -> strike(hand);
            case REEL -> reel(hand);
        };
    }

    private Grade swing(Hand hand) {
        double way = Math.hypot(x, y);
        // Who turns the mouse in circles does not swing: a swing begins with a hand that rests or turns back.
        if (way >= FLICK && fresh) {
            if ((x * order.x + y * order.y) / way > 0.6) {
                return quick(hand.late()) ? Grade.PERFECT : Grade.GOOD;
            }
            if (chest && x * order.x < 0 && Math.abs(x) > Math.abs(y)) {
                won = true;
                return Grade.GOOD;
            }
            // A hand that is still on its way back from the last swing means nothing by it.
            if (since > 5) {
                wrong++;
            }
            // The rest of a wrong swing is no second mistake.
            fresh = false;
            x = 0;
            y = 0;
            if (wrong > 1) {
                return Grade.MISSED;
            }
        }
        return since - hand.late() >= SWING * softer() + early() ? Grade.MISSED : null;
    }

    private boolean quick(int late) {
        return since - late <= QUICK * softer() + early() / 2.0 && wrong == 0 && !fumbles;
    }

    /** Whether a swing would still be perfect. */
    boolean quick() {
        return quick(0);
    }

    private Grade hold(Hand hand) {
        if (hand.held()) {
            holding = true;
            gauge += 1.0 / FULL;
            if (gauge >= 1 + hand.late() / (double) FULL) {
                return Grade.MISSED;
            }
        } else if (holding) {
            holding = false;
            double seen = gauge - hand.late() / (double) FULL;
            if (seen >= STRONG) {
                return seen >= GOLD && seen <= golden() && !again && !fumbles ? Grade.PERFECT : Grade.GOOD;
            }
            // Let go much too early: the fish pulls the line out again.
            again |= seen > 0.15;
            gauge = 0;
        }
        return since >= PULL * softer() ? Grade.MISSED : null;
    }

    private Grade strike(Hand hand) {
        double off = since - hand.late() - due();
        if (hand.struck()) {
            if (off < -2 * NEAR) {
                // A nervous finger, long before the ring is there.
                return null;
            }
            if (off < -NEAR * softer() && !nervous) {
                nervous = true;
                again = true;
                return null;
            }
            if (Math.abs(off) > NEAR * softer()) {
                return Grade.MISSED;
            }
            again |= Math.abs(off) > SHARP * softer() + 0.5;
            beat++;
            return beat < beats ? null : again || fumbles ? Grade.GOOD : Grade.PERFECT;
        }
        return off > NEAR * softer() ? Grade.MISSED : null;
    }

    /** The tick of this order in which the ring closes. */
    private int due() {
        return RING + BEAT * beat;
    }

    private Grade reel(Hand hand) {
        if (hand.reeled()) {
            if (turns == 0) {
                first = since;
            }
            turns++;
            if (turns >= TURNS) {
                return since - first <= Math.min(HELD, FAST * softer()) && !fumbles ? Grade.PERFECT : Grade.GOOD;
            }
        }
        return since - hand.late() < TIRED ? null : turns >= ENOUGH ? Grade.GOOD : Grade.MISSED;
    }

    /** A wide field of the rod and a first fight leave more time. */
    private double softer() {
        return (0.5 + 0.5 * ease) / level.speed;
    }

    private int early() {
        return power == Power.SWIATLO ? 10 : 0;
    }

    private void answer(Grade now) {
        grade = now == Grade.MISSED && frozen() ? Grade.GOOD : now;
        if (now != Grade.MISSED && !won) {
            known.add(order);
        }
        stands = false;
        turn(Phase.ANSWERS);
        if (won) {
            // The chest is up, and the fish has had a rest meanwhile.
            strength = Math.min(1, strength + part() * BREATH);
            return;
        }
        if (grade == Grade.MISSED) {
            miss();
            return;
        }
        if (grade == Grade.PERFECT) {
            perfect++;
            climb(CLIMB[tough]);
        }
        strength -= part() * (grade == Grade.PERFECT ? PERFECT : 1);
        if (last) {
            strength = 0;
            state = State.CAUGHT;
        } else {
            // Only the last order pulls it out.
            strength = Math.max(part() / 2, strength);
        }
    }

    private void climb(double steps) {
        rung = Math.clamp(rung + steps, 0, LADDER.length - 1);
    }

    private void miss() {
        missed++;
        climb(-1);
        strength = Math.min(1, strength + part() * BREATH * level.loss * grip.loss());
        if (lesson) {
            if (missed >= PATIENCE) {
                state = State.LOST;
            }
            return;
        }
        lives--;
        if (lives == 0 && power == Power.OBSYDIAN && !saved) {
            saved = true;
            lives = 1;
        }
        if (lives <= 0) {
            state = State.LOST;
        }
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
        return order;
    }

    /** Whether time stands still because the angler has never followed this order. */
    boolean stands() {
        return stands;
    }

    /** The order that pulls the fish out. */
    boolean last() {
        return last;
    }

    /** How the last order was followed. */
    Grade grade() {
        return grade;
    }

    Temper temper() {
        return temper;
    }

    /** What is left of the fish, from 1 to 0. */
    double strength() {
        return strength;
    }

    /** How many good moves tire this fish out. */
    int parts() {
        return PARTS[tough];
    }

    int lives() {
        return lives;
    }

    /** With how many the fight began. */
    int most() {
        return most;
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

    /** What is left of the time for a swing or for reeling in, from 1 to 0. */
    double left() {
        double whole = order == Order.REEL ? TIRED : SWING * softer() + early();
        return Math.clamp(1 - since / whole, 0, 1);
    }

    /** How far the line is stretched, from 0 to 1. */
    double gauge() {
        return Math.min(1, gauge);
    }

    /** Where the golden field of the line ends. */
    double golden() {
        return Math.min(0.95, GOLD + GOLDEN * ease);
    }

    /** How far the ring still is from closing, from 1 to 0. */
    double ring() {
        return Math.clamp((due() - since) / (double) (beat == 0 ? RING : BEAT), 0, 1);
    }

    /** Which ring closes now, and how many there are. */
    int beat() {
        return beat;
    }

    int beats() {
        return beats;
    }

    /** Clicks of the reel so far. */
    int turns() {
        return turns;
    }

    /** A chest glitters on the other side of this order. */
    boolean chest() {
        return chest && phase == Phase.ASKS;
    }

    /** The angler has just pulled the chest up, in this very tick. */
    boolean won() {
        return won;
    }

    /** The hard pull came in this very tick. */
    boolean pulled() {
        return pulled;
    }

    boolean yankable() {
        return !yanked && grip.yank() > 0;
    }

    /** The fish is frozen by the rod, and this order cannot be missed. */
    boolean frozen() {
        return power == Power.MROZ && asked % FROST == 0 && asked > 0 && phase != Phase.RESTS;
    }

    /** The line of obsidian has held once and will not hold again. */
    boolean saved() {
        return saved;
    }

    /** Nothing was missed, and all of it but one was perfect. */
    boolean perfect() {
        return missed == 0 && perfect >= asked - 1;
    }

    /** Where the hand of the angler has pulled the rod just now, to the right and up; 1 is a whole swing. */
    double handX() {
        return Math.clamp(x / FLICK, -1.4, 1.4);
    }

    double handY() {
        return Math.clamp(y / FLICK, -1.4, 1.4);
    }
}
