package pl.mchosting.server.lowisko;

import java.util.UUID;

/**
 * A circle of {@link Groundbait} on the water. It works for every float in it, whoever threw it.
 *
 * @param radius in blocks
 * @param begins the tick of the server in which it fell into the water
 * @param ends the tick in which it is gone
 */
record Patch(UUID owner, Groundbait kind, double x, double z, double radius, int begins, int ends) {

    static Patch of(UUID owner, Groundbait kind, Thrower thrower, double x, double z, int now) {
        return new Patch(owner, kind, x, z, thrower.radius, now, now + thrower.seconds * 20);
    }

    boolean over(double atX, double atZ) {
        return away(atX, atZ) <= radius;
    }

    double away(double atX, double atZ) {
        return Math.hypot(atX - x, atZ - z);
    }

    /** Seconds until it is gone. */
    int left(int now) {
        return Math.max(0, Math.ceilDiv(ends - now, 20));
    }
}
