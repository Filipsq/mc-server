package pl.mchosting.server.hub;

/** An exact place of a {@link BlockMap}. */
record Vec(double x, double h, double z) {

    Vec plus(double dx, double dh, double dz) {
        return new Vec(x + dx, h + dh, z + dz);
    }

    /** The place {@code share} of the way to {@code end}, lifted by {@code up}. */
    Vec towards(Vec end, double share, double up) {
        return new Vec(x + (end.x - x) * share, h + (end.h - h) * share + up, z + (end.z - z) * share);
    }

    /** A point of the curve from {@code a} to {@code d} that is pulled towards {@code b} and {@code c}. */
    static Vec onCurve(Vec a, Vec b, Vec c, Vec d, double t) {
        double m = 1 - t;
        double wa = m * m * m;
        double wb = 3 * m * m * t;
        double wc = 3 * m * t * t;
        double wd = t * t * t;
        return new Vec(
                wa * a.x + wb * b.x + wc * c.x + wd * d.x,
                wa * a.h + wb * b.h + wc * c.h + wd * d.h,
                wa * a.z + wb * b.z + wc * c.z + wd * d.z);
    }
}
