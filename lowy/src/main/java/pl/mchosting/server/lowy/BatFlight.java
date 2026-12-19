package pl.mchosting.server.lowy;

import java.util.random.RandomGenerator;

/**
 * The calm flight of a wild bat. A vanilla bat is tiny and darts about at random, which made it
 * nearly impossible to hit; here it glides slowly on a smooth loop around the spot it appeared at,
 * low over the field, so a hunter can lead the shot.
 */
record BatFlight(
        double homeX, double homeZ, double radiusX, double radiusZ, double phaseX, double phaseZ, double phaseY) {

    /** How many times bigger than a vanilla bat. */
    static final double SCALE = 2.5;
    /** The widest a loop reaches from its middle. */
    static final double MAX_RADIUS = 6;

    private static final double MIN_RADIUS = 4;
    /** Radians per tick; different on each axis, so the loop is not a plain circle. */
    private static final double TURN_X = 0.014;

    private static final double TURN_Z = 0.010;
    private static final double TURN_Y = 0.02;
    /** Height of the middle of the flight over the field's floor block, and how far it bobs. */
    private static final double HEIGHT = 4;

    private static final double BOB = 1.2;

    static BatFlight around(double homeX, double homeZ, RandomGenerator random) {
        return new BatFlight(
                homeX,
                homeZ,
                random.nextDouble(MIN_RADIUS, MAX_RADIUS),
                random.nextDouble(MIN_RADIUS, MAX_RADIUS),
                random.nextDouble(Math.TAU),
                random.nextDouble(Math.TAU),
                random.nextDouble(Math.TAU));
    }

    /** Where the bat is at this tick, on map 0. */
    Point at(long tick) {
        return new Point(
                homeX + radiusX * Math.sin(TURN_X * tick + phaseX),
                Layout.FIELD_Y + HEIGHT + BOB * Math.sin(TURN_Y * tick + phaseY),
                homeZ + radiusZ * Math.sin(TURN_Z * tick + phaseZ));
    }

    /** Minecraft yaw of the way the bat is flying at this tick. */
    float yaw(long tick) {
        double dx = radiusX * TURN_X * Math.cos(TURN_X * tick + phaseX);
        double dz = radiusZ * TURN_Z * Math.cos(TURN_Z * tick + phaseZ);
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }
}
