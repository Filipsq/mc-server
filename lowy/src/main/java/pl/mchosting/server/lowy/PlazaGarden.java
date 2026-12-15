package pl.mchosting.server.lowy;

/** Mirrored quarter-circle gardens and the forested ridge behind the market. */
final class PlazaGarden {
    private static final int Y = Layout.STAND_Y;
    private static final String[] FLOWERS = {"POPPY", "OXEYE_DAISY", "CORNFLOWER", "PINK_TULIP"};

    private PlazaGarden() {}

    static boolean covers(int x, int z) {
        return Math.abs(x) <= Layout.terrainMaxX()
                && z >= Layout.terrainMinZ()
                && (z < -52 || (Math.abs(x) > 44 && z < -31) || (Math.abs(x) > 65 && z <= Layout.PLATFORM_MAX_Z));
    }

    static void build(Stalls.Setter out) {
        for (int x = Layout.terrainMinX(); x <= Layout.terrainMaxX(); x++) {
            for (int z = Layout.terrainMinZ(); z <= Layout.PLATFORM_MAX_Z; z++) {
                if (covers(x, z)) column(out, x, z);
            }
        }
        for (int side : new int[] {-1, 1}) {
            for (int x = 5; x <= 80; x += 8) {
                int z = -69 + x % 4;
                tree(out, side * x, height(x, z), z, false);
            }
            for (int z = -57; z <= 2; z += 8) {
                tree(out, side * 76, height(76, z), z, false);
            }
            tree(out, side * 60, height(60, -48), -48, true);
            tree(out, side * 49, height(49, -55), -55, true);
            for (int i = 0; i <= 4; i++) {
                double angle = i * Math.PI / 8;
                int x = 44 + (int) Math.round(21 * Math.cos(angle));
                int z = -31 - (int) Math.round(21 * Math.sin(angle));
                out.set(side * x, Y + 1, z, "CHISELED_STONE_BRICKS");
                out.set(side * x, Y + 2, z, "LANTERN");
            }
        }
    }

    private static int height(int a, int z) {
        int depth = Math.max(a - 66, -z - 53);
        if (depth <= 0) return 0;
        double ridge = 12 + 3 * Math.cos(a * 0.21) + 2 * Math.sin(z * 0.42);
        return (int) Math.round(Math.min(1, depth / 13.0) * ridge);
    }

    private static void column(Stalls.Setter out, int x, int z) {
        int a = Math.abs(x);
        int noise = Math.floorMod(331 * a + 571 * z + 17 * a * z, 101);
        int h = height(a, z);
        boolean rock = h > 2 && noise < 52;
        for (int dy = -2; dy < h; dy++) {
            out.set(x, Y + dy, z, dy < 0 || noise < 35 ? "STONE" : "ANDESITE");
        }
        out.set(x, Y + h, z, rock ? "MOSSY_COBBLESTONE" : "GRASS_BLOCK");
        double r = Math.hypot(a - 44, z + 31);
        if (z < -31 && a > 44 && r >= 20.25 && r < 21.75) {
            out.set(x, Y, z, "STONE_BRICKS");
            out.set(x, Y + 1, z, "STONE_BRICK_WALL");
            return;
        }
        boolean pond = Math.hypot(a - 53, (z + 38) * 1.25) < 6;
        int dx = Math.abs(a - 22);
        boolean lake = dx * dx + (z + 57) * (z + 57) <= 23 && z >= -60;
        if (pond || lake) {
            out.set(x, Y - 1, z, noise < 10 ? "SEA_LANTERN" : "PRISMARINE");
            out.set(x, Y, z, "WATER");
            for (int dy = 1; dy <= h; dy++) out.set(x, Y + dy, z, "AIR");
            if (noise < 9 && dx > 2) out.set(x, Y + 1, z, "LILY_PAD");
            return;
        }
        // Glazed waterfall face keeps fluid updates confined to the pools.
        if (dx <= 4 && z <= -61 && z >= -65) {
            int top = dx <= 2 ? 13 : 14;
            for (int dy = 1; dy <= top; dy++) {
                String block = dx > 2
                        ? "MOSSY_COBBLESTONE"
                        : z == -61
                                ? "LIGHT_BLUE_STAINED_GLASS"
                                : z == -62 ? "WATER" : dx == 0 ? "LIGHT_BLUE_CONCRETE" : "CYAN_CONCRETE";
                out.set(x, Y + dy, z, block);
            }
            return;
        }
        if (!rock && noise < 18) out.set(x, Y + h + 1, z, FLOWERS[noise % FLOWERS.length]);
        else if (!rock && noise < 38) out.set(x, Y + h + 1, z, "SHORT_GRASS");
    }

    // Leave the aisles alongside the last pens and both ends of the market path free.
    static void wings(Stalls.Setter out) {
        for (int side : new int[] {-1, 1}) {
            for (int i = -8; i <= 8; i++)
                for (int j = -9; j <= 9; j++) {
                    int x = side * (54 + i), z = -18 + j;
                    int r = i * i + j * j;
                    if (r > 64) continue;
                    if (r >= 49) {
                        out.set(x, Y, z, "TUFF_BRICKS");
                        out.set(x, Y + 1, z, "STONE_BRICK_SLAB");
                    } else if (r > 12 && r < 36) {
                        out.set(x, Y - 1, z, "PRISMARINE");
                        out.set(x, Y, z, "WATER");
                        if ((i * 7 + j) % 11 == 0) out.set(x, Y + 1, z, "LILY_PAD");
                    } else {
                        out.set(x, Y, z, "MOSS_BLOCK");
                        if (r > 35)
                            out.set(x, Y + 1, z, (i + j) % 3 == 0 ? "FLOWERING_AZALEA" : FLOWERS[Math.abs(i + j) % 4]);
                    }
                }
            for (int j : new int[] {-6, 6})
                for (int i : new int[] {-5, 5}) {
                    int x = side * (54 + i), z = -18 + j;
                    out.set(x, Y + 1, z, "STONE_BRICKS");
                    out.set(x, Y + 2, z, "OAK_FENCE");
                    out.set(x, Y + 3, z, "LANTERN");
                }
            mascot(out, side);
        }
    }

    // Both animals face the centre aisle. Local u is across the face and v points inwards.
    private static void mascot(Stalls.Setter out, int side) {
        Stalls.Setter a = (u, h, v, block) -> out.set(side * (54 - v), Y + h, -18 + u, block);
        boolean fox = side < 0;
        String fur = fox ? "ORANGE_CONCRETE" : "WHITE_CONCRETE";
        for (int u = -2; u <= 2; u++)
            for (int v = -2; v <= 2; v++) {
                a.set(u, 1, v, Math.abs(u) + Math.abs(v) == 4 ? "OCHRE_FROGLIGHT" : "MOSSY_STONE_BRICKS");
                for (int h = 2; h <= 4; h++) a.set(u, h, v, v == 2 && Math.abs(u) <= 1 ? "WHITE_CONCRETE" : fur);
            }
        for (int u = -3; u <= 3; u++)
            for (int v = -2; v <= 2; v++)
                for (int h = 5; h <= 9; h++) a.set(u, h, v, h <= 6 && fox ? "WHITE_CONCRETE" : fur);
        for (int sign : new int[] {-1, 1}) {
            for (int h = 10; h <= (fox ? 11 : 13); h++)
                for (int v = -1; v <= 0; v++) {
                    a.set(sign * 2, h, v, v == 0 ? "PINK_TERRACOTTA" : fur);
                    a.set(sign * 3, h, v, fox ? "BLACK_CONCRETE" : fur);
                }
            a.set(sign * 2, 7, 2, "BLACK_CONCRETE");
            a.set(sign * 2, 6, 2, "PINK_TERRACOTTA");
            a.set(sign, 2, 3, "WHITE_CONCRETE");
        }
        for (int u = -1; u <= 1; u++) a.set(u, 6, 3, "WHITE_CONCRETE");
        a.set(0, 6, 4, fox ? "BLACK_CONCRETE" : "PINK_CONCRETE");
    }

    private static void tree(Stalls.Setter out, int x, int h, int z, boolean cherry) {
        int top = cherry ? 5 : 8;
        for (int dy = 3; dy <= top + 1; dy++) {
            int radius = cherry ? (dy == top + 1 ? 1 : 3) : (top + 1 - dy) / 2;
            for (int i = -radius; i <= radius; i++) {
                for (int j = -radius; j <= radius; j++) {
                    if (i * i + j * j <= radius * radius + 1) {
                        out.set(x + i, Y + h + dy, z + j, cherry ? "CHERRY_LEAVES" : "SPRUCE_LEAVES");
                    }
                }
            }
        }
        for (int dy = 1; dy <= top; dy++) out.set(x, Y + h + dy, z, cherry ? "CHERRY_LOG" : "SPRUCE_LOG");
    }
}
