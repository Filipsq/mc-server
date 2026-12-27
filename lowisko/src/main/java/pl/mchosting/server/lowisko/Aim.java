package pl.mchosting.server.lowisko;

import java.util.Optional;

/** Where thrown groundbait falls into the water: at the place the player looks at, or as near to it as it gets. */
final class Aim {

    /** Nobody throws it at their own feet. */
    private static final double NEAREST = 3;

    private static final double STEP = 0.5;

    record Spot(double x, double z) {}

    private Aim() {}

    /**
     * @param yaw the angles of the game: 0 looks south, 90 west
     * @param pitch more than 0 looks down
     * @param high how far the eyes are over the water
     * @param reach how far the {@link Thrower} gets
     * @return empty if there is only land that way
     */
    static Optional<Spot> at(double x, double z, double high, double yaw, double pitch, double reach, Hull.Land land) {
        double looks = pitch <= 0 ? reach : high / Math.tan(Math.toRadians(pitch));
        for (double far = Math.clamp(looks, NEAREST, reach); far >= NEAREST - 1; far -= STEP) {
            Spot spot = ahead(x, z, yaw, far);
            if (!land.at((int) Math.floor(spot.x), (int) Math.floor(spot.z))) {
                return Optional.of(spot);
            }
        }
        return Optional.empty();
    }

    /** Where a small boat starts to such a place: the first water in front of the player. */
    static Spot launch(double x, double z, Spot to, Hull.Land land) {
        double yaw = Math.toDegrees(Math.atan2(x - to.x, to.z - z));
        double far = Math.hypot(to.x - x, to.z - z);
        for (double start = 1.5; start < far; start += STEP) {
            Spot spot = ahead(x, z, yaw, start);
            if (!land.at((int) Math.floor(spot.x), (int) Math.floor(spot.z))) {
                return spot;
            }
        }
        return to;
    }

    private static Spot ahead(double x, double z, double yaw, double far) {
        double angle = Math.toRadians(yaw);
        return new Spot(x - Math.sin(angle) * far, z + Math.cos(angle) * far);
    }
}
