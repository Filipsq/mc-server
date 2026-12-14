package pl.mchosting.server.lowy;

import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Things standing in the zones of the tunnel so each looks like its biome: hills, huts, trees,
 * ponds, rocks and other structures. They stand along the side walls; the middle stays open for
 * shooting, with only low ponds and rocks.
 */
final class TunnelDecor {

    /** Where blocks go (the map plan). */
    interface Sink {
        void set(int x, int y, int z, String block);
    }

    /** Kinds of things a zone can have along its walls. */
    enum Feature {
        HILL,
        HUT,
        TREE,
        ROCK,
        PILLAR,
        MUSHROOM,
        FUNGUS,
        ICE_SPIKE,
        IGLOO
    }

    /** What a zone is built of and what stands in it. */
    record Style(
            String wood,
            String hutWall,
            String hutPost,
            String hutRoof,
            String hill,
            String rock,
            String water,
            int ponds,
            List<Feature> features) {}

    private static final int SIDE_SLOTS = 6;

    private final Sink sink;
    private final RandomGenerator random;
    private final int floor;

    TunnelDecor(Sink sink, RandomGenerator random) {
        this.sink = sink;
        this.random = random;
        this.floor = Layout.FIELD_Y;
    }

    static Style style(Zone zone) {
        return switch (zone) {
            case LAKA ->
                new Style(
                        "OAK",
                        "OAK_PLANKS",
                        "OAK_LOG",
                        "SPRUCE_PLANKS",
                        "GRASS_BLOCK",
                        "MOSSY_COBBLESTONE",
                        "WATER",
                        2,
                        List.of(Feature.TREE, Feature.HILL, Feature.HUT));
            case LAS ->
                new Style(
                        "BIRCH",
                        "SPRUCE_PLANKS",
                        "SPRUCE_LOG",
                        "DARK_OAK_PLANKS",
                        "GRASS_BLOCK",
                        "MOSSY_COBBLESTONE",
                        "WATER",
                        1,
                        List.of(Feature.TREE, Feature.TREE, Feature.HUT, Feature.HILL));
            case SAWANNA ->
                new Style(
                        "ACACIA",
                        "ACACIA_PLANKS",
                        "ACACIA_LOG",
                        "ACACIA_PLANKS",
                        "COARSE_DIRT",
                        "TERRACOTTA",
                        "WATER",
                        1,
                        List.of(Feature.TREE, Feature.HILL, Feature.HUT, Feature.ROCK));
            case PUSTYNIA ->
                new Style(
                        "OAK",
                        "SANDSTONE",
                        "CUT_SANDSTONE",
                        "SMOOTH_SANDSTONE",
                        "SAND",
                        "SANDSTONE",
                        "WATER",
                        1,
                        List.of(Feature.HILL, Feature.HUT, Feature.PILLAR, Feature.HILL));
            case DZUNGLA ->
                new Style(
                        "JUNGLE",
                        "BAMBOO_PLANKS",
                        "JUNGLE_LOG",
                        "JUNGLE_PLANKS",
                        "GRASS_BLOCK",
                        "MOSSY_COBBLESTONE",
                        "WATER",
                        4,
                        List.of(Feature.TREE, Feature.HUT, Feature.TREE, Feature.HILL));
            case BAGNO ->
                new Style(
                        "MANGROVE",
                        "SPRUCE_PLANKS",
                        "MANGROVE_LOG",
                        "MANGROVE_PLANKS",
                        "MUD",
                        "MOSSY_COBBLESTONE",
                        "WATER",
                        4,
                        List.of(Feature.TREE, Feature.HUT, Feature.TREE, Feature.ROCK));
            case GRZYBY ->
                new Style(
                        "OAK",
                        "MUSHROOM_STEM",
                        "MUSHROOM_STEM",
                        "RED_MUSHROOM_BLOCK",
                        "MYCELIUM",
                        "MOSSY_COBBLESTONE",
                        "WATER",
                        1,
                        List.of(Feature.MUSHROOM, Feature.HILL, Feature.MUSHROOM, Feature.HUT));
            case TAJGA ->
                new Style(
                        "SPRUCE",
                        "SPRUCE_PLANKS",
                        "STRIPPED_SPRUCE_LOG",
                        "DARK_OAK_PLANKS",
                        "PODZOL",
                        "MOSSY_COBBLESTONE",
                        "WATER",
                        1,
                        List.of(Feature.TREE, Feature.HUT, Feature.TREE, Feature.HILL));
            case SZCZYTY ->
                new Style(
                        "SPRUCE",
                        "COBBLESTONE",
                        "STONE_BRICKS",
                        "SPRUCE_PLANKS",
                        "STONE",
                        "ANDESITE",
                        "WATER",
                        0,
                        List.of(Feature.HILL, Feature.ROCK, Feature.HUT, Feature.HILL));
            case TUNDRA ->
                new Style(
                        "SPRUCE",
                        "SNOW_BLOCK",
                        "SNOW_BLOCK",
                        "SNOW_BLOCK",
                        "SNOW_BLOCK",
                        "PACKED_ICE",
                        "ICE",
                        2,
                        List.of(Feature.ICE_SPIKE, Feature.IGLOO, Feature.HILL, Feature.ICE_SPIKE));
            case JASKINIE ->
                new Style(
                        "OAK",
                        "COBBLED_DEEPSLATE",
                        "DEEPSLATE_BRICKS",
                        "COBBLED_DEEPSLATE",
                        "TUFF",
                        "DRIPSTONE_BLOCK",
                        "WATER",
                        2,
                        List.of(Feature.PILLAR, Feature.ROCK, Feature.HILL, Feature.PILLAR));
            case GLEBINY ->
                new Style(
                        "OAK",
                        "PRISMARINE_BRICKS",
                        "DARK_PRISMARINE",
                        "PRISMARINE",
                        "SAND",
                        "PRISMARINE",
                        "WATER",
                        6,
                        List.of(Feature.PILLAR, Feature.HUT, Feature.ROCK, Feature.PILLAR));
            case KARMAZYNOWY ->
                new Style(
                        "OAK",
                        "NETHER_BRICKS",
                        "CRIMSON_STEM",
                        "CRIMSON_PLANKS",
                        "CRIMSON_NYLIUM",
                        "NETHERRACK",
                        "WATER",
                        0,
                        List.of(Feature.FUNGUS, Feature.HUT, Feature.FUNGUS, Feature.HILL));
            case WYPACZONY ->
                new Style(
                        "OAK",
                        "NETHER_BRICKS",
                        "WARPED_STEM",
                        "WARPED_PLANKS",
                        "WARPED_NYLIUM",
                        "NETHERRACK",
                        "WATER",
                        0,
                        List.of(Feature.FUNGUS, Feature.FUNGUS, Feature.HUT, Feature.HILL));
            case DOLINA_DUSZ ->
                new Style(
                        "OAK",
                        "POLISHED_BLACKSTONE_BRICKS",
                        "POLISHED_BASALT",
                        "BLACKSTONE",
                        "SOUL_SOIL",
                        "BASALT",
                        "WATER",
                        0,
                        List.of(Feature.PILLAR, Feature.ROCK, Feature.HUT, Feature.PILLAR));
            case END ->
                new Style(
                        "OAK",
                        "PURPUR_BLOCK",
                        "PURPUR_PILLAR",
                        "PURPUR_BLOCK",
                        "END_STONE",
                        "OBSIDIAN",
                        "WATER",
                        0,
                        List.of(Feature.PILLAR, Feature.HUT, Feature.ROCK, Feature.PILLAR));
        };
    }

    /** Builds everything of one zone; called after its floor, walls and plants. */
    void decorate(Zone zone) {
        Style style = style(zone);
        int startZ = Layout.zoneStartZ(zone);
        int span = Layout.ZONE_DEPTH - 16;
        int slot = 0;
        for (int side : new int[] {-1, 1}) {
            ridge(zone, style, startZ, side);
            int landmark = side < 0 ? 2 : 4;
            for (int i = 0; i < SIDE_SLOTS; i++) {
                int z = startZ + 8 + i * span / SIDE_SLOTS + random.nextInt(6);
                int x = side * (16 + random.nextInt(5));
                if (i == landmark) {
                    landmark(zone, style, side * 19, z);
                    continue;
                }
                Feature feature = style.features()
                        .get((slot + (side > 0 ? 1 : 0)) % style.features().size());
                build(feature, style, x, z, side);
                slot++;
            }
        }
        for (int i = 0; i < style.ponds(); i++) {
            int x = -8 + random.nextInt(17);
            int z = startZ + 10 + random.nextInt(Layout.ZONE_DEPTH - 20);
            pond(x, z, 2 + random.nextInt(3), style);
        }
        if (zone == Zone.DZUNGLA) {
            jungle(startZ);
        }
    }

    /** The jungle: a thick forest of tall trees along both walls and bushes all over. */
    private void jungle(int startZ) {
        for (int i = 0; i < 18; i++) {
            int side = i % 2 == 0 ? -1 : 1;
            int x = side * (15 + random.nextInt(9));
            int z = startZ + 8 + random.nextInt(Layout.ZONE_DEPTH - 16);
            if (i % 3 == 0) {
                giantTree(x, z);
            } else {
                tree(x, z, "JUNGLE");
            }
        }
        for (int i = 0; i < 40; i++) {
            int x = -19 + random.nextInt(39);
            int z = startZ + 3 + random.nextInt(Layout.ZONE_DEPTH - 6);
            bush(x, z);
        }
    }

    /** A tall jungle tree with a trunk of two by two logs and a wide crown. */
    private void giantTree(int x, int z) {
        int height = 11 + random.nextInt(5);
        int y = floor + 1;
        for (int dy = 0; dy < height; dy++) {
            for (int dx = 0; dx <= 1; dx++) {
                for (int dz = 0; dz <= 1; dz++) {
                    put(x + dx, y + dy, z + dz, "JUNGLE_LOG");
                }
            }
        }
        int[] radii = {4, 4, 3, 2};
        for (int layer = 0; layer < radii.length; layer++) {
            int radius = radii[layer];
            int ly = y + height - 2 + layer;
            for (int dx = -radius; dx <= radius + 1; dx++) {
                for (int dz = -radius; dz <= radius + 1; dz++) {
                    double distance = Math.hypot(dx - 0.5, dz - 0.5);
                    boolean trunk = dx >= 0 && dx <= 1 && dz >= 0 && dz <= 1 && ly < y + height;
                    if (!trunk && distance <= radius + 0.5 - random.nextDouble() * 0.6) {
                        put(x + dx, ly, z + dz, "JUNGLE_LEAVES");
                    }
                }
            }
        }
    }

    /** A low jungle bush: a log with leaves around and over it. */
    private void bush(int x, int z) {
        put(x, floor + 1, z, "JUNGLE_LOG");
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && random.nextInt(4) != 0) {
                    put(x + dx, floor + 1, z + dz, "OAK_LEAVES");
                }
            }
        }
        put(x, floor + 2, z, "JUNGLE_LEAVES");
    }

    private void build(Feature feature, Style style, int x, int z, int side) {
        switch (feature) {
            case HILL -> hill(x, z, 4 + random.nextInt(3), 2 + random.nextInt(3), style);
            case HUT -> hut(x, z, side, style);
            case TREE -> tree(x, z, style.wood());
            case ROCK -> rock(x, z, 1 + random.nextInt(2), style.rock());
            case PILLAR -> pillar(x, z, 5 + random.nextInt(7), style.hutPost(), style.rock());
            case MUSHROOM -> mushroom(x, z, random.nextBoolean() ? "RED_MUSHROOM_BLOCK" : "BROWN_MUSHROOM_BLOCK");
            case FUNGUS ->
                fungus(
                        x,
                        z,
                        style.hutPost(),
                        style.hutRoof().startsWith("CRIMSON") ? "NETHER_WART_BLOCK" : "WARPED_WART_BLOCK");
            case ICE_SPIKE -> spike(x, z, 6 + random.nextInt(6));
            case IGLOO -> igloo(x, z, side);
        }
    }

    /** A round grassy mound, highest in the middle. */
    private void hill(int cx, int cz, int radius, int height, Style style) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                int top = (int) Math.round(height * (1 - distance / (radius + 0.5)));
                for (int dy = 1; dy <= top; dy++) {
                    String block =
                            dy == top ? style.hill() : style.hill().equals("GRASS_BLOCK") ? "DIRT" : style.hill();
                    put(cx + dx, floor + dy, cz + dz, block);
                }
            }
        }
    }

    /** A small hut with posts in the corners, a door to the middle of the tunnel and a stepped roof. */
    private void hut(int cx, int cz, int side, Style style) {
        int wallHeight = 3;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                boolean wall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                // The door faces the middle of the tunnel (x = 0).
                boolean door = dz == 0 && dx == -2 * side;
                for (int dy = 1; dy <= wallHeight; dy++) {
                    String block;
                    if (corner) {
                        block = style.hutPost();
                    } else if (wall && !(door && dy <= 2) && !(dy == 2 && (dx == 0 || dz == 0))) {
                        block = style.hutWall();
                    } else {
                        block = "AIR";
                    }
                    put(cx + dx, floor + dy, cz + dz, block);
                }
            }
        }
        // Roof: two shrinking layers and a ridge.
        for (int layer = 0; layer < 3; layer++) {
            int reach = 3 - layer;
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    if (layer == 2 && Math.abs(dz) > 0) {
                        continue;
                    }
                    put(cx + dx, floor + wallHeight + 1 + layer, cz + dz, style.hutRoof());
                }
            }
        }
    }

    private void tree(int x, int z, String wood) {
        int height = 5 + random.nextInt(3);
        int y = floor + 1;
        for (int dy = 0; dy < height; dy++) {
            put(x, y + dy, z, wood + "_LOG");
        }
        String leaves = wood + "_LEAVES";
        for (int dy = height - 3; dy <= height + 1; dy++) {
            int radius = dy >= height ? 1 : dy == height - 3 ? 2 : 3;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    boolean corner = Math.abs(dx) == radius && Math.abs(dz) == radius;
                    boolean trunk = dx == 0 && dz == 0 && dy < height;
                    if (!trunk && !(corner && (radius == 1 || random.nextBoolean()))) {
                        put(x + dx, y + dy, z + dz, leaves);
                    }
                }
            }
        }
    }

    private void rock(int cx, int cz, int radius, String block) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = 1; dy <= radius + 1; dy++) {
                    double distance = Math.sqrt(dx * dx + dz * dz + (dy - 1) * (dy - 1));
                    if (distance <= radius + 0.3) {
                        put(cx + dx, floor + dy, cz + dz, block);
                    }
                }
            }
        }
    }

    /** A column, plus-shaped, with a broken top. */
    private void pillar(int cx, int cz, int height, String block, String base) {
        for (int dy = 1; dy <= height; dy++) {
            put(cx, floor + dy, cz, block);
            if (dy <= 2) {
                put(cx + 1, floor + dy, cz, base);
                put(cx - 1, floor + dy, cz, base);
                put(cx, floor + dy, cz + 1, base);
                put(cx, floor + dy, cz - 1, base);
            }
        }
        if (random.nextBoolean()) {
            put(cx + 1, floor + height, cz, block);
        }
    }

    private void mushroom(int cx, int cz, String cap) {
        int height = 5 + random.nextInt(3);
        for (int dy = 1; dy <= height; dy++) {
            put(cx, floor + dy, cz, "MUSHROOM_STEM");
        }
        int radius = 3;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (Math.abs(dx) == radius && Math.abs(dz) == radius) {
                    continue;
                }
                put(cx + dx, floor + height + 1, cz + dz, cap);
                boolean rim = Math.abs(dx) == radius || Math.abs(dz) == radius;
                if (rim && cap.startsWith("RED")) {
                    put(cx + dx, floor + height, cz + dz, cap);
                }
            }
        }
    }

    /** A huge nether fungus: a stem and a round cap of wart. */
    private void fungus(int cx, int cz, String stem, String wart) {
        int height = 6 + random.nextInt(4);
        for (int dy = 1; dy <= height; dy++) {
            put(cx, floor + dy, cz, stem);
        }
        for (int dy = -1; dy <= 1; dy++) {
            int radius = dy == 1 ? 1 : 2;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (!(dx == 0 && dz == 0 && dy < 1)) {
                        put(cx + dx, floor + height + 1 + dy, cz + dz, wart);
                    }
                }
            }
        }
    }

    /** A sharp cone of packed ice. */
    private void spike(int cx, int cz, int height) {
        for (int dy = 1; dy <= height; dy++) {
            int radius = dy <= height / 3 ? 1 : 0;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= radius) {
                        put(cx + dx, floor + dy, cz + dz, "PACKED_ICE");
                    }
                }
            }
        }
    }

    /** A snow dome with a door to the middle of the tunnel. */
    private void igloo(int cx, int cz, int side) {
        int radius = 3;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = 1; dy <= radius; dy++) {
                    double distance = Math.sqrt(dx * dx + dz * dz + (dy - 1) * (dy - 1));
                    boolean shell = distance <= radius + 0.4 && distance > radius - 0.7;
                    boolean door = dz == 0 && dx * side < 0 && dy <= 2;
                    if (distance <= radius + 0.4) {
                        put(cx + dx, floor + dy, cz + dz, shell && !door ? "SNOW_BLOCK" : "AIR");
                    }
                }
            }
        }
    }

    /** A round, shallow pond in the floor: animals wade through it and never sink. */
    private void pond(int cx, int cz, int radius, Style style) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance > radius + 0.3) {
                    continue;
                }
                int x = cx + dx;
                int z = cz + dz;
                put(x, floor + 1, z, "AIR");
                put(x, floor, z, style.water());
                put(x, floor - 1, z, style.hill());
            }
        }
    }

    private void landmark(Zone zone, Style style, int x, int z) {
        switch (zone) {
            case PUSTYNIA, DZUNGLA, BAGNO -> {
                String block = zone == Zone.PUSTYNIA ? "CUT_SANDSTONE" : "MOSSY_STONE_BRICKS";
                for (int r = 6; r >= 0; r--) {
                    for (int dx = -r; dx <= r; dx++) {
                        for (int dz = -r; dz <= r; dz++) {
                            put(x + dx, floor + 7 - r, z + dz, block);
                        }
                    }
                }
                put(x, floor + 8, z, "GOLD_BLOCK");
            }
            case LAKA, LAS, SAWANNA, TAJGA -> {
                for (int dx : new int[] {-2, 2})
                    for (int dz : new int[] {-2, 2}) {
                        for (int h = 1; h <= 11; h++) put(x + dx, floor + h, z + dz, style.hutPost());
                    }
                for (int dx = -3; dx <= 3; dx++)
                    for (int dz = -3; dz <= 3; dz++) {
                        put(x + dx, floor + 7, z + dz, style.hutWall());
                        put(x + dx, floor + 14 - Math.max(Math.abs(dx), Math.abs(dz)), z + dz, style.hutRoof());
                        if (Math.max(Math.abs(dx), Math.abs(dz)) == 3)
                            put(x + dx, floor + 8, z + dz, style.wood() + "_FENCE");
                    }
                put(x, floor + 11, z, "SHROOMLIGHT");
            }
            case SZCZYTY, TUNDRA, JASKINIE, GLEBINY -> {
                String crystal = zone == Zone.SZCZYTY || zone == Zone.TUNDRA ? "PACKED_ICE" : "AMETHYST_BLOCK";
                for (int k = -1; k <= 1; k++)
                    for (int h = 1; h <= 16 - 6 * Math.abs(k); h++) {
                        int r = (16 - 6 * Math.abs(k) - h) / 6;
                        for (int dx = -r; dx <= r; dx++)
                            for (int dz = -r; dz <= r; dz++)
                                put(x + dx, floor + h, z + dz + k * (3 + h / 4), h % 6 == 0 ? "SEA_LANTERN" : crystal);
                    }
            }
            case GRZYBY, KARMAZYNOWY, WYPACZONY, DOLINA_DUSZ, END -> {
                for (int r = 0; r <= 5; r++)
                    for (int dx = -r; dx <= r; dx++)
                        for (int dz = -r; dz <= r; dz++) {
                            if (dx * dx + dz * dz <= r * r)
                                put(x + dx, floor + 10 + r, z + dz, r == 5 ? style.hill() : style.rock());
                        }
                put(x, floor + 9, z, "SHROOMLIGHT");
                for (int h = 16; h <= 20; h++) put(x, floor + h, z, style.hutPost());
                for (int dx = -3; dx <= 3; dx++)
                    for (int dz = -3; dz <= 3; dz++) {
                        if (dx * dx + dz * dz <= 10)
                            put(
                                    x + dx,
                                    floor + 21 - (Math.abs(dx) + Math.abs(dz)) / 3,
                                    z + dz,
                                    zone == Zone.END ? "PURPUR_BLOCK" : style.hutRoof());
                    }
            }
        }
    }

    private void ridge(Zone zone, Style style, int start, int side) {
        String accent = switch (zone) {
            case LAKA, LAS, DZUNGLA, BAGNO -> "LIGHT_BLUE_STAINED_GLASS";
            case PUSTYNIA, SAWANNA -> "CUT_SANDSTONE";
            case TAJGA, SZCZYTY, TUNDRA -> "BLUE_ICE";
            case GRZYBY -> "RED_MUSHROOM_BLOCK";
            case JASKINIE, END -> "AMETHYST_BLOCK";
            case GLEBINY, WYPACZONY, DOLINA_DUSZ -> "CYAN_STAINED_GLASS";
            case KARMAZYNOWY -> "ORANGE_STAINED_GLASS";
        };
        for (int i = Layout.GATE_DEPTH; i < Layout.ZONE_DEPTH; i++) {
            double wave = Math.sin(i * .22 + side * 2 + zone.ordinal());
            int peak = (int) (15 + 6 * wave + 3 * Math.sin(i * .48));
            int channel = Math.abs(i - (side < 0 ? 31 : 57));
            for (int d = 0; d < 6; d++) {
                int height = Math.max(1, peak - d * 3);
                int x = side * (Layout.FIELD_MAX_X - d);
                for (int h = 1; h <= height; h++) {
                    put(x, floor + h, start + i, h == height ? style.hill() : style.rock());
                }
                if (channel <= 1) {
                    for (int h = height + 1; h <= peak + 1 - (d - 1) * 3; h++) {
                        put(x, floor + h, start + i, h == height + 1 && channel == 0 ? "SEA_LANTERN" : accent);
                    }
                }
            }
        }
    }

    private void put(int x, int y, int z, String block) {
        if (x < Layout.FIELD_MIN_X || x > Layout.FIELD_MAX_X || y >= Layout.TUNNEL_TOP_Y - 1) {
            return;
        }
        sink.set(x, y, z, block);
    }
}
