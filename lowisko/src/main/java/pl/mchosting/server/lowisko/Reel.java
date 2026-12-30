package pl.mchosting.server.lowisko;

import java.util.random.RandomGenerator;

/**
 * The fight with a fish on the bar. The fish dashes along the bar from place to place and rests in between. The
 * player's field floats right while the button is held and back left when it is let go. While the fish is inside the
 * field the player wins ground, outside they lose it.
 *
 * <p>All places are parts of the bar, from 0 (left) to 1 (right). One {@link #tick} is one tick of the server. In a {@link Tussle}
 * the bar stands on end: there 0 is the bottom.
 */
final class Reel {

    enum State {
        FIGHTING,
        CAUGHT,
        LOST
    }

    static final double START = 0.30;

    /** The start after a quick reaction to the bite. */
    static final double QUICK_START = 0.45;

    private static final double PUSH = 0.0045;

    /** So many times harder it is pushed back by a hand that wants it there. */
    private static final double SINKS = 1.7;

    private static final double DRAG = 0.85;
    private static final double BOUNCE = 0.35;
    private static final double GAIN = 0.0095;
    private static final double LOSS = 0.0062;

    /**
     * For so many ticks everything counts as much as in the beginning, after as many more twice as much, and so on: two who are equally
     * strong would never come to an end.
     */
    private static final int LONG = 160;

    /** Nothing moves before the first press, but the fish does not wait longer than this, and the less the faster it comes in. */
    private static final int PATIENCE = 60;

    /** Ticks the fish can be outside before it costs anything: the answer of a player needs that long to arrive. */
    private static final int SLACK = 4;

    /** Ticks before a dash in which the fish shows where it is about to go. */
    private static final int WARNING = 6;

    /** The same in the light of {@link Power#SWIATLO}. */
    private static final int LIGHT = 15;

    /** {@link Power#MROZ}: so often the fish freezes, for so many ticks. */
    static final int FROST = 80;

    private static final int FROZEN = 24;

    /** {@link Power#OBSYDIAN}: from here the fight goes on when it was lost. */
    private static final double SAVED = 0.3;

    /** A fish that is any slower does not look as if it went somewhere. */
    private static final double GLIDES = 0.002;

    private static final double EDGE = 0.04;
    private static final double ARRIVED = 0.03;

    private final Rarity.Fight fight;
    private final FightLevel level;
    private final Grip grip;
    private final boolean lesson;
    private final Power power;
    private final int warning;
    private final RandomGenerator random;

    private double field;
    private double drift;
    private double fish = 0.5;
    private double target = 0.5;
    private double next = 0.5;
    private double swim;
    private boolean right = true;
    private int rest;
    private int waited;
    private int outside;
    private boolean begun;
    private boolean slipped;
    private int fought;
    private int frozen;
    private boolean saved;
    private boolean yanked;
    private double progress;
    private State state = State.FIGHTING;

    /**
     * @param grip the hand of the player: how wide the field is, and what they have learned
     * @param quick whether the player reacted to the bite quickly
     * @param lesson the first fight of a player, which cannot be lost
     * @param power of the rod; some change the fight
     */
    Reel(
            Rarity.Fight fight,
            FightLevel level,
            Grip grip,
            boolean quick,
            boolean lesson,
            Power power,
            RandomGenerator random) {
        this.fight = fight;
        this.level = level;
        this.grip = grip;
        this.lesson = lesson;
        this.power = power;
        // Never longer than its shortest rest, or it would dash without a warning.
        this.warning = power == Power.SWIATLO ? Math.min(LIGHT, fight.restMin() - 1) : WARNING;
        this.random = random;
        this.field = 0.5 - grip.width() / 2;
        this.progress = quick ? QUICK_START : START;
        this.rest = fight.restMin();
    }

    State tick(boolean held) {
        return tick(held, false);
    }

    /**
     * @param held the field is pushed to the end of the bar
     * @param sinks it is pushed back to the beginning, and does not only float there
     */
    State tick(boolean held, boolean sinks) {
        if (state != State.FIGHTING) {
            return state;
        }
        if (!begun) {
            begun = held || ++waited > PATIENCE / Math.max(1, grip.pull());
            if (!begun) {
                return state;
            }
        }
        moveField(held ? PUSH : sinks ? -SINKS * PUSH : -PUSH);
        fought++;
        // The first time early: most fights are over in three to four seconds.
        if (power == Power.MROZ && fought % FROST == FROST / 2) {
            frozen = FROZEN;
            swim = 0;
        }
        if (frozen > 0) {
            frozen--;
        } else {
            moveFish();
        }
        if (inside()) {
            outside = 0;
            progress += GAIN * fight.gain() * grip.pull() * weight();
        } else {
            slipped = true;
            if (++outside > SLACK && !lesson) {
                progress -= LOSS * fight.loss() * level.loss * grip.loss() * weight();
            }
        }
        return judge();
    }

    private State judge() {
        progress = Math.clamp(progress, 0, 1);
        if (progress <= 0 && power == Power.OBSYDIAN && !saved) {
            saved = true;
            progress = SAVED;
        }
        if (progress >= 1) {
            state = State.CAUGHT;
        } else if (progress <= 0) {
            state = State.LOST;
        }
        return state;
    }

    /**
     * Something else than the field has won or lost ground. In a first fight nothing is ever lost.
     *
     * @param much a part of the bar, negative when it is lost
     */
    State wins(double much) {
        if (state != State.FIGHTING) {
            return state;
        }
        progress += lesson ? Math.max(0, much) : much;
        return judge();
    }

    /** How much more what happens now counts than what was in the beginning, so that no fight goes on for ever. */
    double weight() {
        return 1 + Math.max(0, fought - LONG) / (double) LONG;
    }

    /** After something else had the hands of the player: nothing moves any more, and the fish rests a little first. */
    void calms(int ticks) {
        drift = 0;
        swim = 0;
        outside = 0;
        target = fish;
        next = fish;
        rest = Math.max(rest, ticks);
    }

    /**
     * One hard pull ({@link Skill#SZARPNIECIE}): once in a fight and only while the fish is in the field.
     *
     * @return false if nothing happened; then it can still be done
     */
    boolean yank() {
        if (yanked || grip.yank() == 0 || !begun || state != State.FIGHTING || !inside()) {
            return false;
        }
        yanked = true;
        progress = Math.min(1, progress + grip.yank());
        return true;
    }

    /** Whether the hard pull is still to come. */
    boolean yankable() {
        return !yanked && grip.yank() > 0;
    }

    private void moveField(double push) {
        drift = (drift + push) * DRAG;
        field += drift;
        double end = 1 - grip.width();
        if (field < 0 || field > end) {
            field = Math.clamp(field, 0, end);
            drift *= -BOUNCE;
        }
    }

    private void moveFish() {
        if (rest > 0) {
            rest--;
            if (rest == warning) {
                next = place();
                right = next > fish;
            } else if (rest == 0) {
                target = next;
            }
        } else if (Math.abs(target - fish) < ARRIVED) {
            rest = random.nextInt(fight.restMin(), fight.restMax() + 1);
        }
        double speed = fight.speed() * level.speed;
        double wanted = Math.clamp((target - fish) * 0.12, -speed, speed);
        swim += (wanted - swim) * 0.25;
        fish = Math.clamp(fish + swim, EDGE, 1 - EDGE);
    }

    /** Where the fish goes next: anywhere on the bar that is not too near and not too far. */
    private double place() {
        double left = fight.dashMax() * (1 - fight.leans());
        double right = fight.dashMax() * (1 + fight.leans());
        double leftRoom = Math.max(0, Math.min(fish - EDGE, left) - fight.dashMin());
        double rightRoom = Math.max(0, Math.min(1 - EDGE - fish, right) - fight.dashMin());
        double way = random.nextDouble() * (leftRoom + rightRoom);
        return way < leftRoom ? fish - fight.dashMin() - way : fish + fight.dashMin() + way - leftRoom;
    }

    boolean inside() {
        return fish >= field && fish <= field + grip.width();
    }

    double field() {
        return field;
    }

    double width() {
        return grip.width();
    }

    double fish() {
        return fish;
    }

    /** Which way the fish looks; before a dash already where it is about to go. */
    boolean looksRight() {
        return right;
    }

    /** Where it swims right now, or is about to: 1 to the end of the bar, -1 to its beginning and 0 while it rests. */
    int heads() {
        return nervous() || Math.abs(swim) > GLIDES ? right ? 1 : -1 : 0;
    }

    /** True in the moment before a dash. */
    boolean nervous() {
        return frozen == 0 && rest > 0 && rest <= warning;
    }

    double progress() {
        return progress;
    }

    State state() {
        return state;
    }

    /** The fish is frozen by the rod and cannot move. */
    boolean frozen() {
        return frozen > 0;
    }

    /** The line of obsidian has held once and will not hold again. */
    boolean saved() {
        return saved;
    }

    /** False until the player presses the button for the first time. */
    boolean begun() {
        return begun;
    }

    /** The fish was never outside the field. */
    boolean perfect() {
        return !slipped;
    }
}
