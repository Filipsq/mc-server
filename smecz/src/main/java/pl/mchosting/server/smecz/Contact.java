package pl.mchosting.server.smecz;

/**
 * How cleanly a player meets the ball, without Bukkit. The ball does not have to be over the head:
 * in front of the player, a little to the side or a little behind is all a clean contact. Only a
 * ball far to the side or well behind the back is a weak one, which flies slower.
 */
final class Contact {

    /** A ball farther than this to the side of where the player looks is a weak contact. */
    static final double SIDE = 2.6;
    /** A ball farther than this behind the player is a weak contact. */
    static final double BEHIND = 1.4;

    enum Quality {
        CLEAN,
        WEAK
    }

    private Contact() {}

    /**
     * @param eye the player's eyes
     * @param look where the player looks (up and down do not matter: a spike may look at the floor)
     * @param ball the ball
     */
    static Quality of(Vec3 eye, Vec3 look, Vec3 ball) {
        double flatLength = Math.hypot(look.x(), look.z());
        double dx = ball.x() - eye.x();
        double dz = ball.z() - eye.z();
        if (flatLength < 1e-6) {
            // Looking straight up or down: only the distance counts.
            return Math.hypot(dx, dz) <= SIDE ? Quality.CLEAN : Quality.WEAK;
        }
        double ax = look.x() / flatLength;
        double az = look.z() / flatLength;
        double ahead = dx * ax + dz * az;
        double side = Math.abs(dx * az - dz * ax);
        return side <= SIDE && ahead >= -BEHIND ? Quality.CLEAN : Quality.WEAK;
    }
}
