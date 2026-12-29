package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;

/**
 * Ways over the sea for somebody who is led through the game, from wherever they are: around all islands, rocks and piers with room
 * for a small boat. Pure; the first way that is not {@link #OUT} takes seconds because the whole sea is looked at, so ask beside
 * the main thread.
 */
final class Fairway {

    /** Where a way leads. */
    enum Goal {
        /** The open sea near the port, where the big fish of the port are. */
        SEA,
        /** Through the gate of the settlements. */
        GATE
    }

    /** The first way of everybody, between buoys: from the boat at the pier around its head and the rocks to the good fish. */
    static final List<Paths.Point> OUT = List.of(
            new Paths.Point(-28, -24),
            new Paths.Point(-46, -41),
            new Paths.Point(-70, -52),
            new Paths.Point(-98, -58),
            new Paths.Point(-129, -63));

    /** Where that way begins: the berth of the first boat. */
    private static final Paths.Point PIER = Sea.docks().stream()
            .filter(dock -> dock.island() == Island.PORT)
            .findFirst()
            .map(dock -> new Paths.Point(dock.boatX(), dock.boatZ()))
            .orElseThrow();

    /** Good places to fish near the port: at the end of the first way, right before whoever comes out of the gate, and in the south. */
    private static final List<Paths.Point> SEAS =
            List.of(OUT.getLast(), new Paths.Point(-134, 49), new Paths.Point(-50, 136));

    /** So near to the first way one is still on it. */
    private static final double ON_IT = 14;

    /** So far before a gate one should look straight at it, and so far behind it the way ends. */
    private static final double BEFORE = 16;

    private static final double BEHIND = 8;

    private Fairway() {}

    /** The water of the whole map in squares, looked at when somebody leaves the first way. */
    private static final class Water {
        private static final int SIDE = 4;

        /** So much free water has to be around a square. */
        private static final int ROOM = 2;

        /** What is so low over the water stops a boat, as in {@link Depths}. */
        private static final int HIGH = 3;

        private static final int WIDE = Sea.EAST - Sea.WEST;
        private static final int LONG = Sea.SOUTH - Sea.NORTH;

        private static final Paths PATHS = look(new Sea());

        private static Paths look(Sea sea) {
            BitSet land = new BitSet(WIDE * LONG);
            for (int x = 0; x < WIDE; x++) {
                for (int z = 0; z < LONG; z++) {
                    land.set(x * LONG + z, !floats(sea, Sea.WEST + x, Sea.NORTH + z));
                }
            }
            return new Paths(
                    Sea.WEST, Sea.NORTH, SIDE, WIDE / SIDE, LONG / SIDE, (column, row) -> free(land, column, row));
        }

        private static boolean floats(Sea sea, int x, int z) {
            // A gate is no land, but whoever passes it on the way to somewhere else is suddenly in a settlement.
            if (Math.abs(x + 0.5 - Gates.PORT_X) < 1 && Math.abs(z + 0.5 - Gates.PORT_Z) < Gates.HALF) {
                return false;
            }
            String water = sea.at(x, Sea.LEVEL, z);
            boolean floats = water.equals("water") || water.equals("seagrass");
            for (int y = 1; y <= HIGH; y++) {
                floats &= sea.at(x, Sea.LEVEL + y, z).equals("air");
            }
            return floats;
        }

        private static boolean free(BitSet land, int column, int row) {
            int from = Math.max(0, row * SIDE - ROOM);
            int to = Math.min(LONG, (row + 1) * SIDE + ROOM);
            for (int x = Math.max(0, column * SIDE - ROOM); x < Math.min(WIDE, (column + 1) * SIDE + ROOM); x++) {
                int next = land.nextSetBit(x * LONG + from);
                if (next >= 0 && next < x * LONG + to) {
                    return false;
                }
            }
            return true;
        }
    }

    /** Looks at the whole sea now, so that nobody waits for their first way. Beside the main thread, too. */
    static void prepare() {
        free(0, 0);
    }

    /** Whether there is room for a small boat at a place. */
    static boolean free(double x, double z) {
        return Water.PATHS.cost(x, z) > 0;
    }

    /** The corners of a way as in {@link Paths#way}. */
    static List<Paths.Point> way(Paths.Point from, Goal goal) {
        return goal == Goal.GATE ? toGate(from) : toSea(from);
    }

    private static List<Paths.Point> toSea(Paths.Point from) {
        if (Paths.aside(from, PIER, OUT) < ON_IT) {
            return OUT.subList(next(from), OUT.size());
        }
        Paths.Point nearest = SEAS.stream()
                .min(Comparator.comparingDouble(sea -> from.away(sea.x(), sea.z())))
                .orElseThrow();
        return Water.PATHS.way(from, nearest);
    }

    /** The first corner of the first way that is still ahead. */
    private static int next(Paths.Point at) {
        int next = 0;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < OUT.size(); i++) {
            double aside = Paths.aside(at, i == 0 ? PIER : OUT.get(i - 1), OUT.subList(i, i + 1));
            if (aside <= least) {
                least = aside;
                next = i;
            }
        }
        return next;
    }

    /** Straight through between the poles, from the side where one is. */
    private static List<Paths.Point> toGate(Paths.Point from) {
        int side = from.x() < Gates.PORT_X ? -1 : 1;
        Paths.Point before = new Paths.Point(Gates.PORT_X + side * BEFORE, Gates.PORT_Z);
        List<Paths.Point> way = new ArrayList<>();
        if (Math.abs(from.x() - Gates.PORT_X) > BEFORE || Math.abs(from.z() - Gates.PORT_Z) > Gates.HALF) {
            way.addAll(Water.PATHS.way(from, before));
            if (way.isEmpty()) {
                return List.of();
            }
        }
        way.add(new Paths.Point(Gates.PORT_X - side * BEHIND, Gates.PORT_Z));
        return List.copyOf(way);
    }
}
