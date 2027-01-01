package pl.mchosting.server.lowisko;

/** Everything of wood that stands in the water: the pier, the cutter moored to it, the small jetty and its boat. */
final class Pier {

    static final int HEAD_WEST = -40;
    static final int HEAD_EAST = -34;
    static final int HEAD_SIDE = 10;
    static final int STEM_SIDE = 3;
    static final int ROOT = 8;

    /** The middle of the low step at the edge, before the place where players arrive, and how far it reaches to both sides. */
    private static final int STEP = -6;

    private static final int STEP_SIDE = 3;

    /** The middle of the two stalls beside the pier, and how far their sellers stand from the middle of it. */
    private static final int STALLS = -1;

    private static final int STALLS_ROW = 10;

    private static final int SEA = Harbour.SEA;
    private static final int DECK = Harbour.DECK;
    private static final String PILE = "spruce_log[axis=y]";
    private static final String BARREL = "barrel[facing=up,open=false]";

    private Pier() {}

    static void build(Plan plan) {
        deck(plan);
        piles(plan);
        goods(plan);
        stalls(plan);
        cutter(plan, -24, 8);
        jetty(plan);
        dinghy(plan, -6, 39, true);
        sealife(plan);
    }

    private static void deck(Plan plan) {
        for (int x = HEAD_WEST; x <= ROOT; x++) {
            boolean head = x <= HEAD_EAST;
            int side = head ? HEAD_SIDE : STEM_SIDE;
            for (int z = -side; z <= side; z++) {
                boolean rim = head
                        ? x == HEAD_WEST || Math.abs(z) == side || x == HEAD_EAST && Math.abs(z) > STEM_SIDE
                        : Math.abs(z) == side;
                boolean beam = head ? Math.floorMod(z, 5) == 0 : Math.floorMod(x, 4) == 0;
                String edge = "stripped_spruce_log[axis=" + (head && Math.abs(z) != side ? "z" : "x") + "]";
                plan.set(x, DECK, z, rim ? edge : beam ? "dark_oak_planks" : "spruce_planks");
            }
        }
        // A low step beside the portal: from here a cast clears the edge even when aimed down.
        for (int z = STEP - STEP_SIDE; z <= STEP + STEP_SIDE; z++) {
            plan.set(HEAD_WEST, DECK, z, Plan.slab(z == STEP ? "dark_oak" : "spruce", false));
        }
    }

    /** The piles stay low on the sides to the open sea, so that nothing stands between the players and their fish. */
    private static void piles(Plan plan) {
        for (int x = -32; x <= ROOT; x += 4) {
            plan.pile(x, -STEM_SIDE - 1, DECK, PILE);
            plan.pile(x, STEM_SIDE + 1, DECK + (x == -28 || x == -20 ? 1 : 0), PILE);
        }
        for (int x : new int[] {-28, -12, 4}) {
            plan.set(x, DECK + 1, -STEM_SIDE - 1, Plan.lantern(false));
        }
        // No lamp on a pole here: it would stand before the sign of a stall.
        plan.set(-12, DECK + 1, STEM_SIDE + 1, Plan.lantern(false));
        plan.pile(HEAD_EAST + 1, -STEM_SIDE - 1, DECK, PILE);
        plan.pile(HEAD_EAST + 1, STEM_SIDE + 1, DECK, PILE);
        lamp(plan, HEAD_EAST + 1, -STEM_SIDE - 1, 1);
        lamp(plan, HEAD_EAST + 1, STEM_SIDE + 1, -1);
        for (int z = -HEAD_SIDE; z <= HEAD_SIDE; z += 5) {
            // None before the place where players arrive: the first cast would hit it.
            if (z != 0 && z != -5) {
                plan.pile(HEAD_WEST - 1, z, DECK, PILE);
            }
        }
        dolphin(plan, HEAD_WEST - 6, -14, -1);
        dolphin(plan, HEAD_WEST - 6, 14, 1);
        for (int x = HEAD_WEST; x <= HEAD_EAST; x += 3) {
            plan.pile(x, -HEAD_SIDE - 1, DECK, PILE);
            plan.pile(x, HEAD_SIDE + 1, DECK, PILE);
        }
        // Ladders for those who fell in: the pile behind each one ends level with the deck.
        ladder(plan, -20, -STEM_SIDE - 2, "north");
        ladder(plan, -8, -STEM_SIDE - 2, "north");
        ladder(plan, -8, STEM_SIDE + 2, "south");
        ladder(plan, -37, -HEAD_SIDE - 2, "north");
        ladder(plan, -37, HEAD_SIDE + 2, "south");
        ladder(plan, HEAD_WEST - 2, 5, "west");
    }

    /** The pier is wider where it comes to the quay: the boat builder to one side, the keeper of the settlements to the other. */
    private static void stalls(Plan plan) {
        for (int turn : new int[] {0, 2}) {
            Side side = new Side(new Site(plan, STALLS, turn == 0 ? -STALLS_ROW : STALLS_ROW), turn);
            Booth.platform(side);
            // Room before the counter: so far beside the way the stalls hide nobody on the square.
            side.box(-Booth.ROOF, DECK, Booth.FRONT + 1, Booth.ROOF, DECK, STALLS_ROW - STEM_SIDE - 1, "spruce_planks");
            (turn == 0 ? Booth.SZKUTNIK : Booth.GOSPODARZ).build(side);
        }
    }

    /** Mooring posts out in the water with a light on top; they frame the view of who arrives, well off the casts. */
    private static void dolphin(Plan plan, int x, int z, int side) {
        plan.pile(x, z, DECK + 1, PILE);
        plan.set(x, DECK + 2, z, Plan.lantern(false));
        plan.pile(x - 1, z + side, DECK, PILE);
        plan.pile(x + 1, z + side, SEA, PILE);
    }

    /** A post with a lantern on an arm that reaches over the edge of the deck. */
    private static void lamp(Plan plan, int x, int z, int arm) {
        plan.set(x, DECK + 1, z, PILE);
        plan.box(x, DECK + 2, z, x, DECK + 4, z, "spruce_fence");
        plan.set(x, DECK + 4, z + arm, "spruce_fence");
        plan.set(x, DECK + 3, z + arm, Plan.lantern(true));
    }

    private static void ladder(Plan plan, int x, int z, String facing) {
        for (int y = SEA - 2; y <= DECK; y++) {
            plan.set(x, y, z, Plan.ladder(facing, y <= SEA));
        }
    }

    /** Barrels, crates and lights that make the pier look used; the middle five blocks stay free. */
    private static void goods(Plan plan) {
        for (int side : new int[] {-1, 1}) {
            int z = side * HEAD_SIDE;
            plan.set(HEAD_EAST, DECK + 1, z, BARREL);
            plan.set(HEAD_EAST, DECK + 1, z - side, "composter[level=0]");
            plan.set(HEAD_EAST, DECK + 2, z, Plan.lantern(false));
        }
        plan.set(HEAD_EAST, DECK + 1, HEAD_SIDE - 2, "barrel[facing=west,open=false]");
        // Low and warm things on the other side of the portal; where players arrive all stays free for casts and fish.
        plan.set(HEAD_WEST, DECK + 1, 5, Plan.lantern(false));
        plan.set(HEAD_WEST + 1, DECK + 1, 8, "barrel[facing=west,open=false]");
        plan.set(HEAD_WEST, DECK + 1, 7, BARREL);
        plan.set(HEAD_WEST, DECK + 2, 7, Plan.lantern(false));
        plan.set(HEAD_WEST + 1, DECK + 1, 6, "dried_kelp_block");
        plan.set(-9, DECK + 1, STEM_SIDE, BARREL);
        plan.set(-10, DECK + 1, STEM_SIDE, BARREL);
        plan.set(-11, DECK + 1, STEM_SIDE, "composter[level=0]");
        plan.set(5, DECK + 1, STEM_SIDE, BARREL);
        plan.set(6, DECK + 1, STEM_SIDE, "dried_kelp_block");
    }

    /** A fishing cutter with its bow to the sea, moored on the south side of the pier. */
    private static void cutter(Plan plan, int middleX, int middleZ) {
        String red = "mangrove_planks";
        for (int along = -7; along <= 7; along++) {
            int half = (int) Math.round(2.4 * Math.sqrt(1 - Math.pow(along / 8.0, 2)));
            int bow = along <= -6 ? 1 : 0;
            for (int across = -half; across <= half; across++) {
                boolean edge = Math.abs(across) == half || Math.abs(along) == 7;
                int x = middleX + along;
                int z = middleZ + across;
                plan.set(x, SEA - 1, z, "dark_oak_planks");
                plan.set(x, SEA, z, edge ? "dark_oak_planks" : "spruce_planks");
                if (edge) {
                    plan.box(x, DECK, z, x, DECK + bow, z, bow == 1 || along % 3 == 0 ? "dark_oak_planks" : red);
                }
            }
        }
        // The wheelhouse at the stern.
        for (int x = middleX + 3; x <= middleX + 5; x++) {
            for (int z = middleZ - 1; z <= middleZ + 1; z++) {
                boolean corner = x != middleX + 4 && z != middleZ;
                boolean inside = x == middleX + 4 && z == middleZ;
                plan.set(x, DECK, z, inside ? Plan.lantern(false) : "spruce_planks");
                if (!inside) {
                    plan.set(x, DECK + 1, z, corner ? "spruce_planks" : "glass_pane");
                }
                plan.set(x, DECK + 2, z, Plan.slab("dark_oak", false));
            }
        }
        plan.set(middleX + 4, DECK, middleZ, "spruce_planks");
        plan.set(middleX + 4, DECK + 1, middleZ, Plan.lantern(false));
        // Mast, boom and the furled sail.
        plan.box(middleX - 1, DECK, middleZ, middleX - 1, DECK + 9, middleZ, "stripped_spruce_log[axis=y]");
        plan.box(middleX - 5, DECK + 4, middleZ, middleX + 2, DECK + 4, middleZ, "spruce_fence");
        plan.set(middleX - 1, DECK + 4, middleZ, "stripped_spruce_log[axis=y]");
        plan.box(middleX - 5, DECK + 5, middleZ, middleX - 2, DECK + 5, middleZ, "white_wool");
        plan.box(middleX, DECK + 5, middleZ, middleX + 2, DECK + 5, middleZ, "white_wool");
        plan.set(middleX - 4, DECK + 3, middleZ, "cobweb");
        plan.set(middleX - 3, DECK + 3, middleZ, "cobweb");
        plan.set(middleX + 1, DECK + 3, middleZ, Plan.lantern(true));
        plan.set(middleX - 1, DECK + 10, middleZ, Plan.lantern(false));
        plan.set(middleX - 7, DECK + 2, middleZ, Plan.lantern(false));
        plan.set(middleX - 3, DECK, middleZ + 1, BARREL);
        plan.set(middleX + 1, DECK, middleZ - 1, "composter[level=0]");
        // The plank from the pier to the boat.
        plan.set(middleX, DECK, middleZ - 3, Plan.slab("spruce", true));
    }

    /** A low jetty of half planks on the beach in the south. */
    private static void jetty(Plan plan) {
        for (int x = -6; x <= 9; x++) {
            for (int z = 35; z <= 37; z++) {
                if (Sea.floor(x, z) < DECK) {
                    plan.set(x, DECK, z, Plan.slab(x % 3 == 0 ? "dark_oak" : "spruce", false));
                }
            }
            if (Math.floorMod(x, 4) == 2 && Sea.floor(x, 34) < SEA) {
                plan.pile(x, 34, DECK, PILE);
                plan.pile(x, 38, DECK, PILE);
            }
        }
        plan.set(-6, DECK + 1, 38, Plan.lantern(false));
        plan.set(2, DECK + 1, 34, Plan.lantern(false));
        ladder(plan, -7, 36, "west");
        plan.pile(-6, 36, DECK, PILE);
    }

    /** A rowing boat: its floor lies under the water line, so whoever stands in it is close to the water. */
    static void dinghy(Plan plan, int x, int z, boolean afloat) {
        int keel = afloat ? SEA - 1 : Sea.floor(x, z) + 1;
        for (int dx = 0; dx <= 5; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean inside = dz == 0 && dx >= 1 && dx <= 4;
                if ((dx == 0 || dx == 5) && dz != 0) {
                    continue;
                }
                plan.set(x + dx, keel, z + dz, "dark_oak_planks");
                plan.set(x + dx, keel + 1, z + dz, inside ? "air" : dx % 5 == 0 ? "dark_oak_planks" : "spruce_planks");
                // A boat pulled up the beach lies in a hollow; no sand stays hanging over it.
                for (int y = keel + 2; !afloat && y <= Sea.floor(x + dx, z + dz) + 1; y++) {
                    plan.set(x + dx, y, z + dz, "air");
                }
            }
        }
        plan.set(x + 3, keel + 1, z, Plan.slab("spruce", false));
    }

    /** Kelp and glowing stones in the deep water around the head of the pier. */
    private static void sealife(Plan plan) {
        for (int x = -74; x <= -12; x++) {
            for (int z = -46; z <= 46; z++) {
                int floor = Sea.floor(x, z);
                // The plants thin out in a ragged ring, so that from above no straight edge shows.
                double away = Math.hypot((x + 34) / 32.0, z / 38.0) + Harbour.noise(x, z, 6, 56) * 0.35;
                if (away > 1.1 || floor > SEA - 7 || plan.drawn(x, floor + 1, z) != null) {
                    continue;
                }
                double roll = Harbour.chance(x, z, 51);
                double forest = Harbour.noise(x, z, 8, 52);
                if (forest > 0.55 && roll < 0.22) {
                    Shore.kelp(plan, x, floor, z, SEA - 2 - (int) (Harbour.chance(x, z, 53) * 5));
                } else if (roll > 0.8) {
                    plan.set(x, floor + 1, z, roll > 0.93 ? "tall_seagrass[half=lower]" : "seagrass");
                    if (roll > 0.93) {
                        plan.set(x, floor + 2, z, "tall_seagrass[half=upper]");
                    }
                }
            }
        }
        for (int[] reef :
                new int[][] {{-45, -6, 4}, {-44, 7, 3}, {-30, -9, 3}, {-36, 15, 4}, {-22, -10, 3}, {-50, 1, 3}}) {
            int x = reef[0];
            int z = reef[1];
            int top = SEA - 3 - reef[2] % 2;
            plan.boulder(x, top - 3, z, reef[2], 4, Sea.floor(x, z) - 1, reef[2]);
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int y = top + 2; y > top - 4; y--) {
                        String below = plan.drawn(x + dx, y - 1, z + dz);
                        if (below != null && plan.drawn(x + dx, y, z + dz) == null && Joins.solid(below)) {
                            if (Harbour.chance(x + dx, z + dz, 54) < 0.45) {
                                int pickles = 2 + (int) (Harbour.chance(x + dx, z + dz, 55) * 3);
                                plan.set(x + dx, y, z + dz, "sea_pickle[pickles=" + pickles + ",waterlogged=true]");
                            }
                            break;
                        }
                    }
                }
            }
        }
    }
}
