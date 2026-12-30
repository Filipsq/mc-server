package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/**
 * What a voyage brings besides fish: squares of the map that are uncovered, places that are found and shells for every
 * quarter of the sea. Everything is given once and kept in the {@link Journal}.
 */
final class Voyage {

    /** How far a player looks around without a lantern, in blocks: their own square and those around it. */
    static final int SIGHT = 56;

    /** How much further with every level of {@link Upgrade#LATARNIA}. */
    static final int LANTERN = 28;

    /** So much of the map opens at once around an island and around a smaller place when they are found. */
    private static final int ISLAND = 88;

    private static final int PLACE = 26;

    private static final int ALL = Sea.CELLS * Sea.CELLS;

    /** Shells for uncovering the sea, quarter by quarter. */
    enum Quarter {
        CWIERC(25, 300),
        POLOWA(50, 3_000),
        TRZY_CZWARTE(75, 15_000),
        CALOSC(100, 60_000);

        final int percent;
        final long shells;

        Quarter(int percent, long shells) {
            this.percent = percent;
            this.shells = shells;
        }
    }

    /**
     * What is new since the last look; everything in it was given already.
     *
     * @param strange places that are near and not found yet, because the player is there only as a guest, see {@link #sails}
     * @param ship the last of all places was found, and with it the ghost ship
     */
    record News(
            BitSet squares, List<Isle.Sight> found, List<Isle.Sight> strange, List<Quarter> quarters, boolean ship) {}

    private Voyage() {}

    /** Whether the player has been to an island; everybody starts in the port. */
    static boolean knows(Journal journal, Island island) {
        return island == Island.PORT || journal.sights.contains(island.id());
    }

    /**
     * Whether any of the boats of a player gets to a place. A guest can be taken everywhere in the boat of somebody else and
     * sees the map there; the islands, their fish and their prices belong to who gets there with an own boat. Otherwise a
     * friend with a good one would spare a beginner most of the game.
     */
    static boolean sails(Journal journal, double x, double z) {
        return journal.boats.stream()
                .anyMatch(boat -> Edge.at(x, z, boat)
                        .filter(edge -> edge.water().isPresent() && edge.depth() >= 1)
                        .isEmpty());
    }

    /**
     * Whose fish bite for a player at a place: those of the waters around it, but only for who has been to their island.
     * Otherwise a line thrown over the border from a raft would bring fish worth forty times more.
     */
    static Island waters(Journal journal, double x, double z) {
        Island zone = Sea.zone(x, z);
        return knows(journal, zone) ? zone : journal.farthest();
    }

    /** The uncovered part of the sea in percent, 100 only when nothing is left. */
    static int percent(Journal journal) {
        return journal.chart.cardinality() * 100 / ALL;
    }

    /** How far around a player uncovers the map with a level of the lantern, in blocks. */
    static int sight(Journal journal, int level) {
        return SIGHT + LANTERN * level + journal.value(Skill.LUNETA);
    }

    /** A player is at a place: uncovers the map around it and finds what is near. */
    static News look(Journal journal, List<Isle.Sight> sights, double x, double z) {
        BitSet squares = new BitSet(ALL);
        if (journal.chart.isEmpty()) {
            // The first look at the map already shows the island one starts on.
            around(squares, Island.PORT.x, Island.PORT.z, ISLAND);
        }
        around(squares, x, z, sight(journal, journal.level(Upgrade.LATARNIA)));
        List<Isle.Sight> found = new ArrayList<>();
        List<Isle.Sight> strange = new ArrayList<>();
        boolean gets = sails(journal, x, z);
        for (Isle.Sight sight : sights) {
            if (Math.hypot(sight.x() - x, sight.z() - z) > sight.near() || journal.sights.contains(sight.id())) {
                continue;
            }
            if (!gets) {
                strange.add(sight);
            } else {
                journal.sights.add(sight.id());
                journal.purse = journal.purse.plus(sight.shells());
                found.add(sight);
                around(squares, sight.x(), sight.z(), sight.mark() == Isle.Mark.WYSPA ? ISLAND : PLACE);
            }
        }
        boolean ship = !found.isEmpty()
                && sights.stream().allMatch(sight -> journal.sights.contains(sight.id()))
                && journal.boats.add(Boat.WIDMO);
        if (ship) {
            journal.boat = Boat.WIDMO;
        }
        squares.andNot(journal.chart);
        if (squares.isEmpty()) {
            return new News(squares, found, strange, List.of(), ship);
        }
        journal.chart.or(squares);
        lonely(journal.chart, squares);
        List<Quarter> quarters = new ArrayList<>();
        Quarter[] all = Quarter.values();
        while (journal.charted < all.length && percent(journal) >= all[journal.charted].percent) {
            Quarter quarter = all[journal.charted++];
            journal.purse = journal.purse.plus(quarter.shells);
            quarters.add(quarter);
        }
        return new News(squares, found, strange, quarters, ship);
    }

    /** The squares whose middle is within {@code reach} blocks, and the one the place itself is in. */
    private static void around(BitSet squares, double x, double z, double reach) {
        int own = Sea.cell(x, z);
        if (own >= 0) {
            squares.set(own);
        }
        for (int cell = 0; cell < ALL; cell++) {
            double middleX = Sea.WEST + (cell % Sea.CELLS + 0.5) * Sea.CELL;
            double middleZ = Sea.NORTH + (cell / Sea.CELLS + 0.5) * Sea.CELL;
            if (Math.hypot(middleX - x, middleZ - z) <= reach) {
                squares.set(cell);
            }
        }
    }

    /** One square left between uncovered ones is uncovered too: nobody should have to sail back for a single cloud. */
    private static void lonely(BitSet chart, BitSet squares) {
        for (int cell = chart.nextClearBit(0); cell < ALL; cell = chart.nextClearBit(cell + 1)) {
            boolean west = cell % Sea.CELLS == 0 || chart.get(cell - 1);
            boolean east = cell % Sea.CELLS == Sea.CELLS - 1 || chart.get(cell + 1);
            boolean north = cell < Sea.CELLS || chart.get(cell - Sea.CELLS);
            boolean south = cell >= ALL - Sea.CELLS || chart.get(cell + Sea.CELLS);
            if (west && east && north && south) {
                chart.set(cell);
                squares.set(cell);
            }
        }
    }
}
