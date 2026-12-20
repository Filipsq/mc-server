package pl.mchosting.server.legendy;

/**
 * The portals that open in the middle of a cleared room of a mapped dungeon, one for every room the party may go to
 * next. They stand side by side in the same order as the rooms on the map above them: the portal on the left leads to
 * the left path of the map, the one on the right to the right path. No Bukkit here, so the layout can be tested.
 */
final class Crossing {
    /** Distance between the middles of two neighbouring portals, in blocks. */
    static final double SPACING = 5;
    /** How far north of the middle of a hall the portals stand: clear of the pillars of all three hall shapes. */
    static final int DEPTH = 7;
    /** Row of the portals in the entrance hall, which is shorter than a hall. */
    static final int ENTRANCE_ROW = 9;
    /** Half the width of a portal's opening, and how far in front of or behind its plane a player may stand. */
    static final double HALF_WIDTH = 1.1, HALF_DEPTH = .9;

    private Crossing() {}

    /** Sideways offset of the portal to this lane, from the middle of the room (west, the left, is negative). */
    static double offset(int lane) {
        return (lane - Chart.MIDDLE) * SPACING;
    }

    /** The words on a portal that say which way it leads, matching the map. */
    static String direction(int lane) {
        return lane < Chart.MIDDLE ? "◀ Lewa ścieżka" : lane > Chart.MIDDLE ? "Prawa ścieżka ▶" : "▲ Środkowa ścieżka";
    }

    /**
     * The lane of the portal a player stands in, or -1.
     *
     * @param exits the lanes the party may go to
     * @param side the player's offset from the middle of the room, sideways
     * @param ahead the player's distance from the plane of the portals (positive: beyond it)
     */
    static int stepped(int[] exits, double side, double ahead) {
        if (Math.abs(ahead) > HALF_DEPTH) return -1;
        for (int exit : exits) if (Math.abs(side - offset(exit)) <= HALF_WIDTH) return exit;
        return -1;
    }
}
