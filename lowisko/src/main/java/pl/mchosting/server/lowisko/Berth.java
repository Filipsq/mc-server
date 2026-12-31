package pl.mchosting.server.lowisko;

/**
 * A place for a boat in a settlement, seen from the middle of the settlement. The boat lies with its stern to the quay and its bow
 * to the open water, so that the first press of W leads out; and out of there means on the sea, a few boat lengths later.
 *
 * @param number the same as the number of the house it belongs to; those after the last house are for guests
 * @param x the edge of the quay, in the middle of the berth
 * @param outX the way from the quay to the open water, one block long; along x or along z
 * @param shoreX where the crew stands after it left the boat
 */
record Berth(int number, double x, double z, int outX, int outZ, double shoreX, double shoreZ) {

    /** Water for one boat: the largest one is 11 blocks long and 5.2 wide are the most. */
    static final double WIDE = 8;

    static final double LONG = 13;

    /** A boat whose middle is so far from the quay has left the settlement. */
    static final double LINE = 17.3;

    /** The same for who sails along the quay instead of away from it: past the three next berths. */
    private static final double ASIDE = 26;

    /** Between the quay and the stern. */
    private static final double GAP = 0.8;

    /** So far before the quay is the water somebody looks at who stands on the shore: the bow of a small boat. */
    private static final double BOW = 4;

    /** On a quay the crew stands beside the stern, on the side away from the canal: a trophy there would else be in its face. */
    private static final double STEP = 2.2;

    /** At a quay, where one steps ashore over the stern. */
    static Berth quay(double x, double z, int outX, int outZ) {
        double shoreX = x - outX * 1.5 + Math.abs(outZ) * Math.signum(x) * STEP;
        return new Berth(0, x, z, outX, outZ, shoreX, z - outZ * 1.5 + outX * STEP);
    }

    Berth numbered(int place) {
        return new Berth(place, x, z, outX, outZ, shoreX, shoreZ);
    }

    /** Where the middle of a boat of this length lies. */
    double boatX(double length) {
        return at(GAP + length / 2)[0];
    }

    double boatZ(double length) {
        return at(GAP + length / 2)[1];
    }

    /** A place on the water before the berth, so many blocks from the quay. */
    double[] at(double out) {
        return new double[] {x + outX * out, z + outZ * out};
    }

    /** How far from the quay a place is. */
    double out(double atX, double atZ) {
        return (atX - x) * outX + (atZ - z) * outZ;
    }

    /** Whether a boat with its middle there has sailed away from here. */
    boolean left(double atX, double atZ) {
        return out(atX, atZ) >= LINE || Math.abs((atX - x) * outZ - (atZ - z) * outX) > ASIDE;
    }

    /** Where the bow looks. */
    float yaw() {
        return (float) Math.toDegrees(Math.atan2(-outX, outZ));
    }

    /** Where somebody on the shore looks to see the boat before them. */
    float shoreYaw() {
        double[] bow = at(BOW);
        return (float) Math.toDegrees(Math.atan2(shoreX - bow[0], bow[1] - shoreZ));
    }
}
