package pl.mchosting.server.legendy;

/**
 * The open ground of a lair: a broad shelf that ends in the north at an abyss, where a boss too big for any hall
 * stands and leans over it. Coordinates are local to the middle of the room, x east and z south. Pure math.
 */
final class Lair {
    /** How far the ground reaches to the sides, to the south and, up to the abyss, to the north. */
    static final double SIDE = 21.5, SOUTH = 15.5, NORTH = -10.5;
    /** Where the party stands when it comes in. */
    static final double ENTRY = 10;
    /** How round the corners are: far from the abyss, and beside it. */
    private static final double FAR = 8, NEAR = 3;

    private Lair() {}

    /** Distance from the edge of the open ground: negative on it, positive outside. */
    static double edge(double x, double z) {
        double middle = (NORTH + SOUTH) / 2, half = (SOUTH - NORTH) / 2, corner = z > middle ? FAR : NEAR;
        double qx = Math.abs(x) - (SIDE - corner), qz = Math.abs(z - middle) - (half - corner);
        return Math.hypot(Math.max(qx, 0), Math.max(qz, 0)) + Math.min(Math.max(qx, qz), 0) - corner;
    }

    static boolean inside(double x, double z) {
        return edge(x, z) <= 0;
    }
}
