package pl.mchosting.server.lowisko;

import java.util.random.RandomGenerator;

/**
 * How the little Lewiatan swims, see {@link Skill#KORONA}: beside a boat that sails, in circles around one that lies still,
 * and now and then it leaps. Only numbers; {@link Pet} shows them.
 */
final class Calf {

    /** How long it is, in blocks. */
    static final double LONG = 3.4;

    /** Slower than this, in blocks a tick, a boat counts as lying still. */
    private static final double STILL = 0.08;

    /** Farther than this from the boat it does not swim after it but comes up beside it again. */
    private static final double LOST = 26;

    /** Ticks of a leap and how high it goes. */
    private static final int LEAP = 24;

    private static final double HIGH = 1.7;

    /** What happened in a tick. */
    enum Turn {
        SWIMS,
        LEAPS,
        LANDS
    }

    private final RandomGenerator random;
    private double x;
    private double z;
    private double vx;
    private double vz;
    private double up;
    private double pitch;
    private double heading;
    private double beat;
    private double round;
    private int side = 1;
    private int age;
    private int calm;
    private int flight;

    Calf(RandomGenerator random) {
        this.random = random;
        calm = random.nextInt(80, 160);
    }

    double x() {
        return x;
    }

    double z() {
        return z;
    }

    /** Comes up beside a boat. */
    void appear(double boatX, double boatZ, double yaw, double halfWide) {
        double right = Math.toRadians(yaw);
        x = boatX - Math.cos(right) * side * (halfWide + 2);
        z = boatZ - Math.sin(right) * side * (halfWide + 2);
        vx = 0;
        vz = 0;
        flight = 0;
        up = -1.6;
        heading = -Math.toRadians(yaw);
    }

    /** The water on this side is too shallow: over to the other one. */
    void cross() {
        side = -side;
    }

    /**
     * One tick.
     *
     * @param yaw where the boat points, as the game counts
     * @param pace how fast it sails, in blocks a tick
     */
    Turn swim(double boatX, double boatZ, double yaw, double pace, double halfLong, double halfWide) {
        age++;
        double aheadX = -Math.sin(Math.toRadians(yaw));
        double aheadZ = Math.cos(Math.toRadians(yaw));
        double ahead;
        double right;
        if (pace > STILL) {
            ahead = 0.4 + 1.4 * Math.sin(age * 0.031);
            right = side * (halfWide + 2 + 0.5 * Math.sin(age * 0.047));
        } else {
            round += 0.024;
            ahead = (halfLong + 2) * Math.cos(round);
            right = (halfWide + 2.4) * Math.sin(round) * side;
        }
        double toX = boatX + aheadX * ahead - aheadZ * right - x;
        double toZ = boatZ + aheadZ * ahead + aheadX * right - z;
        if (Math.hypot(toX, toZ) > LOST) {
            appear(boatX, boatZ, yaw, halfWide);
            return Turn.SWIMS;
        }
        // It pulls itself along with the boat and makes up for what is missing.
        vx += (aheadX * pace + toX * 0.07 - vx) * 0.16;
        vz += (aheadZ * pace + toZ * 0.07 - vz) * 0.16;
        x += vx;
        z += vz;
        double speed = Math.hypot(vx, vz);
        if (speed > 0.015) {
            double off = Math.IEEEremainder(Math.atan2(vx, vz) - heading, Math.PI * 2);
            heading += Math.clamp(off * 0.16, -0.16, 0.16);
        }
        beat += 0.2 + Math.min(0.5, speed);
        return leap(speed);
    }

    private Turn leap(double speed) {
        if (flight == 0) {
            double wished = 0.05 * Math.sin(age * 0.06);
            up += (wished - up) * 0.09;
            pitch *= 0.8;
            if (--calm > 0) {
                return Turn.SWIMS;
            }
            calm = random.nextInt(140, 320);
            flight = 1;
            return Turn.LEAPS;
        }
        flight++;
        double part = (double) flight / LEAP;
        double before = up;
        up = HIGH * 4 * part * (1 - part);
        double wanted = Math.clamp(Math.atan2(up - before, Math.max(0.12, speed)), -1.1, 1.1);
        pitch += (wanted - pitch) * 0.5;
        if (flight < LEAP) {
            return Turn.SWIMS;
        }
        flight = 0;
        up = 0;
        return Turn.LANDS;
    }

    /** Whether it is over the water. */
    boolean flies() {
        return flight > 0;
    }

    /** @param water the height of its middle while it only swims */
    GiantRig.Pose pose(double water) {
        double arch = flight == 0 ? 0 : 0.5 * Math.sin(Math.PI * flight / LEAP);
        return new GiantRig.Pose(x, water + up, z, heading, pitch, 0, arch, beat, flight == 0 ? 1.1 : 0.7);
    }
}
