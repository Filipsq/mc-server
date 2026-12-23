package pl.mchosting.server.hub;

/** Repeatable randomness for the hub map: the same place always gets the same number, from 0 to 1. */
final class Noise {

    private Noise() {}

    /** A different number for every place, without any pattern. */
    static double at(int x, int z, int salt) {
        long hash = x * 374761393L + z * 668265263L + salt * 2147483647L;
        hash = (hash ^ (hash >>> 13)) * 1274126177L;
        hash ^= hash >>> 16;
        hash = hash * 0x9E3779B97F4A7C15L;
        hash ^= hash >>> 32;
        return (hash & 0xFFFFFF) / (double) 0x1000000;
    }

    /** Numbers that change slowly, in patches about {@code size} blocks wide. */
    static double soft(double x, double y, double z, int salt, double size) {
        double fine = size / 2.3;
        return lattice(x / size, y / size, z / size, salt) * .65
                + lattice(x / fine, y / fine, z / fine, salt + 101) * .35;
    }

    private static double lattice(double x, double y, double z, int salt) {
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        int z0 = (int) Math.floor(z);
        double fx = smooth(x - x0);
        double fy = smooth(y - y0);
        double fz = smooth(z - z0);
        double sum = 0;
        for (int a = 0; a < 2; a++) {
            for (int b = 0; b < 2; b++) {
                for (int c = 0; c < 2; c++) {
                    sum += (a == 0 ? 1 - fx : fx)
                            * (b == 0 ? 1 - fy : fy)
                            * (c == 0 ? 1 - fz : fz)
                            * at(x0 + a + (y0 + b) * 7919, z0 + c, salt);
                }
            }
        }
        return sum;
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }
}
