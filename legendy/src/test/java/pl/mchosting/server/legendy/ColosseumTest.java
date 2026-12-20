package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;
import static pl.mchosting.server.legendy.Colosseum.*;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The Colosseum of 2026-12: valid blocks, safe landings, every egg in sight from the spawn, the middle of the square
 * and the foot of the hatchery, and every host, stand and egg reachable on foot from the spawn without a jump.
 */
final class ColosseumTest {
    private static final LobbyCanvas CANVAS = Lobby.blocks();

    /** Block at world height y (the paving is {@link Colosseum#FLOOR}). */
    private static String block(int x, int y, int z) {
        return CANVAS.get(x, y - FLOOR, z);
    }

    private static String base(String block) {
        return LobbyCanvas.name(block);
    }

    /** Blocks a player walks through and sees through. */
    private static boolean passable(String block) {
        String name = base(block);
        return name.equals("air")
                || name.equals("light")
                || name.endsWith("_banner")
                || name.endsWith("_carpet")
                || name.equals("short_grass")
                || name.equals("fern")
                || Set.of("oxeye_daisy", "azure_bluet", "lily_of_the_valley", "allium", "cornflower", "red_tulip")
                        .contains(name);
    }

    /** A floor a player can stand on (full block, stairs or a top slab; not a fence, wall, pot or lantern). */
    private static boolean floor(String block) {
        String name = base(block);
        return !passable(block)
                && !name.endsWith("_wall")
                && !name.endsWith("_fence")
                && !name.endsWith("_bars")
                && !name.contains("lantern")
                && !name.contains("chain")
                && !name.startsWith("potted_")
                && !name.equals("flower_pot")
                && !name.equals("water")
                && !name.contains("campfire")
                && !(name.endsWith("_slab") && block.contains("bottom"));
    }

    private static boolean standable(int x, int y, int z) {
        return floor(block(x, y, z)) && passable(block(x, y + 1, z)) && passable(block(x, y + 2, z));
    }

    private static int floorBlock(Spot spot) {
        return (int) Math.floor(FLOOR + spot.y());
    }

    // ------------------------------------------------------------------ blocks

    private static final Set<String> BOOL = Set.of("true", "false");
    private static final Set<String> SIDES = Set.of("north", "south", "east", "west");
    private static final Set<String> ALL_SIDES = Set.of("north", "south", "east", "west", "up", "down");
    private static final Set<String> AXES = Set.of("x", "y", "z");

    /** The properties a block of this name has in Minecraft 26.3, with their values; unknown blocks have none. */
    private static Map<String, Set<String>> schema(String name) {
        Map<String, Set<String>> s = new HashMap<>();
        if (name.endsWith("_stairs")) {
            s.put("facing", SIDES);
            s.put("half", Set.of("top", "bottom"));
            s.put("shape", Set.of("straight", "inner_left", "inner_right", "outer_left", "outer_right"));
            s.put("waterlogged", BOOL);
        } else if (name.endsWith("_slab")) {
            s.put("type", Set.of("top", "bottom", "double"));
            s.put("waterlogged", BOOL);
        } else if (name.endsWith("_wall_banner")) {
            s.put("facing", SIDES);
        } else if (name.endsWith("_wall")) {
            s.put("up", BOOL);
            for (String side : SIDES) s.put(side, Set.of("none", "low", "tall"));
            s.put("waterlogged", BOOL);
        } else if (name.endsWith("_fence") || name.endsWith("_bars")) {
            for (String side : SIDES) s.put(side, BOOL);
            s.put("waterlogged", BOOL);
        } else if (name.endsWith("lantern") && !name.equals("sea_lantern")) {
            s.put("hanging", BOOL);
            s.put("waterlogged", BOOL);
        } else if (name.endsWith("chain")) {
            s.put("axis", AXES);
            s.put("waterlogged", BOOL);
        } else if (name.endsWith("_trapdoor")) {
            s.put("facing", SIDES);
            s.put("half", Set.of("top", "bottom"));
            s.put("open", BOOL);
            s.put("powered", BOOL);
            s.put("waterlogged", BOOL);
        } else if (name.endsWith("_pillar")
                || name.endsWith("_log")
                || name.endsWith("_wood")
                || name.equals("hay_block")) {
            s.put("axis", AXES);
        } else if (name.endsWith("_leaves")) {
            s.put("distance", Set.of("1", "2", "3", "4", "5", "6", "7"));
            s.put("persistent", BOOL);
            s.put("waterlogged", BOOL);
        } else if (name.equals("light")) {
            Set<String> levels = new HashSet<>();
            for (int i = 0; i <= 15; i++) levels.add(Integer.toString(i));
            s.put("level", levels);
            s.put("waterlogged", BOOL);
        } else if (name.endsWith("campfire")) {
            s.put("facing", SIDES);
            s.put("lit", BOOL);
            s.put("signal_fire", BOOL);
            s.put("waterlogged", BOOL);
        } else if (name.endsWith("anvil") || name.equals("loom") || name.equals("carved_pumpkin")) {
            s.put("facing", SIDES);
        } else if (name.equals("lectern")) {
            s.put("facing", SIDES);
            s.put("has_book", BOOL);
            s.put("powered", BOOL);
        } else if (name.equals("barrel")) {
            s.put("facing", ALL_SIDES);
            s.put("open", BOOL);
        } else if (name.equals("grindstone")) {
            s.put("face", Set.of("floor", "wall", "ceiling"));
            s.put("facing", SIDES);
        } else if (name.endsWith("furnace") || name.equals("smoker")) {
            s.put("facing", SIDES);
            s.put("lit", BOOL);
        } else if (name.endsWith("candle")) {
            s.put("candles", Set.of("1", "2", "3", "4"));
            s.put("lit", BOOL);
            s.put("waterlogged", BOOL);
        } else if (name.equals("chiseled_bookshelf")) {
            s.put("facing", SIDES);
            for (int i = 0; i < 6; i++) s.put("slot_" + i + "_occupied", BOOL);
        } else if (name.equals("grass_block") || name.equals("podzol") || name.equals("mycelium")) {
            s.put("snowy", BOOL);
        }
        return s;
    }

    @Test
    void everyBlockIsAKnownMaterialWithValidProperties() {
        assertTrue(CANVAS.states().size() > 50);
        for (String state : CANVAS.states()) {
            String name = base(state);
            assertDoesNotThrow(() -> org.bukkit.Material.valueOf(name.toUpperCase(Locale.ROOT)), name);
            if (!state.contains("[")) continue;
            assertTrue(state.endsWith("]"), state);
            Map<String, Set<String>> schema = schema(name);
            Set<String> keys = new HashSet<>();
            for (String pair :
                    state.substring(state.indexOf('[') + 1, state.length() - 1).split(",")) {
                String[] kv = pair.split("=");
                assertEquals(2, kv.length, state);
                assertTrue(keys.add(kv[0]), "property twice in " + state);
                assertTrue(schema.containsKey(kv[0]), "no property " + kv[0] + " on " + name);
                assertTrue(schema.get(kv[0]).contains(kv[1]), "bad value in " + state);
            }
        }
    }

    /**
     * The chunk generator places blocks without asking their neighbours, so anything that pops off without support
     * (lanterns, banners, carpets, plants, candles) must already stand on or hang from something.
     */
    @Test
    void attachedBlocksHaveSomethingToHoldOn() {
        int s = LobbyCanvas.SIZE;
        for (int x = -s; x <= s; x++)
            for (int z = -s; z <= s; z++)
                for (int h = LobbyCanvas.LOW + 1; h < LobbyCanvas.HIGH; h++) {
                    String state = CANVAS.get(x, h, z), name = base(state);
                    if (name.equals("air")) continue;
                    String at = name + " at " + x + "," + h + "," + z;
                    String below = CANVAS.get(x, h - 1, z), above = CANVAS.get(x, h + 1, z);
                    if (name.endsWith("lantern") && !name.equals("sea_lantern")) {
                        if (state.contains("hanging=true")) assertFalse(CANVAS.air(x, h + 1, z), at + " hangs");
                        else assertFalse(CANVAS.air(x, h - 1, z) || passable(below), at + " stands");
                    } else if (name.endsWith("_wall_banner")) {
                        String facing = property(state, "facing");
                        int[] d = LobbyPalette.step(facing);
                        String behind = CANVAS.get(x - d[0], h, z - d[1]);
                        assertFalse(passable(behind), at + " hangs on a wall");
                    } else if (name.endsWith("_carpet")
                            || name.endsWith("candle")
                            || name.startsWith("potted_")
                            || name.equals("short_grass")
                            || Set.of("oxeye_daisy", "azure_bluet", "lily_of_the_valley", "allium", "cornflower")
                                    .contains(name)) {
                        assertFalse(passable(below), at + " stands on something");
                    } else if (name.equals("iron_chain")) {
                        assertFalse(passable(above) && passable(below), at + " is held");
                    }
                }
    }

    private static String property(String state, String key) {
        for (String pair :
                state.substring(state.indexOf('[') + 1, state.length() - 1).split(","))
            if (pair.startsWith(key + "=")) return pair.substring(key.length() + 1);
        return null;
    }

    @Test
    void theChunkGeneratorReadsTheSameBlocks() {
        Map<Integer, String> column = new HashMap<>();
        Lobby.column(GUILD.x(), GUILD.z() + 6, (y, b) -> column.put(y, b));
        for (var e : column.entrySet())
            assertEquals(block(GUILD.x(), e.getKey(), GUILD.z() + 6), e.getValue(), "y " + e.getKey());
        assertFalse(column.isEmpty());
    }

    // ------------------------------------------------------------------ landings and hosts

    @Test
    void compassLandingsAreSafeAndLookAtTheirStand() {
        for (Stand stand : Stand.values()) {
            Spot spot = spot(stand);
            int x = (int) spot.x(), z = (int) spot.z();
            assertEquals(x, spot.x(), stand + " x is a whole block");
            assertEquals(z, spot.z(), stand + " z is a whole block");
            assertTrue(contains(x, z), stand + " inside the walls");
            assertTrue(standable(x, floorBlock(spot), z), stand + " stands on a floor with room above");
            for (Host host : HOSTS)
                assertTrue(Math.hypot(host.x() - x, host.z() - z) > 1.5, stand + " not inside a host");
            for (Showpiece piece : SHOWPIECES)
                assertTrue(
                        Math.hypot(piece.x() - x, piece.z() - z) > 1.5 || piece.y() - piece.scale() / 2 > 3,
                        stand + " not inside a floating model");
        }
        for (Stand stand : new Stand[] {Stand.ARMORY, Stand.COMPANIONS, Stand.GUILD, Stand.CHALLENGES, Stand.RANKING}) {
            Spot spot = spot(stand);
            Host host = java.util.Arrays.stream(HOSTS)
                    .min(java.util.Comparator.comparingDouble(h -> Math.hypot(h.x() - spot.x(), h.z() - spot.z())))
                    .orElseThrow();
            double yaw = Math.toDegrees(Math.atan2(-(host.x() - spot.x()), host.z() - spot.z()));
            assertEquals(0, Math.abs(Math.IEEEremainder(yaw - spot.yaw(), 360)), 1, stand + " looks at its host");
            assertTrue(Math.abs(spot.pitch()) < 15, stand + " looks ahead");
            assertNull(
                    sight(eye(spot), new double[] {host.x(), FLOOR + 1 + host.y() + 1.8, host.z()}, -1),
                    stand + " sees its host");
        }
        assertEquals(180, spot(Stand.SPAWN).yaw(), "the spawn looks north over the square");
        assertEquals(180, spot(Stand.HATCHERY).yaw(), "the hatchery spot looks north at the terraces");
    }

    @Test
    void hostsStandOnFloorsAndStationsAreFoundFromTheirLandings() {
        for (Host host : HOSTS) {
            int x = (int) host.x(), z = (int) host.z();
            assertTrue(standable(x, (int) (FLOOR + host.y()), z), "host " + host.station() + " has a floor");
            Point landing = landing(host.station());
            assertEquals(host.station(), station(landing.x(), landing.z()), "station " + host.station());
            assertTrue(standable(landing.x(), FLOOR, landing.z()), "landing of host " + host.station());
            // The host looks at its landing, so a player there sees its face.
            double yaw = Math.toDegrees(Math.atan2(-(landing.x() - host.x()), landing.z() - host.z()));
            assertEquals(
                    0, Math.abs(Math.IEEEremainder(yaw - host.yaw(), 360)), 25, "host " + host.station() + " faces");
        }
        assertEquals(TRENING, station(DUMMY.x() + 3, DUMMY.z()));
        assertEquals(-1, station(0, 0));
        assertEquals(-1, station(0, 42));
    }

    // ------------------------------------------------------------------ eggs

    @Test
    void everyEggHasItsOwnPedestalLandingAndPlaque() {
        Set<Point> pedestals = new HashSet<>();
        int[] perRow = new int[ROWS];
        for (int id = 0; id < 100; id++) {
            Point egg = egg(id);
            assertTrue(pedestals.add(egg), "egg " + id + " has its own pedestal");
            assertEquals(id, eggAt(egg.x(), egg.z()));
            assertEquals(eggRow(id), terrace(egg.x(), egg.z()), "egg " + id + " on its terrace");
            if (id > 0) assertTrue(eggRow(id) >= eggRow(id - 1), "rarer eggs stand higher: " + id);
            perRow[eggRow(id)]++;
            int top = FLOOR + pedestalTop(id);
            assertEquals("gold_block", block(egg.x(), top, egg.z()), "pedestal of egg " + id);
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    assertFalse(passable(block(egg.x() + dx, top, egg.z() + dz)), "3x3 pedestal " + id);
                    assertEquals(id, pedestalAt(egg.x() + dx, egg.z() + dz), "pedestal " + id + " alone");
                }
            for (int h = 1; h <= 3; h++) assertTrue(passable(block(egg.x(), top + h, egg.z())), "room above " + id);
            Point landing = eggLanding(id);
            int floor = FLOOR + floorRise(landing.x(), landing.z());
            assertTrue(standable(landing.x(), floor, landing.z()), "landing " + id);
            assertEquals(id, eggNear(landing.x(), floorRise(landing.x(), landing.z()), landing.z(), 0, 0));
            Spot look = eggSpot(id);
            double yaw = Math.toDegrees(Math.atan2(-(egg.x() - landing.x()), egg.z() - landing.z()));
            assertEquals(0, Math.abs(Math.IEEEremainder(yaw - look.yaw(), 360)), 1);
            for (int other = 0; other < id; other++) {
                Spot a = plaque(id), b = plaque(other);
                assertTrue(
                        Math.hypot(a.x() - b.x(), a.z() - b.z()) > .8 || Math.abs(a.y() - b.y()) > .5,
                        "plaques of " + id + " and " + other + " overlap");
            }
        }
        for (int row = 0; row < ROWS; row++) assertTrue(perRow[row] >= 6, "terrace " + row + " has eggs");
    }

    /** Eye of a player standing on a spot. */
    private static double[] eye(Spot spot) {
        return new double[] {spot.x(), FLOOR + 1 + spot.y() + 1.62, spot.z()};
    }

    /** Points on the visible outline of an egg: three heights, three across. */
    private static double[][] samples(int id, double[] eye) {
        Point egg = egg(id);
        double s = eggScale(id), bottom = FLOOR + 1 + pedestalTop(id) + .05;
        double dx = egg.x() - eye[0], dz = egg.z() - eye[2], d = Math.hypot(dx, dz);
        double px = -dz / d, pz = dx / d;
        double[][] points = new double[9][];
        int n = 0;
        for (double fy : new double[] {.25, .55, .85})
            for (double fx : new double[] {-.22, 0, .22})
                points[n++] = new double[] {egg.x() + px * fx * s, bottom + fy * s * 15 / 16, egg.z() + pz * fx * s};
        return points;
    }

    /** What stands between the eye and the point: a block, another egg or a plaque; null when nothing. */
    private static String sight(double[] eye, double[] target, int self) {
        double dx = target[0] - eye[0], dy = target[1] - eye[1], dz = target[2] - eye[2];
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        for (double t = .3; t < length - .6; t += .05) {
            double x = eye[0] + dx * t / length, y = eye[1] + dy * t / length, z = eye[2] + dz * t / length;
            // Block coordinates: the local block x covers x - .5 .. x + .5 (the centre is the middle of a block).
            String b = block((int) Math.floor(x + .5), (int) Math.floor(y), (int) Math.floor(z + .5));
            String name = base(b);
            boolean half = name.endsWith("_slab") && !b.contains("double");
            boolean upper = y - Math.floor(y) >= .5;
            if (half && (b.contains("type=top") != upper)) continue; // past the empty half of a slab
            if (!passable(b) && !name.contains("lantern") && !name.contains("chain")) return "block " + b;
            if (self < 0) continue;
            for (int id = 0; id < 100; id++) {
                if (id == self) continue;
                Point egg = egg(id);
                double s = eggScale(id), bottom = FLOOR + 1 + pedestalTop(id) + .05;
                double ex = (x - egg.x()) / (.4 * s),
                        ey = (y - bottom - .5 * s) / (.5 * s),
                        ez = (z - egg.z()) / (.4 * s);
                if (ex * ex + ey * ey + ez * ez < 1) return "egg " + id;
                Spot p = plaque(id);
                if (Math.hypot(x - p.x(), z - p.z()) < .35 && Math.abs(y - (FLOOR + 1 + p.y())) < .2)
                    return "plaque " + id;
            }
        }
        return null;
    }

    /**
     * Every egg shows its upper part (the three highest of its nine points) from a spot, and at least {@code needed}
     * points in all. On terraces two blocks high the eggs of a lower row may cover the feet of the row behind from a
     * player standing on the square; the layout staggers the rows so that the tops always stay free. With
     * {@code framed} every egg also fits in the first view of a player landing there (70° field of view, 16:9).
     */
    private static void eggsInSight(Stand stand, int needed, boolean framed) {
        Spot spot = spot(stand);
        List<String> hidden = new ArrayList<>();
        double[] eye = eye(spot);
        double fov = 70, aspect = 16 / 9.0;
        double halfWide = Math.toDegrees(Math.atan(Math.tan(Math.toRadians(fov / 2)) * aspect));
        for (int id = 0; id < 100; id++) {
            int seen = 0, top = 0, n = 0;
            String by = null;
            for (double[] point : samples(id, eye)) {
                String hit = sight(eye, point, id);
                if (hit == null) {
                    seen++;
                    if (n >= 6) top++;
                } else by = hit;
                n++;
                if (!framed) continue;
                double dx = point[0] - eye[0], dz = point[2] - eye[2], dy = point[1] - eye[1];
                double yaw = Math.toDegrees(Math.atan2(-dx, dz));
                double pitch = -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
                assertTrue(Math.abs(Math.IEEEremainder(yaw - spot.yaw(), 360)) < halfWide - 3, stand + " egg " + id);
                assertTrue(Math.abs(pitch - spot.pitch()) < fov / 2 - 3, stand + " egg " + id + " high");
            }
            if (seen < needed || top < 3) hidden.add(id + " by " + by + " (" + seen + "/9, top " + top + ")");
        }
        assertTrue(hidden.isEmpty(), stand + " does not see eggs " + hidden);
    }

    @Test
    void everyEggIsInSightFromTheHatcheryFoot() {
        eggsInSight(Stand.HATCHERY, 3, false);
    }

    @Test
    void everyEggIsInSightFromTheMiddleOfTheSquare() {
        eggsInSight(Stand.CENTER, 4, false);
    }

    @Test
    void everyEggIsInSightFromTheSpawn() {
        eggsInSight(Stand.SPAWN, 6, true);
    }

    @Test
    void signsAndFloatingModelsKeepTheEggsInSight() {
        for (Stand stand : new Stand[] {Stand.SPAWN, Stand.CENTER, Stand.HATCHERY}) {
            double[] eye = eye(spot(stand));
            for (int id = 0; id < 100; id++)
                for (double[] point : samples(id, eye)) {
                    for (Showpiece piece : SHOWPIECES)
                        assertFalse(
                                crosses(eye, point, piece.x(), FLOOR + 1 + piece.y(), piece.z(), piece.scale() * .5),
                                piece.model() + " hides egg " + id + " from " + stand);
                    for (Sign sign : SIGNS)
                        assertFalse(
                                crosses(eye, point, sign.x(), FLOOR + 1 + sign.y() + .3, sign.z(), 1.4),
                                "a sign hides egg " + id + " from " + stand);
                }
        }
    }

    /** Whether the segment from eye to point passes within {@code radius} of a centre. */
    private static boolean crosses(double[] eye, double[] point, double cx, double cy, double cz, double radius) {
        double dx = point[0] - eye[0], dy = point[1] - eye[1], dz = point[2] - eye[2];
        double t = ((cx - eye[0]) * dx + (cy - eye[1]) * dy + (cz - eye[2]) * dz) / (dx * dx + dy * dy + dz * dz);
        t = Math.clamp(t, 0, 1);
        double x = eye[0] + dx * t - cx, y = eye[1] + dy * t - cy, z = eye[2] + dz * t - cz;
        return x * x + y * y + z * z < radius * radius;
    }

    // ------------------------------------------------------------------ walking

    /**
     * Every block a player reaches from the spawn by walking: level steps, drops of up to three blocks, and one block
     * up only onto stairs entered from their low side (no jumps).
     */
    private static Set<Long> walkable() {
        Set<Long> seen = new HashSet<>();
        var queue = new ArrayDeque<int[]>();
        Spot spawn = spot(Stand.SPAWN);
        queue.add(new int[] {(int) spawn.x(), floorBlock(spawn), (int) spawn.z()});
        String[] directions = {"east", "west", "south", "north"};
        int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int[] at = queue.poll();
            if (!seen.add(key(at[0], at[1], at[2]))) continue;
            for (int i = 0; i < 4; i++)
                for (int dy = -3; dy <= 1; dy++) {
                    int x = at[0] + steps[i][0], y = at[1] + dy, z = at[2] + steps[i][1];
                    if (!contains(x, z) || !standable(x, y, z) || seen.contains(key(x, y, z))) continue;
                    // A drop needs room to fall past the edge.
                    if (dy < 0 && !passable(block(x, at[1] + 1, z))) continue;
                    if (dy == 1) {
                        String target = block(x, y, z);
                        boolean stairs = base(target).endsWith("_stairs") && target.contains("half=bottom");
                        if (!stairs) continue;
                        String facing = property(target, "facing");
                        if (facing.equals(LobbyPalette.opposite(directions[i]))) continue; // its high side
                        if (!passable(block(at[0], at[1] + 3, at[2]))) continue; // head room on the way up
                    }
                    queue.add(new int[] {x, y, z});
                }
        }
        return seen;
    }

    @Test
    void everyStandEggAndHostCanBeWalkedToFromTheSpawnWithoutJumping() {
        Set<Long> seen = walkable();
        for (Stand stand : Stand.values()) {
            Spot spot = spot(stand);
            assertTrue(seen.contains(key((int) spot.x(), floorBlock(spot), (int) spot.z())), stand + " reachable");
        }
        for (int id = 0; id < 100; id++) {
            Point landing = eggLanding(id);
            assertTrue(
                    seen.contains(key(landing.x(), FLOOR + floorRise(landing.x(), landing.z()), landing.z())),
                    "egg " + id + " reachable");
        }
        for (Host host : HOSTS) {
            Point landing = landing(host.station());
            assertTrue(seen.contains(key(landing.x(), FLOOR, landing.z())), "host " + host.station() + " reachable");
        }
    }

    private static long key(int x, int y, int z) {
        return ((long) (x + 512) << 32) | ((long) (y + 512) << 16) | (z + 512);
    }

    // ------------------------------------------------------------------ the ring

    @Test
    void wallsGateBastionsAndZonesFitTogether() {
        assertTrue(WALL_INNER < WALL_RADIUS);
        assertEquals("air", base(block(0, FLOOR + 1, 0)), "nothing in the middle of the rose");
        // The middle arch of the gate is open from the square and shut on the outside.
        for (int h = 1; h <= 9; h++) assertTrue(passable(block(0, FLOOR + h, LobbyGate.FACE + 2)), "gate open " + h);
        assertFalse(passable(block(0, FLOOR + 3, LobbyGate.FACE + LobbyGate.DEPTH - 1)), "gate door");
        assertEquals("iron_bars", base(block(LobbyGate.HALF - 4, FLOOR + 3, LobbyGate.FACE + LobbyGate.DEPTH - 1)));
        assertFalse(passable(block(0, FLOOR + WALL_HEIGHT - 2, -WALL_INNER - 3)), "wall top in the north");
        assertFalse(passable(block(WALL_INNER + 3, FLOOR + WALL_HEIGHT - 2, 0)), "wall top in the east");
        for (Bastion b : BASTIONS) {
            assertTrue(Math.hypot(b.x(), b.z()) > WALL_RADIUS, "bastion outside the ring");
            assertEquals(0, Math.abs(Math.IEEEremainder(Math.toDegrees(Math.atan2(b.x(), -b.z())) - b.yaw(), 360)), 1);
            for (int dx = -b.half() + 1; dx < b.half(); dx++)
                for (int dz = -b.half() + 1; dz < b.half(); dz++) {
                    assertTrue(floor(block(b.x() + dx, FLOOR + b.top(), b.z() + dz)), "bastion roof");
                    for (int h = 1; h <= 8; h++)
                        assertTrue(
                                passable(block(b.x() + dx, FLOOR + b.top() + h, b.z() + dz)), "sky over the bastion");
                }
            // Joined to the ring: the bastion's inner corner stands in the wall.
            int cx = b.x() - Integer.signum(b.x()) * b.half(), cz = b.z() - Integer.signum(b.z()) * b.half();
            assertTrue(Math.hypot(cx, cz) < WALL_RADIUS, "bastion grows out of the wall");
        }
        for (Showpiece piece : SHOWPIECES)
            assertTrue(
                    passable(block((int) Math.rint(piece.x()), (int) Math.floor(FLOOR + 1 + piece.y()), (int)
                            Math.rint(piece.z()))),
                    piece.model() + " floats in the air");
        for (Prop prop : PROPS) {
            int x = (int) Math.rint(prop.x()), z = (int) Math.rint(prop.z());
            assertTrue(passable(block(x, (int) Math.floor(FLOOR + 1 + prop.y()), z)), prop.model() + " in the air");
            assertFalse(passable(block(x, (int) Math.floor(FLOOR + prop.y()), z)), prop.model() + " on the podium");
        }
        assertEquals("anvil", base(block((int) ANVIL[0], FLOOR + 1, (int) ANVIL[2])), "sparks fly off the anvil");
        for (Sign sign : SIGNS)
            assertTrue(
                    passable(block((int) Math.rint(sign.x()), (int) Math.floor(FLOOR + 1 + sign.y()), (int)
                            Math.rint(sign.z()))),
                    "sign at " + sign);
        assertTrue(contains(DUMMY.x(), DUMMY.z()));
    }

    @Test
    void theSquareIsOpenAndTheHallsAreShelters() {
        // An open middle: nothing stands on the paving within the rose and along the main road.
        for (int x = -16; x <= 16; x++)
            for (int z = -16; z <= 16; z++)
                if (Math.hypot(x, z) < 16) assertEquals("air", base(block(x, FLOOR + 1, z)), x + "," + z);
        for (int z = 17; z < LobbyGate.FACE; z++)
            for (int x = -4; x <= 4; x++) assertTrue(passable(block(x, FLOOR + 1, z)), "main road " + x + "," + z);
        // Each hall has a roof over its host.
        for (int station : new int[] {KUZNIA, EWOLUCJE, GILDIA, PROBY}) {
            Host host = HOSTS[station];
            int x = (int) host.x(), z = (int) host.z();
            boolean roof = false;
            for (int h = 3; h <= 16; h++) roof |= !passable(block(x, FLOOR + h, z));
            assertTrue(roof, "host " + station + " under a roof");
        }
    }

    @Test
    void lobbyBuildsQuickly() {
        long start = System.nanoTime();
        LobbyCanvas again = Lobby.build();
        long ms = (System.nanoTime() - start) / 1_000_000;
        assertEquals(CANVAS.states().size(), again.states().size(), "the same blocks every time");
        assertTrue(ms < 5000, "built in " + ms + " ms");
    }

    // ------------------------------------------------------------------ helpers of the lobby

    @Test
    void weatherStopsOnlyNaturalSnowAndIce() {
        assertTrue(Weather.legends("legendy_koloseum_v6"));
        assertTrue(Weather.legends(LegendyPlugin.COLOSSEUM_WORLD));
        assertFalse(Weather.legends("world"));
        assertTrue(Weather.blocked("SNOW", false));
        assertTrue(Weather.blocked("ICE", false));
        assertFalse(Weather.blocked("SNOW", true));
        assertFalse(Weather.blocked("OBSIDIAN", false));
        assertFalse(Weather.blocked("STONE", false));
    }

    @Test
    void hoverStaysAboveRestAndTurnsSmoothly() {
        Hover spin = new Hover(.3f, 20, 0, 1.5f), sway = new Hover(.3f, 0, 12, 0);
        float turn = spin.turn(0);
        for (int second = 0; second < 100; second++) {
            assertTrue(spin.lift(second) >= 0 && spin.lift(second) <= .3f + 1e-6);
            float next = spin.turnAfter(turn, second + 1);
            assertEquals(Math.toRadians(20), next - turn, 1e-4);
            turn = next;
            assertTrue(Math.abs(sway.turn(second)) <= Math.toRadians(12) + 1e-6);
        }
    }
}
