package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The harbour in the middle of a settlement: a basin between quays with two long piers in it, and berths for more boats than there are
 * houses. All places here are counted from the middle of the settlement, whose block is 0, 0; boats come in from the south.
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

    /** Boats that come through the gate appear here, with the market before them. */
    static final double START_X = 0.5;

    static final double START_Z = 55;

    /** The gate to the port spans the mouth of the canal. */
    static final double GATE_Z = SOUTH + 3.5;

    /** So near to a corner of the way a boat goes on to the next one. */
    private static final double REACHED = 6;

    /** So far into the canal a boat can go, behind the gate. */
    private static final int DEEP = 13;

    /** Every berth, the one of a house at the place of its number. */
    static final List<Berth> BERTHS = numbered();

    private Marina() {}

    /** Whether there is water inside the paved island: the basin or the canal. */
    static boolean water(int dx, int dz) {
        return dz >= NORTH && (dz <= SOUTH ? Math.abs(dx) <= HALF : Math.abs(dx) <= CANAL);
    }

    /** Where boats may be: everywhere else the water between the houses is only to look at. */
    static boolean sailed(int dx, int dz) {
        return water(dx, dz) && dz <= SOUTH + DEEP;
    }

    private static List<Berth> numbered() {
        List<Berth> free = places();
        List<Berth> berths = new ArrayList<>();
        // The houses at the harbour choose first; everybody gets the free berth with the shortest way home.
        for (int number = 0; number < Plot.PLACES; number++) {
            Plot plot = new Plot(number);
            Berth nearest = free.stream()
                    .min(Comparator.comparingDouble(berth -> way(berth, plot)))
                    .orElseThrow();
            free.remove(nearest);
            berths.add(numbered(nearest, number));
        }
        for (Berth berth : free) {
            berths.add(numbered(berth, berths.size()));
        }
        return List.copyOf(berths);
    }

    private static Berth numbered(Berth berth, int number) {
        return new Berth(number, berth.x(), berth.z(), berth.outX(), berth.outZ());
    }

    /** About how far it is on foot. */
    private static double way(Berth berth, Plot plot) {
        // From a pier one has to go to the market first.
        boolean pier = Math.abs(berth.x() - 0.5) < HALF && berth.outX() != 0;
        double fromZ = pier ? NORTH - 1 : berth.shoreZ();
        return plot.away(Lagoon.FIRST + berth.shoreX(), fromZ) + Math.abs(berth.shoreZ() - fromZ);
    }

    private static List<Berth> places() {
        List<Berth> places = new ArrayList<>();
        double first = NORTH + Berth.WIDE / 2;
        for (int side : new int[] {-1, 1}) {
            for (int i = 0; i < 9; i++) {
                places.add(new Berth(0, 0.5 + side * (HALF + 0.5), first + i * Berth.WIDE, -side, 0));
            }
            for (int i = 0; i < 7; i++) {
                places.add(new Berth(0, 0.5 + side * (PIER - 0.5), first + i * Berth.WIDE, -side, 0));
                places.add(new Berth(0, 0.5 + side * (PIER + WALK - 0.5), first + i * Berth.WIDE, side, 0));
            }
            for (int i = 0; i < 4; i++) {
                places.add(new Berth(0, 0.5 + side * (17 + i * Berth.WIDE), SOUTH + 1, 0, -1));
            }
        }
        return places;
    }

    /** Where ships pass each other south of the piers, well clear of the boats at the south quay. */
    private static final double CROSSING = END + HEAD + 7;

    /**
     * The way of a boat to a berth, corner by corner, from wherever in the harbour it is; it ends in front of the berth. Between the
     * quays and the piers are three lanes, and one comes from one to another only around the ends of the piers.
     */
    static List<double[]> way(double x, double z, Berth berth) {
        int from = lane(x, z);
        int to = lane(berth.laneX(), berth.laneZ());
        List<double[]> way = new ArrayList<>();
        if (from != to) {
            if (from != SOUTHERN) {
                way.add(new double[] {middle(from), CROSSING});
            }
            if (to != SOUTHERN) {
                way.add(new double[] {middle(to), CROSSING});
            }
        }
        way.add(new double[] {berth.laneX(), berth.laneZ()});
        return way;
    }

    /** The corners that are still ahead of a boat. One counts as reached a few blocks before it: nobody steers over a point. */
    static List<double[]> ahead(double x, double z, Berth berth) {
        List<double[]> way = way(x, z, berth);
        while (way.size() > 1 && Math.hypot(way.getFirst()[0] - x, way.getFirst()[1] - z) < REACHED) {
            way.removeFirst();
        }
        return way;
    }

    /** The way out through the gate, corner by corner, from wherever in the harbour a boat is; it ends behind the gate. */
    static List<double[]> out(double x, double z) {
        List<double[]> way = new ArrayList<>();
        int from = lane(x, z);
        if (from != SOUTHERN) {
            way.add(new double[] {middle(from), CROSSING});
        } else if (z > CROSSING + 4 && Math.abs(x - 0.5) > CANAL) {
            // Out of a berth at the south quay, past the boats beside it but not so far that a fast one runs into a
            // pier.
            way.add(new double[] {x, CROSSING + 3});
        }
        if (z < CROSSING + 2 || Math.abs(x - 0.5) > CANAL) {
            way.add(new double[] {0.5, CROSSING + 2});
        }
        way.add(new double[] {0.5, GATE_Z + 4});
        return way;
    }

    private static final int SOUTHERN = 2;

    /** -1 for the lane in the west, 0 for the one between the piers, 1 for the east and 2 for the water south of them. */
    private static int lane(double x, double z) {
        double side = x - 0.5;
        return z > END + HEAD + 1 ? SOUTHERN : side < -PIER ? -1 : side > PIER ? 1 : 0;
    }

    private static double middle(int lane) {
        return 0.5 + lane * (PIER + WALK + HALF) / 2.0;
    }

    /** The quays of a settlement as piers of the sea: from everywhere there one steps ashore. */
    static List<Isle.Dock> docks(int settlement) {
        int middle = Lagoon.middle(settlement);
        return BERTHS.stream()
                .map(berth -> new Isle.Dock(
                        Island.PORT,
                        middle + berth.shoreX(),
                        Harbour.DECK + 1,
                        berth.shoreZ(),
                        berth.yaw(),
                        middle + berth.boatX(Berth.LONG - 2),
                        berth.boatZ(Berth.LONG - 2),
                        berth.yaw()))
                .toList();
    }
}
