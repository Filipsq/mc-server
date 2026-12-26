package pl.mchosting.server.hub;

/**
 * The bridge to the lagoon: boards laid through the skeleton of an old sea serpent. It begins between
 * the jaws at the edge of the great island and crosses the void to the islet on the serpent's spine.
 * On the way there is only an open path between two streams, so that from the terrace the bones hide
 * nothing of the other entrances. All places are in the axes of the {@link LeviathanGate}.
 */
final class Alley {

    /** The row of the jaws: in line with the farther knight of the {@link LegendsGate}, no nearer to the spawn. */
    private static final int JAWS = Valley.LAGOON[0] - Valley.LEGENDS[0] + LegendsGate.KNIGHTS;

    /** The first row of boards; the last one joins the pier of the lagoon. */
    static final int START = JAWS - 2;

    private static final int END = -15;

    /** Rows with a pair of ribs. */
    private static final int[] RIBS = {JAWS + 3, JAWS + 6, JAWS + 9};

    private static final String BONE = "bone_block[axis=y]";
    private static final String TOOTH = "smooth_quartz";
    private static final String BEAM = "spruce_log";

    private Alley() {}

    static void build(Frame l) {
        l.box(-3, 1, START, 3, 6, END, BlockMap.AIR);
        posts(l);
        boards(l);
        spine(l);
        for (int d : RIBS) {
            for (int side : new int[] {-1, 1}) {
                rib(l, d, side);
            }
        }
        jaws(l);
    }

    /** Low posts with lanterns on both sides of the path to the bridge. */
    private static void posts(Frame l) {
        for (int d = START - 3; d >= START - 13; d -= 5) {
            for (int side : new int[] {-1, 1}) {
                l.box(side * 3, 0, d, side * 3, 1, d, Paint.log(BEAM, "y"));
                l.set(side * 3, 2, d, Paint.LANTERN);
            }
        }
    }

    private static void boards(Frame l) {
        for (int d = START; d <= END; d++) {
            for (int u = -2; u <= 2; u++) {
                boolean broken = d == START && Noise.at(l.x(u, d), l.z(u, d), 96) < .4;
                if (!broken) {
                    l.set(u, 1, d, Paint.slab(Math.floorMod(d, 4) == 0 ? "dark_oak" : "spruce"));
                }
            }
            if (d < JAWS) {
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
        for (int d = JAWS - 1; d <= END + 2; d++) {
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

    /** Two jaw bones on both sides of the first boards, their teeth to the inside. */
    private static void jaws(Frame l) {
        for (int side : new int[] {-1, 1}) {
            for (int d = JAWS - 1; d <= JAWS; d++) {
                bone(l, d, side, .85, .45, 5.8, -1, 7.4, .8, 7.6, 4.6, 4, 5.6);
            }
            for (int h = 2; h <= 4; h += 2) {
                int u = 3;
                while (u < 8 && !l.get(side * (u + 1), h, JAWS - 1).equals(BONE)) {
                    u++;
                }
                l.set(side * u, h, JAWS - 1, TOOTH);
            }
        }
    }
}
