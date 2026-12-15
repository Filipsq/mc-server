package pl.mchosting.server.lowy;

/** Five stalls aligned with the pens. The counters face south, towards the players. */
final class Stalls {
    static final int COUNT = Layout.PLOT_COUNT;
    static final int BANK = 4;
    static final int WIDTH = 15;
    static final int BACK_Z = -47;
    static final int COUNTER_Z = BACK_Z + 7;
    private static final int AWNING_FRONT_Z = COUNTER_Z + 2;

    private static final int FLOOR_Y = Layout.STAND_Y;
    private static final int ROOF_Y = FLOOR_Y + 13;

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
        return new Point(minX(stall) + WIDTH / 2.0, FLOOR_Y + 1, COUNTER_Z - 0.5);
    }

    /** Where the trade's sign floats above the roof. */
    static Point sign(int stall) {
        return new Point(minX(stall) + WIDTH / 2.0, ROOF_Y + 2.6, (BACK_Z + AWNING_FRONT_Z + 1) / 2.0);
    }

    /** Where the stall's name hangs, on the front of the awning. */
    static Point name(int stall) {
        return new Point(minX(stall) + WIDTH / 2.0, FLOOR_Y + 4.1, AWNING_FRONT_Z + 3.25);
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
                        "WHITE_WOOL",
                        "CARTOGRAPHY_TABLE",
                        new String[] {"LECTERN", "GLASS", "TINTED_GLASS"});
            // The armourer of targets: orange awning, targets and hay.
            case 2 ->
                new Style(
                        "SPRUCE_PLANKS",
                        "STRIPPED_SPRUCE_LOG",
                        "ORANGE_WOOL",
                        "WHITE_WOOL",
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
        int center = minX(stall) + WIDTH / 2;
        for (int dx = -WIDTH / 2; dx <= WIDTH / 2; dx++) {
            int x = center + dx;
            int distance = Math.abs(dx);
            int roof = ROOF_Y - distance;
            for (int z = BACK_Z; z <= COUNTER_Z + 1; z++) {
                if (distance <= 6 && z <= COUNTER_Z) {
                    setter.set(x, FLOOR_Y, z, style.wood());
                    if (distance == 6) {
                        for (int h = 1; h <= 6; h++) {
                            boolean window = h >= 2 && h <= 3 && z >= BACK_Z + 2 && z <= BACK_Z + 5;
                            setter.set(x, FLOOR_Y + h, z, window ? "GLASS" : style.post());
                        }
                    }
                }
                boolean trim = z == BACK_Z || z == COUNTER_Z + 1 || distance == 7;
                setter.set(x, roof, z, trim ? "DARK_OAK_PLANKS" : "SPRUCE_PLANKS");
                if (distance < 7) setter.set(x, roof - 1, z, "SPRUCE_PLANKS");
            }
            if (distance > 6) continue;
            for (int h = 1; FLOOR_Y + h < roof; h++) {
                boolean beam = distance == 6 || distance == 3 || h == 5;
                setter.set(x, FLOOR_Y + h, BACK_Z, beam ? style.post() : style.wood());
                if (h >= 5 || distance >= 5) {
                    boolean window = h >= 7 && h <= 8 && distance <= 2 && dx != 0;
                    String facade = beam || dx == 0 ? "SPRUCE_LOG" : style.wood();
                    setter.set(x, FLOOR_Y + h, COUNTER_Z, window ? "YELLOW_STAINED_GLASS" : facade);
                }
            }
            if (distance <= 4) {
                setter.set(x, FLOOR_Y + 1, COUNTER_Z, dx == 0 ? style.counter() : "SPRUCE_PLANKS");
                String stripe = distance % 2 == 0 ? style.stripeA() : style.stripeB();
                setter.set(x, FLOOR_Y + 5, COUNTER_Z + 1, stripe);
                setter.set(x, FLOOR_Y + 4, AWNING_FRONT_Z, stripe);
                setter.set(x, FLOOR_Y + 3, BACK_Z + 1, "BOOKSHELF");
            }
            if (distance <= 2) {
                setter.set(x, FLOOR_Y + 6, COUNTER_Z + 1, "FLOWERING_AZALEA_LEAVES");
                setter.set(x, FLOOR_Y + 7, COUNTER_Z - 1, "SHROOMLIGHT");
            }
        }
        for (int side : new int[] {-1, 1}) {
            int pillar = center + side * 5;
            setter.set(pillar, FLOOR_Y + 1, COUNTER_Z + 1, "BARREL");
            setter.set(pillar, FLOOR_Y + 2, COUNTER_Z + 1, "LANTERN");
            setter.set(pillar + side, FLOOR_Y + 1, COUNTER_Z + 1, "FLOWERING_AZALEA_LEAVES");
            setter.set(center + side * 3, FLOOR_Y + 2, COUNTER_Z, style.goods()[side < 0 ? 0 : 1]);
            setter.set(center + side * 2, FLOOR_Y + 1, COUNTER_Z - 2, "BARREL");
            setter.set(center + side * 2, FLOOR_Y + 2, COUNTER_Z - 2, style.goods()[2]);
            setter.set(center + side * 3, FLOOR_Y + 6, COUNTER_Z + 1, "LANTERN");
        }
        int chimney = center + 4;
        for (int y = ROOF_Y - 4; y <= ROOF_Y - 1; y++) {
            setter.set(chimney, y, BACK_Z + 2, "BRICKS");
        }
        setter.set(chimney, ROOF_Y, BACK_Z + 2, "STONE_BRICK_SLAB");
    }
}
