package pl.mchosting.server.lowisko;

import java.util.Optional;

/**
 * What a boat gets into in waters it is not built for: long before the current its captain is warned, in the current the ice begins to
 * crack, and with whoever steers on it goes down, see {@link Sinking}. At the end of the map there is only the current. Only numbers.
 */
final class Peril {

    /** So early somebody is warned who sails there, in blocks, or in ticks of the way if their boat is fast. */
    static final int AHEAD = 45;

    private static final int SOON = 20 * 5;

    /** Ticks until the same warning comes again. */
    private static final int AGAIN = 20 * 30;

    /** So deep in the current even the slowest boat gets if it is steered straight into it. */
    static final double DEEP = 0.3;

    /** Ticks somebody steers on there until their boat goes down, and how often it cracks in that time. */
    static final int DARING = 60;

    static final int CRACK = 20;

    /** Who steers along the edge does not steer into it: the least part of their way that leads there. */
    private static final double INTO = 0.35;

    /** Blocks between two places on the way ahead that are looked at. */
    private static final double STEP = 4;

    /** What happens in this tick. */
    enum Turn {
        NOTHING,
        /** The way leads into waters where the boat cannot be. */
        AHEAD,
        /** It is there, and is steered farther in. */
        CRACKS,
        SINKS
    }

    private int clock;
    private int warned = -AGAIN;
    private int daring;

    /**
     * For every tick.
     *
     * @param helm what the boat is steered to right now
     */
    Turn tick(Hull hull, Hull.Helm helm, Boat boat) {
        clock++;
        Optional<Edge> edge = hard(hull.x(), hull.z(), boat);
        if (edge.filter(one -> one.depth() >= DEEP && into(one, helm)).isEmpty()) {
            daring = Math.max(0, daring - 2);
            if (edge.isEmpty() && helm.power() > 0 && clock - warned >= AGAIN && ahead(hull, boat)) {
                warned = clock;
                return Turn.AHEAD;
            }
            return Turn.NOTHING;
        }
        daring++;
        if (daring >= DARING) {
            daring = 0;
            return Turn.SINKS;
        }
        return daring % CRACK == 1 ? Turn.CRACKS : Turn.NOTHING;
    }

    /** How near it is, from 0 to 1 when the boat goes down. */
    double near() {
        return daring / (double) DARING;
    }

    /** Whether nothing of this has been said a moment ago, so that there is room for other words. */
    boolean quiet() {
        return daring == 0 && clock - warned >= SOON * 3;
    }

    /** The current of waters that are too hard for a boat, if it is in one. */
    private static Optional<Edge> hard(double x, double z, Boat boat) {
        return Edge.at(x, z, boat).filter(edge -> !edge.ends());
    }

    /** Whether the boat comes deep into such a current if it sails on like this. */
    private static boolean ahead(Hull hull, Boat boat) {
        double far = Math.max(AHEAD, hull.ahead() * SOON);
        for (double way = STEP; way <= far; way += STEP) {
            if (hard(hull.x() + hull.aheadX() * way, hull.z() + hull.aheadZ() * way, boat)
                    .filter(edge -> edge.depth() >= DEEP)
                    .isPresent()) {
                return true;
            }
        }
        return false;
    }

    private static boolean into(Edge edge, Hull.Helm helm) {
        if (helm.power() <= 0 || Double.isNaN(helm.way())) {
            return false;
        }
        double way = Math.toRadians(helm.way());
        return Math.sin(way) * edge.outX() - Math.cos(way) * edge.outZ() > INTO;
    }
}
