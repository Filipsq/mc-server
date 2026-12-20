package pl.mchosting.server.legendy;

/**
 * Turns a model towards what it looks at a little every frame, instead of snapping round at once. Angles are Minecraft
 * yaws in degrees (0 = south, 90 = west); the turn always goes the short way round, also across ±180.
 */
final class Facing {
    /** Degrees an enemy may turn in one frame (five ticks): a full half turn takes about three frames. */
    static final float ENEMY = 65;
    /** Degrees a companion may turn in one frame; it is light and quick. */
    static final float COMPANION = 80;

    private Facing() {}

    /** The yaw that looks along (dx, dz). */
    static float yaw(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    /** The difference {@code to - from} brought into -180..180. */
    static float delta(float from, float to) {
        float d = (to - from) % 360;
        if (d > 180) d -= 360;
        if (d <= -180) d += 360;
        return d;
    }

    /** The yaw {@code from} turned towards {@code to} by at most {@code most} degrees, the short way round. */
    static float turn(float from, float to, float most) {
        float d = delta(from, to);
        return wrap(from + Math.clamp(d, -most, most));
    }

    /** A yaw in -180..180. */
    static float wrap(float yaw) {
        float y = yaw % 360;
        if (y >= 180) y -= 360;
        if (y < -180) y += 360;
        return y;
    }
}
