package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Walks, casts and looks over the map of the port the way the game would, without a server. */
final class HarbourTest {

    private static final Sea MAP = new Sea();
    private static final double EYES = 1.62;
    private static final Pattern STATE = Pattern.compile("[a-z_]+(\\[[a-z_]+=[a-z0-9_]+(,[a-z_]+=[a-z0-9_]+)*])?");

    /**
     * Every block the map uses, with the properties it may set. Each one was looked up by hand in the block list of
     * Minecraft 26.3; a new block has to be added here, which is the moment to look it up as well.
     */
    private static final String KNOWN = """
            andesite barrel:facing,open basalt:axis birch_leaves:persistent birch_log:axis blackstone blue_ice
            bookshelf brain_coral:waterlogged brain_coral_block brain_coral_fan:waterlogged bricks
            bubble_coral:waterlogged bubble_coral_block bubble_coral_fan:waterlogged
            campfire:facing,lit,signal_fire,waterlogged coarse_dirt cobblestone
            cobblestone_wall:east,north,south,up,waterlogged,west cobweb composter:level cornflower
            cracked_stone_bricks dark_oak_log:axis dark_oak_planks dark_oak_slab:type,waterlogged dark_prismarine
            dead_bush deepslate:axis deepslate_tile_slab:type,waterlogged
            deepslate_tile_stairs:facing,half,shape,waterlogged deepslate_tiles dirt dried_kelp_block fern
            fire_coral:waterlogged fire_coral_block fire_coral_fan:waterlogged fletching_table glass
            glass_pane:east,north,south,waterlogged,west grass_block:snowy gravel grindstone:face,facing
            hanging_roots:waterlogged hay_block:axis horn_coral:waterlogged horn_coral_block
            horn_coral_fan:waterlogged iron_bars:east,north,south,waterlogged,west
            iron_door:facing,half,hinge,open,powered jungle_leaves:persistent jungle_log:axis kelp:age kelp_plant
            ladder:facing,waterlogged lantern:hanging,waterlogged lava:level lectern:facing,has_book,powered
            light_blue_stained_glass lightning_rod:facing,powered,waterlogged magma_block mangrove_planks
            mossy_cobblestone mossy_stone_bricks ochre_froglight:axis oxeye_daisy packed_ice polished_andesite poppy
            powder_snow_cauldron:level prismarine prismarine_bricks red_concrete sand sandstone sea_lantern
            sea_pickle:pickles,waterlogged seagrass short_grass smoker:facing,lit smooth_basalt snow_block
            spruce_door:facing,half,hinge,open,powered spruce_fence:east,north,south,waterlogged,west
            spruce_leaves:persistent spruce_log:axis spruce_planks spruce_slab:type,waterlogged
            spruce_stairs:facing,half,shape,waterlogged
            spruce_trapdoor:facing,half,open,powered,waterlogged stone
            stone_brick_stairs:facing,half,shape,waterlogged stone_bricks stripped_dark_oak_log:axis
            stripped_spruce_log:axis tall_seagrass:half tube_coral:waterlogged tube_coral_block
            tube_coral_fan:waterlogged water_cauldron:level white_concrete white_wool
            """;

    private static final Set<String> THIN = Set.of(
            "air",
            "water",
            "ladder",
            "short_grass",
            "fern",
            "poppy",
            "cornflower",
            "oxeye_daisy",
            "dead_bush",
            "seagrass",
            "tall_seagrass",
            "kelp",
            "kelp_plant",
            "sea_pickle",
            "hanging_roots",
            "torch",
            "wall_torch");
    private static final Set<String> ROOTED =
            Set.of("short_grass", "fern", "poppy", "cornflower", "oxeye_daisy", "dead_bush", "seagrass", "sea_pickle");

    private record Stand(int x, int z, double feet) {}

    private static String id(String block) {
        int cut = block.indexOf('[');
        return cut < 0 ? block : block.substring(0, cut);
    }

    /** How high a block stands in the way: 0 where one walks through it, half for a low slab, else 1. */
    private static double tall(String block) {
        String id = id(block);
        if (THIN.contains(id)
                || id.endsWith("_carpet")
                || id.endsWith("_door")
                || id.endsWith("_coral")
                || id.endsWith("_coral_fan")) {
            return 0;
        }
        return id.endsWith("_slab") && block.contains("type=bottom") ? 0.5 : 1;
    }

    private static boolean free(int x, int y, int z) {
        String block = MAP.at(x, y, z);
        return tall(block) == 0 && !block.equals("water");
    }

    private static boolean firm(int x, int y, int z) {
        return Joins.solid(MAP.at(x, y, z));
    }

    /** The heights at which one can stand in a column: firm ground with two free blocks above. */
    private static List<Double> stands(int x, int z) {
        List<Double> found = new ArrayList<>();
        for (int y = Harbour.SEA - 3; y <= Harbour.DECK + 40; y++) {
            String block = MAP.at(x, y, z);
            String id = id(block);
            boolean ground = Joins.solid(block) || id.endsWith("_slab") || id.endsWith("_stairs");
            if (ground && free(x, y + 1, z) && free(x, y + 2, z)) {
                found.add(y + tall(block));
            }
        }
        return found;
    }

    /** Everything that can be walked to from the arrival point with steps of at most one block and no gaps. */
    private static Set<Stand> reach() {
        Stand start = new Stand((int) Math.floor(Harbour.START_X), (int) Math.floor(Harbour.START_Z), Harbour.DECK + 1);
        Map<Long, List<Double>> columns = new HashMap<>();
        Set<Stand> seen = new HashSet<>(Set.of(start));
        Deque<Stand> open = new ArrayDeque<>(List.of(start));
        while (!open.isEmpty()) {
            Stand from = open.poll();
            for (int[] way : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = from.x + way[0];
                int z = from.z + way[1];
                if (Math.hypot(x, z) > 90) {
                    continue;
                }
                for (double feet : columns.computeIfAbsent(x * 4096L + z, key -> stands(x, z))) {
                    Stand next = new Stand(x, z, feet);
                    if (Math.abs(feet - from.feet) <= 1 && seen.add(next)) {
                        open.add(next);
                    }
                }
            }
        }
        return seen;
    }

    private static boolean reached(Set<Stand> reach, Harbour.Place place) {
        int x = (int) Math.floor(place.x());
        int z = (int) Math.floor(place.z());
        return reach.contains(new Stand(x, z, place.y())) || reach.contains(new Stand(x, z, place.y() - 0.5));
    }

    /** Throws a float the way the game does; returns what it hit, or null when it came down on open water. */
    private static String cast(double x, double y, double z, double yaw, double pitch) {
        double wayX = -Math.sin(Math.toRadians(yaw));
        double wayZ = Math.cos(Math.toRadians(yaw));
        double rise = -Math.tan(Math.toRadians(pitch));
        double speed = 0.6 / Math.hypot(1, rise) + 0.5;
        double[] at = {x + wayX * 0.3, y + EYES, z + wayZ * 0.3};
        double[] move = {wayX * speed, rise * speed, wayZ * speed};
        for (int tick = 0; tick < 200; tick++) {
            move[1] -= 0.03;
            for (int part = 0; part < 8; part++) {
                for (int axis = 0; axis < 3; axis++) {
                    at[axis] += move[axis] / 8;
                }
                int level = (int) Math.floor(at[1]);
                for (double[] corner :
                        new double[][] {{-0.125, -0.125}, {-0.125, 0.125}, {0.125, -0.125}, {0.125, 0.125}}) {
                    int blockX = (int) Math.floor(at[0] + corner[0]);
                    int blockZ = (int) Math.floor(at[2] + corner[1]);
                    String block = MAP.at(blockX, level, blockZ);
                    if (at[1] - level < tall(block)) {
                        return block + " at " + blockX + " " + level + " " + blockZ;
                    }
                }
                if (MAP.at((int) Math.floor(at[0]), level, (int) Math.floor(at[2]))
                        .equals("water")) {
                    return null;
                }
            }
            for (int axis = 0; axis < 3; axis++) {
                move[axis] *= 0.92;
            }
        }
        return "nothing";
    }

    @Test
    void theArrivalPointIsFreeAndOnSolidGround() {
        int x = (int) Math.floor(Harbour.START_X);
        int z = (int) Math.floor(Harbour.START_Z);
        assertTrue(firm(x, Harbour.DECK, z), MAP.at(x, Harbour.DECK, z));
        assertTrue(free(x, Harbour.DECK + 1, z) && free(x, Harbour.DECK + 2, z));
    }

    @Test
    void oneCanWalkFromTheArrivalPointToEveryPlace() {
        Set<Stand> reach = reach();
        for (Harbour.Place place : Harbour.FISHING) {
            assertTrue(reached(reach, place), place.name());
        }
        for (Isle.Stand place : new Harbour().stands()) {
            Harbour.Place feet =
                    new Harbour.Place(place.role().name(), place.x(), (int) place.y(), place.z(), place.yaw());
            assertTrue(reached(reach, feet), feet.name());
        }
    }

    @Test
    void theFirstCastLandsInOpenWaterWhereverOneAims() {
        for (int side = -40; side <= 40; side += 10) {
            for (int pitch = -20; pitch <= 30; pitch += 5) {
                String hit = cast(Harbour.START_X, Harbour.DECK + 1, Harbour.START_Z, Harbour.START_YAW + side, pitch);
                assertNull(hit, "turned " + side + ", eyes " + pitch + " down");
            }
        }
    }

    @Test
    void nothingStandsWhereTheCaughtFishIsShown() {
        for (int ahead = 1; ahead <= 6; ahead++) {
            for (int side = -2; side <= 2; side++) {
                int x = (int) Math.floor(Harbour.START_X) - ahead;
                int z = (int) Math.floor(Harbour.START_Z) + side;
                assertEquals("air", MAP.at(x, Harbour.DECK + 1, z), x + " " + z);
                assertEquals("air", MAP.at(x, Harbour.DECK + 2, z), x + " " + z);
            }
        }
    }

    @Test
    void theCastingDirectionsOfAllFishingPlacesAreFree() {
        for (Harbour.Place place : Harbour.FISHING) {
            double wayX = -Math.sin(Math.toRadians(place.yaw()));
            double wayZ = Math.cos(Math.toRadians(place.yaw()));
            int level = (int) Math.floor(place.y() + EYES);
            for (double away = 1; away <= 8; away += 0.25) {
                int x = (int) Math.floor(place.x() + wayX * away);
                int z = (int) Math.floor(place.z() + wayZ * away);
                assertEquals("air", MAP.at(x, level, z), place.name() + ", " + away + " ahead");
                if (away >= 5) {
                    assertEquals("water", MAP.at(x, Harbour.SEA, z), place.name() + ", water " + away + " ahead");
                }
            }
        }
    }

    @Test
    void nothingHangsInTheAir() {
        List<String> wrong = new ArrayList<>();
        MAP.each((spot, block) -> {
            int x = spot.x();
            int y = spot.y();
            int z = spot.z();
            String id = id(block);
            String below = MAP.at(x, y - 1, z);
            boolean held = true;
            if (id.equals("ladder")) {
                held = block.contains("facing=north")
                        ? firm(x, y, z + 1)
                        : block.contains("facing=south")
                                ? firm(x, y, z - 1)
                                : block.contains("facing=west") ? firm(x + 1, y, z) : firm(x - 1, y, z);
            } else if (id.equals("lantern")) {
                held = block.contains("hanging=true") ? tall(MAP.at(x, y + 1, z)) > 0 : tall(below) == 1;
            } else if (id.equals("hanging_roots")) {
                held = firm(x, y + 1, z);
            } else if (id.equals("wall_torch")) {
                held = false;
            } else if (ROOTED.contains(id)
                    || id.endsWith("_coral")
                    || id.endsWith("_coral_fan")
                    || id.endsWith("_carpet")
                    || id.equals("torch")) {
                held = Joins.solid(below);
            } else if (id.equals("kelp") || id.equals("kelp_plant")) {
                held = Joins.solid(below) || id(below).equals("kelp_plant");
            } else if (id.equals("tall_seagrass") || id.endsWith("_door")) {
                held = block.contains("half=lower")
                        ? Joins.solid(below)
                        : id(below).equals(id);
            } else if (id.equals("sand") || id.equals("gravel")) {
                held = tall(below) > 0;
            }
            if (!held) {
                wrong.add(block + " at " + x + " " + y + " " + z + " over " + below);
            }
        });
        assertTrue(
                wrong.isEmpty(),
                wrong.size() + " loose blocks, such as "
                        + wrong.stream().limit(12).toList());
    }

    @Test
    void everyBlockIsWrittenTheWayTheGameReadsIt() {
        Map<String, Set<String>> known = new HashMap<>();
        for (String entry : KNOWN.trim().split("\\s+")) {
            String[] parts = entry.split(":");
            known.put(parts[0], parts.length > 1 ? Set.of(parts[1].split(",")) : Set.of());
        }
        Set<String> wrong = new HashSet<>();
        MAP.each((spot, block) -> {
            Set<String> properties = known.get(id(block));
            if (block.equals("air")) {
                return;
            }
            if (properties == null || !STATE.matcher(block).matches()) {
                wrong.add(block);
                return;
            }
            if (block.contains("[")) {
                for (String pair : block.substring(block.indexOf('[') + 1, block.length() - 1)
                        .split(",")) {
                    if (!properties.contains(pair.substring(0, pair.indexOf('=')))) {
                        wrong.add(block);
                    }
                }
            }
        });
        assertTrue(wrong.isEmpty(), wrong.toString());
    }

    @Test
    void theWholeSeaIsBuiltInAMoment() {
        long start = System.nanoTime();
        new Sea();
        long took = (System.nanoTime() - start) / 1_000_000;
        assertTrue(took < 5000, took + " ms");
    }
}
