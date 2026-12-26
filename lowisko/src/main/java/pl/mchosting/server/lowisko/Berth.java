package pl.mchosting.server.lowisko;

/**
 * A place for a boat in the harbour of a settlement, seen from the middle of the settlement. The boat lies with its stern to the quay
 * and its bow to the open water, so that the first press of W leads out.
 *
 * @param number the same as the number of the house it is meant for; those after the last house are for guests
 * @param x the edge of the quay, in the middle of the berth
 * @param outX the way from the quay to the open water, one block long; along x or along z
 */
record Berth(int number, double x, double z, int outX, int outZ) {

    /** Water for one boat: the largest one is 11 blocks long and 5.2 wide are the most. */
    static final double WIDE = 8;

    static final double LONG = 13;

    /** Between the quay and the stern. */
    private static final double GAP = 0.8;

    /** So far from the quay is the middle of the water that boats pass in front of the berth. */
    private static final double LANE = 20;

    /** Where the middle of a boat of this length lies. */
    double boatX(double length) {
        return x + outX * (GAP + length / 2);
    }

    double boatZ(double length) {
        return z + outZ * (GAP + length / 2);
    }

    /** In front of the berth, where a boat turns around before it goes in. */
    double laneX() {
        return x + outX * LANE;
    }

    double laneZ() {
        return z + outZ * LANE;
    }

    /** Where the bow looks, and also who steps ashore backwards. */
    float yaw() {
        return (float) Math.toDegrees(Math.atan2(-outX, outZ));
    }

    /** Where the crew stands after it left the boat. */
    double shoreX() {
        return x - outX * 1.5;
    }

    double shoreZ() {
        return z - outZ * 1.5;
    }

    /** What players read: they count from one. */
    int label() {
        return number + 1;
    }
}
