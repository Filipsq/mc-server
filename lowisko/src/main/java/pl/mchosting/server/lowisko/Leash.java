package pl.mchosting.server.lowisko;

import java.util.Optional;

/**
 * How far an angler can walk while an easy fish hangs on their line: back, as one does who pulls, and a step to the sides, but not
 * out into the world. Everything lies flat, in blocks; the way to the float when the fish took the hook is ahead.
 */
final class Leash {

    static final double BACK = 3;
    static final double ASIDE = 2;
    static final double AHEAD = 1.5;

    /** How hard the line pulls right behind the end of it and with every block more, in blocks a tick. */
    private static final double HOLDS = 0.14;

    private static final double HARDER = 0.22;
    private static final double HARDEST = 0.42;

    private final double x;
    private final double z;
    private final double aheadX;
    private final double aheadZ;
    private double farthest;

    /** The way the line pulls, in blocks a tick. */
    record Pull(double x, double z) {}

    Leash(double x, double z, double floatX, double floatZ) {
        this.x = x;
        this.z = z;
        double far = Math.hypot(floatX - x, floatZ - z);
        aheadX = far < 0.01 ? 0 : (floatX - x) / far;
        aheadZ = far < 0.01 ? 1 : (floatZ - z) / far;
    }

    /** What the line does with an angler at a place; nothing as long as they have not come to the end of it. */
    Optional<Pull> pull(double atX, double atZ) {
        double ahead = ahead(atX, atZ);
        double aside = (atX - x) * aheadZ - (atZ - z) * aheadX;
        double tooFar = ahead - Math.clamp(ahead, -BACK, AHEAD);
        double tooWide = aside - Math.clamp(aside, -ASIDE, ASIDE);
        double over = Math.hypot(tooFar, tooWide);
        if (over < 1e-6) {
            return Optional.empty();
        }
        double hard = Math.min(HARDEST, HOLDS + HARDER * over) / over;
        return Optional.of(
                new Pull(-hard * (tooFar * aheadX + tooWide * aheadZ), -hard * (tooFar * aheadZ - tooWide * aheadX)));
    }

    /** How many blocks somebody has just gone back, farther than ever before in this fight: so much they have pulled. */
    double back(double atX, double atZ) {
        double far = Math.min(BACK, -ahead(atX, atZ));
        double more = Math.max(0, far - farthest);
        farthest += more;
        return more;
    }

    private double ahead(double atX, double atZ) {
        return (atX - x) * aheadX + (atZ - z) * aheadZ;
    }
}
