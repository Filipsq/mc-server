package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

/**
 * Every block of the map, as Minecraft material names. Built from {@link Layout} with a fixed
 * seed, so building it again gives the same map.
 */
final class MapPlan {

    static final long SEED = 20261203L;

    record Placement(int x, int y, int z, String block) {}

    private final List<Placement> placements = new ArrayList<>();
    private final RandomGenerator random;

    private MapPlan(long seed) {
        this.random = RandomGeneratorFactory.of("L64X128MixRandom").create(seed);
    }

    static List<Placement> blocks() {
        MapPlan plan = new MapPlan(SEED);
        plan.terrain();
        plan.placements.removeIf(p -> PlazaGarden.covers(p.x(), p.z()));
        plan.square();
        plan.fields();
        // Last, so the rooms of the machines cut through the walls and whatever stands before them.
        plan.placements.addAll(Machine.blocks());
        return List.copyOf(plan.placements);
    }

    /** Rebuild only the public plaza in old copies, never the fields or player profiles. */
    static List<Placement> upgradedSquare() {
        MapPlan plan = new MapPlan(SEED);
        plan.square();
        return List.copyOf(plan.placements);
    }

    private void square() {
        platform();
        PlazaGarden.build(this::set);
        plots();
        Stalls.build(this::set);
        PlazaDecor.build(this::set);
        frontWall();
        placements.addAll(standWall());
        // Last block marks a complete migration, below the centre of the plaza.
        set(0, Layout.STAND_Y - 1, -3, "LIME_GLAZED_TERRACOTTA");
    }

    private void set(int x, int y, int z, String block) {
        placements.add(new Placement(x, y, z, block));
    }

    static List<Placement> standWall() {
        List<Placement> wall = new ArrayList<>();
        for (int x = Layout.FIELD_MIN_X; x <= Layout.FIELD_MAX_X; x++) {
            for (int y = Layout.FIELD_Y + 1; y < Layout.STAND_Y; y++) {
                int h = y - Layout.FIELD_Y;
                boolean rim = h == 1 || y == Layout.STAND_Y - 1;
                String block = rim ? "POLISHED_BLACKSTONE_BRICKS" : "DEEPSLATE_TILES";
                if (Math.abs(x) % 8 == 4) {
                    block = rim ? "CHISELED_POLISHED_BLACKSTONE" : h == 3 ? "VERDANT_FROGLIGHT" : "POLISHED_TUFF";
                } else if (h == 3 && x % 4 == 0) {
                    block = "CHISELED_TUFF_BRICKS";
                }
                wall.add(new Placement(x, y, Layout.PLATFORM_MAX_Z, block));
            }
        }
        return wall;
    }

    private void platform() {
        int y = Layout.STAND_Y;
        for (int x = Layout.PLATFORM_MIN_X; x <= Layout.PLATFORM_MAX_X; x++) {
            for (int z = Layout.PLATFORM_MIN_Z; z <= Layout.PLATFORM_MAX_Z; z++) {
                String block;
                if (z >= Layout.STAND_MIN_Z) {
                    if (Layout.onBoard(x + 0.5, z)) {
                        block = x % 4 == 0 ? "VERDANT_FROGLIGHT" : "LIME_CONCRETE";
                    } else if (z == Layout.PLATFORM_MAX_Z - 1 && x >= Layout.FIELD_MIN_X && x <= Layout.FIELD_MAX_X) {
                        block = "POLISHED_BLACKSTONE";
                    } else {
                        block = z == Layout.PLATFORM_MAX_Z ? "STRIPPED_SPRUCE_LOG" : "SPRUCE_PLANKS";
                    }
                } else if (z < Layout.PATH_MIN_Z) {
                    int dx = Math.abs(x);
                    boolean market = z >= Stalls.BACK_Z && dx <= 42;
                    boolean lane = dx == 8 || dx == 9 || dx == 25 || dx == 26 || dx == 42 || dx == 43;
                    block = market ? (lane ? "TUFF_BRICKS" : marketTile(dx, z)) : "GRASS_BLOCK";
                } else if (z >= Layout.PATH_MIN_Z && z <= Layout.PATH_MAX_Z) {
                    block = "STONE_BRICKS";
                } else {
                    block = (Math.abs(x) + z) % 7 == 0 ? "ANDESITE" : "POLISHED_ANDESITE";
                }
                set(x, y, z, block);
            }
        }
        // A low wall on the back and the sides (too high to jump over); the front is open for shooting.
        for (int x = Layout.PLATFORM_MIN_X - 1; x <= Layout.PLATFORM_MAX_X + 1; x++) {
            if (Math.abs(x) <= 44) edge(x, Layout.PLATFORM_MIN_Z - 1);
        }
        for (int z = -31; z <= Layout.PLATFORM_MAX_Z; z++) {
            edge(Layout.PLATFORM_MIN_X - 1, z);
            edge(Layout.PLATFORM_MAX_X + 1, z);
        }
        // Lanterns along the front edge of the stand.
        for (int x = -24; x <= 24; x += 8) {
            if (x != 0) {
                set(x, Layout.STAND_Y + 1, Layout.STAND_MIN_Z - 1, "LANTERN");
            }
        }
    }

    private static String marketTile(int x, int z) {
        int d = Math.abs((x + 8) % 17 - 8);
        if (z <= Stalls.COUNTER_Z) return "DARK_OAK_PLANKS";
        if (d == 7 || z == -32) return d == 7 && z == -32 ? "OCHRE_FROGLIGHT" : "POLISHED_TUFF";
        if (d == 3 || z == -39) return "STONE_BRICKS";
        if (d < 3) return z == -33 || d == 2 ? "STRIPPED_SPRUCE_WOOD" : "SPRUCE_PLANKS";
        return (x + z) % 3 == 0 ? "ANDESITE" : "POLISHED_ANDESITE";
    }

    private void edge(int x, int z) {
        set(x, Layout.STAND_Y, z, "STONE_BRICKS");
        set(x, Layout.STAND_Y + 1, z, (Math.abs(x) + z) % 9 == 0 ? "MOSSY_STONE_BRICK_WALL" : "STONE_BRICK_WALL");
    }

    /**
     * Grassy land with hills and trees around the stand and along the tunnel, at the height of the
     * stand. It is only to look at: the wall keeps players on the stand.
     */
    private void terrain() {
        int base = Layout.STAND_Y;
        for (int x = Layout.terrainMinX(); x <= Layout.terrainMaxX(); x++) {
            for (int z = Layout.terrainMinZ(); z <= Layout.terrainMaxZ(); z++) {
                int distance = distanceToMap(x, z);
                if (distance <= 0) {
                    continue;
                }
                int hill = distance < 5
                        ? 0
                        : (int) Math.round(Math.max(
                                0.0, 1.8 * Math.sin(x / 7.0) + 1.8 * Math.cos(z / 9.0) + (distance - 5) / 5.0));
                int top = base + Math.min(hill, 7);
                set(x, base - 3, z, "STONE");
                for (int y = base - 2; y < top; y++) {
                    set(x, y, z, "DIRT");
                }
                set(x, top, z, "GRASS_BLOCK");
                int roll = random.nextInt(100);
                if (distance >= 4 && roll < 2) {
                    tree(x, top + 1, z, random.nextInt(3) == 0 ? "BIRCH" : "OAK");
                } else if (roll < 14) {
                    set(x, top + 1, z, "SHORT_GRASS");
                } else if (roll < 17) {
                    set(x, top + 1, z, pick(new String[] {"DANDELION", "POPPY", "CORNFLOWER", "AZURE_BLUET"}));
                }
            }
        }
    }

    /** Blocks from (x, z) to the stand or the tunnel; 0 or less inside them. */
    private static int distanceToMap(int x, int z) {
        int stand = distanceToBox(
                x,
                z,
                Layout.PLATFORM_MIN_X - 1,
                Layout.PLATFORM_MAX_X + 1,
                Layout.PLATFORM_MIN_Z - 1,
                Layout.TUNNEL_START_Z);
        int tunnel = distanceToBox(
                x, z, Layout.FIELD_MIN_X - 1, Layout.FIELD_MAX_X + 1, Layout.TUNNEL_START_Z, Layout.fieldsEndZ() + 1);
        return Math.min(stand, tunnel);
    }

    private static int distanceToBox(int x, int z, int minX, int maxX, int minZ, int maxZ) {
        int dx = x < minX ? minX - x : x > maxX ? x - maxX : 0;
        int dz = z < minZ ? minZ - z : z > maxZ ? z - maxZ : 0;
        return Math.max(dx, dz);
    }

    private void tree(int x, int y, int z, String wood) {
        int height = 4 + random.nextInt(2);
        for (int dy = 0; dy < height; dy++) {
            set(x, y + dy, z, wood + "_LOG");
        }
        String leaves = wood + "_LEAVES";
        for (int dy = height - 2; dy <= height + 1; dy++) {
            int radius = dy < height ? 2 : 1;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    boolean corner = Math.abs(dx) == radius && Math.abs(dz) == radius;
                    boolean trunk = dx == 0 && dz == 0 && dy < height;
                    if (!trunk && !(corner && (radius == 1 || random.nextBoolean()))) {
                        set(x + dx, y + dy, z + dz, leaves);
                    }
                }
            }
        }
    }

    private void plots() {
        int y = Layout.STAND_Y;
        for (Plot plot : Layout.plots()) {
            // Pen: grass inside a fence.
            for (int x = plot.minX(); x <= plot.maxX(); x++) {
                for (int z = plot.penMinZ(); z <= plot.penMaxZ(); z++) {
                    boolean edge = x == plot.minX() || x == plot.maxX() || z == plot.penMinZ() || z == plot.penMaxZ();
                    set(x, y, z, edge ? "STRIPPED_OAK_LOG" : "GRASS_BLOCK");
                    if (edge) {
                        set(x, y + 1, z, "OAK_FENCE");
                    }
                }
            }
            // Yard: planks, fenced on the sides, open to the path.
            for (int x = plot.minX(); x <= plot.maxX(); x++) {
                for (int z = plot.yardMinZ(); z <= plot.yardMaxZ(); z++) {
                    set(x, y, z, "SPRUCE_PLANKS");
                    if (x == plot.minX() || x == plot.maxX()) {
                        set(x, y + 1, z, "SPRUCE_FENCE");
                    }
                }
            }
            // Training spot and the dummy; the dummy's look follows the owner's target later.
            set(plot.spotX(), y, plot.trainingZ(), "GOLD_BLOCK");
            set(plot.dummyX(), y + 1, plot.trainingZ(), "OAK_FENCE");
            set(plot.dummyX(), y + 2, plot.trainingZ(), "TARGET");
            set(plot.dummyX(), y + 3, plot.trainingZ(), "TARGET");
            set(plot.dummyX(), y + 4, plot.trainingZ(), "HAY_BLOCK");
        }
    }

    /** The look of one zone's part of the tunnel. */
    record Biome(
            String ground,
            String groundAlt,
            String wall,
            String ceiling,
            String light,
            String gate,
            String... plants) {}

    static Biome biome(Zone zone) {
        return switch (zone) {
            case LAKA ->
                new Biome(
                        "GRASS_BLOCK",
                        "GRASS_BLOCK",
                        "OAK_LOG",
                        "OAK_LEAVES",
                        "GLOWSTONE",
                        "LIME_CONCRETE",
                        "SHORT_GRASS",
                        "SHORT_GRASS",
                        "DANDELION",
                        "POPPY",
                        "CORNFLOWER");
            case LAS ->
                new Biome(
                        "PODZOL",
                        "MOSS_BLOCK",
                        "SPRUCE_LOG",
                        "SPRUCE_LEAVES",
                        "SHROOMLIGHT",
                        "GREEN_CONCRETE",
                        "FERN",
                        "FERN",
                        "BROWN_MUSHROOM");
            case SAWANNA ->
                new Biome(
                        "GRASS_BLOCK",
                        "COARSE_DIRT",
                        "ACACIA_LOG",
                        "ACACIA_LEAVES",
                        "GLOWSTONE",
                        "ORANGE_CONCRETE",
                        "SHORT_GRASS",
                        "DEAD_BUSH");
            case PUSTYNIA ->
                new Biome(
                        "SAND",
                        "SANDSTONE",
                        "SMOOTH_SANDSTONE",
                        "CUT_SANDSTONE",
                        "GLOWSTONE",
                        "YELLOW_CONCRETE",
                        "DEAD_BUSH");
            case DZUNGLA ->
                new Biome(
                        "GRASS_BLOCK",
                        "MOSS_BLOCK",
                        "JUNGLE_LOG",
                        "JUNGLE_LEAVES",
                        "OCHRE_FROGLIGHT",
                        "LIME_TERRACOTTA",
                        "FERN",
                        "SHORT_GRASS");
            case BAGNO ->
                new Biome(
                        "MUD",
                        "MUDDY_MANGROVE_ROOTS",
                        "MANGROVE_LOG",
                        "MANGROVE_LEAVES",
                        "VERDANT_FROGLIGHT",
                        "GREEN_TERRACOTTA",
                        "BROWN_MUSHROOM");
            case GRZYBY ->
                new Biome(
                        "MYCELIUM",
                        "MYCELIUM",
                        "MUSHROOM_STEM",
                        "RED_MUSHROOM_BLOCK",
                        "SHROOMLIGHT",
                        "MAGENTA_CONCRETE",
                        "RED_MUSHROOM",
                        "BROWN_MUSHROOM");
            case TAJGA ->
                new Biome(
                        "PODZOL",
                        "SNOW_BLOCK",
                        "DARK_OAK_LOG",
                        "SPRUCE_LEAVES",
                        "SEA_LANTERN",
                        "BROWN_CONCRETE",
                        "FERN");
            case SZCZYTY -> new Biome("STONE", "ANDESITE", "STONE", "CALCITE", "GLOWSTONE", "LIGHT_GRAY_CONCRETE");
            case TUNDRA ->
                new Biome("SNOW_BLOCK", "PACKED_ICE", "PACKED_ICE", "SNOW_BLOCK", "SEA_LANTERN", "LIGHT_BLUE_CONCRETE");
            case JASKINIE ->
                new Biome("TUFF", "DRIPSTONE_BLOCK", "DRIPSTONE_BLOCK", "TUFF", "GLOWSTONE", "GRAY_CONCRETE");
            case GLEBINY ->
                new Biome("SCULK", "DEEPSLATE", "DEEPSLATE_BRICKS", "SCULK", "SEA_LANTERN", "CYAN_CONCRETE");
            case KARMAZYNOWY ->
                new Biome(
                        "CRIMSON_NYLIUM",
                        "NETHERRACK",
                        "CRIMSON_STEM",
                        "NETHER_WART_BLOCK",
                        "SHROOMLIGHT",
                        "RED_CONCRETE",
                        "CRIMSON_ROOTS",
                        "CRIMSON_FUNGUS");
            case WYPACZONY ->
                new Biome(
                        "WARPED_NYLIUM",
                        "NETHERRACK",
                        "WARPED_STEM",
                        "WARPED_WART_BLOCK",
                        "SHROOMLIGHT",
                        "CYAN_TERRACOTTA",
                        "WARPED_ROOTS",
                        "WARPED_FUNGUS");
            case DOLINA_DUSZ ->
                new Biome("SOUL_SOIL", "SOUL_SAND", "BLACKSTONE", "BASALT", "SHROOMLIGHT", "LIGHT_BLUE_TERRACOTTA");
            case END ->
                new Biome(
                        "END_STONE",
                        "END_STONE_BRICKS",
                        "PURPUR_BLOCK",
                        "OBSIDIAN",
                        "PEARLESCENT_FROGLIGHT",
                        "YELLOW_TERRACOTTA");
        };
    }

    private void frontWall() {
        int wallWest = Layout.FIELD_MIN_X - 1;
        int wallEast = Layout.FIELD_MAX_X + 1;
        int top = Layout.TUNNEL_TOP_Y;
        int floor = Layout.FIELD_Y;
        // Front wall around the tunnel's mouth, so it looks like an entrance.
        for (int x = Layout.PLATFORM_MIN_X - 1; x <= Layout.PLATFORM_MAX_X + 1; x++) {
            for (int y = floor; y <= top + 2; y++) {
                boolean opening = x > wallWest && x < wallEast && y < top;
                if (!opening) {
                    set(x, y, Layout.TUNNEL_START_Z, "POLISHED_BLACKSTONE_BRICKS");
                }
            }
        }
    }

    private void fields() {
        int wallWest = Layout.FIELD_MIN_X - 1;
        int wallEast = Layout.FIELD_MAX_X + 1;
        int top = Layout.TUNNEL_TOP_Y;
        int floor = Layout.FIELD_Y;
        // Mouth of the tunnel, between the stand and the first zone: plain dark ground.
        for (int z = Layout.TUNNEL_START_Z; z < Layout.FIRST_ZONE_Z; z++) {
            for (int x = wallWest; x <= wallEast; x++) {
                set(x, floor, z, "POLISHED_BLACKSTONE_BRICKS");
                set(x, top, z, "POLISHED_BLACKSTONE_BRICKS");
            }
            for (int y = floor + 1; y < top; y++) {
                set(wallWest, y, z, "POLISHED_BLACKSTONE_BRICKS");
                set(wallEast, y, z, "POLISHED_BLACKSTONE_BRICKS");
            }
        }
        for (Zone zone : Zone.values()) {
            Biome biome = biome(zone);
            int startZ = Layout.zoneStartZ(zone);
            int endZ = Layout.zoneEndZ(zone);
            for (int z = startZ; z <= endZ; z++) {
                boolean gate = z < startZ + Layout.GATE_DEPTH;
                for (int x = wallWest; x <= wallEast; x++) {
                    boolean wall = x == wallWest || x == wallEast;
                    // No lamps: players in the game see as in daylight (night vision).
                    set(x, floor, z, gate ? biome.gate() : random.nextInt(4) == 0 ? biome.groundAlt() : biome.ground());
                    boolean skylight =
                            zone.ordinal() < Zone.JASKINIE.ordinal() && Math.abs(x) < 21 && (z - startZ) % 14 != 0;
                    set(x, top, z, gate ? biome.gate() : skylight ? "LIGHT_BLUE_STAINED_GLASS" : biome.ceiling());
                    if (gate) {
                        int rise = Math.max(0, Math.abs(x) - 15);
                        for (int h = 0; h <= rise; h++) {
                            set(
                                    x,
                                    top - 2 - h,
                                    z,
                                    h == rise && z == startZ && x % 3 == 0 ? "SEA_LANTERN" : biome.gate());
                        }
                    }
                    if (!wall && !gate && biome.plants().length > 0 && random.nextInt(8) == 0) {
                        set(x, floor + 1, z, pick(biome.plants()));
                    }
                }
                for (int y = floor + 1; y < top; y++) {
                    String block = gate ? biome.gate() : biome.wall();
                    set(wallWest, y, z, block);
                    set(wallEast, y, z, block);
                }
                if (gate) {
                    // A frame just inside the walls and under the ceiling; the middle stays open.
                    for (int y = floor + 1; y < top; y++) {
                        set(wallWest + 1, y, z, biome.gate());
                        set(wallEast - 1, y, z, biome.gate());
                    }
                    for (int x = wallWest + 1; x < wallEast; x++) {
                        set(x, top - 1, z, biome.gate());
                    }
                }
            }
        }
        TunnelDecor decor = new TunnelDecor(this::set, random);
        for (Zone zone : Zone.values()) {
            decor.decorate(zone);
        }
        // The far end.
        int endZ = Layout.fieldsEndZ() + 1;
        for (int x = wallWest; x <= wallEast; x++) {
            for (int y = floor; y <= top; y++) {
                set(x, y, endZ, "OBSIDIAN");
            }
        }
    }

    private String pick(String... options) {
        return options[random.nextInt(options.length)];
    }
}
