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
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Walks, casts, sails and looks over the map of the whole sea the way the game would, without a server. */
final class HarbourTest {

    static final Sea MAP = new Sea();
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
            allium bamboo_block:axis bamboo_fence:east,north,south,waterlogged,west bamboo_mosaic bamboo_planks black_concrete chiseled_stone_bricks flowering_azalea_leaves:persistent green_concrete green_terracotta jungle_fence:east,north,south,waterlogged,west jungle_planks jungle_slab:type,waterlogged light_blue_carpet light_blue_wool lime_terracotta moss_block moss_carpet orange_carpet orange_tulip orange_wool pearlescent_froglight:axis pink_carpet pink_terracotta pink_tulip pink_wool cobblestone_slab:type,waterlogged mossy_cobblestone_slab:type,waterlogged smooth_quartz smooth_sandstone stripped_jungle_log:axis torch verdant_froglight:axis water:level white_concrete yellow_carpet yellow_wool
            bone_block:axis soul_lantern:hanging,waterlogged soul_campfire:facing,lit,signal_fire,waterlogged
            red_terracotta calcite tuff snow:layers ice brown_wool brown_terracotta red_wool polished_diorite diorite
            cobbled_deepslate light_gray_concrete gilded_blackstone cracked_polished_blackstone_bricks shroomlight
            polished_blackstone_brick_wall:east,north,south,up,waterlogged,west polished_deepslate anvil:facing
            polished_basalt:axis polished_blackstone polished_blackstone_bricks black_wool cut_copper
            cut_copper_stairs:facing,half,shape,waterlogged cut_copper_slab:type,waterlogged smithing_table
            iron_chain:axis,waterlogged crying_obsidian obsidian black_concrete_powder gray_concrete_powder gold_block
            polished_blackstone_brick_slab:type,waterlogged orange_stained_glass bubble_column:drag
            oxidized_copper weathered_copper oxidized_cut_copper weathered_cut_copper cyan_wool cyan_terracotta
            oxidized_cut_copper_stairs:facing,half,shape,waterlogged oxidized_cut_copper_slab:type,waterlogged
            prismarine_wall:east,north,south,up,waterlogged,west prismarine_brick_slab:type,waterlogged
            prismarine_brick_stairs:facing,half,shape,waterlogged dark_prismarine_slab:type,waterlogged
            dark_prismarine_stairs:facing,half,shape,waterlogged stone_brick_slab:type,waterlogged
            stone_brick_wall:east,north,south,up,waterlogged,west sculk cyan_stained_glass gray_wool
            quartz_pillar:axis cherry_leaves:persistent cherry_log:axis stripped_oak_log:axis oak_log:axis
            red_mushroom brown_mushroom red_mushroom_block brown_mushroom_block mushroom_stem warped_planks
            stripped_warped_stem:axis light_gray_wool warped_fence:east,north,south,waterlogged,west emerald_block
            diamond_block
            amethyst_block azalea_leaves:persistent azure_bluet barrier birch_fence:east,north,south,waterlogged,west
            birch_planks blue_carpet brick_wall:east,north,south,up,waterlogged,west cherry_planks
            cherry_stairs:facing,half,shape,waterlogged chest:facing,type,waterlogged chiseled_bookshelf
            chiseled_quartz_block copper_block crafting_table cut_sandstone cut_sandstone_slab:type,waterlogged
            cyan_carpet dark_oak_door:facing,half,hinge,open dark_oak_fence:east,north,south,waterlogged,west
            dark_oak_stairs:facing,half,shape,waterlogged dark_oak_trapdoor:facing,half,open dirt_path end_rod:facing
            light_blue_concrete lily_of_the_valley lime_stained_glass mangrove_slab:type,waterlogged
            mangrove_stairs:facing,half,shape,waterlogged mud_brick_slab:type,waterlogged mud_bricks
            oak_fence:east,north,south,waterlogged,west oak_planks oak_slab:type,waterlogged packed_mud
            pink_petals:facing,flower_amount polished_andesite_slab:type,waterlogged potted_azalea_bush
            potted_flowering_azalea_bush purple_wool quartz_block quartz_stairs:facing,half,shape,waterlogged
            red_stained_glass sandstone_wall:east,north,south,up,waterlogged,west
            scaffolding:bottom,distance,waterlogged smooth_sandstone_slab:type,waterlogged
            spruce_pressure_plate:powered stripped_spruce_wood weathered_cut_copper_slab:type,waterlogged
            weathered_cut_copper_stairs:facing,half,shape,waterlogged white_carpet white_terracotta
            yellow_stained_glass
            cartography_table cave_vines:age,berries cave_vines_plant:berries deepslate_bricks furnace:facing,lit
            white_bed:facing,part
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
            "allium",
            "orange_tulip",
            "pink_tulip",
            "snow",
            "red_mushroom",
            "brown_mushroom",
            "wall_torch");
    private static final Set<String> ROOTED = Set.of(
            "short_grass",
            "fern",
            "poppy",
            "cornflower",
            "oxeye_daisy",
            "dead_bush",
            "seagrass",
            "sea_pickle",
            "allium",
            "orange_tulip",
            "pink_tulip");

    record Stand(int x, int z, double feet) {}

    /** What is at a place of the old sea or of a settlement. */
    static String at(int x, int y, int z) {
        return Lagoon.here(x) ? Lagoon.at(x, y, z) : MAP.at(x, y, z);
    }

    static String id(String block) {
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

    static boolean free(int x, int y, int z) {
        String block = at(x, y, z);
        return tall(block) == 0 && !block.equals("water");
    }

    private static boolean firm(int x, int y, int z) {
        return Joins.solid(at(x, y, z));
    }

    /** The heights at which one can stand in a column: firm ground with two free blocks above. */
    private static List<Double> stands(int x, int z) {
        List<Double> found = new ArrayList<>();
        for (int y = Harbour.SEA - 3; y <= Harbour.DECK + 40; y++) {
            String block = at(x, y, z);
            String id = id(block);
            boolean ground =
                    Joins.solid(block) || id.endsWith("_slab") || id.endsWith("_stairs") || id.equals("dirt_path");
            if (ground && free(x, y + 1, z) && free(x, y + 2, z)) {
                found.add(y + tall(block));
            }
        }
        return found;
    }

    /** Everything that can be walked to from a place with steps of at most one block and no gaps. */
    static Set<Stand> reach(double fromX, double fromY, double fromZ) {
        return reach(fromX, fromY, fromZ, 130);
    }

    static Set<Stand> reach(double fromX, double fromY, double fromZ, double far) {
        Stand start = new Stand((int) Math.floor(fromX), (int) Math.floor(fromZ), fromY);
        Map<Long, List<Double>> columns = new HashMap<>();
        Set<Stand> seen = new HashSet<>(Set.of(start));
        Deque<Stand> open = new ArrayDeque<>(List.of(start));
        while (!open.isEmpty()) {
            Stand from = open.poll();
            for (int[] way : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = from.x + way[0];
                int z = from.z + way[1];
                if (Math.hypot(x - fromX, z - fromZ) > far) {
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
                    String block = at(blockX, level, blockZ);
                    if (at[1] - level < tall(block)) {
                        return block + " at " + blockX + " " + level + " " + blockZ;
                    }
                }
                if (at((int) Math.floor(at[0]), level, (int) Math.floor(at[2])).equals("water")) {
                    return null;
                }
            }
            for (int axis = 0; axis < 3; axis++) {
                move[axis] *= 0.92;
            }
        }
        return "nothing";
    }

    /** Several players arrive together: each has planks below and room for the head, wherever chance puts them. */
    @Test
    void thereIsRoomToArriveAroundTheFirstPlace() {
        for (double along = -1; along <= 1; along += 0.5) {
            for (double beside = -1; beside <= 1; beside += 0.5) {
                int x = (int) Math.floor(Harbour.START_X + along * Harbour.BESIDE);
                int z = (int) Math.floor(Harbour.START_Z + beside * Harbour.BESIDE);
                assertTrue(firm(x, Harbour.DECK, z), at(x, Harbour.DECK, z) + " at " + x + " " + z);
                assertTrue(free(x, Harbour.DECK + 1, z) && free(x, Harbour.DECK + 2, z), x + " " + z);
            }
        }
    }

    @Test
    void theArrivalPointIsFreeAndOnSolidGround() {
        int x = (int) Math.floor(Harbour.START_X);
        int z = (int) Math.floor(Harbour.START_Z);
        assertTrue(firm(x, Harbour.DECK, z), at(x, Harbour.DECK, z));
        assertTrue(free(x, Harbour.DECK + 1, z) && free(x, Harbour.DECK + 2, z));
    }

    @Test
    void oneCanWalkFromEveryDockToEveryPlaceOfItsIsland() {
        List<String> wrong = new ArrayList<>();
        for (Isle.Dock dock : Sea.docks()) {
            Set<Stand> reach = reach(dock.x(), dock.y(), dock.z());
            for (Harbour.Place place : Sea.fishing()) {
                if (Sea.zone(place.x(), place.z()) == dock.island() && !reached(reach, place)) {
                    wrong.add(dock.island() + ", " + place.name());
                }
            }
            for (Isle.Stand stand : Market.islanders()) {
                Harbour.Place feet =
                        new Harbour.Place(stand.role().name(), stand.x(), (int) stand.y(), stand.z(), stand.yaw());
                if (stand.role() != Isle.Role.PIRAT && stand.island() == dock.island() && !reached(reach, feet)) {
                    wrong.add(dock.island() + ", " + feet.name());
                }
            }
            for (Isle.Sight sight : Sea.sights()) {
                boolean ashore = Sea.ISLES.stream()
                        .filter(isle -> !(isle instanceof OpenSea))
                        .anyMatch(isle -> isle.sights().contains(sight));
                boolean near = reach.stream()
                        .anyMatch(at -> Math.hypot(at.x + 0.5 - sight.x(), at.z + 0.5 - sight.z()) <= sight.near());
                if (ashore && Sea.zone(sight.x(), sight.z()) == dock.island() && !near) {
                    wrong.add(dock.island() + ", " + sight.label());
                }
            }
            if (dock.island() == Island.PORT) {
                assertTrue(
                        reach.contains(new Stand(
                                (int) Math.floor(Harbour.START_X),
                                (int) Math.floor(Harbour.START_Z),
                                Harbour.DECK + 1)),
                        "from the dock to the arrival point");
            }
        }
        assertTrue(wrong.isEmpty(), "out of reach: " + wrong);
    }

    /** A column a boat may be in: three blocks of water and nothing above it as high as a mast. */
    static boolean deep(int x, int z) {
        for (int y = Harbour.SEA - 2; y <= Harbour.SEA + 11; y++) {
            String block = at(x, y, z);
            boolean sea = block.equals("water")
                    || id(block).equals("bubble_column")
                    || y < Harbour.SEA
                            && Set.of("seagrass", "kelp", "kelp_plant").contains(id(block));
            if (y <= Harbour.SEA ? !sea : !block.equals("air")) {
                return false;
            }
        }
        return true;
    }

    /** Whether a square boat gets from a dock out to the open sea. */
    private static boolean out(Isle.Dock dock, int wide) {
        return leads(dock, wide, at -> false, at -> Sea.open(at[0], at[1]));
    }

    private static boolean leads(Isle.Dock dock, int wide, Predicate<int[]> closed, Predicate<int[]> goal) {
        Map<Long, Boolean> columns = new HashMap<>();
        int startX = (int) Math.floor(dock.boatX());
        int startZ = (int) Math.floor(dock.boatZ());
        Set<Long> seen = new HashSet<>();
        Deque<int[]> open = new ArrayDeque<>();
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                // A wide boat starts beside the dock, a narrow one at its berth.
                if (wide > 5 || dx == 0 && dz == 0) {
                    open.add(new int[] {startX + dx, startZ + dz});
                }
            }
        }
        while (!open.isEmpty()) {
            int[] at = open.poll();
            if (!seen.add(at[0] * 4096L + at[1])) {
                continue;
            }
            boolean fits = true;
            for (int dx = -wide / 2; dx <= wide / 2 && fits; dx++) {
                for (int dz = -wide / 2; dz <= wide / 2 && fits; dz++) {
                    int x = at[0] + dx;
                    int z = at[1] + dz;
                    fits = columns.computeIfAbsent(x * 4096L + z, key -> deep(x, z));
                }
            }
            if (!fits || closed.test(at)) {
                continue;
            }
            if (goal.test(at)) {
                return true;
            }
            for (int[] way : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                open.add(new int[] {at[0] + way[0], at[1] + way[1]});
            }
        }
        return false;
    }

    @Test
    void everyDockHasRoomForABoatAndAWayOut() {
        List<String> wrong = new ArrayList<>();
        for (Isle.Dock dock : Sea.docks()) {
            double wayX = -Math.sin(Math.toRadians(dock.boatYaw()));
            double wayZ = Math.cos(Math.toRadians(dock.boatYaw()));
            for (int along = -6; along <= 6; along++) {
                for (int side = -3; side <= 3; side++) {
                    int x = (int) Math.floor(dock.boatX() + wayX * along - wayZ * side);
                    int z = (int) Math.floor(dock.boatZ() + wayZ * along + wayX * side);
                    if (!deep(x, z)) {
                        wrong.add(dock.island() + " berth " + x + " " + z);
                    }
                }
            }
            if (!out(dock, 5)) {
                wrong.add(dock.island() + ": no way out");
            }
            if (!out(dock, 11)) {
                wrong.add(dock.island() + ": the way out is too narrow");
            }
        }
        assertTrue(wrong.isEmpty(), wrong.toString());
    }

    /** The dearest boat sails anywhere; who has only a raft must not be left out. */
    @Test
    void aRaftReachesEveryEventFromEachDockItCanUse() {
        List<String> wrong = new ArrayList<>();
        for (Isle.Dock dock : Sea.docks()) {
            if (!Boat.TRATWA.sails(dock.island().water)) {
                continue;
            }
            for (Almanac.Spot spot : Almanac.SPOTS) {
                if (!leads(
                        dock,
                        5,
                        at -> Edge.at(at[0], at[1], Boat.TRATWA)
                                .filter(edge -> edge.depth() > 0.3)
                                .isPresent(),
                        at -> Math.hypot(at[0] - spot.x(), at[1] - spot.z()) < Almanac.REACH / 2.0)) {
                    wrong.add(dock.island() + " to " + spot);
                }
            }
        }
        assertTrue(wrong.isEmpty(), wrong.toString());
    }

    /** Eleven blocks is the beam of a big ship; every way between the islands has to be as wide. */
    @Test
    void aBigShipGetsFromThePortToEveryIslandAndEveryPlaceOfTheSea() {
        int size = Sea.EAST - Sea.WEST;
        int[][] closed = new int[size + 1][size + 1];
        MAP.each((spot, block) -> {
            boolean free = Set.of("air", "water", "bubble_column", "seagrass", "kelp", "kelp_plant")
                    .contains(id(block));
            if (!free
                    && spot.y() >= Harbour.SEA - 2
                    && spot.y() <= Harbour.SEA + 11
                    && Sea.inside(spot.x(), spot.z())) {
                closed[spot.x() - Sea.WEST + 1][spot.z() - Sea.NORTH + 1] = 1;
            }
        });
        for (int x = 1; x <= size; x++) {
            for (int z = 1; z <= size; z++) {
                int column = x - 1 + Sea.WEST;
                int row = z - 1 + Sea.NORTH;
                // Inside the volcano the ground is hollow, so ground above the water does not close the way yet.
                if (Sea.floor(column, row) >= Harbour.SEA - 2 && !deep(column, row)) {
                    closed[x][z] = 1;
                }
                // From here on the sum of all closed columns to the north-west.
                closed[x][z] += closed[x - 1][z] + closed[x][z - 1] - closed[x - 1][z - 1];
            }
        }
        int half = 5;
        boolean[][] seen = new boolean[size][size];
        Deque<int[]> open = new ArrayDeque<>();
        Isle.Dock port = Sea.docks().getFirst();
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                open.add(new int[] {(int) port.boatX() + dx - Sea.WEST, (int) port.boatZ() + dz - Sea.NORTH});
            }
        }
        while (!open.isEmpty()) {
            int[] at = open.poll();
            int x = at[0];
            int z = at[1];
            if (x < half || z < half || x + half >= size || z + half >= size || seen[x][z]) {
                continue;
            }
            int inside = closed[x + half + 1][z + half + 1]
                    - closed[x - half][z + half + 1]
                    - closed[x + half + 1][z - half]
                    + closed[x - half][z - half];
            if (inside > 0) {
                continue;
            }
            seen[x][z] = true;
            for (int[] way : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                open.add(new int[] {x + way[0], z + way[1]});
            }
        }
        List<String> wrong = new ArrayList<>();
        for (Archipelago.Stop stop : Archipelago.STOPS) {
            if (!seen[stop.x() - Sea.WEST][stop.z() - Sea.NORTH]) {
                wrong.add(stop.name());
            }
        }
        for (Isle.Dock dock : Sea.docks()) {
            if (!near(seen, dock.boatX(), dock.boatZ(), 12)) {
                wrong.add("the dock of " + dock.island());
            }
        }
        for (Isle.Sight sight : new OpenSea().sights()) {
            if (!near(seen, sight.x(), sight.z(), sight.near() - 2)) {
                wrong.add(sight.id());
            }
        }
        assertTrue(wrong.isEmpty(), "no way for a big ship: " + wrong);
    }

    private static boolean near(boolean[][] seen, double x, double z, double reach) {
        for (int dx = (int) -reach; dx <= reach; dx++) {
            for (int dz = (int) -reach; dz <= reach; dz++) {
                int column = (int) x + dx - Sea.WEST;
                int row = (int) z + dz - Sea.NORTH;
                if (Math.hypot(dx, dz) <= reach
                        && column >= 0
                        && row >= 0
                        && column < seen.length
                        && row < seen.length
                        && seen[column][row]) {
                    return true;
                }
            }
        }
        return false;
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
                assertEquals("air", at(x, Harbour.DECK + 1, z), x + " " + z);
                assertEquals("air", at(x, Harbour.DECK + 2, z), x + " " + z);
            }
        }
    }

    @Test
    void theCastingDirectionsOfAllFishingPlacesAreFree() {
        for (Harbour.Place place : Sea.fishing()) {
            double wayX = -Math.sin(Math.toRadians(place.yaw()));
            double wayZ = Math.cos(Math.toRadians(place.yaw()));
            int level = (int) Math.floor(place.y() + EYES);
            for (double away = 1; away <= 8; away += 0.25) {
                int x = (int) Math.floor(place.x() + wayX * away);
                int z = (int) Math.floor(place.z() + wayZ * away);
                assertEquals("air", at(x, level, z), place.name() + ", " + away + " ahead");
                if (away >= 5) {
                    assertEquals("water", at(x, Harbour.SEA, z), place.name() + ", water " + away + " ahead");
                }
            }
        }
    }

    @Test
    void nothingHangsInTheAir() {
        List<String> wrong = loose(MAP::each);
        assertTrue(
                wrong.isEmpty(),
                wrong.size() + " loose blocks, such as "
                        + wrong.stream().limit(12).toList());
    }

    /** What would fall or break off as soon as somebody touches it. */
    static List<String> loose(Consumer<BiConsumer<Harbour.Spot, String>> blocks) {
        List<String> wrong = new ArrayList<>();
        blocks.accept((spot, block) -> {
            int x = spot.x();
            int y = spot.y();
            int z = spot.z();
            String id = id(block);
            String below = at(x, y - 1, z);
            boolean held = true;
            if (id.equals("ladder")) {
                held = block.contains("facing=north")
                        ? firm(x, y, z + 1)
                        : block.contains("facing=south")
                                ? firm(x, y, z - 1)
                                : block.contains("facing=west") ? firm(x + 1, y, z) : firm(x - 1, y, z);
            } else if (id.equals("lantern")) {
                held = block.contains("hanging=true") ? tall(at(x, y + 1, z)) > 0 : tall(below) == 1;
            } else if (id.equals("hanging_roots")) {
                held = firm(x, y + 1, z);
            } else if (id.equals("wall_torch")) {
                held = false;
            } else if (id.equals("torch")) {
                held = Joins.solid(below)
                        || id(below).endsWith("_fence")
                        || id(below).endsWith("_wall");
            } else if (ROOTED.contains(id)
                    || id.endsWith("_coral")
                    || id.endsWith("_coral_fan")
                    || id.endsWith("_carpet")) {
                held = Joins.solid(below);
            } else if (id.equals("kelp") || id.equals("kelp_plant")) {
                held = Joins.solid(below) || id(below).equals("kelp_plant");
            } else if (id.equals("tall_seagrass") || id.endsWith("_door")) {
                held = block.contains("half=lower")
                        ? Joins.solid(below)
                        : id(below).equals(id);
            } else if (id.equals("sand") || id.equals("gravel") || id.endsWith("_powder")) {
                held = tall(below) > 0;
            }
            if (!held) {
                wrong.add(block + " at " + x + " " + y + " " + z + " over " + below);
            }
        });
        return wrong;
    }

    @Test
    void everyBlockIsWrittenTheWayTheGameReadsIt() {
        assertEquals(Set.of(), misspelled(MAP::each));
    }

    static Set<String> misspelled(Consumer<BiConsumer<Harbour.Spot, String>> blocks) {
        Map<String, Set<String>> known = new HashMap<>();
        for (String entry : KNOWN.trim().split("\\s+")) {
            String[] parts = entry.split(":");
            known.put(parts[0], parts.length > 1 ? Set.of(parts[1].split(",")) : Set.of());
        }
        Set<String> wrong = new HashSet<>();
        blocks.accept((spot, block) -> {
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
        return wrong;
    }

    @Test
    void theWholeSeaIsBuiltInAMoment() {
        long start = System.nanoTime();
        new Sea();
        long took = (System.nanoTime() - start) / 1_000_000;
        assertTrue(took < 5000, took + " ms");
    }
}
