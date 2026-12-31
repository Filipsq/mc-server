package pl.mchosting.server.lowisko;

/**
 * An opening that players walk through, seen from above. Pure.
 *
 * @param x its middle
 * @param yaw where its front looks, as the game counts it
 * @param half from the middle to both sides
 */
record Doorway(double x, double z, float yaw, double half) {

    /** So near to the opening somebody is in it: their eyes must not come through the picture that hangs there. */
    private static final double DEEP = 0.8;

    /** The way of somebody who runs is shorter, also after a stutter; whoever comes from farther away was put there. */
    private static final double STEP = 4;

    /** Whether somebody who was at one place a tick ago walks in now, from the front or from behind. */
    boolean entered(double fromX, double fromZ, double toX, double toZ) {
        return in(toX, toZ) && !in(fromX, fromZ) && Math.hypot(toX - fromX, toZ - fromZ) < STEP;
    }

    private boolean in(double atX, double atZ) {
        double sin = Math.sin(Math.toRadians(yaw));
        double cos = Math.cos(Math.toRadians(yaw));
        double before = (atZ - z) * cos - (atX - x) * sin;
        double beside = (atX - x) * cos + (atZ - z) * sin;
        return Math.abs(before) <= DEEP && Math.abs(beside) <= half;
    }

    /** A place so many blocks in front of it. */
    double[] front(double blocks) {
        return new double[] {x - Math.sin(Math.toRadians(yaw)) * blocks, z + Math.cos(Math.toRadians(yaw)) * blocks};
    }

    double away(double atX, double atZ) {
        return Math.hypot(atX - x, atZ - z);
    }
}
