package pl.mchosting.server.kosmetyki;

/**
 * Which way a player's body faces. The game works this out by itself in every player's client
 * (the server is never told), so things worn on the back must work it out the same way to stay
 * on the back: the body turns towards where the player walks, follows the head while they swing
 * an arm, and never stays more than {@link #MAX_FROM_HEAD} degrees away from the head. Plain
 * logic, no Bukkit.
 */
final class BodyYaw {

    /** How far the head may turn away from the body before the body follows. */
    static final float MAX_FROM_HEAD = 50;

    /** Slower than this (blocks per tick, squared) the player counts as standing. */
    private static final double MOVING_SQUARED = 0.0025;

    private BodyYaw() {}

    /**
     * The body's yaw one tick later.
     *
     * @param body the body's yaw now, degrees
     * @param head where the player looks, degrees
     * @param dx how far the player moved this tick along x
     * @param dz how far the player moved this tick along z
     * @param swinging whether the player is swinging an arm
     */
    static float next(float body, float head, double dx, double dz, boolean swinging) {
        float target = body;
        if (dx * dx + dz * dz > MOVING_SQUARED) {
            float walking = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            float fromHead = Math.abs(wrap(head) - walking);
            // Walking backwards: the body keeps facing the way the player looks.
            target = fromHead > 95 && fromHead < 265 ? walking - 180 : walking;
        }
        if (swinging) {
            target = head;
        }
        float turned = body + wrap(target - body) * 0.3f;
        float off = wrap(head - turned);
        if (Math.abs(off) > MAX_FROM_HEAD) {
            turned += off - Math.signum(off) * MAX_FROM_HEAD;
        }
        return wrap(turned);
    }

    /** The same angle between -180 (inclusive) and 180. */
    static float wrap(float degrees) {
        float wrapped = degrees % 360;
        if (wrapped >= 180) {
            wrapped -= 360;
        } else if (wrapped < -180) {
            wrapped += 360;
        }
        return wrapped;
    }
}
