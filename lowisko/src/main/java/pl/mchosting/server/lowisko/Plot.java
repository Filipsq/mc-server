package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * One of the fifty places for a house in a {@link Lagoon}. Sixteen stand around the harbour and look at it, four on every side; the
 * others stand behind them on a second street. They are counted along the streets, clockwise from the north-west, so that the first
 * players live next to each other and right at the market. The houses are drawn in the blocks of the plot: x to the right and z away
 * from the middle of the settlement, for who comes from there. {@code turn} quarter turns bring them into the world.
 *
 * @param number counts through all settlements
 */
record Plot(int number) {

    /** Plots of one settlement. */
    static final int PLACES = 50;

    /** Those of them that stand around the harbour; they come first. */
    static final int FIRST_ROW = 16;

    /** Blocks between two neighbours. */
    static final int APART = 30;

    /** The blocks that belong to a plot, in its own directions. */
    static final int WIDE = 14;

    static final int FRONT = -3;
    static final int BACK = 26;

    /** Behind the house begins a jetty that is always there; the house brings the way to it. */
    static final int PIER = 27;

    /** From here up to here is a house, piles and tower tops included. */
    static final int LOW = 50;

    static final int HIGH = 102;

    /** From the middle of a street to the first block of a plot. */
    private static final int SET_BACK = 7;

    /** Where a plot lies: the side of the settlement, blocks to its right and blocks from the middle. */
    private record Lot(int turn, int side, int away) {}

    private static final List<Lot> LOTS = lots();

    private static List<Lot> lots() {
        List<Lot> lots = new ArrayList<>();
        // North, east, south, west; to the left of who looks out from the middle first.
        int[] turns = {2, 1, 0, 3};
        for (int turn : turns) {
            for (int side : new int[] {53, 23, -23, -53}) {
                lots.add(new Lot(turn, side, Lagoon.STREET + SET_BACK));
            }
        }
        for (int turn : turns) {
            // In the south the canal goes through the middle; on both other sides the corners belong to the north and
            // the south.
            int count = turn % 2 == 0 ? 10 : 7;
            for (int i = 0; i < count; i++) {
                int side = (count - 1) * APART / 2 - i * APART;
                lots.add(new Lot(turn, side + (turn == 0 ? Integer.signum(side) * 8 : 0), Lagoon.OUTER + SET_BACK));
            }
        }
        return List.copyOf(lots);
    }

    /** The plot with a place of the first settlement whose directions are those of the world. */
    static Plot straight() {
        for (int number = 0; ; number++) {
            if (LOTS.get(number).turn == 0) {
                return new Plot(number);
            }
        }
    }

    private Lot lot() {
        return LOTS.get(number % PLACES);
    }

    int settlement() {
        return number / PLACES;
    }

    /** The number on the post in front of it. */
    int label() {
        return number % PLACES + 1;
    }

    int turn() {
        return lot().turn;
    }

    /** Whether it looks at the harbour. */
    boolean firstRow() {
        return number % PLACES < FIRST_ROW;
    }

    /** The last block of the jetty: in the first row it leads to the second street, in the other one it ends over the open water. */
    int head() {
        return firstRow() ? Lagoon.OUTER - Lagoon.HALF_STREET - 1 - Lagoon.STREET - SET_BACK : 34;
    }

    /** The block of the world that is block {@code x}, {@code z} of the plot. */
    int x(int x, int z) {
        return Lagoon.middle(settlement()) + turned(x + lot().side, z + lot().away)[0];
    }

    int z(int x, int z) {
        return turned(x + lot().side, z + lot().away)[1];
    }

    private int[] turned(int x, int z) {
        return switch (turn()) {
            case 0 -> new int[] {x, z};
            case 1 -> new int[] {z, -x};
            case 2 -> new int[] {-x, -z};
            default -> new int[] {-z, x};
        };
    }

    /** The other way round: the block of the plot that a block of the world is. */
    Harbour.Spot spot(int worldX, int y, int worldZ) {
        int x = worldX - Lagoon.middle(settlement());
        int[] back = switch (turn()) {
            case 0 -> new int[] {x, worldZ};
            case 1 -> new int[] {-worldZ, x};
            case 2 -> new int[] {-x, -worldZ};
            default -> new int[] {worldZ, -x};
        };
        return new Harbour.Spot(back[0] - lot().side, y, back[1] - lot().away);
    }

    /** The plot of a settlement on which a block of the world is. */
    static Optional<Plot> at(int worldX, int worldZ) {
        if (!Lagoon.here(worldX)) {
            return Optional.empty();
        }
        int first = Lagoon.number(worldX) * PLACES;
        return IntStream.range(first, first + PLACES)
                .mapToObj(Plot::new)
                .filter(plot -> {
                    Harbour.Spot spot = plot.spot(worldX, 0, worldZ);
                    return Math.abs(spot.x()) <= WIDE && spot.z() >= FRONT && spot.z() <= BACK;
                })
                .findFirst();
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
        double middle = (Plot.FRONT + head()) / 2.0;
        double dx = x - worldX(0.5, middle);
        double dz = z - worldZ(0.5, middle);
        double along = turn() % 2 == 0 ? dz : dx;
        double across = turn() % 2 == 0 ? dx : dz;
        return Math.abs(across) <= WIDE + margin && Math.abs(along) <= head() - middle + margin;
    }

    /** Whether a place is where houses stand: on the plot itself, not on the jetty behind it. */
    boolean built(double x, double z) {
        double middle = (FRONT + BACK + 1) / 2.0;
        double dx = x - worldX(0.5, middle);
        double dz = z - worldZ(0.5, middle);
        double along = turn() % 2 == 0 ? dz : dx;
        double across = turn() % 2 == 0 ? dx : dz;
        return Math.abs(across) <= WIDE + 1 && Math.abs(along) <= BACK + 1 - middle;
    }

    /** Whether the house of the other one stands right beside this. */
    boolean beside(Plot other) {
        return !equals(other)
                && settlement() == other.settlement()
                && away(other.worldX(0.5, 0), other.worldZ(0.5, 0)) <= APART + 1;
    }

    /** Blocks from the house to the middle of the market. */
    int market() {
        return (int) Math.round(away(Lagoon.middle(settlement()) + 0.5, (Marina.NORTH + Square.FOUNTAIN) / 2.0));
    }

    /** Blocks from the house to where its boat lies. */
    int shore() {
        Berth berth = Marina.BERTHS.get(number % PLACES);
        return (int) Math.round(away(Lagoon.middle(settlement()) + berth.shoreX(), berth.shoreZ()));
    }

    /** Blocks from a place to the front of the house. */
    double away(double x, double z) {
        return Math.hypot(x - worldX(0.5, 0), z - worldZ(0.5, 0));
    }
}
