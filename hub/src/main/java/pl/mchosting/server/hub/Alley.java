package pl.mchosting.server.hub;

/**
 * The way from the meadow to the lagoon: boards laid through the skeleton of an old sea serpent. It
 * begins between its jaws, runs between two streams and crosses the void to the islet on the
 * serpent's spine. All places are in the axes of the {@link LeviathanGate}.
 */
final class Alley {

    /** The first row of boards; the last one joins the pier of the lagoon. */
    private static final int START = -41;

    private static final int END = -15;

    /** The edge of the great island: from this row to the last one there is nothing under the boards. */
    private static final int COAST = -25;

    /** Rows with a pair of ribs. */
    private static final int[] RIBS = {-36, -31, -26, -21, -17};

    private static final String BONE = "bone_block[axis=y]";
    private static final String TOOTH = "smooth_quartz";
    private static final String BEAM = "spruce_log";

    private Alley() {}

    static void build(Frame l) {
        l.box(-3, 1, START, 3, 6, END, BlockMap.AIR);
        boards(l);
        spine(l);
        for (int d : RIBS) {
            for (int side : new int[] {-1, 1}) {
                rib(l, d, side);
            }
        }
        jaws(l);
    }

    private static void boards(Frame l) {
        for (int d = START; d <= END; d++) {
            for (int u = -2; u <= 2; u++) {
                boolean broken = d < START + 3 && Noise.at(l.x(u, d), l.z(u, d), 96) * 3 > d - START + .8;
                if (!broken) {
                    l.set(u, 1, d, Paint.slab(Math.floorMod(d, 4) == 0 ? "dark_oak" : "spruce"));
                }
            }
            if (d < COAST) {
                continue;
            }
            for (int side : new int[] {-1, 1}) {
                l.set(side * 2, 0, d, Paint.log(BEAM, l.axisD()));
                l.set(side * 3, 1, d, Paint.log("stripped_spruce_log", l.axisD()));
                l.set(side * 3, 2, d, "spruce_fence");
            }
            if (Math.floorMod(d, 4) == 0) {
                l.box(-1, 0, d, 1, 0, d, Paint.log(BEAM, l.axisU()));
            }
        }
    }

    /** The bones that carry the bridge. */
    private static void spine(Frame l) {
        for (int d = COAST - 3; d <= END + 2; d++) {
            l.box(0, -3, d, 0, -2, d, Paint.log("bone_block", l.axisD()));
            if (Math.floorMod(d, 3) == 0) {
                l.box(-1, -3, d, 1, -2, d, Paint.log("bone_block", l.axisU()));
                l.set(0, -1, d, BONE);
                l.set(0, -4, d, BONE);
            }
        }
    }

    /** A rib from the spine around the boards, with a lantern under its end. They get lower towards the lagoon. */
    private static void rib(Frame l, int d, int side) {
        double top = 4.4 + (RIBS[RIBS.length - 1] - d) * .13;
        bone(l, d, side, .85, .6, .5, -2.5, 5.7, -3.5, 6.6, top * .56, 3.4, top);
        int h = (int) Math.ceil(top) + 1;
        while (!l.get(side * 3, h, d).equals(BONE)) {
            h--;
        }
        while (l.get(side * 3, h, d).equals(BONE)) {
            h--;
        }
        l.set(side * 3, h, d, Paint.HANGING_LANTERN);
    }

    /** One bone in row {@code d}: a curve through u and h of four points, thinner at its end. */
    private static void bone(Frame l, int d, int side, double thick, double thin, double... p) {
        for (int i = 0; i <= 80; i++) {
            double t = i / 80.0;
            Vec at = Vec.onCurve(
                    new Vec(side * p[0], p[1], d),
                    new Vec(side * p[2], p[3], d),
                    new Vec(side * p[4], p[5], d),
                    new Vec(side * p[6], p[7], d),
                    t);
            double radius = thick + (thin - thick) * t;
            Shapes.ellipsoid(l, at, radius, radius, .55, BONE);
        }
    }

    /** Two jaw bones that stand on both sides of the first boards, their teeth to the inside. */
    private static void jaws(Frame l) {
        for (int side : new int[] {-1, 1}) {
            for (int d = START; d <= START + 1; d++) {
                bone(l, d, side, 1.3, .6, 5, -1, 6.6, 2.5, 6.2, 6.5, 3.5, 8.6);
            }
            for (int h = 2; h <= 6; h += 2) {
                l.set(side * 4, h, START, TOOTH);
            }
        }
    }
}
