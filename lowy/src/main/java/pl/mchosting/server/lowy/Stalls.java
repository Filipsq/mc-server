package pl.mchosting.server.lowy;

/** Five stalls aligned with the pens. The counters face south, towards the players. */
final class Stalls {
    static final int COUNT = Layout.PLOT_COUNT;
    static final int BANK = 4;
    static final int WIDTH = 5;
    static final int BACK_Z = -43;
    static final int COUNTER_Z = BACK_Z + 3;
    private static final int AWNING_FRONT_Z = COUNTER_Z + 1;

    private static final int FLOOR_Y = Layout.STAND_Y;
    private static final int ROOF_Y = FLOOR_Y + 4;

    /** Puts one block of the map. */
    interface Setter {
        void set(int x, int y, int z, String block);
    }

    /** What one stall is made of: wood, awning stripes, counter and the goods on it. */
    record Style(String wood, String post, String stripeA, String stripeB, String counter, String[] goods) {}

    private Stalls() {}

    static int minX(int stall) {
        return Layout.plot(stall).minX() + (Plot.WIDTH - WIDTH) / 2;
    }

    /** Where the shopkeeper of a stall stands. */
    static Point keeper(int stall) {
        return new Point(minX(stall) + WIDTH / 2.0, FLOOR_Y + 1, BACK_Z + 1.5);
    }

    /** Where the trade's sign floats above the roof. */
    static Point sign(int stall) {
        return new Point(minX(stall) + WIDTH / 2.0, ROOF_Y + 2.6, (BACK_Z + AWNING_FRONT_Z + 1) / 2.0);
    }

    /** Where the stall's name hangs, on the front of the awning. */
    static Point name(int stall) {
        return new Point(minX(stall) + WIDTH / 2.0, ROOF_Y + 1.1, AWNING_FRONT_Z + 1.4);
    }

    static Style style(int stall) {
        return switch (stall) {
            // The gunsmith: dark wood, red awning, anvil and smithing table.
            case 0 ->
                new Style(
                        "DARK_OAK_PLANKS",
                        "STRIPPED_DARK_OAK_LOG",
                        "RED_WOOL",
                        "WHITE_WOOL",
                        "SMITHING_TABLE",
                        new String[] {"ANVIL", "GRINDSTONE", "BLAST_FURNACE"});
            // The optician: blue awning, maps and glass.
            case 1 ->
                new Style(
                        "BIRCH_PLANKS",
                        "STRIPPED_BIRCH_LOG",
                        "BLUE_WOOL",
                        "LIGHT_BLUE_WOOL",
                        "CARTOGRAPHY_TABLE",
                        new String[] {"LECTERN", "GLASS", "TINTED_GLASS"});
            // The armourer of targets: orange awning, targets and hay.
            case 2 ->
                new Style(
                        "SPRUCE_PLANKS",
                        "STRIPPED_SPRUCE_LOG",
                        "ORANGE_WOOL",
                        "YELLOW_WOOL",
                        "FLETCHING_TABLE",
                        new String[] {"TARGET", "HAY_BLOCK", "TARGET"});
            // The banker: cherry wood, yellow awning, gold and barrels.
            case BANK ->
                new Style(
                        "CHERRY_PLANKS",
                        "STRIPPED_CHERRY_LOG",
                        "YELLOW_WOOL",
                        "WHITE_WOOL",
                        "CHISELED_BOOKSHELF",
                        new String[] {"GOLD_BLOCK", "BARREL", "GOLD_BLOCK"});
            // The breeder: green awning, hay, a loom and a composter.
            default ->
                new Style("OAK_PLANKS", "STRIPPED_OAK_LOG", "LIME_WOOL", "WHITE_WOOL", "LOOM", new String[] {
                    "HAY_BLOCK", "COMPOSTER", "HAY_BLOCK"
                });
        };
    }

    /** Builds all stalls. */
    static void build(Setter setter) {
        for (int stall = 0; stall < COUNT; stall++) {
            build(setter, stall);
        }
    }

    static void build(Setter setter, int stall) {
        Style style = style(stall);
        int minX = minX(stall);
        int maxX = minX + WIDTH - 1;
        for (int x = minX; x <= maxX; x++) {
            boolean side = x == minX || x == maxX;
            for (int z = BACK_Z; z <= COUNTER_Z; z++) {
                // A wooden floor inside the stall.
                setter.set(x, FLOOR_Y, z, style.wood());
            }
            for (int y = FLOOR_Y + 1; y < ROOF_Y; y++) {
                // Back wall, with the posts at its ends.
                setter.set(x, y, BACK_Z, side ? style.post() : style.wood());
                // Posts at the front corners hold the awning.
                if (side) {
                    setter.set(x, y, COUNTER_Z, style.post());
                }
            }
            if (!side) {
                // The counter, with the trade's work table in the middle.
                setter.set(x, FLOOR_Y + 1, COUNTER_Z, x == minX + WIDTH / 2 ? style.counter() : style.wood());
            }
            // A striped awning: stripes run from the back to the front.
            String stripe = (x - minX) % 2 == 0 ? style.stripeA() : style.stripeB();
            for (int z = BACK_Z; z <= AWNING_FRONT_Z; z++) {
                setter.set(x, ROOF_Y, z, stripe);
            }
        }
        // Goods along the back wall, on both sides of the shopkeeper.
        String[] goods = style.goods();
        setter.set(minX + 1, FLOOR_Y + 1, BACK_Z + 1, goods[0]);
        setter.set(maxX - 1, FLOOR_Y + 1, BACK_Z + 1, goods[1]);
        setter.set(minX + 1, FLOOR_Y + 2, BACK_Z + 1, goods[2]);
        setter.set(maxX - 1, FLOOR_Y + 2, BACK_Z + 1, "LANTERN");
    }
}
