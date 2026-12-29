package pl.mchosting.server.lowisko;

/** A way over the water from corner to corner, for the race with the little Lewiatan. Only numbers. */
final class CalfWay {

    /** A place on it, or beside it. */
    record Spot(double x, double z) {}

    private final double[][] corners;

    /** @param corners x and z of every corner */
    CalfWay(double[]... corners) {
        this.corners = corners;
    }

    double length() {
        double all = 0;
        for (int i = 1; i < corners.length; i++) {
            all += part(i);
        }
        return all;
    }

    private double part(int i) {
        return Math.hypot(corners[i][0] - corners[i - 1][0], corners[i][1] - corners[i - 1][1]);
    }

    /** How far along the way somebody is, in blocks: the place on it that is nearest to them. */
    double along(double x, double z) {
        double best = 0;
        double least = Double.MAX_VALUE;
        double before = 0;
        for (int i = 1; i < corners.length; i++) {
            double long1 = part(i);
            double wayX = (corners[i][0] - corners[i - 1][0]) / long1;
            double wayZ = (corners[i][1] - corners[i - 1][1]) / long1;
            double on = Math.clamp((x - corners[i - 1][0]) * wayX + (z - corners[i - 1][1]) * wayZ, 0, long1);
            double off = Math.hypot(corners[i - 1][0] + wayX * on - x, corners[i - 1][1] + wayZ * on - z);
            if (off < least) {
                least = off;
                best = before + on;
            }
            before += long1;
        }
        return best;
    }

    /** The place so many blocks after its beginning; beyond its end it goes straight on. */
    Spot at(double blocks) {
        double rest = blocks;
        for (int i = 1; i < corners.length; i++) {
            double long1 = part(i);
            if (rest <= long1 || i == corners.length - 1) {
                double on = rest / long1;
                return new Spot(
                        corners[i - 1][0] + (corners[i][0] - corners[i - 1][0]) * on,
                        corners[i - 1][1] + (corners[i][1] - corners[i - 1][1]) * on);
            }
            rest -= long1;
        }
        throw new IllegalStateException("a way needs two corners");
    }
}
