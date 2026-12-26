package pl.mchosting.server.lowisko;

/**
 * One of the twelve places for a house in a {@link Lagoon}, three on every side of the pier. The houses are drawn in the blocks
 * of the plot: x to the right and z away from the middle of the settlement, for who comes from there. {@code turn} quarter
 * turns bring them into the world.
 *
 * @param number counts through all settlements
 */
record Plot(int number) {

    /** Plots of one settlement. */
    static final int PLACES = 12;

    /** Blocks between two neighbours. */
    static final int APART = 30;

    /** The blocks that belong to a plot, in its own directions; the boat lies beside {@link #HEAD}. */
    static final int WIDE = 14;

    static final int FRONT = -3;
    static final int BACK = 26;

    /** The head of the pier behind the house is always there; the house brings the way to it. */
    static final int PIER = 27;

    static final int HEAD = 34;

    /** From here up to here is a house, piles and tower tops included. */
    static final int LOW = 50;

    static final int HIGH = 102;

    int settlement() {
        return number / PLACES;
    }

    int turn() {
        return number % PLACES / 3;
    }

    private int side() {
        return (number % 3 - 1) * APART;
    }

    private static final int AWAY = Lagoon.RING + 7;

    /** The block of the world that is block {@code x}, {@code z} of the plot. */
    int x(int x, int z) {
        return Lagoon.middle(settlement()) + turned(x + side(), z + AWAY)[0];
    }

    int z(int x, int z) {
        return turned(x + side(), z + AWAY)[1];
    }

    private int[] turned(int x, int z) {
        return switch (turn()) {
            case 0 -> new int[] {x, z};
            case 1 -> new int[] {z, -x};
            case 2 -> new int[] {-x, -z};
            default -> new int[] {-z, x};
        };
    }

    /** The same for a place inside a block: 0.5 is its middle. */
    double worldX(double x, double z) {
        return x(0, 0)
                + 0.5
                + switch (turn()) {
                    case 0 -> x - 0.5;
                    case 1 -> z - 0.5;
                    case 2 -> 0.5 - x;
                    default -> 0.5 - z;
                };
    }

    double worldZ(double x, double z) {
        return z(0, 0)
                + 0.5
                + switch (turn()) {
                    case 0 -> z - 0.5;
                    case 1 -> 0.5 - x;
                    case 2 -> 0.5 - z;
                    default -> x - 0.5;
                };
    }

    /** A direction of the plot as one of the world: 0 looks away from the middle of the settlement. */
    float yaw(double yaw) {
        return (float) Math.IEEEremainder(yaw - 90 * turn(), 360);
    }

    /** Whether a place of the world is on the plot or right beside it. */
    boolean near(double x, double z, double margin) {
        double middle = (Plot.FRONT + Plot.HEAD) / 2.0;
        double dx = x - worldX(0.5, middle);
        double dz = z - worldZ(0.5, middle);
        double along = turn() % 2 == 0 ? dz : dx;
        double across = turn() % 2 == 0 ? dx : dz;
        return Math.abs(across) <= WIDE + margin && Math.abs(along) <= HEAD - middle + margin;
    }

    /** The pier behind the house, with the boat beside it and its bow to the open sea. */
    Isle.Dock dock() {
        return new Isle.Dock(
                Island.PORT,
                worldX(0.5, HEAD - 1.5),
                Harbour.DECK + 1,
                worldZ(0.5, HEAD - 1.5),
                yaw(180),
                worldX(6.5, HEAD - 1),
                worldZ(6.5, HEAD - 1),
                yaw(0));
    }
}
