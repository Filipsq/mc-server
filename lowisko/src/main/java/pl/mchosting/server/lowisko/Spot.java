package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Optional;

/**
 * A place where a treasure can be buried. The table was picked by hand from the ground a player can walk to from the
 * dock of the island; {@code TreasureTest} walks there and looks that nothing stands in the way of a shovel.
 *
 * @param id never changes, it is saved with the maps of the players
 * @param x the block one digs in; {@code y} is the height of the feet over it
 */
record Spot(String id, Island island, int x, int y, int z) {

    static final List<Spot> ALL = List.of(
            new Spot("port_1", Island.PORT, 47, 67, 31),
            new Spot("port_2", Island.PORT, 37, 64, -31),
            new Spot("port_3", Island.PORT, 9, 64, 34),
            new Spot("port_4", Island.PORT, 63, 68, -3),
            new Spot("port_5", Island.PORT, 59, 64, -25),
            new Spot("port_6", Island.PORT, 29, 64, 41),
            new Spot("port_7", Island.PORT, 24, 64, 23),
            new Spot("port_8", Island.PORT, 48, 73, 15),
            new Spot("port_9", Island.PORT, 59, 68, -15),
            new Spot("port_10", Island.PORT, 33, 68, -22),
            new Spot("port_11", Island.PORT, 60, 70, 7),
            new Spot("port_12", Island.PORT, 18, 64, 40),
            new Spot("zatoka_1", Island.ZATOKA, -263, 68, 186),
            new Spot("zatoka_2", Island.ZATOKA, -310, 64, 110),
            new Spot("zatoka_3", Island.ZATOKA, -313, 64, 198),
            new Spot("zatoka_4", Island.ZATOKA, -237, 64, 196),
            new Spot("zatoka_5", Island.ZATOKA, -288, 66, 193),
            new Spot("zatoka_6", Island.ZATOKA, -270, 68, 200),
            new Spot("zatoka_7", Island.ZATOKA, -254, 68, 198),
            new Spot("zatoka_8", Island.ZATOKA, -280, 64, 181),
            new Spot("zatoka_9", Island.ZATOKA, -301, 65, 194),
            new Spot("zatoka_10", Island.ZATOKA, -304, 64, 120),
            new Spot("zatoka_11", Island.ZATOKA, -245, 67, 192),
            new Spot("zatoka_12", Island.ZATOKA, -268, 69, 191),
            new Spot("fiord_1", Island.FIORD, -377, 64, -243),
            new Spot("fiord_2", Island.FIORD, -360, 68, -310),
            new Spot("fiord_3", Island.FIORD, -336, 64, -235),
            new Spot("fiord_4", Island.FIORD, -387, 64, -285),
            new Spot("fiord_5", Island.FIORD, -337, 64, -284),
            new Spot("fiord_6", Island.FIORD, -356, 63, -242),
            new Spot("fiord_7", Island.FIORD, -393, 64, -266),
            new Spot("fiord_8", Island.FIORD, -373, 64, -298),
            new Spot("fiord_9", Island.FIORD, -356, 64, -293),
            new Spot("fiord_10", Island.FIORD, -410, 64, -261),
            new Spot("fiord_11", Island.FIORD, -389, 64, -252),
            new Spot("fiord_12", Island.FIORD, -338, 64, -298),
            new Spot("wulkan_1", Island.WULKAN, -656, 64, 126),
            new Spot("wulkan_2", Island.WULKAN, -576, 63, 119),
            new Spot("wulkan_3", Island.WULKAN, -617, 64, 112),
            new Spot("wulkan_4", Island.WULKAN, -645, 64, 158),
            new Spot("wulkan_5", Island.WULKAN, -642, 64, 101),
            new Spot("wulkan_6", Island.WULKAN, -598, 64, 125),
            new Spot("wulkan_7", Island.WULKAN, -665, 64, 146),
            new Spot("wulkan_8", Island.WULKAN, -663, 64, 111),
            new Spot("wulkan_9", Island.WULKAN, -669, 64, 132),
            new Spot("wulkan_10", Island.WULKAN, -629, 64, 104),
            new Spot("wulkan_11", Island.WULKAN, -611, 64, 123),
            new Spot("wulkan_12", Island.WULKAN, -587, 64, 123),
            new Spot("miasto_1", Island.MIASTO, -698, 64, -228),
            new Spot("miasto_2", Island.MIASTO, -706, 64, -176),
            new Spot("miasto_3", Island.MIASTO, -709, 76, -263),
            new Spot("miasto_4", Island.MIASTO, -678, 76, -237),
            new Spot("miasto_5", Island.MIASTO, -706, 64, -203),
            new Spot("miasto_6", Island.MIASTO, -708, 76, -239),
            new Spot("miasto_7", Island.MIASTO, -686, 64, -210),
            new Spot("miasto_8", Island.MIASTO, -714, 64, -230),
            new Spot("miasto_9", Island.MIASTO, -706, 64, -190),
            new Spot("miasto_10", Island.MIASTO, -686, 64, -223),
            new Spot("miasto_11", Island.MIASTO, -709, 76, -251),
            new Spot("miasto_12", Island.MIASTO, -714, 64, -210));

    /** The X may be so many blocks beside the middle of its map. */
    private static final int ASIDE = 15;

    static List<Spot> of(Island island) {
        return ALL.stream().filter(spot -> spot.island == island).toList();
    }

    static Optional<Spot> of(String id) {
        return ALL.stream().filter(spot -> spot.id.equals(id)).findFirst();
    }

    /** The west edge of its map in the world: the X is not always in the middle, that would be too easy. */
    int left() {
        return x - Survey.SIDE / 2 + aside(501);
    }

    /** The north edge of its map. */
    int top() {
        return z - Survey.SIDE / 2 + aside(502);
    }

    private int aside(int seed) {
        return (int) Math.round((Harbour.chance(x, z, seed) * 2 - 1) * ASIDE);
    }

    /** Blocks from a place to the X, straight over the ground. */
    double away(double toX, double toZ) {
        return Math.hypot(toX - x - 0.5, toZ - z - 0.5);
    }
}
