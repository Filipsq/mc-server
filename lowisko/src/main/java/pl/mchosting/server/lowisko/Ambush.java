package pl.mchosting.server.lowisko;

/**
 * How a big fish of waters that are too hard for a boat sinks it: its shadow comes from far ahead, then it leaps across the bow, before the
 * eyes of everybody aboard, and falls into the water beside it. Only numbers; angles as in {@link GiantRig.Pose}.
 *
 * @param x the middle of the boat, and where its bow points as a way of one block
 * @param front blocks from there to the line it leaps along
 * @param side 1 if it comes from the right of the boat, -1 from its left
 */
record Ambush(Giant giant, double x, double z, double aheadX, double aheadZ, double front, int side) {

    /** Ticks it is in the air, and a little under the water before and after that. */
    static final int LEAP = Sinking.CRASH + 4;

    /** Ticks until its tail is under the water too. */
    static final int END = LEAP + 8;

    /** Blocks from the bow to where one sees its shadow first. */
    private static final double FAR = 26;

    /** Between the bow and its back, in blocks, and what its fins need, in its lengths. */
    private static final double GAP = 0.8;

    private static final double FINS = 0.32;

    /** From where to where it leaps beside the line of the bow, in blocks and in its lengths. */
    private static final double RUN = 3;

    private static final double RUNS = 0.9;
    private static final double FALL = 1.5;
    private static final double FALLS = 0.35;

    /** How far it swims straight ahead before it leaps, in blocks. */
    private static final double STRAIGHT = 9;

    /** The one of every water that does this. Nothing waits in a calm sea. */
    static Giant beast(Water water) {
        return switch (water) {
            case ICE -> Giant.ORKA;
            case HOT -> Giant.REKIN_ZAR;
            case STORM -> Giant.MEGALODON;
            case CALM -> throw new IllegalArgumentException("every boat sails there");
        };
    }

    static Ambush of(Hull hull, double length, Water water, int side) {
        Giant beast = beast(water);
        return new Ambush(
                beast, hull.x(), hull.z(), hull.aheadX(), hull.aheadZ(), length / 2 + GAP + beast.length * FINS, side);
    }

    /** A place as it is seen from the boat, in blocks ahead of its middle and to that side from which the fish comes. */
    private double[] at(double ahead, double beside) {
        // To the right of somebody who looks to the south is the west.
        return new double[] {x + aheadX * ahead - aheadZ * beside * side, z + aheadZ * ahead + aheadX * beside * side};
    }

    /** Where it begins and ends to leap. */
    double[] from() {
        return at(front, RUN + giant.length * RUNS);
    }

    double[] to() {
        return at(front, -FALL - giant.length * FALLS);
    }

    /** Where its nose points while it leaps. */
    double heading() {
        double[] from = from();
        double[] to = to();
        return Math.atan2(to[0] - from[0], to[1] - from[1]);
    }

    /**
     * Its shadow on the way to where it leaps.
     *
     * @param part of the way, from 0 to 1
     * @param beat of its tail
     */
    GiantRig.Pose comes(double part, double beat) {
        double run = RUN + giant.length * RUNS;
        double[] first = at(front + FAR, run + 2);
        double[] turn = at(front, run + STRAIGHT);
        double[] last = from();
        double rest = 1 - part;
        double px = rest * rest * first[0] + 2 * rest * part * turn[0] + part * part * last[0];
        double pz = rest * rest * first[1] + 2 * rest * part * turn[1] + part * part * last[1];
        double wayX = rest * (turn[0] - first[0]) + part * (last[0] - turn[0]);
        double wayZ = rest * (turn[1] - first[1]) + part * (last[1] - turn[1]);
        return new GiantRig.Pose(px, low(), pz, Math.atan2(wayX, wayZ), 0, 0, 0, beat, 1.3);
    }

    /** @param tick of the leap, from 0 to {@link #END} */
    GiantRig.Pose leaps(int tick, double beat) {
        double part = Math.min(tick, END) / (double) LEAP;
        double[] from = from();
        double[] to = to();
        double wide = Math.hypot(to[0] - from[0], to[1] - from[1]);
        double steep = Math.atan2(high() * 4 * (1 - 2 * part), wide);
        double bow = Math.sin(Math.PI * Math.min(1, part));
        return new GiantRig.Pose(
                from[0] + (to[0] - from[0]) * part,
                low() + high() * 4 * part * (1 - part),
                from[1] + (to[1] - from[1]) * part,
                heading(),
                steep * 0.85,
                bow * 0.25,
                bow * 0.55,
                beat,
                1.4);
    }

    /** The height of its middle where nothing of it looks out of the water. */
    private double low() {
        return Beast.SURFACE - GiantRig.of(giant).top - 0.9;
    }

    /** How far above that it leaps: over the bow, but not above what somebody sees who looks ahead. */
    private double high() {
        return 1.2 + giant.length * 0.34 + Beast.SURFACE - low();
    }
}
