package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Where the boats of a settlement lie. In its middle is the harbour, a basin between quays with two long piers in it: there are the
 * berths of the houses around it and those for guests. The houses of the second row have a jetty behind them and their boat right
 * beside it. All places here are counted from the middle of the settlement, whose block is 0, 0.
 */
final class Marina {

    /** The basin reaches from block -HALF to block HALF and from row NORTH to row SOUTH. */
    static final int HALF = 66;

    static final int NORTH = -18;
    static final int SOUTH = 70;

    /** Half of the canal that leads from the basin to the open water, without its middle. */
    static final int CANAL = 8;

    /** The two piers begin at the market and end in the row END; these are their first and their last block to the side. */
    static final int PIER = 22;

    static final int WALK = 5;
    static final int END = 38;

    /** The platform at the end of a pier is a little wider and so long. */
    static final int HEAD = 7;

    /** The boats behind the houses: from the middle of the jetty to that of the berth, and the edge of the last boards. */
    private static final double BESIDE = 4.5;

    private static final double JETTY = 27.7;

    /** Where the captain stands on the jetty, beside the stern. */
    private static final double ABOARD = 29;

    /** These houses, by what is written on them, have their boat on the left: on the right a small island lies too near. */
    private static final Set<Integer> LEFT = Set.of(21, 26, 28, 36, 41);

    /** The water behind a house in front of the boat: so far from the house it ends, and so many blocks to both sides. */
    private static final int FAR = 62;

    private static final int ROOM = 9;

    /** The first column of a settlement with such water, and the number of columns from the middle to the last one. */
    private static final int REACH = Lagoon.OUTER + 7 + FAR + 1;

    /** Every berth: that of a house at the place of its number, and then those for guests. */
    static final List<Berth> BERTHS = numbered();

    private static final BitSet LANES = lanes();

    private Marina() {}

    /** Whether there is water inside the paved island: the basin or the canal. */
    static boolean water(int dx, int dz) {
        return dz >= NORTH && (dz <= SOUTH ? Math.abs(dx) <= HALF : Math.abs(dx) <= CANAL);
    }

    /** Where boats may be: in the basin and behind the houses. Everywhere else the water between them is only to look at. */
    static boolean sailed(int dx, int dz) {
        return water(dx, dz) && dz <= SOUTH
                || Math.abs(dx) <= REACH && Math.abs(dz) <= REACH && LANES.get(column(dx, dz));
    }

    private static int column(int dx, int dz) {
        return (dx + REACH) * (2 * REACH + 1) + dz + REACH;
    }

    private static List<Berth> numbered() {
        List<Berth> free = basin();
        List<Berth> berths = new ArrayList<>();
        for (int number = 0; number < Plot.PLACES; number++) {
            Plot plot = new Plot(number);
            if (!plot.firstRow()) {
                berths.add(jetty(plot));
                continue;
            }
            // Everybody at the harbour gets the free berth with the shortest way home.
            Berth nearest = free.stream()
                    .min(Comparator.comparingDouble(berth -> way(berth, plot)))
                    .orElseThrow();
            free.remove(nearest);
            berths.add(nearest.numbered(number));
        }
        for (Berth berth : free) {
            berths.add(berth.numbered(berths.size()));
        }
        return List.copyOf(berths);
    }

    /** About how far it is on foot. */
    private static double way(Berth berth, Plot plot) {
        // From a pier one has to go to the market first.
        boolean pier = Math.abs(berth.x() - 0.5) < HALF && berth.outX() != 0;
        double fromZ = pier ? NORTH - 1 : berth.shoreZ();
        return plot.away(Lagoon.FIRST + berth.shoreX(), fromZ) + Math.abs(berth.shoreZ() - fromZ);
    }

    private static List<Berth> basin() {
        List<Berth> places = new ArrayList<>();
        double first = NORTH + Berth.WIDE / 2;
        for (int side : new int[] {-1, 1}) {
            for (int i = 0; i < 9; i++) {
                places.add(Berth.quay(0.5 + side * (HALF + 0.5), first + i * Berth.WIDE, -side, 0));
            }
            for (int i = 0; i < 7; i++) {
                places.add(Berth.quay(0.5 + side * (PIER - 0.5), first + i * Berth.WIDE, -side, 0));
                places.add(Berth.quay(0.5 + side * (PIER + WALK - 0.5), first + i * Berth.WIDE, side, 0));
            }
            for (int i = 0; i < 4; i++) {
                places.add(Berth.quay(0.5 + side * (17 + i * Berth.WIDE), SOUTH + 1, 0, -1));
            }
        }
        return places;
    }

    /** From the middle of the jetty of a house to its boat: to the right, or to the left. */
    private static double beside(Plot plot) {
        return LEFT.contains(plot.label()) ? -BESIDE : BESIDE;
    }

    /** The boat beside the jetty of a house. */
    private static Berth jetty(Plot plot) {
        double x = 0.5 + beside(plot);
        int outX = (int) Math.round(plot.worldX(x, JETTY + 1) - plot.worldX(x, JETTY));
        int outZ = (int) Math.round(plot.worldZ(x, JETTY + 1) - plot.worldZ(x, JETTY));
        return new Berth(
                plot.number(),
                plot.worldX(x, JETTY) - Lagoon.FIRST,
                plot.worldZ(x, JETTY),
                outX,
                outZ,
                plot.worldX(0.5, ABOARD) - Lagoon.FIRST,
                plot.worldZ(0.5, ABOARD));
    }

    /** The water in front of all these boats. Beside the jetty it is as wide as a berth, farther out there is room to turn. */
    private static BitSet lanes() {
        BitSet lanes = new BitSet();
        for (int number = Plot.FIRST_ROW; number < Plot.PLACES; number++) {
            Plot plot = new Plot(number);
            double middle = 0.5 + beside(plot);
            for (int z = Plot.PIER; z < FAR; z++) {
                double room = z <= plot.head() ? Berth.WIDE / 2 : ROOM;
                for (int x = (int) Math.ceil(middle - room - 0.5); x + 0.5 <= middle + room; x++) {
                    lanes.set(column(plot.x(x, z) - Lagoon.FIRST, plot.z(x, z)));
                }
            }
        }
        return lanes;
    }

    /** The quays of the harbour as piers of the sea: from everywhere there one steps ashore. */
    static List<Isle.Dock> docks(int settlement) {
        return BERTHS.stream()
                .filter(berth -> !behind(berth))
                .map(berth -> dock(settlement, berth))
                .toList();
    }

    /** A berth as a pier of the sea. */
    static Isle.Dock dock(int settlement, Berth berth) {
        int middle = Lagoon.middle(settlement);
        return new Isle.Dock(
                Island.PORT,
                middle + berth.shoreX(),
                Harbour.DECK + 1,
                berth.shoreZ(),
                berth.shoreYaw(),
                middle + berth.boatX(Berth.LONG - 2),
                berth.boatZ(Berth.LONG - 2),
                berth.yaw());
    }

    /** Whether a berth is behind a house and not in the harbour. */
    static boolean behind(Berth berth) {
        return berth.number() >= Plot.FIRST_ROW && berth.number() < Plot.PLACES;
    }
}
