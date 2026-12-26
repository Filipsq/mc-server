package pl.mchosting.server.lowisko;

/** The Leviathan of stone in the fountain of the market: two loops of its body, the tail and the head high over the square. */
final class Serpent {

    private static final int DECK = Harbour.DECK;

    /** Places the neck goes through, from the water to the head, which looks at the harbour. */
    private static final double[][] NECK = {
        {5, DECK - 2, -6},
        {4.5, DECK + 3, -6.5},
        {1.5, DECK + 9, -6.5},
        {-1.5, DECK + 14, -4},
        {-0.5, DECK + 18, -0.5},
        {0, DECK + 18.5, 3},
    };

    private static final double[][] FIRST_LOOP = {
        {4.5, DECK - 2, 1}, {4, DECK + 4, 1.5}, {0.5, DECK + 6.5, 2.5}, {-3.5, DECK + 4, 3}, {-4.5, DECK - 2, 3}
    };

    private static final double[][] SECOND_LOOP = {
        {-3, DECK - 2, -3}, {-4, DECK + 3, -3.5}, {-6.5, DECK + 4.5, -4}, {-9, DECK + 2.5, -3}, {-9.5, DECK - 2, -2.5}
    };

    private static final double[][] TAIL = {
        {7, DECK - 2, 5}, {7.6, DECK + 1, 5.6}, {7.2, DECK + 4, 6}, {6.6, DECK + 6.5, 6}
    };

    private Serpent() {}

    static void build(Site site) {
        body(site, NECK, 2.7, 2.1);
        body(site, FIRST_LOOP, 2.2, 1.9);
        body(site, SECOND_LOOP, 1.7, 1.4);
        body(site, TAIL, 1.3, 0.8);
        fluke(site);
        head(site);
    }

    /** A smooth line through all places, thick at its beginning and thinner at its end, with a fin along the back. */
    private static void body(Site site, double[][] places, double from, double to) {
        int steps = 60;
        double[][] line = new double[steps + 1][];
        for (int i = 0; i <= steps; i++) {
            line[i] = on(places, i / (double) steps);
        }
        for (int i = 0; i <= steps; i++) {
            double thick = from + (to - from) * i / steps;
            double[] at = line[i];
            site.lump(at[0], at[1], at[2], thick, thick, thick, (x, y, z) -> scale(site, x, y, z, at));
        }
        for (int i = 4; i < steps - 1; i += 4) {
            double thick = from + (to - from) * i / steps;
            double[] at = line[i];
            double[] next = line[i + 1];
            // Away from where the line bends to: that is the back.
            double[] out = back(line, i);
            boolean high = i / 4 % 2 == 0;
            for (double far = thick - 0.4; far < thick + (high ? 1.7 : 0.7); far += 0.4) {
                double on = Math.max(0, far - thick);
                int x = (int) Math.round(at[0] + (next[0] - at[0]) * on + out[0] * far);
                int y = (int) Math.round(at[1] + out[1] * far);
                int z = (int) Math.round(at[2] + out[2] * far);
                if (site.plan().drawn(site.x() + x, y, site.z() + z) == null) {
                    site.set(x, y, z, on > 1 ? "verdant_froglight[axis=y]" : "warped_planks");
                }
            }
        }
    }

    private static double[] back(double[][] line, int i) {
        double[] before = line[Math.max(0, i - 4)];
        double[] after = line[Math.min(line.length - 1, i + 4)];
        double x = line[i][0] - (before[0] + after[0]) / 2;
        double y = line[i][1] - (before[1] + after[1]) / 2;
        double z = line[i][2] - (before[2] + after[2]) / 2;
        double far = Math.hypot(Math.hypot(x, y), z);
        return far < 0.02 ? new double[] {0, 0, -1} : new double[] {x / far, y / far, z / far};
    }

    /** The scales: dark on the back and on top, light below. */
    private static String scale(Site site, int x, int y, int z, double[] middle) {
        double up = y - middle[1];
        double mixed = Harbour.chance(x + y * 3, z - y * 5, 1311);
        if (up < -0.9) {
            return mixed < 0.7 ? "prismarine" : "prismarine_bricks";
        }
        return mixed < 0.14 ? "prismarine_bricks" : "dark_prismarine";
    }

    /** A place on a smooth line through all others; {@code part} goes from 0 to 1. */
    private static double[] on(double[][] places, double part) {
        double along = part * (places.length - 1);
        int first = Math.min((int) along, places.length - 2);
        double t = along - first;
        double[] a = places[Math.max(0, first - 1)];
        double[] b = places[first];
        double[] c = places[first + 1];
        double[] d = places[Math.min(places.length - 1, first + 2)];
        double[] at = new double[3];
        for (int i = 0; i < 3; i++) {
            at[i] = 0.5
                    * (2 * b[i]
                            + (c[i] - a[i]) * t
                            + (2 * a[i] - 5 * b[i] + 4 * c[i] - d[i]) * t * t
                            + (3 * b[i] - a[i] - 3 * c[i] + d[i]) * t * t * t);
        }
        return at;
    }

    /** The two blades of the tail, as thin as a leaf; their tips look up. */
    private static void fluke(Site site) {
        for (int side : new int[] {-1, 1}) {
            for (int i = 0; i <= 4; i++) {
                int low = DECK + 7 + i * 2 / 3;
                site.box(7 + side * i, low, 6, 7 + side * i, low + (i < 3 ? 1 : 0), 6, "warped_planks");
            }
        }
    }

    /** The head with an open mouth, from which the water falls into the basin. */
    private static void head(Site site) {
        int y = DECK + 19;
        site.lump(0, y, 5, 2.9, 2.2, 3.6, (x, h, z) -> h >= y + 1 ? "dark_prismarine" : "prismarine_bricks");
        // The upper jaw, longer and with a hooked end; the lower one hangs open.
        site.lump(0, y + 0.6, 9.2, 2.1, 1.3, 3.1, Site.of("dark_prismarine"));
        site.lump(0, y - 2.4, 8, 1.8, 0.8, 2.8, Site.of("prismarine"));
        for (int side : new int[] {-1, 1}) {
            for (int z = 8; z <= 12; z += 2) {
                site.set(side * 2, y - 1, z, "end_rod[facing=down]");
            }
            site.set(side, y - 1, 12, "end_rod[facing=down]");
            site.box(side * 3, y + 1, 6, side * 3, y + 1, 7, "shroomlight");
            site.box(side * 3, y + 2, 5, side * 3, y + 2, 8, "dark_prismarine");
            // Horns that sweep back.
            for (int i = 0; i <= 5; i++) {
                site.box(
                        side * (2 + i / 3),
                        y + 2 + i / 2,
                        3 - i,
                        side * (2 + i / 3),
                        y + 3 + i / 2,
                        3 - i,
                        i > 3 ? "smooth_quartz" : "quartz_block");
            }
            // The fins at the cheeks.
            for (int i = 0; i <= 2; i++) {
                site.box(side * (3 + i), y - 1 - i / 2, 2 - i, side * (3 + i), y + 1, 3 - i, "warped_planks");
            }
        }
        for (int i = 0; i <= 3; i++) {
            site.set(0, y + 2 + (i < 2 ? 1 : 0), 6 - i * 2, "warped_planks");
        }
        site.box(0, DECK + 1, 10, 0, y - 2, 10, "water[level=8]");
        site.box(-1, DECK + 1, 11, 1, DECK + 1, 11, "water[level=7]");
    }
}
