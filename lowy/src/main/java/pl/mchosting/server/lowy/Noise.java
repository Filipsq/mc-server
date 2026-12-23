package pl.mchosting.server.lowy;

/** Smooth random numbers for landscapes: the same place always gives the same number, from -1 to 1. */
final class Noise {

    private final long seed;

    Noise(long seed) {
        this.seed = seed;
    }

    /** Changes over about {@code size} blocks. */
    double at(double x, double z, double size) {
        return at(x, 0, z, size);
    }

    double at(double x, double y, double z, double size) {
        double u = x / size;
        double v = y / size;
        double w = z / size;
        long i = (long) Math.floor(u);
        long j = (long) Math.floor(v);
        long k = (long) Math.floor(w);
        double a = smooth(u - i);
        double b = smooth(v - j);
        double c = smooth(w - k);
        double low = mix(mix(node(i, j, k), node(i + 1, j, k), a), mix(node(i, j, k + 1), node(i + 1, j, k + 1), a), c);
        if (b == 0) {
            return low;
        }
        double high = mix(
                mix(node(i, j + 1, k), node(i + 1, j + 1, k), a),
                mix(node(i, j + 1, k + 1), node(i + 1, j + 1, k + 1), a),
                c);
        return mix(low, high, b);
    }

    /** Big shapes with smaller ones on them. */
    double rough(double x, double z, double size) {
        return (at(x, z, size) + .5 * at(x + 71.3, z - 23.9, size / 2.1) + .25 * at(x - 9.7, z + 55.1, size / 4.3))
                / 1.45;
    }

    /** A number from 0 to 1 that belongs to one block. */
    double grain(int x, int y, int z) {
        return (node(x, y + 977L, z) + 1) / 2;
    }

    private double node(long x, long y, long z) {
        long h = seed ^ x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
        h = (h ^ h >>> 32) * 0xD6E8FEB86659FD93L;
        h = (h ^ h >>> 32) * 0xD6E8FEB86659FD93L;
        return ((h ^ h >>> 32) >>> 11) * 0x1.0p-52 - 1;
    }

    private static double smooth(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    static double mix(double from, double to, double part) {
        return from + (to - from) * part;
    }

    /** 0 up to {@code from}, 1 past {@code to}, a soft slope between them. */
    static double rise(double value, double from, double to) {
        double t = Math.clamp((value - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }
}
