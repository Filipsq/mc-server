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
     */
    record Pose(double lift, double stretch, double yaw, double pitch, double wag) {}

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

    private final RandomGenerator random;

    /** Times the usual patience: a capybara is never in a hurry. */
    private final int calm;

    private int age;
    private int restless;
    private int joy;
    private double yaw;
    private double pitch;
    private double yawGoal;
    private double pitchGoal;

    Poise(RandomGenerator random, int calm) {
        this.random = random;
        this.calm = calm;
        // Not all of them breathe in step.
        this.age = random.nextInt(100);
        this.restless = age;
    }

    /** It jumps so many times. */
    void cheer(int jumps) {
        joy = Math.max(joy, jumps * JUMP);
    }

    boolean cheers() {
        return joy > 0;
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
            return new Pose(0, 1 + 0.018 * Math.sin(age * 0.1), yaw, pitch, 7 * Math.sin(age * 0.13));
        }
        double gone = 1 - joy % JUMP / (double) JUMP;
        double high = 4 * gone * (1 - gone);
        return new Pose(HIGH * high, 0.91 + 0.17 * high, yaw * 0.4, 12, 26 * Math.sin(age * 0.9));
    }
}
