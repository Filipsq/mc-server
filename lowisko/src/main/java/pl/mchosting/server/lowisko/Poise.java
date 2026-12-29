package pl.mchosting.server.lowisko;

import java.util.random.RandomGenerator;

/**
 * How an animal holds itself: it breathes, looks around, wags its tail and jumps for joy. Only numbers, so that they can be
 * tested; {@link AnimalBody} shows them.
 */
final class Poise {

    /**
     * @param lift how high it is over the ground, in blocks for an animal of the usual size
     * @param stretch times its height; what it gains there it loses in width
     * @param yaw degrees that its head is turned to the left
     * @param pitch degrees that it looks up
     * @param wag degrees that its tail is to the left
     * @param tilt degrees that its head leans to its side
     * @param sway degrees that the whole animal leans to its side
     * @param bow degrees that the whole animal leans forward
     */
    record Pose(
            double lift, double stretch, double yaw, double pitch, double wag, double tilt, double sway, double bow) {}

    /** Ticks of one jump for joy. */
    static final int JUMP = 10;

    /** Blocks that a jump is high. */
    static final double HIGH = 0.4;

    /** Degrees that it turns its head at most; farther only somebody with the neck of an owl could. */
    static final double WIDE = 66;

    /** Ticks that it looks at the same thing at least; up to twice as long. */
    private static final int STAYS = 45;

    /** The part of the way to where it wants to look that the head goes in a tick. */
    private static final double EASE = 0.14;

    /** With fewer pictures than this many ticks apart nothing quick can be shown: a moored boat moves once a second. */
    private static final int SLOW = 10;

    private final RandomGenerator random;

    /** What only this animal does; null for nothing. */
    private final Habit habit;

    /** Times the usual patience: a capybara is never in a hurry. */
    private final int calm;

    private int age;
    private int restless;
    private int joy;
    private int since;
    private int next;
    private double yaw;
    private double pitch;
    private double yawGoal;
    private double pitchGoal;

    /** Without anything of its own. */
    Poise(RandomGenerator random, int calm) {
        this(random, calm, null);
    }

    /** @param habit what only this animal does; null for nothing */
    Poise(RandomGenerator random, int calm, Habit habit) {
        this.random = random;
        this.calm = calm;
        this.habit = habit;
        // Not all of them breathe in step.
        this.age = random.nextInt(100);
        this.restless = age;
        rest();
    }

    /** Until it does again what only this animal does. */
    private void rest() {
        since = 0;
        next = habit == null ? 0 : random.nextInt(habit.soon, habit.late);
    }

    /** It jumps so many times. */
    void cheer(int jumps) {
        joy = Math.max(joy, jumps * JUMP);
    }

    boolean cheers() {
        return joy > 0;
    }

    /** Whether it does something so quick that it has to be shown often: it jumps, or it does what only this animal does. */
    boolean lively() {
        return joy > 0 || habit != null && since >= next - SLOW;
    }

    /** It looks there until it is told to look somewhere else, or for as long as it likes something. */
    void watch(double left, double up) {
        yawGoal = Math.clamp(left, -WIDE, WIDE);
        pitchGoal = Math.clamp(up, -30, 35);
        restless = age + STAYS;
    }

    /** So many ticks later. */
    Pose step(int ticks) {
        age += ticks;
        if (age >= restless) {
            restless = age + (STAYS + random.nextInt(STAYS)) * calm;
            yawGoal = random.nextInt(3) == 0 ? 0 : (random.nextDouble() * 2 - 1) * WIDE;
            pitchGoal = random.nextDouble() * 24 - 8;
        }
        double part = 1 - Math.pow(1 - EASE / calm, ticks);
        yaw += (yawGoal - yaw) * part;
        pitch += (pitchGoal - pitch) * part;
        joy = Math.max(0, joy - ticks);
        if (joy == 0) {
            Habit.Move own = own(ticks);
            return new Pose(
                    own.lift(),
                    1 + 0.018 * Math.sin(age * 0.1),
                    yaw * (1 - much(own)) + own.yaw(),
                    pitch * (1 - much(own)) + own.pitch(),
                    7 * Math.sin(age * 0.13) + own.wag(),
                    own.tilt(),
                    own.sway(),
                    own.bow());
        }
        rest();
        double gone = 1 - joy % JUMP / (double) JUMP;
        double high = 4 * gone * (1 - gone);
        return new Pose(HIGH * high, 0.91 + 0.17 * high, yaw * 0.4, 12, 26 * Math.sin(age * 0.9), 0, 0, 0);
    }

    private Habit.Move own(int ticks) {
        if (habit == null || ticks >= SLOW) {
            return Habit.Move.NONE;
        }
        since += ticks;
        if (since >= next + habit.lasts) {
            rest();
        }
        return habit.after(since - next);
    }

    /** How much of its look around it forgets meanwhile, from 0 to 1. */
    private double much(Habit.Move own) {
        return own == Habit.Move.NONE ? 0 : habit.much(since - next);
    }
}
