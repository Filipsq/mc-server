package pl.mchosting.server.lowy;

/**
 * The leaderboard square on the stand, east of the tunnel's mouth: two framed boards (TOP 25 coins
 * and TOP 10 range) with the top 3 podium between them, a white and gold arch behind it and a red
 * carpet leading up to it. Only blocks; the texts and the figures are spawned by {@link
 * Leaderboards}.
 */
final class PlazaDecor {

    /** The boards hang on the stand's front edge and face north, towards the square. */
    static final int WALL_Z = Layout.PLATFORM_MAX_Z;

    static final int MONEY_MIN_X = 30;
    static final int MONEY_MAX_X = 36;
    static final int MONEY_TOP = 10;
    static final int RANGE_MIN_X = 54;
    static final int RANGE_MAX_X = 60;
    static final int RANGE_TOP = 7;

    /** The podium steps, west to east: third, first, second place (second on the left as seen from the square). */
    static final int PODIUM_MIN_X = 41;

    static final int PODIUM_MIN_Z = 1;
    static final int PODIUM_MAX_Z = 4;
    /** Height of the step of place 1, 2 and 3. */
    private static final int[] STEP_HEIGHT = {3, 2, 1};
    /** West edge of the step of place 1, 2 and 3. */
    private static final int[] STEP_X = {PODIUM_MIN_X + 3, PODIUM_MIN_X + 6, PODIUM_MIN_X};

    private static final String[] STEP_TOP = {"GOLD_BLOCK", "IRON_BLOCK", "WAXED_COPPER_BLOCK"};

    private PlazaDecor() {}

    /** Middle of the top of the step of {@code place} (0 = first). */
    static double stepX(int place) {
        return STEP_X[place] + 1.5;
    }

    /** Height above the stand of the top of the step of {@code place} (0 = first). */
    static int stepHeight(int place) {
        return STEP_HEIGHT[place];
    }

    static double stepZ() {
        return (PODIUM_MIN_Z + PODIUM_MAX_Z + 1) / 2.0;
    }

    static void build(Stalls.Setter setter) {
        // The first boards were lower: their roofs and lanterns would hang in front of the new ones.
        clearOldRoof(setter, MONEY_MIN_X, MONEY_MAX_X, 8);
        clearOldRoof(setter, RANGE_MIN_X, RANGE_MAX_X, 6);
        board(setter, MONEY_MIN_X, MONEY_MAX_X, MONEY_TOP);
        board(setter, RANGE_MIN_X, RANGE_MAX_X, RANGE_TOP);
        podium(setter);
        arch(setter);
        carpet(setter);
        // Mirror the same three frames across the centre of the entrance.
        Stalls.Setter mirror = (x, y, z, block) -> setter.set(-x, y, z, block);
        board(mirror, MONEY_MIN_X, MONEY_MAX_X, MONEY_TOP);
        board(mirror, RANGE_MIN_X, RANGE_MAX_X, RANGE_TOP);
        arch(mirror);
        carpet(mirror);
        String[] tops = {"COPPER_BLOCK", "GOLD_BLOCK", "DIAMOND_BLOCK"};
        int i = 0;
        for (var spot : CrateSpots.all()) {
            int center = (int) Math.floor(spot.ground().x());
            for (int x = center - 2; x <= center + 2; x++) {
                for (int z = PODIUM_MIN_Z; z <= PODIUM_MAX_Z; z++) {
                    boolean rim = Math.abs(x - center) == 2 || z == PODIUM_MIN_Z || z == PODIUM_MAX_Z;
                    setter.set(x, Layout.STAND_Y + 1, z, rim ? "POLISHED_BLACKSTONE_BRICKS" : tops[i]);
                }
            }
            i++;
        }
    }

    private static void clearOldRoof(Stalls.Setter setter, int minX, int maxX, int oldTop) {
        int y = Layout.STAND_Y;
        for (int x = minX - 2; x <= maxX + 2; x++) {
            setter.set(x, y + oldTop + 1, WALL_Z - 1, "AIR");
        }
        setter.set(minX - 2, y + oldTop + 2, WALL_Z - 1, "AIR");
        setter.set(minX - 2, y + oldTop + 1, WALL_Z, "AIR");
        setter.set(maxX + 2, y + oldTop + 1, WALL_Z, "AIR");
        setter.set(maxX + 2, y + oldTop + 2, WALL_Z - 1, "AIR");
    }

    private static void board(Stalls.Setter setter, int minX, int maxX, int top) {
        int y = Layout.STAND_Y;
        for (int x = minX; x <= maxX; x++) {
            for (int k = 1; k <= top; k++) {
                boolean edge = x == minX || x == maxX || k == 1 || k == top;
                setter.set(x, y + k, WALL_Z, edge ? "DARK_OAK_PLANKS" : "BLACK_CONCRETE");
            }
        }
        // Posts with gold bands on both sides, a roof and lanterns on its corners.
        for (int k = 1; k <= top + 1; k++) {
            String post = k % 3 == 0 ? "GOLD_BLOCK" : "DARK_OAK_LOG";
            setter.set(minX - 1, y + k, WALL_Z, post);
            setter.set(maxX + 1, y + k, WALL_Z, post);
        }
        for (int x = minX - 2; x <= maxX + 2; x++) {
            setter.set(x, y + top + 1, WALL_Z, "DARK_OAK_PLANKS");
            setter.set(x, y + top + 1, WALL_Z - 1, "DARK_OAK_SLAB");
        }
        setter.set(minX - 2, y + top + 2, WALL_Z - 1, "LANTERN");
        setter.set(maxX + 2, y + top + 2, WALL_Z - 1, "LANTERN");
    }

    private static void podium(Stalls.Setter setter) {
        int y = Layout.STAND_Y;
        for (int place = 0; place < 3; place++) {
            for (int x = STEP_X[place]; x < STEP_X[place] + 3; x++) {
                for (int z = PODIUM_MIN_Z; z <= PODIUM_MAX_Z; z++) {
                    for (int k = 1; k <= STEP_HEIGHT[place]; k++) {
                        setter.set(x, y + k, z, k == STEP_HEIGHT[place] ? STEP_TOP[place] : "SMOOTH_QUARTZ");
                    }
                }
            }
        }
    }

    private static void arch(Stalls.Setter setter) {
        int y = Layout.STAND_Y;
        int minX = PODIUM_MIN_X - 1;
        int maxX = PODIUM_MIN_X + 9;
        for (int k = 1; k <= 6; k++) {
            setter.set(minX, y + k, WALL_Z, "QUARTZ_PILLAR");
            setter.set(maxX, y + k, WALL_Z, "QUARTZ_PILLAR");
        }
        for (int x = minX + 1; x < maxX; x++) {
            setter.set(x, y + 6, WALL_Z, x % 2 == 0 ? "GOLD_BLOCK" : "QUARTZ_BLOCK");
        }
        // Blue banners on the left, red on the right.
        for (int k = 3; k <= 5; k++) {
            setter.set(minX + 1, y + k, WALL_Z, "BLUE_WOOL");
            setter.set(minX + 3, y + k, WALL_Z, "BLUE_WOOL");
            setter.set(maxX - 3, y + k, WALL_Z, "RED_WOOL");
            setter.set(maxX - 1, y + k, WALL_Z, "RED_WOOL");
        }
        setter.set(minX, y + 7, WALL_Z, "LANTERN");
        setter.set(maxX, y + 7, WALL_Z, "LANTERN");
    }

    private static void carpet(Stalls.Setter setter) {
        int y = Layout.STAND_Y;
        int minX = PODIUM_MIN_X + 2;
        int maxX = PODIUM_MIN_X + 6;
        for (int x = minX; x <= maxX; x++) {
            for (int z = -3; z < PODIUM_MIN_Z; z++) {
                setter.set(x, y + 1, z, "RED_CARPET");
            }
        }
        for (int x : new int[] {minX - 1, maxX + 1}) {
            setter.set(x, y + 1, -3, "GOLD_BLOCK");
            setter.set(x, y + 2, -3, "LANTERN");
        }
    }
}
