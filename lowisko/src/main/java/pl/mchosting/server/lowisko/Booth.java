package pl.mchosting.server.lowisko;

/**
 * The stall of a seller in the port: a counter below a sail of cloth, with goods at both ends. Its roof is so high, and so far open to
 * the front, that the name of the seller under it is seen from everywhere before it; the sign floats over the roof, see {@link Signs}.
 */
enum Booth {
    RYBAK("orange_wool", "powder_snow_cauldron[level=3]", "dried_kelp_block", Booth.BARREL, "blue_ice"),
    WEDKARZ("light_blue_wool", "fletching_table", "bamboo_block[axis=x]", Booth.BARREL, "stripped_spruce_log[axis=x]"),
    SZKUTNIK("cyan_wool", "stripped_oak_log[axis=x]", "white_wool", "smithing_table", "stripped_oak_log[axis=z]"),
    KRONIKARZ("purple_wool", "chiseled_bookshelf", "bookshelf", "cartography_table", "bookshelf"),
    GOSPODARZ("yellow_wool", "chest[facing=south,type=single,waterlogged=false]", "", "crafting_table", "bricks");

    private static final int DECK = Harbour.DECK;
    private static final String BARREL = "barrel[facing=up,open=false]";
    private static final String LOG = "stripped_dark_oak_log[axis=y]";

    /** From the middle to the posts, and to the edges of the roof. */
    static final int WIDE = 3;

    static final int ROOF = 4;

    /** From the seller to the row of the counter and to the front edge of the roof. */
    static final int COUNTER = 2;

    static final int FRONT = 3;

    /**
     * Over the feet of the seller: where the words of the sign begin, a little over the highest part of the roof. The two at the
     * sides of the square hang higher, so that from the pier the one behind them is seen between them.
     */
    static double over(Isle.Role role) {
        return role == Isle.Role.RYBAK || role == Isle.Role.WEDKARZ ? 7.8 : 6.6;
    }

    private final String cloth;
    private final String[] goods;

    Booth(String cloth, String... goods) {
        this.cloth = cloth;
        this.goods = goods;
    }

    /** Around the place where the seller stands, who looks to the front: that is the south of side 0. */
    void build(Side side) {
        for (int x = -WIDE; x <= WIDE; x++) {
            boolean end = Math.abs(x) == WIDE;
            for (int z = -COUNTER; z <= COUNTER; z++) {
                side.set(x, DECK, z, Math.floorMod(x, 3) == 0 ? "dark_oak_planks" : "spruce_planks");
            }
            side.box(x, DECK + 1, -2, x, DECK + 5, -2, end ? LOG : "spruce_planks");
            if (!end) {
                side.set(
                        x,
                        DECK + 1,
                        COUNTER,
                        x == 0 ? Plan.slab("spruce", true) : Plan.stairs("spruce", "north", true, false));
            }
        }
        for (int x = -ROOF; x <= ROOF; x++) {
            String wool = Math.floorMod(x, 2) == 0 ? cloth : "white_wool";
            side.set(x, DECK + 5, -3, wool);
            side.box(x, DECK + 6, -2, x, DECK + 6, 0, wool);
            side.box(x, DECK + 5, 1, x, DECK + 5, FRONT, wool);
        }
        for (int end : new int[] {-1, 1}) {
            // The sail hangs on the wall behind: a post in front would stand before the name of the seller.
            side.set(end * WIDE, DECK + 4, -1, Plan.stairs("dark_oak", "north", true, false));
            side.set(end * WIDE, DECK + 5, -1, "stripped_dark_oak_log[axis=z]");
            side.set(end * WIDE, DECK + 5, 0, "stripped_dark_oak_log[axis=z]");
            side.set(end * WIDE, DECK + 1, COUNTER, BARREL);
            side.set(end * 2, DECK + 5, -1, Plan.lantern(true));
            String[] pile = end < 0 ? new String[] {goods[0], goods[1]} : new String[] {goods[2], goods[3]};
            side.set(end * WIDE, DECK + 1, -1, pile[0]);
            if (!pile[1].isEmpty()) {
                side.set(end * WIDE, DECK + 2, -1, pile[1]);
            }
        }
        side.set(-WIDE, DECK + 1, 0, BARREL);
        side.set(2, DECK + 2, -1, Plan.trapdoor("south", false, false));
        side.set(-2, DECK + 2, -1, Plan.trapdoor("south", false, false));
    }

    /** Planks over the water for a stall beside the pier, on piles. */
    static void platform(Side side) {
        for (int x = -ROOF; x <= ROOF; x++) {
            for (int z = -FRONT; z <= FRONT; z++) {
                boolean rim = Math.abs(x) == ROOF || z == -FRONT;
                side.set(
                        x,
                        DECK,
                        z,
                        rim ? "stripped_spruce_log[axis=" + (Math.abs(x) == ROOF ? "z" : "x") + "]" : "spruce_planks");
            }
        }
        for (int x : new int[] {-ROOF, 0, ROOF}) {
            side.pile(x, -FRONT, DECK - 1, "spruce_log[axis=y]");
        }
    }
}
