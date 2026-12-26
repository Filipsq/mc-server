package pl.mchosting.server.lowisko;

/** The houses around the square: red walls, dark roofs, warm windows; the fish market, the album stand, the boats. */
final class Town {

    private static final int DECK = Harbour.DECK;
    private static final String TILES = "deepslate_tile";
    private static final String BARREL = "barrel[facing=up,open=false]";
    private static final String GLOW = "ochre_froglight[axis=y]";

    private Town() {}

    static void build(Plan plan) {
        house(plan, 23, -13, 31, -7, DECK, "mangrove_planks", true, "south");
        house(plan, 42, -7, 49, 2, Shore.TERRACE, "mangrove_planks", false, "west");
        house(plan, 13, 11, 21, 17, DECK, "spruce_planks", true, "north");
        chimney(plan, 29, -11, DECK, 6);
        chimney(plan, 46, -5, Shore.TERRACE, 7);
        chimney(plan, 15, 15, DECK, 6);
        market(plan);
        workshop(plan);
        album(plan);
        boathouse(plan);
        square(plan);
    }

    /** A house from wall to wall; its ridge runs along x or along z, and the door is in the middle of one side. */
    private static void house(
            Plan plan, int x1, int z1, int x2, int z2, int ground, String wall, boolean alongX, String door) {
        int low = ground + 1;
        int eaves = ground + 4;
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                boolean edgeX = x == x1 || x == x2;
                boolean edgeZ = z == z1 || z == z2;
                if (!edgeX && !edgeZ) {
                    plan.set(x, ground, z, "spruce_planks");
                    continue;
                }
                boolean corner = edgeX && edgeZ;
                for (int y = low; y <= eaves; y++) {
                    plan.set(x, y, z, corner ? "dark_oak_log[axis=y]" : y == low ? "stone_bricks" : wall);
                }
                int run = edgeZ ? x - x1 : z - z1;
                int span = edgeZ ? x2 - x1 : z2 - z1;
                if (!corner && run % 3 == 2 && run < span - 1) {
                    int outX = edgeZ ? 0 : x == x1 ? -1 : 1;
                    int outZ = edgeZ ? z == z1 ? -1 : 1 : 0;
                    String out = outX < 0 ? "west" : outX > 0 ? "east" : outZ < 0 ? "north" : "south";
                    for (int y = low + 1; y <= low + 2; y++) {
                        plan.set(x, y, z, "glass_pane");
                        plan.set(x - outX, y, z - outZ, GLOW);
                        plan.set(
                                x + outX + (edgeZ ? 1 : 0),
                                y,
                                z + outZ + (edgeZ ? 0 : 1),
                                Plan.trapdoor(out, true, false));
                    }
                }
            }
        }
        int midX = (x1 + x2) / 2;
        int midZ = (z1 + z2) / 2;
        int doorX = door.equals("west") ? x1 : door.equals("east") ? x2 : midX;
        int doorZ = door.equals("north") ? z1 : door.equals("south") ? z2 : midZ;
        String inward =
                door.equals("west") ? "east" : door.equals("east") ? "west" : door.equals("north") ? "south" : "north";
        plan.set(
                doorX, low, doorZ, "spruce_door[facing=" + inward + ",half=lower,hinge=left,open=false,powered=false]");
        plan.set(
                doorX,
                low + 1,
                doorZ,
                "spruce_door[facing=" + inward + ",half=upper,hinge=left,open=false,powered=false]");
        plan.set(doorX, low + 2, doorZ, wall);
        int stepX = door.equals("west") ? -1 : door.equals("east") ? 1 : 0;
        int stepZ = door.equals("north") ? -1 : door.equals("south") ? 1 : 0;
        plan.set(doorX + stepX + stepZ, low + 2, doorZ + stepZ + stepX, Plan.lantern(true));
        plan.set(doorX + stepX + stepZ, low + 3, doorZ + stepZ + stepX, "spruce_fence");
        if (alongX) {
            roof(plan, x1, z1, x2, z2, eaves, TILES, wall, false);
        } else {
            roof(plan, z1, x1, z2, x2, eaves, TILES, wall, true);
        }
    }

    /**
     * A gable roof with eaves one block wide on all sides. {@code a} runs along the ridge and {@code b} across it;
     * with {@code turned} the ridge runs along z.
     */
    static void roof(Plan plan, int a1, int b1, int a2, int b2, int eaves, String tiles, String gable, boolean turned) {
        for (int step = 0; b1 - 1 + step <= b2 + 1 - step; step++) {
            int low = b1 - 1 + step;
            int high = b2 + 1 - step;
            int y = eaves + step;
            for (int a = a1 - 1; a <= a2 + 1; a++) {
                if (low == high) {
                    put(plan, a, y, low, Plan.slab(tiles, false), turned);
                } else {
                    put(plan, a, y, low, Plan.stairs(tiles, turned ? "east" : "south", false, false), turned);
                    put(plan, a, y, high, Plan.stairs(tiles, turned ? "west" : "north", false, false), turned);
                }
            }
            for (int b = low + 1; b < high && step > 0 && gable != null; b++) {
                put(plan, a1, y, b, gable, turned);
                put(plan, a2, y, b, gable, turned);
            }
        }
    }

    private static void put(Plan plan, int a, int y, int b, String block, boolean turned) {
        plan.set(turned ? b : a, y, turned ? a : b, block);
    }

    /** A brick chimney through the roof, with smoke. */
    private static void chimney(Plan plan, int x, int z, int ground, int tall) {
        plan.box(x, ground + 1, z, x, ground + 4 + tall - 3, z, "bricks");
        plan.set(x, ground + 4 + tall - 2, z, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
    }

    /** An open hall on the quay beside the pier: counters with ice, a smoker and barrels of fish. */
    private static void market(Plan plan) {
        for (int x = 11; x <= 19; x += 4) {
            plan.box(x, DECK + 1, -13, x, DECK + 3, -13, "dark_oak_log[axis=y]");
            plan.box(x, DECK + 1, -8, x, DECK + 3, -8, "dark_oak_log[axis=y]");
        }
        plan.box(11, DECK + 4, -13, 19, DECK + 4, -13, "dark_oak_log[axis=x]");
        plan.box(11, DECK + 4, -8, 19, DECK + 4, -8, "dark_oak_log[axis=x]");
        plan.box(11, DECK + 4, -12, 11, DECK + 4, -9, "dark_oak_log[axis=z]");
        plan.box(19, DECK + 4, -12, 19, DECK + 4, -9, "dark_oak_log[axis=z]");
        roof(plan, 11, -13, 19, -8, DECK + 4, "spruce", "spruce_planks", false);
        for (int x = 12; x <= 18; x++) {
            if (x != 15) {
                plan.box(x, DECK + 1, -13, x, DECK + 3, -13, "spruce_planks");
            }
        }
        plan.box(15, DECK + 1, -13, 15, DECK + 3, -13, "dark_oak_log[axis=y]");
        String[] counter = {
            BARREL,
            "powder_snow_cauldron[level=3]",
            "composter[level=0]",
            null,
            "smoker[facing=south,lit=true]",
            BARREL,
            "water_cauldron[level=3]"
        };
        for (int at = 0; at < counter.length; at++) {
            if (counter[at] != null) {
                plan.set(12 + at, DECK + 1, -10, counter[at]);
            }
        }
        plan.set(12, DECK + 1, -12, BARREL);
        plan.set(12, DECK + 2, -12, BARREL);
        plan.set(13, DECK + 1, -12, BARREL);
        plan.set(17, DECK + 1, -12, "dried_kelp_block");
        plan.set(18, DECK + 1, -12, "hay_block[axis=y]");
        plan.set(18, DECK + 2, -12, "composter[level=0]");
        plan.set(13, DECK + 3, -8, Plan.lantern(true));
        plan.set(17, DECK + 3, -8, Plan.lantern(true));
        // Fish and kelp hung up to dry between the market and the red house.
        plan.box(21, DECK + 1, -12, 21, DECK + 3, -12, "spruce_fence");
        plan.box(21, DECK + 1, -8, 21, DECK + 3, -8, "spruce_fence");
        plan.box(21, DECK + 3, -11, 21, DECK + 3, -9, "stripped_spruce_log[axis=z]");
        plan.box(21, DECK + 2, -11, 21, DECK + 2, -9, "hanging_roots[waterlogged=false]");
    }

    /** The bench of the rod maker under an awning in front of the brown house. */
    private static void workshop(Plan plan) {
        for (int x = 14; x <= 20; x++) {
            plan.set(x, DECK + 3, 9, Plan.slab("spruce", true));
            plan.set(x, DECK + 3, 10, Plan.slab("spruce", true));
        }
        plan.box(14, DECK + 1, 9, 14, DECK + 2, 9, "spruce_fence");
        plan.box(20, DECK + 1, 9, 20, DECK + 2, 9, "spruce_fence");
        plan.set(15, DECK + 1, 10, "fletching_table");
        plan.set(14, DECK + 1, 10, BARREL);
        plan.set(19, DECK + 1, 10, "grindstone[face=floor,facing=north]");
        plan.box(20, DECK + 1, 10, 20, DECK + 2, 10, "spruce_fence");
        plan.set(16, DECK + 2, 9, Plan.lantern(true));
    }

    /** A roofed wall of books at the far end of the square, straight ahead of whoever comes from the pier. */
    private static void album(Plan plan) {
        for (int z = -2; z <= 2; z++) {
            boolean post = Math.abs(z) == 2;
            plan.box(28, DECK + 1, z, 28, DECK + 3, z, post ? "dark_oak_log[axis=y]" : "bookshelf");
            plan.set(28, DECK + 3, z, post ? "dark_oak_log[axis=y]" : "spruce_planks");
        }
        plan.box(26, DECK + 1, -2, 26, DECK + 3, -2, "spruce_fence");
        plan.box(26, DECK + 1, 2, 26, DECK + 3, 2, "spruce_fence");
        for (int x = 25; x <= 29; x++) {
            for (int z = -3; z <= 3; z++) {
                plan.set(x, DECK + 4, z, Plan.slab(TILES, false));
            }
        }
        plan.set(27, DECK + 1, -1, "lectern[facing=west,has_book=false,powered=false]");
        plan.set(27, DECK + 1, 1, "lectern[facing=west,has_book=false,powered=false]");
        plan.set(27, DECK + 3, 0, Plan.lantern(true));
    }

    /** An open shed on the beach with a boat on its slip. */
    private static void boathouse(Plan plan) {
        for (int x : new int[] {11, 17}) {
            for (int z : new int[] {24, 30}) {
                plan.pile(x, z, DECK + 4, "dark_oak_log[axis=y]");
            }
        }
        plan.box(12, DECK + 4, 24, 16, DECK + 4, 24, "dark_oak_log[axis=x]");
        plan.box(12, DECK + 4, 30, 16, DECK + 4, 30, "dark_oak_log[axis=x]");
        for (int z = 25; z <= 29; z++) {
            plan.pile(17, z, DECK + 4, "spruce_planks");
            plan.set(11, DECK + 4, z, "dark_oak_log[axis=z]");
        }
        roof(plan, 11, 24, 17, 30, DECK + 4, "spruce", "spruce_planks", false);
        plan.set(14, DECK + 3, 24, Plan.lantern(true));
        for (int x = 2; x <= 10; x++) {
            for (int z : new int[] {26, 28}) {
                if (Harbour.floor(x, z) < DECK) {
                    plan.set(x, Harbour.floor(x, z) + 1, z, "stripped_spruce_log[axis=x]");
                }
            }
        }
        Pier.dinghy(plan, 11, 27, false);
        plan.set(16, Harbour.floor(16, 25) + 1, 25, BARREL);
        plan.set(16, Harbour.floor(16, 29) + 1, 29, BARREL);
    }

    /** Lamps, crates and nets on the square and the quay. */
    private static void square(Plan plan) {
        lamp(plan, 11, -5, 0, 1);
        lamp(plan, 11, 5, 0, -1);
        lamp(plan, 23, 6, -1, 0);
        lamp(plan, 32, -3, -1, 0);
        lamp(plan, 30, 14, 0, -1);
        plan.set(11, DECK + 1, 7, BARREL);
        plan.set(12, DECK + 1, 7, BARREL);
        plan.set(11, DECK + 2, 7, BARREL);
        plan.set(11, DECK + 1, 8, "composter[level=0]");
        plan.set(22, DECK + 1, -6, BARREL);
        // Nets hung high to dry at the south end of the quay.
        plan.box(10, DECK + 1, 17, 10, DECK + 4, 17, "spruce_fence");
        plan.box(10, DECK + 1, 20, 10, DECK + 4, 20, "spruce_fence");
        plan.box(10, DECK + 4, 18, 10, DECK + 4, 19, "spruce_fence");
        plan.box(10, DECK + 3, 18, 10, DECK + 3, 19, "cobweb");
        plan.set(25, DECK + 1, 12, Plan.stairs("spruce", "south", false, false));
        plan.set(26, DECK + 1, 12, Plan.stairs("spruce", "south", false, false));
        // A birch with benches around it fills the middle of the square; the way from the pier stays open.
        plan.set(18, DECK, 3, "coarse_dirt");
        Shore.birch(plan, 18, DECK, 3, 5);
        plan.set(17, DECK + 1, 3, Plan.stairs("spruce", "east", false, false));
        plan.set(19, DECK + 1, 3, Plan.stairs("spruce", "west", false, false));
        plan.set(18, DECK + 1, 2, Plan.stairs("spruce", "south", false, false));
        plan.set(18, DECK + 1, 4, Plan.stairs("spruce", "north", false, false));
        plan.set(17, DECK + 1, 2, Plan.lantern(false));
        plan.set(19, DECK + 1, 4, Plan.lantern(false));
    }

    private static void lamp(Plan plan, int x, int z, int armX, int armZ) {
        plan.set(x, DECK + 1, z, "cobblestone_wall");
        plan.box(x, DECK + 2, z, x, DECK + 4, z, "spruce_fence");
        plan.set(x + armX, DECK + 4, z + armZ, "spruce_fence");
        plan.set(x + armX, DECK + 3, z + armZ, Plan.lantern(true));
    }
}
