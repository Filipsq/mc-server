package pl.mchosting.server.lowisko;

import java.util.List;

/**
 * Where the name of a seller hangs: over the head, or a step out in front of the counter where a roof is too low for it.
 * It turns to whoever looks at it, so it needs the room of a whole round table.
 *
 * @param ahead blocks before the seller
 * @param up blocks over the feet, where its lowest line begins
 */
record Nameplate(double ahead, double up) {

    /** What is solid. */
    interface Solid {
        boolean at(double x, double y, double z);
    }

    /** How high two lines are, with their dark ground. */
    static final double HIGH = .52;

    /** Where it may hang, besides over the head: the nearest free place is taken. */
    private static final List<Nameplate> AHEAD = List.of(
            new Nameplate(.8, 2.75),
            new Nameplate(1.2, 2.45),
            new Nameplate(1.6, 2.45),
            new Nameplate(1.2, 2.3),
            new Nameplate(1.6, 2.3),
            new Nameplate(2, 2.3));

    /** In how many directions, and at how many points of its half, it is tried. */
    private static final int TURNS = 16;

    private static final int POINTS = 5;

    /**
     * @param over where it would begin over the head
     * @param wide how wide its longer line is, in blocks
     */
    static Nameplate of(Isle.Stand stand, double over, double wide, Solid solid) {
        Nameplate best = new Nameplate(0, over);
        double least = best.hidden(stand, wide, solid);
        for (Nameplate next : AHEAD) {
            if (least == 0) {
                break;
            }
            double hidden = next.hidden(stand, wide, solid);
            if (hidden < least) {
                best = next;
                least = hidden;
            }
        }
        return best;
    }

    double x(Isle.Stand stand) {
        return stand.x() - Math.sin(Math.toRadians(stand.yaw())) * ahead;
    }

    double z(Isle.Stand stand) {
        return stand.z() + Math.cos(Math.toRadians(stand.yaw())) * ahead;
    }

    /** How much of it is inside blocks, whoever looks at it: 0 to 1. */
    double hidden(Isle.Stand stand, double wide, Solid solid) {
        int hit = 0;
        for (int turn = 0; turn < TURNS; turn++) {
            double angle = Math.PI * 2 * turn / TURNS;
            for (int point = 0; point <= POINTS; point++) {
                double out = wide / 2 * point / POINTS;
                double x = x(stand) + Math.cos(angle) * out;
                double z = z(stand) + Math.sin(angle) * out;
                for (double high : new double[] {.02, .5, .98}) {
                    hit += solid.at(x, stand.y() + up + HIGH * high, z) ? 1 : 0;
                }
            }
        }
        return hit / (double) (TURNS * (POINTS + 1) * 3);
    }
}
