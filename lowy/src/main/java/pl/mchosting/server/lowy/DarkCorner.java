package pl.mchosting.server.lowy;

/**
 * The gap between the stalls of Optyk and Płatnerz, at the end of the lane that comes straight from the plaza. Somebody
 * in a hood sells the {@link HunterClass}es here (Fiq 23.12: "shejdi ziomeczek w kapturze"), under old cloths, among
 * crates, cobwebs and mushrooms. Coordinates are of map 0.
 */
final class DarkCorner {

    static final int MIN_X = Stalls.minX(1) + Stalls.WIDTH - 1;
    static final int MAX_X = Stalls.minX(2);
    private static final int BACK_Z = Stalls.BACK_Z;
    private static final int FRONT_Z = Stalls.COUNTER_Z;
    private static final int FLOOR_Y = Layout.STAND_Y;
    /** The cloth overhead, right under the edges of both roofs. */
    private static final int CLOTH_Y = FLOOR_Y + 5;

    private static final String[] GROUND = {"COARSE_DIRT", "ROOTED_DIRT", "PODZOL", "COARSE_DIRT", "MUD"};
    private static final String[] CLOTH = {"BLACK_WOOL", "GRAY_WOOL", "BLACK_WOOL", "PURPLE_WOOL", "GRAY_WOOL"};
    private static final String[] RUGS = {"PURPLE", "BLACK", "GRAY", "PURPLE", "BLACK"};

    private DarkCorner() {}

    /** Where the seller stands. */
    static Point seller() {
        return new Point((MIN_X + MAX_X + 1) / 2.0, FLOOR_Y + 1, BACK_Z + 3.6);
    }

    /** His name, on the front of the cloth. */
    static Point name() {
        return new Point(seller().x(), CLOTH_Y - .05, FRONT_Z + 1.1);
    }

    /** Where his whispers show: at the mouth of the alley, under his name, so that they are read from the lane too. */
    static Point whisper() {
        return new Point(seller().x(), FLOOR_Y + 4.25, FRONT_Z + 1.2);
    }

    static void build(Stalls.Setter setter) {
        for (int x = MIN_X; x <= MAX_X; x++) {
            boolean side = x == MIN_X || x == MAX_X;
            for (int h = 1; h <= 5; h++) {
                setter.set(x, FLOOR_Y + h, BACK_Z, (x + h) % 3 == 0 ? "SPRUCE_PLANKS" : "DARK_OAK_PLANKS");
            }
            for (int z = BACK_Z + 1; z <= FRONT_Z; z++) {
                setter.set(x, FLOOR_Y, z, GROUND[Math.floorMod(x * 3 + z * 5, GROUND.length)]);
                for (int h = 1; h <= 4; h++) {
                    setter.set(x, FLOOR_Y + h, z, "AIR");
                }
                setter.set(x, CLOTH_Y, z, CLOTH[Math.floorMod(side ? z + 1 : z, CLOTH.length)]);
            }
            if (side) {
                // Its torn front edge.
                setter.set(x, CLOTH_Y - 1, FRONT_Z, x == MIN_X ? "PURPLE_WOOL" : "GRAY_WOOL");
            }
        }
        // Rugs on the walls of both stalls, in two rows.
        for (int i = 0; i < RUGS.length; i++) {
            int z = BACK_Z + 2 + i;
            for (int high : new int[] {4, 2}) {
                rug(setter, MIN_X, FLOOR_Y + high, z, RUGS[(i + high / 2) % RUGS.length], "east");
                rug(setter, MAX_X, FLOOR_Y + high, z, RUGS[(i + high) % RUGS.length], "west");
            }
        }
        // Crates in the corners at the back, a pale light and a jar at the front.
        setter.set(MIN_X, FLOOR_Y + 1, BACK_Z + 1, "BARREL[facing=south]");
        setter.set(MIN_X, FLOOR_Y + 2, BACK_Z + 1, "BARREL[facing=up]");
        setter.set(MIN_X, FLOOR_Y + 3, BACK_Z + 1, "COBWEB");
        setter.set(MAX_X, FLOOR_Y + 1, BACK_Z + 1, "BARREL[facing=up]");
        setter.set(MAX_X, FLOOR_Y + 2, BACK_Z + 1, "SOUL_LANTERN");
        setter.set(MAX_X, FLOOR_Y + 4, BACK_Z + 1, "COBWEB");
        setter.set(MIN_X, FLOOR_Y + 1, FRONT_Z - 1, "BARREL[facing=south]");
        setter.set(MIN_X, FLOOR_Y + 2, FRONT_Z - 1, "SOUL_LANTERN");
        setter.set(MAX_X, FLOOR_Y + 1, FRONT_Z, "DECORATED_POT");
        mushroom(setter, MAX_X, FRONT_Z - 2, "RED_MUSHROOM");
        mushroom(setter, MAX_X, BACK_Z + 3, "BROWN_MUSHROOM");
        mushroom(setter, MIN_X, BACK_Z + 3, "BROWN_MUSHROOM");
        mushroom(setter, MIN_X + 1, BACK_Z + 1, "RED_MUSHROOM");
    }

    private static void rug(Stalls.Setter setter, int x, int y, int z, String colour, String facing) {
        setter.set(x, y, z, colour + "_WALL_BANNER[facing=" + facing + "]");
    }

    private static void mushroom(Stalls.Setter setter, int x, int z, String kind) {
        setter.set(x, FLOOR_Y, z, "PODZOL");
        setter.set(x, FLOOR_Y + 1, z, kind);
    }
}
