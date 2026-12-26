package pl.mchosting.server.lowisko;

/**
 * The paved island of a {@link Lagoon} with its harbour: the pavement, the walls down into the water, the two piers, the gatehouse over
 * the canal and what stands along the quays. The market in the north is drawn by {@link Square}.
 */
final class Quays {

    private static final int DECK = Harbour.DECK;
    private static final int SEA = Harbour.SEA;

    private static final String BEAM = "stripped_spruce_log";
    private static final String LOG = "spruce_log[axis=y]";
    private static final String POST = "spruce_fence";
    private static final String RAIL = "sandstone_wall";

    /** The road around the island lies between these two rows. */
    private static final int ROAD = Lagoon.STREET - Lagoon.HALF_STREET;

    private Quays() {}

    static void build(Site site) {
        pavement(site);
        for (int side : new int[] {-1, 1}) {
            pier(site, side);
        }
        for (int turn : new int[] {1, 3}) {
            quay(new Side(site, turn));
        }
        south(site);
        for (int x : new int[] {-46, -11, 11, 46}) {
            ladder(site, x, Marina.NORTH, "south");
        }
        gatehouse(site);
    }

    // ---------------------------------------------------------------- pavement and walls

    private static void pavement(Site site) {
        for (int x = -Lagoon.ISLAND; x <= Lagoon.ISLAND; x++) {
            for (int z = -Lagoon.ISLAND; z <= Lagoon.ISLAND; z++) {
                if (!Lagoon.paved(x, z)) {
                    continue;
                }
                int deep = Integer.MAX_VALUE;
                boolean alongX = false;
                for (int[] way : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    if (!Lagoon.paved(x + way[0], z + way[1])) {
                        deep = Math.min(deep, site.floor(x + way[0], z + way[1]));
                        alongX = way[1] != 0;
                    }
                }
                if (deep < Integer.MAX_VALUE) {
                    for (int y = deep; y < DECK; y++) {
                        site.set(x, y, z, wall(x, y, z));
                    }
                    site.set(x, DECK, z, BEAM + (alongX ? "[axis=x]" : "[axis=z]"));
                } else {
                    site.set(x, DECK, z, stone(x, z));
                }
            }
        }
    }

    private static String wall(int x, int y, int z) {
        return y == DECK - 1
                ? "smooth_sandstone"
                : Site.mix(
                        x,
                        y,
                        z,
                        1301,
                        "stone_bricks",
                        "stone_bricks",
                        "stone_bricks",
                        "mossy_stone_bricks",
                        "cracked_stone_bricks",
                        "prismarine_bricks");
    }

    /** The pavement: a brown road around the island, light sandstone with a turquoise pattern inside. */
    private static String stone(int x, int z) {
        int ring = Math.max(Math.abs(x), Math.abs(z));
        if (ring >= ROAD) {
            return Harbour.chance(x, z, 1303) < 0.22 ? "packed_mud" : "mud_bricks";
        }
        if (ring == ROAD - 1) {
            return "cut_sandstone";
        }
        boolean lineX = Math.floorMod(x, 8) == 0;
        boolean lineZ = Math.floorMod(z + 2, 8) == 0;
        return lineX && lineZ
                ? "prismarine_bricks"
                : lineX || lineZ
                        ? "cut_sandstone"
                        : Harbour.chance(x, z, 1305) < 0.12 ? "sandstone" : "smooth_sandstone";
    }

    // ---------------------------------------------------------------- piers

    /** A pier for boats on both sides, wide enough that nobody has to step aside, and a platform to fish from at its end. */
    private static void pier(Site site, int side) {
        for (int z = Marina.NORTH; z <= Marina.END + Marina.HEAD; z++) {
            boolean head = z > Marina.END;
            for (int i = head ? -2 : 0; i < Marina.WALK + (head ? 2 : 0); i++) {
                int x = side * (Marina.PIER + i);
                boolean rim = i == (head ? -2 : 0) || i == Marina.WALK - 1 + (head ? 2 : 0);
                boolean end = z == Marina.END + Marina.HEAD || z == Marina.END + 1 && (i < 0 || i >= Marina.WALK);
                site.set(
                        x,
                        DECK,
                        z,
                        end ? BEAM + "[axis=x]" : rim ? BEAM + "[axis=z]" : Streets.plank(site.x() + x, site.z() + z));
            }
        }
        int middle = side * (Marina.PIER + Marina.WALK / 2);
        for (int k = 0; k <= 7; k++) {
            int z = Marina.NORTH + (int) (k * Berth.WIDE);
            for (int i : new int[] {0, Marina.WALK - 1}) {
                bollard(site, side * (Marina.PIER + i), z);
            }
            // The lamps stand in the middle, so that both sides are free for whoever steps ashore.
            if (k % 2 == 1) {
                tall(site, middle, z);
            } else if (k > 0) {
                ladder(site, side * (Marina.PIER - 1), z, side < 0 ? "east" : "west");
                ladder(site, side * (Marina.PIER + Marina.WALK), z, side < 0 ? "west" : "east");
            }
        }
        for (int i : new int[] {-2, Marina.WALK + 1}) {
            for (int z : new int[] {Marina.END + 1, Marina.END + Marina.HEAD}) {
                site.pile(side * (Marina.PIER + i), z, DECK, LOG);
            }
        }
        light(site, middle, Marina.END + 4, side < 0 ? "red" : "lime");
        for (int i : new int[] {-1, 1}) {
            // To sit and to wait for a bite.
            site.set(middle + i * 4, DECK + 1, Marina.END + 3, "barrel[facing=up,open=false]");
            site.set(middle + i * 3, DECK + 1, Marina.END + 6, Plan.stairs("spruce", "north", false, false));
        }
        // Out of the water again.
        ladder(site, middle, Marina.END + Marina.HEAD + 1, "south");
    }

    /** A thick post where the ropes go. */
    private static void bollard(Site site, int x, int z) {
        site.pile(x, z, DECK, LOG);
        site.set(x, DECK + 1, z, "stripped_dark_oak_log[axis=y]");
    }

    /** The light at the end of a pier, red on the left and green on the right for who comes in, as in every harbour. */
    private static void light(Site site, int x, int z, String colour) {
        site.box(x - 1, DECK + 1, z - 1, x + 1, DECK + 1, z + 1, "polished_andesite");
        site.box(x, DECK + 2, z, x, DECK + 5, z, colour.equals("red") ? "red_concrete" : "green_concrete");
        site.set(x, DECK + 4, z, "white_concrete");
        site.set(x, DECK + 6, z, "polished_andesite");
        site.set(x, DECK + 7, z, "sea_lantern");
        for (int[] way : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            site.set(x + way[0], DECK + 7, z + way[1], colour + "_stained_glass");
        }
        site.set(x, DECK + 8, z, Plan.slab("polished_andesite", false));
    }

    /** A lamp post with lanterns on two sides, for the open squares. */
    static void tall(Site site, int x, int z) {
        site.set(x, DECK + 1, z, "stripped_dark_oak_log[axis=y]");
        site.box(x, DECK + 2, z, x, DECK + 4, z, "dark_oak_fence");
        for (int side : new int[] {-1, 1}) {
            site.set(x + side, DECK + 4, z, "dark_oak_fence");
            site.set(x + side, DECK + 3, z, Plan.lantern(true));
        }
    }

    /** Hangs on the quay or on a pile that stands there. */
    private static void ladder(Site site, int x, int z, String facing) {
        int backX = x + (facing.equals("west") ? 1 : facing.equals("east") ? -1 : 0);
        int backZ = z + (facing.equals("north") ? 1 : facing.equals("south") ? -1 : 0);
        if (!Lagoon.paved(backX, backZ)) {
            site.pile(backX, backZ, DECK, LOG);
        }
        site.ladder(x, z, facing, SEA - 2, DECK);
    }

    // ---------------------------------------------------------------- the quays

    /** The quays in the west and the east: berths at the water, benches that look at the aquariums, palms between the houses. */
    private static void quay(Side side) {
        int edge = Marina.HALF + 1;
        // Side 1 is the east, where x of the side is north; side 3 the west, where it is south.
        int north = side.turn() == 1 ? 1 : -1;
        for (int k = 0; k <= 9; k++) {
            int x = -north * (Marina.NORTH + (int) (k * Berth.WIDE));
            side.set(x, DECK + 1, edge, "stripped_dark_oak_log[axis=y]");
            if (k % 2 == 0) {
                side.box(x, DECK + 2, edge, x, DECK + 2, edge, "dark_oak_fence");
                side.set(x, DECK + 3, edge, Plan.lantern(false));
            } else {
                for (int y = SEA - 2; y <= DECK; y++) {
                    side.set(x, y, edge - 1, Plan.ladder("north", y <= SEA));
                }
            }
        }
        for (int x : new int[] {-53, -23, 23, 53}) {
            // Plot by plot: a bench on both sides of the way to the door, its back to the harbour.
            if (-north * x > Marina.SOUTH || -north * x < Marina.NORTH) {
                continue;
            }
            for (int away : new int[] {-1, 1}) {
                bench(side, x + away * 6, ROAD - 2, "north");
            }
        }
        for (int x : new int[] {-68, -38, -8, 8, 38, 68}) {
            if (-north * x > Marina.NORTH) {
                Greens.palm(side, x, ROAD - 4, 7 + Math.floorMod(x, 3), 0, -3);
            }
        }
        for (int x : new int[] {-46, -15, 15, 46}) {
            if (-north * x > Marina.NORTH) {
                goods(side, x, ROAD - 3);
            }
        }
    }

    /** Three seats in a row with an arm on both sides; {@code back} is where one leans. */
    static void bench(Side side, int x, int z, String back) {
        for (int i = -1; i <= 1; i++) {
            side.set(x + i, DECK + 1, z, Plan.stairs("spruce", back, false, false));
        }
        side.set(
                x - 2,
                DECK + 1,
                z,
                "spruce_trapdoor[facing=west,half=bottom,open=true,powered=false,waterlogged=false]");
        side.set(
                x + 2,
                DECK + 1,
                z,
                "spruce_trapdoor[facing=east,half=bottom,open=true,powered=false,waterlogged=false]");
    }

    /** What came with the last ship. */
    private static void goods(Side side, int x, int z) {
        side.set(x, DECK + 1, z, "barrel[facing=up,open=false]");
        side.set(x + 1, DECK + 1, z, "barrel[facing=up,open=false]");
        side.set(x, DECK + 2, z, "barrel[facing=north,open=false]");
        side.set(x - 1, DECK + 1, z, "composter[level=0]");
        side.set(x + 1, DECK + 1, z - 1, "hay_block[axis=y]");
        side.set(x - 1, DECK + 1, z - 1, "dried_kelp_block");
    }

    /** The south quay on both sides of the gatehouse. */
    private static void south(Site site) {
        Side side = new Side(site, 0);
        for (int half : new int[] {-1, 1}) {
            for (int k = 0; k <= 4; k++) {
                int x = half * (13 + (int) (k * Berth.WIDE));
                site.set(x, DECK + 1, Marina.SOUTH + 1, "stripped_dark_oak_log[axis=y]");
                if (k % 2 == 0) {
                    site.set(x, DECK + 2, Marina.SOUTH + 1, "dark_oak_fence");
                    site.set(x, DECK + 3, Marina.SOUTH + 1, Plan.lantern(false));
                } else {
                    site.ladder(x, Marina.SOUTH, "north", SEA - 2, DECK);
                }
            }
            for (int x : new int[] {17, 29, 47, 59}) {
                bench(side, half * x, ROAD - 2, "north");
            }
            for (int x : new int[] {38, 69}) {
                Greens.palm(side, half * x, ROAD - 3, 8, half, -1);
            }
        }
    }

    // ---------------------------------------------------------------- the gatehouse

    /** Two towers at the mouth of the canal and the road in an arch behind them: whoever sails through is on the way to the port. */
    private static void gatehouse(Site site) {
        int row = Marina.SOUTH + 1;
        for (int half : new int[] {-1, 1}) {
            tower(site, half * (Marina.CANAL + 4), row + 2);
        }
        int end = Marina.CANAL + 7;
        for (int z = ROAD - 1; z <= Lagoon.STREET + Lagoon.HALF_STREET + 1; z++) {
            boolean rail = z == ROAD - 1 || z == Lagoon.STREET + Lagoon.HALF_STREET + 1;
            for (int x = -end; x <= end; x++) {
                int up = Math.min(6, end - Math.abs(x));
                int y = DECK + up / 2;
                boolean over = Math.abs(x) <= Marina.CANAL;
                if (up == 0) {
                    continue;
                }
                // The way up is solid; over the water it is one block thick, with a round edge below.
                for (int low = over ? y - 1 : DECK + 1; low <= y; low++) {
                    boolean top = low == y;
                    if (over && !top && Math.abs(x) < Marina.CANAL) {
                        continue;
                    }
                    site.set(
                            x,
                            low,
                            z,
                            over && !top
                                    ? Plan.stairs("stone_brick", x < 0 ? "west" : "east", true, false)
                                    : rail ? "cut_sandstone" : top ? "mud_bricks" : "sandstone");
                }
                if (up % 2 == 1) {
                    site.set(x, y + 1, z, rail ? "cut_sandstone" : Plan.slab("mud_brick", false));
                }
                if (rail) {
                    site.set(x, y + (up % 2 == 1 ? 2 : 1), z, RAIL);
                }
            }
        }
        for (int x : new int[] {-Marina.CANAL, 0, Marina.CANAL}) {
            for (int z : new int[] {ROAD - 1, Lagoon.STREET + Lagoon.HALF_STREET + 1}) {
                site.set(x, DECK + 5, z, Plan.lantern(false));
            }
        }
    }

    private static void tower(Site site, int middle, int z) {
        for (int y = DECK + 1; y <= DECK + 12; y++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                    boolean side = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    if (!side) {
                        continue;
                    }
                    int h = y - DECK;
                    boolean window = !corner && (dx == 0 || dz == 0) && (h == 4 || h == 5 || h == 9 || h == 10);
                    site.set(
                            middle + dx,
                            y,
                            z + dz,
                            window
                                    ? "yellow_stained_glass"
                                    : corner
                                            ? "prismarine_bricks"
                                            : h == 1 || h == 7 || h == 12 ? "cut_sandstone" : "smooth_sandstone");
                }
            }
        }
        site.box(middle, DECK + 1, z, middle, DECK + 11, z, "smooth_sandstone");
        for (int y : new int[] {DECK + 4, DECK + 9}) {
            site.set(middle, y, z, "sea_lantern");
        }
        for (int step = 0; step <= 3; step++) {
            int half = 3 - step;
            int y = DECK + 13 + step;
            for (int d = -half; d <= half; d++) {
                site.set(middle + d, y, z - half, Plan.stairs("dark_prismarine", "south", false, false));
                site.set(middle + d, y, z + half, Plan.stairs("dark_prismarine", "north", false, false));
                if (Math.abs(d) < half) {
                    site.set(middle - half, y, z + d, Plan.stairs("dark_prismarine", "east", false, false));
                    site.set(middle + half, y, z + d, Plan.stairs("dark_prismarine", "west", false, false));
                }
            }
            if (half == 0) {
                site.set(middle, y, z, "dark_prismarine");
            }
        }
        site.set(middle, DECK + 17, z, "gold_block");
        site.set(middle, DECK + 18, z, "lightning_rod[facing=up,powered=false,waterlogged=false]");
    }
}
