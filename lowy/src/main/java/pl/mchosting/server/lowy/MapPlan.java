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
        plan.platform();
        plan.plots();
        plan.lane();
        plan.fields();
        return List.copyOf(plan.placements);
    }

    private void set(int x, int y, int z, String block) {
        placements.add(new Placement(x, y, z, block));
    }

    private void platform() {
        int y = Layout.STAND_Y;
        for (int x = Layout.PLATFORM_MIN_X; x <= Layout.PLATFORM_MAX_X; x++) {
            for (int z = Layout.PLATFORM_MIN_Z; z <= Layout.PLATFORM_MAX_Z; z++) {
                String block;
                if (z >= Layout.STAND_MIN_Z) {
                    block = z == Layout.PLATFORM_MAX_Z ? "STRIPPED_SPRUCE_LOG" : "SPRUCE_PLANKS";
                } else if (z >= Layout.PATH_MIN_Z && z <= Layout.PATH_MAX_Z) {
                    block = "STONE_BRICKS";
                } else {
                    block = (x + z) % 7 == 0 ? "ANDESITE" : "POLISHED_ANDESITE";
                }
                set(x, y, z, block);
            }
        }
        // Glass walls on the back and the sides; the front is open for shooting.
        for (int x = Layout.PLATFORM_MIN_X - 1; x <= Layout.PLATFORM_MAX_X + 1; x++) {
            wall(x, Layout.PLATFORM_MIN_Z - 1, 2);
        }
        for (int z = Layout.PLATFORM_MIN_Z - 1; z <= Layout.PLATFORM_MAX_Z; z++) {
            wall(Layout.PLATFORM_MIN_X - 1, z, 2);
            wall(Layout.PLATFORM_MAX_X + 1, z, 2);
        }
        // Lanterns along the front edge of the stand.
        for (int x = Layout.PLATFORM_MIN_X; x <= Layout.FIELD_MAX_X + 4; x += 8) {
            set(x, Layout.STAND_Y + 1, Layout.STAND_MIN_Z - 1, "LANTERN");
        }
    }

    private void wall(int x, int z, int height) {
        for (int dy = 1; dy <= height; dy++) {
            set(x, Layout.STAND_Y + dy, z, "GLASS");
        }
    }

    private void plots() {
        for (Plot plot : Layout.plots()) {
            for (int x = plot.minX(); x <= plot.maxX(); x++) {
                for (int z = plot.minZ(); z <= plot.maxZ(); z++) {
                    boolean edge = x == plot.minX() || x == plot.maxX() || z == plot.minZ() || z == plot.maxZ();
                    if (!edge) {
                        set(x, Layout.STAND_Y, z, "GRASS_BLOCK");
                    } else if (plot.isGate(x, z)) {
                        set(x, Layout.STAND_Y, z, "SPRUCE_PLANKS");
                    } else {
                        set(x, Layout.STAND_Y, z, "STRIPPED_OAK_LOG");
                        set(x, Layout.STAND_Y + 1, z, "OAK_FENCE");
                    }
                }
            }
        }
    }

    private void lane() {
        int y = Layout.STAND_Y;
        for (int x = Layout.LANE_MIN_X; x <= Layout.LANE_MAX_X; x++) {
            for (int z = Layout.LANE_MIN_Z; z <= Layout.LANE_MAX_Z; z++) {
                set(x, y, z, z > Layout.LANE_RAILING_Z ? "MOSS_BLOCK" : "SPRUCE_PLANKS");
            }
            set(x, y + 1, Layout.LANE_RAILING_Z, "GLASS");
        }
        for (int z = Layout.LANE_MIN_Z; z <= Layout.LANE_MAX_Z + 1; z++) {
            wall(Layout.LANE_MIN_X - 1, z, 2);
            wall(Layout.LANE_MAX_X + 1, z, 2);
        }
        // Back wall behind the target catches the arrows that miss.
        for (int x = Layout.LANE_MIN_X - 1; x <= Layout.LANE_MAX_X + 1; x++) {
            for (int dy = 0; dy <= 8; dy++) {
                set(x, y + dy, Layout.LANE_MAX_Z + 1, "STONE_BRICKS");
            }
        }
        for (int x = Layout.TARGET_MIN_X - 1; x <= Layout.TARGET_MAX_X + 1; x++) {
            for (int ty = Layout.TARGET_MIN_Y - 1; ty <= Layout.TARGET_MAX_Y + 1; ty++) {
                boolean frame = x < Layout.TARGET_MIN_X
                        || x > Layout.TARGET_MAX_X
                        || ty < Layout.TARGET_MIN_Y
                        || ty > Layout.TARGET_MAX_Y;
                set(x, ty, Layout.TARGET_Z, frame ? "HAY_BLOCK" : "TARGET");
            }
        }
    }

    private void fields() {
        for (Zone zone : Zone.values()) {
            int startZ = Layout.zoneStartZ(zone);
            int endZ = Layout.zoneEndZ(zone);
            for (int x = Layout.FIELD_MIN_X; x <= Layout.FIELD_MAX_X; x++) {
                for (int z = startZ; z <= endZ; z++) {
                    boolean border = z == startZ || x == Layout.FIELD_MIN_X || x == Layout.FIELD_MAX_X;
                    set(x, Layout.FIELD_Y, z, border ? border(zone) : ground(zone));
                    if (!border && random.nextInt(9) == 0) {
                        String plant = plant(zone);
                        if (plant != null) {
                            set(x, Layout.FIELD_Y + 1, z, plant);
                        }
                    }
                }
            }
        }
    }

    private static String border(Zone zone) {
        return switch (zone) {
            case LAKA -> "LIME_CONCRETE";
            case LAS -> "GREEN_CONCRETE";
            case SAWANNA -> "ORANGE_CONCRETE";
            case PUSTYNIA -> "YELLOW_CONCRETE";
            case TUNDRA -> "LIGHT_BLUE_CONCRETE";
            case BAGNO -> "CYAN_CONCRETE";
        };
    }

    private String ground(Zone zone) {
        return switch (zone) {
            case LAKA -> "GRASS_BLOCK";
            case LAS -> random.nextInt(4) == 0 ? "MOSS_BLOCK" : "PODZOL";
            case SAWANNA -> random.nextInt(3) == 0 ? "COARSE_DIRT" : "GRASS_BLOCK";
            case PUSTYNIA -> random.nextInt(6) == 0 ? "SANDSTONE" : "SAND";
            case TUNDRA -> random.nextInt(5) == 0 ? "PACKED_ICE" : "SNOW_BLOCK";
            case BAGNO -> random.nextInt(4) == 0 ? "MUDDY_MANGROVE_ROOTS" : "MUD";
        };
    }

    /** Low plants only, so arrows fly through them. Null for bare ground. */
    private String plant(Zone zone) {
        return switch (zone) {
            case LAKA -> pick("SHORT_GRASS", "SHORT_GRASS", "DANDELION", "POPPY", "CORNFLOWER");
            case LAS -> pick("FERN", "FERN", "BROWN_MUSHROOM", "RED_MUSHROOM");
            case SAWANNA -> pick("SHORT_GRASS", "SHORT_GRASS", "DEAD_BUSH");
            case PUSTYNIA -> random.nextInt(2) == 0 ? "DEAD_BUSH" : null;
            case TUNDRA -> null;
            case BAGNO -> pick("BROWN_MUSHROOM", "SHORT_GRASS");
        };
    }

    private String pick(String... options) {
        return options[random.nextInt(options.length)];
    }
}
