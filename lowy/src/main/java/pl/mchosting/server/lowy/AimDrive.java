package pl.mchosting.server.lowy;

/**
 * Turns the movement keys of the aiming camera into a horizontal push, the way walking works in
 * Minecraft: forward is where the player looks, left and right are to the sides of that.
 */
final class AimDrive {

    /** Horizontal speed of the camera, blocks per tick, along the world's x and z. */
    record Push(double x, double z) {}

    private static final Push STILL = new Push(0, 0);

    private AimDrive() {}

    /**
     * @param yaw where the player looks, in Minecraft degrees (0 is south, +z; 90 is west, -x)
     * @param forward +1 for the forward key, -1 for the backward key, 0 for none or both
     * @param left +1 for the left key, -1 for the right key, 0 for none or both
     * @param speed blocks per tick; a diagonal is not faster than a straight line
     */
    static Push push(float yaw, int forward, int left, double speed) {
        if (forward == 0 && left == 0) {
            return STILL;
        }
        double radians = Math.toRadians(yaw);
        double sin = Math.sin(radians);
        double cos = Math.cos(radians);
        double scale = speed / Math.hypot(forward, left);
        // Looking south (yaw 0): forward is +z and left is east (+x).
        double x = (left * cos - forward * sin) * scale;
        double z = (forward * cos + left * sin) * scale;
        return new Push(x, z);
    }

    /** +1, -1 or 0 from a pair of opposite keys. */
    static int axis(boolean positive, boolean negative) {
        return positive == negative ? 0 : positive ? 1 : -1;
    }
}
