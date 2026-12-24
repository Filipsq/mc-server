package pl.mchosting.server.legendy;

/**
 * The open ground where a boss with a fight of his own is met. Each belongs to one region and has the shape his way of
 * fighting asks for. Coordinates are local to the middle of the room, x east and z south. Pure math.
 */
enum Lair {
    /** Skeld's: a broad shelf that ends in the north at an abyss; he hangs on its edge and leans over it. */
    SHELF("smok", 2, 21.5, -10.5, 15.5, 10) {
        @Override
        double edge(double x, double z) {
            // The corners are rounder far from the abyss than beside it.
            double middle = (north + south) / 2, half = (south - north) / 2, corner = z > middle ? 8 : 3;
            double qx = Math.abs(x) - (side - corner), qz = Math.abs(z - middle) - (half - corner);
            return Math.hypot(Math.max(qx, 0), Math.max(qz, 0)) + Math.min(Math.max(qx, qz), 0) - corner;
        }
    },
    /** Kragor's: a horseshoe of rock around a bay of lava, in which he stands up to his waist. */
    CRATER("kragor", 5, 21, -14, 19, 12) {
        @Override
        double edge(double x, double z) {
            double rock = Math.hypot(x, z - south + side) - side, bay = BAY - Math.hypot(x, z - north);
            return Math.max(Math.max(rock, bay), north - z);
        }
    };

    /** How far the bay of the crater reaches around the one who stands in it. */
    static final double BAY = 9.5;

    /** What the test command calls the fight here. */
    final String word;
    /** The region whose lord waits here. */
    final int region;
    /** How far the ground reaches to both sides, to the north and to the south. */
    final double side, north, south;
    /** Where the party stands when it comes in. */
    final double entry;

    Lair(String word, int region, double side, double north, double south, double entry) {
        this.word = word;
        this.region = region;
        this.side = side;
        this.north = north;
        this.south = south;
        this.entry = entry;
    }

    /** Distance from the edge of the open ground: negative on it, positive outside. */
    abstract double edge(double x, double z);

    boolean inside(double x, double z) {
        return edge(x, z) <= 0;
    }

    /** The lair of a region, or null when its lord is fought in the round arena. */
    static Lair of(int region) {
        for (Lair lair : values()) if (lair.region == region) return lair;
        return null;
    }
}
