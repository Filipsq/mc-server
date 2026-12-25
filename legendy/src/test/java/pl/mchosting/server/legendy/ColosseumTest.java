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
 * The Colosseum of 2026-12: valid blocks, safe landings, the hatchery's display (every egg on its step, in sight and
 * within a flat alley), and every host, stand and egg reachable on foot from the spawn without a jump.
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
                && !name.equals("lantern")
                && !name.equals("soul_lantern")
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
        } else if (name.endsWith("lightning_rod")) {
            s.put("facing", ALL_SIDES);
            s.put("powered", BOOL);
            s.put("waterlogged", BOOL);
        } else if (name.equals("end_rod")) {
            s.put("facing", ALL_SIDES);
        } else if (name.equals("chorus_plant")) {
            for (String side : ALL_SIDES) s.put(side, BOOL);
        } else if (name.equals("chorus_flower")) {
            s.put("age", Set.of("0", "1", "2", "3", "4", "5"));
        } else if (name.equals("amethyst_cluster") || name.endsWith("_amethyst_bud")) {
            s.put("facing", ALL_SIDES);
            s.put("waterlogged", BOOL);
        } else if (name.endsWith("_pillar")
                || name.endsWith("_froglight")
                || name.equals("bamboo_block")
                || name.equals("bone_block")
                || name.equals("basalt")
                || name.equals("polished_basalt")
                || name.equals("deepslate")
                || name.endsWith("_log")
                || name.endsWith("_wood")
                || name.equals("muddy_mangrove_roots")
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
        } else if (name.equals("pointed_dripstone")) {
            s.put("thickness", Set.of("tip", "tip_merge", "frustum", "middle", "base"));
            s.put("vertical_direction", Set.of("up", "down"));
            s.put("waterlogged", BOOL);
        } else if (name.startsWith("cave_vines")) {
            // Only vines as old as this one stay as long as they are.
            if (name.equals("cave_vines")) s.put("age", Set.of("25"));
            s.put("berries", BOOL);
        } else if (name.equals("lava") || name.equals("water")) {
            // 0 is a source, 8 falls straight down.
            s.put("level", Set.of("0", "8"));
        }
        return s;
    }

    @Test
    void everyBlockIsAKnownMaterialWithValidProperties() {
        assertTrue(CANVAS.states().size() > 50);
        CANVAS.states().forEach(ColosseumTest::assertPlaceable);
    }

    /** The server stops when a chunk generator asks for a block or a property that does not exist. */
    static void assertPlaceable(String state) {
        String name = base(state);
        assertDoesNotThrow(() -> org.bukkit.Material.valueOf(name.toUpperCase(Locale.ROOT)), name);
        if (!state.contains("[")) return;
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
        assertEquals(180, spot(Stand.HATCHERY).yaw(), "the hatchery spot looks north at the display");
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

    private static final HatcheryLayout.Arc ARC = HatcheryLayout.arc();
    private static final double EGG_H = HatcheryLayout.EGG_HEIGHT, EGG_W = HatcheryLayout.EGG_WIDTH;

    /** World height of a height above the paving's top. */
    private static double world(double height) {
        return FLOOR + 1 + height;
    }

    /** Block that holds a point; the local block x covers x - .5 .. x + .5. */
    private static String blockAt(double x, double y, double z) {
        return block((int) Math.floor(x + .5), (int) Math.floor(y), (int) Math.floor(z + .5));
    }

    /** Whether a point is in the open: in no block, or in the empty half of a slab. */
    private static boolean open(double x, double y, double z) {
        String b = blockAt(x, y, z);
        if (passable(b)) return true;
        boolean half = base(b).endsWith("_slab") && !b.contains("double");
        return half && b.contains("type=top") != (y - Math.floor(y) >= .5);
    }

    private static boolean inSector(int x, int z) {
        return z < 0 && Math.abs(focusAngle(x, z)) <= SECTOR;
    }

    @Test
    void everyEggStandsOnItsStepWithRoomAround() {
        assertEquals(HatcheryLayout.EGGS, ARC.eggs());
        for (int id = 0; id < ARC.eggs(); id++) {
            HatcheryLayout.Slot slot = ARC.slot(id);
            String under = blockAt(slot.x(), world(HatcheryLayout.BASE[slot.tier()] - .25), slot.z());
            assertEquals(slot.tier() == 0 ? "smooth_stone_slab" : "smooth_stone", base(under), "step of egg " + id);
            assertEquals(
                    HatcheryLayout.BASE[slot.tier()] + HatcheryLayout.PLATE, slot.y(), "egg " + id + " on its step");
            // The whole shell is in the open: no step, wall or decoration cuts into it.
            for (double fy : new double[] {.06, .25, .5, .75, .95}) {
                double wide = EGG_W / 2 * Math.sqrt(1 - Math.pow(2 * fy - 1, 2));
                for (int i = 0; i < 12; i++) {
                    double x = slot.x() + wide * Math.cos(i * Math.PI / 6),
                            z = slot.z() + wide * Math.sin(i * Math.PI / 6);
                    assertTrue(open(x, world(slot.y() + fy * EGG_H), z), "egg " + id + " is clear at " + fy);
                }
            }
            for (double up = .3; up < 3; up += .5)
                assertTrue(open(slot.x(), world(slot.y() + EGG_H + up), slot.z()), "room above egg " + id);
            // Lit by the hidden light of its step.
            boolean lit = false;
            int bx = (int) Math.floor(slot.x() + .5), bz = (int) Math.floor(slot.z() + .5);
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++)
                    for (int h = 1; h <= 4; h++)
                        lit |= base(block(bx + dx, FLOOR + h, bz + dz)).equals("light");
            assertTrue(lit, "egg " + id + " has light");
        }
    }

    @Test
    void theAlleyIsFlatAndNothingStandsBetweenTheRegions() {
        double front = HatcheryLayout.FRONT, alley = HatcheryLayout.ALLEY;
        assertTrue(alley >= 5, "at least five blocks to walk in front of the display");
        for (int x = -WALL_INNER; x <= WALL_INNER; x++)
            for (int z = -WALL_INNER; z < 0; z++) {
                double d = Math.hypot(x, z);
                if (!inSector(x, z)) continue;
                if (d >= front - alley && d <= front) {
                    assertTrue(floor(block(x, FLOOR, z)), "alley paving " + x + "," + z);
                    for (int h = 1; h <= 6; h++) assertTrue(passable(block(x, FLOOR + h, z)), "alley " + x + "," + z);
                }
                // In front of the back wall nothing is higher than the two steps: no walls, posts or doors.
                if (d >= front - alley && d < LobbyHatchery.BACK_WALL)
                    for (int h = 3; h <= 14; h++)
                        assertTrue(passable(block(x, FLOOR + h, z)), "open over the eggs " + x + "," + h + "," + z);
            }
        // The hatchery itself builds nothing in front of its lower step (the quick stations stand at radius 37).
        LobbyCanvas alone = new LobbyCanvas();
        LobbyHatchery.build(alone);
        for (int x = -WALL_INNER; x <= WALL_INNER; x++)
            for (int z = -WALL_INNER; z <= WALL_INNER; z++)
                if (Math.hypot(x, z) < front)
                    assertEquals(LobbyCanvas.LOW - 1, alone.top(x, z), "hatchery block at " + x + "," + z);
    }

    @Test
    void theDisplayKeepsClearOfTheYardsAndHalls() {
        for (int x = -WALL_INNER; x <= WALL_INNER; x++)
            for (int z = -WALL_INNER; z < 0; z++) {
                double d = Math.hypot(x, z), past = (Math.abs(focusAngle(x, z)) - SECTOR) * d;
                if (d < LobbyHatchery.LOWER || d >= WALL_INNER || past >= LobbyHatchery.CHEEK) continue;
                for (Point yard : new Point[] {DUMMY, GARDEN})
                    assertTrue(Math.hypot(x - yard.x(), z - yard.z()) > YARD + 1, "yard at " + x + "," + z);
                for (Host host : HOSTS)
                    assertTrue(Math.hypot(x - host.x(), z - host.z()) > 4, "host " + host.station() + " has room");
                for (Frame hall : HALLS)
                    assertTrue(Math.hypot(x - hall.x(), z - hall.z()) > 20, "hall front at " + x + "," + z);
            }
    }

    @Test
    void bannersAndNamesHangBehindAndAboveTheEggs() {
        var banners = HatcheryDecor.banners();
        var names = HatcheryDecor.names();
        assertEquals(HatcheryLayout.REGIONS, banners.size());
        assertEquals(HatcheryLayout.REGIONS, names.size());
        assertEquals(ARC.eggs(), HatcheryDecor.plates().size());
        assertEquals(HatcheryLayout.REGIONS, HatcheryDecor.COLOR.length);
        assertEquals("#4CAF50", HatcheryDecor.hex(0));
        double eggTop = HatcheryLayout.BASE[1] + HatcheryLayout.PLATE + EGG_H;
        for (var banner : banners) {
            assertEquals("mchosting:legendy/region/banner" + banner.region(), banner.model());
            assertTrue(banner.bottom() > eggTop + .5, "banner " + banner.region() + " hangs over the eggs");
            double half = banner.scale() * HatcheryDecor.BANNER_WIDTH / 2, d = Math.hypot(banner.x(), banner.z());
            double tx = -banner.z() / d, tz = banner.x() / d;
            for (double u = -half; u <= half; u += half / 2)
                for (double y = banner.bottom() + .1; y < banner.y(); y += .45) {
                    double x = banner.x() + tx * u, z = banner.z() + tz * u;
                    assertTrue(open(x, world(y), z), "banner " + banner.region() + " in the open");
                    boolean backed = false;
                    for (double back = .2; back <= 1.6; back += .2)
                        backed |= !passable(blockAt(x * (1 + back / d), world(y), z * (1 + back / d)));
                    assertTrue(backed, "banner " + banner.region() + " hangs on the wall");
                }
            assertEquals(banner.region(), HatcheryLayout.regionAt(banner.x() * .9, banner.z() * .9));
            if (banner.region() > 0) {
                var before = banners.get(banner.region() - 1);
                assertTrue(Math.hypot(banner.x() - before.x(), banner.z() - before.z()) > 8, "banners apart");
                assertTrue(focusAngle(banner.x(), banner.z()) > focusAngle(before.x(), before.z()), "west to east");
            }
        }
        for (var name : names) {
            assertEquals(Atlas.REGIONS[name.region()], name.text());
            assertEquals(HatcheryDecor.COLOR[name.region()], name.color());
            assertTrue(name.y() >= banners.get(name.region()).y(), "name over its banner");
            assertTrue(open(name.x(), world(name.y() + .1), name.z()), "name " + name.region() + " in the open");
            // About .15 of a block per letter at scale 1: the longest name fits its region's stretch of the wall.
            double arcWidth = (ARC.edge(name.region() + 1) - ARC.edge(name.region())) * HatcheryDecor.FACE;
            assertTrue(name.text().length() * .15 * name.scale() < arcWidth - 2, name.text() + " fits");
        }
        for (var plate : HatcheryDecor.plates()) {
            HatcheryLayout.Slot slot = ARC.slot(plate.egg());
            assertEquals(HatcheryLayout.BASE[slot.tier()], plate.y(), 1e-9, "plate lies on the step");
            assertEquals(slot.y(), plate.y() + HatcheryDecor.PLATE_HEIGHT, 1e-6, "the egg stands on its plate");
            assertTrue(HatcheryDecor.PLATE_SIDE < EGG_W, "a small plate, not a pedestal");
        }
        assertTrue(HatcheryDecor.entities() <= ARC.eggs() + 2 * HatcheryLayout.REGIONS);
    }

    /** Eye of a player standing on a spot. */
    private static double[] eye(Spot spot) {
        return new double[] {spot.x(), FLOOR + 1 + spot.y() + 1.62, spot.z()};
    }

    /** Points on the visible outline of an egg: three heights, three across. */
    private static double[][] samples(int id, double[] eye) {
        HatcheryLayout.Slot egg = ARC.slot(id);
        double dx = egg.x() - eye[0], dz = egg.z() - eye[2], d = Math.hypot(dx, dz);
        double px = -dz / d, pz = dx / d;
        double[][] points = new double[9][];
        int n = 0;
        for (double fy : new double[] {.25, .55, .85})
            for (double fx : new double[] {-.25, 0, .25})
                points[n++] =
                        new double[] {egg.x() + px * fx * EGG_W, world(egg.y() + fy * EGG_H), egg.z() + pz * fx * EGG_W
                        };
        return points;
    }

    /** What stands between the eye and the point: a block or another egg; null when nothing. */
    private static String sight(double[] eye, double[] target, int self) {
        double dx = target[0] - eye[0], dy = target[1] - eye[1], dz = target[2] - eye[2];
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        for (double t = .3; t < length - .6; t += .05) {
            double x = eye[0] + dx * t / length, y = eye[1] + dy * t / length, z = eye[2] + dz * t / length;
            String b = blockAt(x, y, z);
            String name = base(b);
            if (!open(x, y, z) && !name.equals("lantern") && !name.equals("soul_lantern") && !name.contains("chain"))
                return "block " + b;
        }
        if (self < 0) return null;
        // Another egg in the way: the first shell the sight line meets is not the egg looked at.
        int first = HatcheryLayout.lookedAt(
                eye[0], eye[1] - FLOOR - 1, eye[2], dx, dy, dz, length - EGG_W / 2 - HatcheryLayout.PLATE - .12);
        return first < 0 || first == self ? null : "egg " + first;
    }

    /** How many of an egg's nine points a spot sees, and how many of its three highest: {seen, top}. */
    private static int[] seen(Spot spot, int id) {
        double[] eye = eye(spot);
        int seen = 0, top = 0, n = 0;
        for (double[] point : samples(id, eye)) {
            if (sight(eye, point, id) == null) {
                seen++;
                if (n >= 6) top++;
            }
            n++;
        }
        return new int[] {seen, top};
    }

    @Test
    void bothEggsOfAColumnAreInFullSightFromTheAlleyInFrontOfThem() {
        for (int id = 0; id < ARC.eggs(); id++) {
            Spot stand = HatcheryLayout.stand(id);
            for (int tier = 0; tier < HatcheryLayout.TIERS; tier++) {
                int egg = ARC.egg(ARC.region(id), ARC.column(id), tier);
                if (egg < 0) continue;
                assertEquals(9, seen(stand, egg)[0], "egg " + egg + " from the stand of egg " + id);
            }
        }
    }

    @Test
    void everyEggOfARegionIsInSightFromTheRegionsLanding() {
        for (int region = 0; region < ARC.regions(); region++) {
            Spot stand = HatcheryLayout.stand(ARC.middle(region));
            for (int id = ARC.first(region); id < ARC.first(region) + ARC.eggs(region); id++) {
                int[] seen = seen(stand, id);
                assertTrue(seen[0] >= 6 && seen[1] == 3, "egg " + id + " from its region: " + seen[0] + "/9");
            }
        }
    }

    /**
     * From far away the back row shows over the front row: every upper egg is seen whole from the middle of the
     * square and from the spawn, where all of them also fit in the first view (70° field of view, 16:9). The front
     * row is left out here: the quick stations at radius 37 may stand in front of it from that far.
     */
    @Test
    void theBackRowIsInSightFromTheMiddleOfTheSquareAndTheSpawn() {
        double fov = 70, aspect = 16 / 9.0;
        double halfWide = Math.toDegrees(Math.atan(Math.tan(Math.toRadians(fov / 2)) * aspect));
        for (Stand stand : new Stand[] {Stand.CENTER, Stand.SPAWN}) {
            Spot spot = spot(stand);
            double[] eye = eye(spot);
            for (int id = 0; id < ARC.eggs(); id++) {
                if (ARC.tier(id) == 0) continue;
                int[] seen = seen(spot, id);
                assertTrue(seen[0] >= 8 && seen[1] == 3, stand + " sees egg " + id + ": " + seen[0] + "/9");
                if (stand != Stand.SPAWN) continue;
                for (double[] point : samples(id, eye)) {
                    double dx = point[0] - eye[0], dz = point[2] - eye[2], dy = point[1] - eye[1];
                    double yaw = Math.toDegrees(Math.atan2(-dx, dz));
                    double pitch = -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
                    assertTrue(Math.abs(Math.IEEEremainder(yaw - spot.yaw(), 360)) < halfWide - 3, "egg " + id);
                    assertTrue(Math.abs(pitch - spot.pitch()) < fov / 2 - 3, "egg " + id + " high");
                }
            }
        }
    }

    @Test
    void theHatcheryLandingSeesTheDisplay() {
        Spot spot = spot(Stand.HATCHERY);
        assertEquals(0, spot.x());
        double d = -spot.z();
        assertTrue(d >= HatcheryLayout.FRONT - HatcheryLayout.ALLEY && d < HatcheryLayout.FRONT - 2, "in the alley");
        for (int id = 0; id < ARC.eggs(); id++)
            assertTrue(seen(spot, id)[0] >= 3, "egg " + id + " from the hatchery landing");
    }

    @Test
    void signsAndFloatingModelsKeepTheEggsInSight() {
        List<Spot> spots = new ArrayList<>(List.of(spot(Stand.SPAWN), spot(Stand.CENTER), spot(Stand.HATCHERY)));
        for (int region = 0; region < ARC.regions(); region++) spots.add(HatcheryLayout.stand(ARC.middle(region)));
        List<Spot> figures = List.of(keeper(ARMOR_STATION), armorStand(), keeper(ALCHEMIST_STATION), wareStand());
        for (Spot spot : spots) {
            double[] eye = eye(spot);
            for (int id = 0; id < ARC.eggs(); id++)
                for (double[] point : samples(id, eye)) {
                    for (int y = 1; y <= 5; y++)
                        for (Spot tall : figures)
                            assertFalse(
                                    crosses(eye, point, tall.x(), FLOOR + 1 + y, tall.z(), 1.1),
                                    "a keeper by the road hides egg " + id + " from " + spot);
                    for (Showpiece piece : SHOWPIECES)
                        assertFalse(
                                crosses(eye, point, piece.x(), FLOOR + 1 + piece.y(), piece.z(), piece.scale() * .5),
                                piece.model() + " hides egg " + id + " from " + spot);
                    for (Sign sign : SIGNS)
                        assertFalse(
                                crosses(eye, point, sign.x(), FLOOR + 1 + sign.y() + .3, sign.z(), 1.4),
                                "a sign hides egg " + id + " from " + spot);
                    double rainbow = FLOOR + 1 + RAINBOW_TOP + RainbowTimeline.FLOAT + RainbowTimeline.MIDDLE;
                    assertFalse(
                            crosses(eye, point, RAINBOW.x(), rainbow, RAINBOW.z(), 1.5),
                            "the rainbow egg hides egg " + id + " from " + spot);
                }
        }
        // The big egg and the hatchery's sign float over the seats, above every banner and name.
        Showpiece egg = java.util.Arrays.stream(SHOWPIECES)
                .filter(p -> p.model().equals("egg"))
                .findFirst()
                .orElseThrow();
        assertEquals("egg", egg.model());
        assertTrue(hatchery(egg.x(), egg.z()) && egg.y() - egg.scale() / 2 > LobbyHatchery.COPING + LobbyHatchery.ROWS);
        Sign sign = SIGNS[SIGN_HATCHERY];
        assertTrue(hatchery(sign.x(), sign.z()) && sign.y() > LobbyHatchery.PARAPET);
        for (var name : HatcheryDecor.names())
            assertTrue(Math.hypot(name.x() - sign.x(), name.z() - sign.z()) > 4 || sign.y() > name.y() + 1.5);
    }

    @Test
    void theRainbowEggHasItsAltarInARingOfTenLights() {
        int x = RAINBOW.x(), z = RAINBOW.z();
        assertEquals("chiseled_deepslate", base(block(x, FLOOR + RAINBOW_TOP, z)));
        for (int dx = -RAINBOW_RADIUS; dx <= RAINBOW_RADIUS; dx++)
            for (int dz = -RAINBOW_RADIUS; dz <= RAINBOW_RADIUS; dz++)
                for (int y = FLOOR + RAINBOW_TOP + 1; y <= FLOOR + 8; y++)
                    assertTrue(passable(block(x + dx, y, z + dz)), "the egg has room over its altar");
        Set<String> colours = new HashSet<>();
        for (int dx = -RAINBOW_RADIUS; dx <= RAINBOW_RADIUS; dx++)
            for (int dz = -RAINBOW_RADIUS; dz <= RAINBOW_RADIUS; dz++) {
                String light = base(block(x + dx, FLOOR, z + dz));
                if (!light.endsWith("_stained_glass")) continue;
                colours.add(light);
                assertEquals("sea_lantern", base(block(x + dx, FLOOR - 1, z + dz)));
            }
        assertEquals(UltimateEgg.SHELLS, colours.size(), "a light for every shell the egg is fed");
        // The compass brings players before it, on foot from the spawn like to everything else, eyes on the egg.
        Spot spot = RAINBOW_LANDING;
        assertTrue(walkable().contains(key((int) spot.x(), FLOOR, (int) spot.z())), "reachable");
        double[] eye = eye(spot);
        double height = FLOOR + 1 + RAINBOW_TOP + RainbowTimeline.FLOAT + RainbowTimeline.MIDDLE - eye[1];
        double pitch = -Math.toDegrees(Math.atan2(height, spot.z() - z));
        assertEquals(180, spot.yaw());
        assertTrue(pitch - spot.pitch() > -30 && pitch < spot.pitch(), "the egg is in view, a little above the middle");
        assertFalse(HatcheryLayout.regionAt(x, z) >= 0, "a click at the altar never means an egg of the hatchery");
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
        List<Spot> stands = new ArrayList<>();
        for (int id = 0; id < ARC.eggs(); id++) stands.add(HatcheryLayout.stand(id));
        for (int region = 0; region < ARC.regions(); region++) stands.add(HatcheryLayout.stand(ARC.middle(region)));
        for (Spot stand : stands) {
            int x = (int) Math.floor(stand.x() + .5), z = (int) Math.floor(stand.z() + .5);
            assertEquals(0, stand.y(), "the alley is level with the square");
            assertTrue(seen.contains(key(x, FLOOR, z)), "egg stand " + x + "," + z + " reachable");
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
        // The fountain fills the middle of the rose (Fiq 2026-12-21: the middle was dull).
        assertFalse(passable(block(0, FLOOR + 1, 0)), "the fountain's column in the middle of the rose");
        // The middle arch of the gate is open from the square and shut on the outside.
        for (int h = 1; h <= 9; h++) assertTrue(passable(block(0, FLOOR + h, LobbyGate.FACE + 2)), "gate open " + h);
        assertFalse(passable(block(0, FLOOR + 3, LobbyGate.FACE + LobbyGate.DEPTH - 1)), "gate door");
        assertFalse(passable(block(0, FLOOR + WALL_HEIGHT - 2, -WALL_INNER - 3)), "wall top in the north");
        // The ruin has lost parts of its top, but nobody steps out of the upper walk (its floor is layer 15).
        for (int x = -WALL_RADIUS; x <= WALL_RADIUS; x++)
            for (int z = -WALL_RADIUS; z <= WALL_RADIUS; z++) {
                double r = Math.hypot(x, z);
                if (r < WALL_RADIUS - 1 || r >= WALL_RADIUS || LobbyWall.gate(x, z)) continue;
                assertFalse(passable(block(x, FLOOR + 17, z)), "outer parapet at " + x + "," + z);
            }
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
        // An open ring round the fountain: nothing stands on the paving between the benches and the rose's edge.
        for (int x = -16; x <= 16; x++)
            for (int z = -16; z <= 16; z++)
                if (Math.hypot(x, z) > 12 && Math.hypot(x, z) < 16)
                    assertTrue(passable(block(x, FLOOR + 1, z)), x + "," + z);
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
    void theFourArcadesHaveTwoOpenSidesAndNoSpareGuildOrChallengeIcons() {
        for (Frame f : HALLS)
            for (int side : new int[] {-1, 1})
                for (int v = 3; v <= 5; v++)
                    for (int u = LobbyHall.SIDE - 1; u <= LobbyHall.SIDE + 1; u++)
                        assertTrue(
                                standable(f.x(u * side, v), FLOOR, f.z(u * side, v)),
                                f + " side " + side + " " + u + " " + v);
        for (Showpiece piece : SHOWPIECES)
            if (piece.model().equals("crest") || piece.model().equals("trophy"))
                assertTrue(piece.scale() > 4, "no miniature icon outside a side door");
    }

    /** Fiq 2026-12-21: too much at once, weak colours. The ground is stone, wood and green, without loud blocks. */
    @Test
    void theSquareHasQuietGround() {
        for (int x = -67; x <= 67; x++)
            for (int z = -67; z <= 67; z++) {
                if (Math.hypot(x, z) >= WALL_INNER) continue;
                String ground = block(x, FLOOR, z);
                assertFalse(ground.contains("sandstone") || ground.contains("concrete"), ground + " " + x + "," + z);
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
        assertTrue(Weather.legends("legendy_koloseum_v8"));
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

    @Test
    void theStationsAreOpenPlatesWithTheirTools() {
        List<String> all = List.of("anvil", "enchanting_table", "smithing_table", "brewing_stand");
        assertEquals(all.size(), STATIONS.length);
        for (int i = 0; i < STATIONS.length; i++) {
            Point p = STATIONS[i];
            int tools = 0;
            for (int dx = -STATION_RADIUS; dx <= STATION_RADIUS; dx++)
                for (int dz = -STATION_RADIUS; dz <= STATION_RADIUS; dz++) {
                    String name = base(block(p.x() + dx, FLOOR + 1, p.z() + dz));
                    if (all.contains(name)) tools++;
                    for (int y = FLOOR + 2; y <= FLOOR + 6; y++)
                        assertTrue(passable(block(p.x() + dx, y, p.z() + dz)), "above station " + i);
                }
            assertEquals(1, tools, "station " + i);
            // Walk round it: the ring just outside the plate is free.
            for (int k = 0; k < 64; k++) {
                double a = k * Math.PI / 32, r = STATION_RADIUS + 1;
                int x = p.x() + (int) Math.round(Math.cos(a) * r), z = p.z() + (int) Math.round(Math.sin(a) * r);
                assertTrue(passable(block(x, FLOOR + 1, z)), "path round station " + i);
            }
            var keeper = keeper(i);
            assertTrue(passable(block((int) Math.floor(keeper.x()), FLOOR + 1, (int) Math.floor(keeper.z()))));
        }
        assertEquals("gold_block", base(block(0, FLOOR + COLUMN, 0)));
        assertEquals("water", base(block(4, FLOOR, 0)));
    }
}
