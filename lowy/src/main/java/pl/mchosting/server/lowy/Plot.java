package pl.mchosting.server.lowy;

/**
 * One player's base next to the plaza: a yard by the path with the owner's own training stand and
 * board, and behind it the fenced pen. The pen has a gate in the middle of the side by the yard and
 * a free path from it to the back; animals stand left and right of it. Big pens get a second floor
 * (Poziom 2) with stairs along the right wall.
 */
record Plot(int index, int minX, int yardMinZ, int penMinZ, boolean opensNorth) {

    static final int WIDTH = 15;
    static final int YARD_DEPTH = 5;
    static final int PEN_DEPTH = 15;
    /** Spots on the ground: four sections of six. */
    static final int GROUND_SPOTS = 24;
    /** Spots on the second floor. */
    static final int UPPER_SPOTS = 18;

    static final int SECTIONS = 4;
    private static final int SECTION_SPOTS = GROUND_SPOTS / SECTIONS;
    /** The second floor's blocks are this high above the ground. */
    static final int UPPER_FLOOR = 7;
    /** The board stands this many blocks east of the training spot. */
    static final int BOARD_OFFSET = 8;
    /** Height of the board's middle above the ground. */
    private static final double BOARD_MIDDLE = 2.4;
    /** Blocks from the ground to the top of the board. */
    static final int BOARD_HEIGHT = 4;

    /** Places between the ground spots of a section, from its corner: the emptiest ones first. */
    private static final int[][] BETWEEN = {{2, 2}, {2, 4}, {4, 2}, {0, 4}, {0, 2}};

    int maxX() {
        return minX + WIDTH - 1;
    }

    int yardMaxZ() {
        return yardMinZ + YARD_DEPTH - 1;
    }

    int penMaxZ() {
        return penMinZ + PEN_DEPTH - 1;
    }

    /** Middle row of the yard: the training spot and the board. */
    int trainingZ() {
        return yardMinZ + YARD_DEPTH / 2;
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

    int boardX() {
        return spotX() + BOARD_OFFSET;
    }

    /** Middle of the painted front of the board, which looks west at the training spot. */
    Point board() {
        return new Point(boardX() + 0.1, Layout.STAND_Y + 1 + BOARD_MIDDLE, trainingZ() + 0.5);
    }

    /** Where a training player stands, facing the board (east). */
    Point spot() {
        return new Point(spotX() + 0.5, Layout.STAND_Y + 1, trainingZ() + 0.5);
    }

    /** True for the blocks behind the painted front of the board: its posts and what stops arrows there. */
    boolean isBoard(int x, int y, int z) {
        return x == boardX()
                && Math.abs(z - trainingZ()) <= 1
                && y > Layout.STAND_Y
                && y <= Layout.STAND_Y + BOARD_HEIGHT;
    }

    /**
     * Where the animal on spot {@code spot} stands: 0 to 23 on the ground (section by section:
     * left back, right back, left front, right front), then 24 to 41 on the second floor.
     */
    Point slot(int spot) {
        if (spot < 0 || spot >= GROUND_SPOTS + UPPER_SPOTS) {
            throw new IllegalArgumentException("No spot " + spot);
        }
        if (spot < GROUND_SPOTS) {
            int section = spot / SECTION_SPOTS;
            int k = spot % SECTION_SPOTS;
            int x = sectionMinX(section) + 1 + (k % 2) * 2;
            int z = sectionMinZ(section) + 1 + (k / 2) * 2;
            return new Point(x + 0.5, Layout.STAND_Y + 1, z + 0.5);
        }
        int k = spot - GROUND_SPOTS;
        int[] columns = {2, 4, 6, 8, 10};
        int x = minX + columns[k % columns.length];
        int z = penMinZ + 2 + (k / columns.length) * 3;
        return new Point(x + 0.5, Layout.STAND_Y + UPPER_FLOOR + 1, z + 0.5);
    }

    /**
     * Like {@link #slot(int)} for a building with or without the second floor: without it the animals
     * of the second floor stand between the others on the ground.
     */
    Point slot(int spot, boolean upperFloor) {
        if (upperFloor || spot < GROUND_SPOTS) {
            return slot(spot);
        }
        int k = spot - GROUND_SPOTS;
        int section = k % SECTIONS;
        int[] between = BETWEEN[k / SECTIONS];
        return new Point(
                sectionMinX(section) + between[0] + 0.5, Layout.STAND_Y + 1, sectionMinZ(section) + between[1] + 0.5);
    }

    /** The section a ground spot is in (0 to 3), or -1 on the second floor. */
    static int sectionOf(int spot) {
        return spot < GROUND_SPOTS ? spot / SECTION_SPOTS : -1;
    }

    /** First ground spot of a section (0 to 3). */
    static int firstSpot(int section) {
        return section * SECTION_SPOTS;
    }

    static int sectionSpots() {
        return SECTION_SPOTS;
    }

    /** Polish name of a section chosen in the menu: 0 any, 1 to 4. */
    static String sectionName(int section) {
        return switch (section) {
            case 1 -> "1 (lewa, z tyłu)";
            case 2 -> "2 (prawa, z tyłu)";
            case 3 -> "3 (lewa, przy bramie)";
            case 4 -> "4 (prawa, przy bramie)";
            default -> "dowolna";
        };
    }

    /** West block of a section's floor (sections are 5 wide, left and right of the aisle). */
    int sectionMinX(int section) {
        return section % 2 == 0 ? minX + 1 : aisleX() + 2;
    }

    /** North block of a section's floor (6 deep, behind or in front of the middle fence). */
    int sectionMinZ(int section) {
        return section < 2 ? penMinZ + 1 : middleZ() + 1;
    }

    /** True if (x, z) is on the floor of a section, inside its fences. */
    boolean inSection(int section, double x, double z) {
        int minX = sectionMinX(section);
        int minZ = sectionMinZ(section);
        int depth = section < 2 ? middleZ() - minZ : penMaxZ() - minZ;
        return x >= minX + 0.2 && x < minX + 5 - 0.2 && z >= minZ + 0.2 && z < minZ + depth - 0.2;
    }

    /** The aisle from the gate to the back of the pen; the gate is here too. */
    int aisleX() {
        return minX + WIDTH / 2;
    }

    /** The stairs to the second floor run here, along the right wall (seen from the gate), up to the back. */
    int stairsX() {
        return opensNorth ? minX + 1 : maxX() - 1;
    }

    /** The fence across the middle of the pen between back and front sections. */
    int middleZ() {
        return penMinZ + PEN_DEPTH / 2;
    }

    /** Owner's name and income, {@code height} blocks above the floor on the front of the gate. */
    Point label(int height) {
        return new Point(minX + WIDTH / 2.0, Layout.STAND_Y + 1 + height, penMaxZ() + 1.1);
    }

    /** What the gold block is for: over it, above the sign of the pen behind it, clear of the post before it. */
    Point spotLabel() {
        return new Point(minX + 2.6, Layout.STAND_Y + 3.5, trainingZ() + 0.5);
    }

    /** Foot of the sign for a better training target: beside the board, where the yard opens to the plaza. */
    Point targetSign() {
        return new Point(minX + 12, Layout.STAND_Y + 1, yardMaxZ() + 0.6);
    }

    /** Foot of the sign for a bigger pen: before the fence, left of the gate. */
    Point penSign() {
        return new Point(minX + 3.5, Layout.STAND_Y + 1, yardMinZ + 0.2);
    }
}
