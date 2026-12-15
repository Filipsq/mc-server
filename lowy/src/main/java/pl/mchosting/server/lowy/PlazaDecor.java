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
        for (var spot : CrateSpots.all()) {
            vault(setter, spot);
        }
    }

    private static void vault(Stalls.Setter set, CrateSpots.Spot spot) {
        int center = (int) Math.floor(spot.ground().x());
        int y = Layout.STAND_Y;
        String metal = switch (spot.crate()) {
            case "diamentowa" -> "DIAMOND_BLOCK";
            case "zlota" -> "GOLD_BLOCK";
            default -> "WAXED_COPPER_BLOCK";
        };
        int crown = spot.crate().equals("diamentowa") ? 12 : 10;
        for (int dx = -6; dx <= 6; dx++) {
            int x = center + dx;
            int d = Math.abs(dx);
            int arch = crown
                    - switch (d) {
                        case 5, 6 -> 4;
                        case 4 -> 2;
                        case 3 -> 1;
                        default -> 0;
                    };
            for (int h = 1; h <= crown; h++) {
                String wall = (h + d) % 4 == 0 ? "MOSSY_STONE_BRICKS" : "DEEPSLATE_BRICKS";
                set.set(x, y + h, WALL_Z, wall);
                if (d >= 5 || h >= arch) {
                    set.set(x, y + h, WALL_Z - 1, h == arch ? "CHISELED_STONE_BRICKS" : "STONE_BRICKS");
                    set.set(x, y + h, WALL_Z - 2, d == 6 ? "DARK_OAK_LOG" : wall);
                }
            }
            for (int z = 1; z <= WALL_Z; z++) {
                set.set(x, y + crown + 1, z, "DARK_OAK_PLANKS");
                set.set(x, y + crown + 2, z, (z + d) % 4 == 0 ? "FLOWERING_AZALEA_LEAVES" : "MOSS_BLOCK");
            }
            if (d == 6) {
                for (int h = 1; h <= crown; h++) {
                    set.set(x, y + h, 1, h == 2 || h == crown - 1 ? metal : "DARK_OAK_LOG");
                }
            }
            if (d == 4) {
                set.set(x, y + 2, 2, "POLISHED_BLACKSTONE_BRICKS");
                set.set(x, y + 3, 2, "LANTERN");
                set.set(x, y + crown + 3, 1, "LANTERN");
            }
            if (d <= 4) {
                for (int z = 0; z <= 5; z++) {
                    boolean trim = d == 3 || (z == 0 && d <= 2);
                    set.set(x, y + 1, z, trim ? metal : "POLISHED_BLACKSTONE_BRICKS");
                }
            }
            if (d <= 2) {
                for (int z = -4; z < 0; z++) {
                    set.set(x, y, z, d == 2 ? "POLISHED_BLACKSTONE_BRICKS" : metal);
                }
            }
            if (d == 0) set.set(x, y + crown, 3, "SEA_LANTERN");
            if (d == 5) {
                // Water behind glass, enclosed on all sides, with light under the column.
                set.set(x, y + 1, 3, "SEA_LANTERN");
                for (int h = 2; h <= 7; h++) {
                    set.set(x, y + h, 3, "WATER");
                    set.set(x, y + h, 2, "LIGHT_BLUE_STAINED_GLASS");
                    set.set(x + Integer.signum(dx), y + h, 3, "DARK_OAK_LOG");
                    set.set(x - Integer.signum(dx), y + h, 3, "GLASS");
                }
                set.set(x, y + 8, 3, "MOSS_BLOCK");
            }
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
