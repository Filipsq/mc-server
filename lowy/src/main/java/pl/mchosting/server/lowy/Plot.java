package pl.mchosting.server.lowy;

/**
 * One player's pen next to the plaza: an 11 by 11 fenced square with a gap facing the path.
 * Animals stand on a 4 by 4 grid inside.
 */
record Plot(int index, int minX, int minZ, boolean opensNorth) {

    static final int SIZE = 11;
    static final int GRID = 4;

    int maxX() {
        return minX + SIZE - 1;
    }

    int maxZ() {
        return minZ + SIZE - 1;
    }

    /** Where the {@code slot}-th animal stands (0 to 15). */
    Point slot(int slot) {
        if (slot < 0 || slot >= GRID * GRID) {
            throw new IllegalArgumentException("No slot " + slot);
        }
        int column = slot % GRID;
        int row = slot / GRID;
        return new Point(minX + 2 + column * 2 + 0.5, Layout.STAND_Y + 1, minZ + 2 + row * 2 + 0.5);
    }

    /** Floating name and income above the pen. */
    Point label() {
        return new Point(minX + SIZE / 2.0, Layout.STAND_Y + 4.5, minZ + SIZE / 2.0);
    }

    /** True if the block column is the gate in the fence. */
    boolean isGate(int x, int z) {
        int gateZ = opensNorth ? minZ : maxZ();
        return z == gateZ && Math.abs(x - (minX + SIZE / 2)) <= 1;
    }
}
