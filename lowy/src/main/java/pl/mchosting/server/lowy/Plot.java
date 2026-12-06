package pl.mchosting.server.lowy;

/**
 * One player's base next to the plaza: a yard by the path with the owner's own training stand and
 * dummy, and behind it the fenced pen where the animals stand on a 6 by 6 grid. Rows on both sides
 * of the path mirror each other.
 */
record Plot(int index, int minX, int yardMinZ, int penMinZ, boolean opensNorth) {

    static final int WIDTH = 15;
    static final int YARD_DEPTH = 5;
    static final int PEN_DEPTH = 15;
    static final int GRID = 6;
    /** The dummy stands this many blocks east of the training spot. */
    static final int DUMMY_OFFSET = 8;

    int maxX() {
        return minX + WIDTH - 1;
    }

    int yardMaxZ() {
        return yardMinZ + YARD_DEPTH - 1;
    }

    int penMaxZ() {
        return penMinZ + PEN_DEPTH - 1;
    }

    /** Middle row of the yard: the spot and the dummy. */
    int trainingZ() {
        return yardMinZ + YARD_DEPTH / 2;
    }

    /** Row of the yard next to the pen: the upgrade signs. */
    int signZ() {
        return opensNorth ? yardMaxZ() : yardMinZ;
    }

    /** True if the spot is inside the pen or the yard. */
    boolean contains(double x, double z) {
        double minZ = Math.min(penMinZ, yardMinZ);
        double maxZ = Math.max(penMaxZ(), yardMaxZ()) + 1;
        return x >= minX && x < maxX() + 1 && z >= minZ && z < maxZ;
    }

    /** Floor block the owner steps on to train. */
    int spotX() {
        return minX + 1;
    }

    int dummyX() {
        return spotX() + DUMMY_OFFSET;
    }

    /** Where a training player stands, facing the dummy (east). */
    Point spot() {
        return new Point(spotX() + 0.5, Layout.STAND_Y + 1, trainingZ() + 0.5);
    }

    /** True for the blocks of the dummy that count as hits. */
    boolean isDummy(int x, int y, int z) {
        return x == dummyX() && z == trainingZ() && y >= Layout.STAND_Y + 2 && y <= Layout.STAND_Y + 4;
    }

    /** Where the {@code slot}-th animal stands (0 to 35). */
    Point slot(int slot) {
        if (slot < 0 || slot >= GRID * GRID) {
            throw new IllegalArgumentException("No slot " + slot);
        }
        int column = slot % GRID;
        int row = slot / GRID;
        return new Point(minX + 2 + column * 2 + 0.5, Layout.STAND_Y + 1, penMinZ + 2 + row * 2 + 0.5);
    }

    /** Owner's name and income, high above the pen. */
    Point label() {
        return new Point(minX + WIDTH / 2.0, Layout.STAND_Y + 6, penMinZ + PEN_DEPTH / 2.0);
    }

    /** The clickable sign for a better training target. */
    Point targetSign() {
        return new Point(minX + 3.5, Layout.STAND_Y + 1, signZ() + 0.5);
    }

    /** The clickable sign for a bigger pen. */
    Point penSign() {
        return new Point(minX + 7.5, Layout.STAND_Y + 1, signZ() + 0.5);
    }
}
