package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;
import static pl.mchosting.server.legendy.Colosseum.*;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The rebuilt Colosseum: safe landings, every egg in sight from the hatchery's entrance, paths that reach them. */
final class ColosseumTest {
    private static final int SIZE = 96, LOW = FLOOR - 4, HIGH = FLOOR + 40;
    private static final String[][][] BLOCKS = new String[2 * SIZE + 1][HIGH - LOW + 1][2 * SIZE + 1];

    static {
        for (int x = -SIZE; x <= SIZE; x++)
            for (int z = -SIZE; z <= SIZE; z++) {
                int i = x + SIZE, k = z + SIZE;
                Lobby.column(x, z, (y, block) -> {
                    if (y >= LOW && y <= HIGH) BLOCKS[i][y - LOW][k] = block;
                });
            }
    }

    private static String block(int x, int y, int z) {
        if (Math.abs(x) > SIZE || Math.abs(z) > SIZE || y < LOW || y > HIGH) return "air";
        String block = BLOCKS[x + SIZE][y - LOW][z + SIZE];
        return block == null ? "air" : block;
    }

    private static String base(String block) {
        int bracket = block.indexOf('[');
        return bracket < 0 ? block : block.substring(0, bracket);
    }

    /** Blocks a player walks through and sees through. */
    private static boolean passable(String block) {
        String name = base(block);
        return name.equals("air")
                || name.equals("light")
                || name.endsWith("_banner")
                || name.equals("short_grass")
                || name.equals("lily_pad")
                || Set.of("oxeye_daisy", "azure_bluet", "lily_of_the_valley", "allium")
                        .contains(name);
    }

    /** A floor a player can stand on (full block, stairs or a top slab; not a fence, wall or lantern). */
    private static boolean floor(String block) {
        String name = base(block);
        return !passable(block)
                && !name.endsWith("_wall")
                && !name.endsWith("_fence")
                && !name.contains("lantern")
                && !name.equals("water")
                && !name.equals("campfire")
                && !(name.endsWith("_slab") && block.contains("bottom"));
    }

    private static boolean standable(int x, int y, int z) {
        return floor(block(x, y, z)) && passable(block(x, y + 1, z)) && passable(block(x, y + 2, z));
    }

    private static int floorBlock(Spot spot) {
        return (int) Math.floor(FLOOR + spot.y());
    }

    @Test
    void everyBlockIsAKnownMaterial() {
        Set<String> seen = new HashSet<>();
        for (var plane : BLOCKS) for (var row : plane) for (String b : row) if (b != null) seen.add(base(b));
        for (String name : seen)
            assertDoesNotThrow(() -> org.bukkit.Material.valueOf(name.toUpperCase(java.util.Locale.ROOT)), name);
    }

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
        }
        assertEquals(180, spot(Stand.HATCHERY).yaw(), "the hatchery spot looks north at the terraces");
    }

    @Test
    void hostsStandOnFloorsAndStationsAreFoundFromTheirLandings() {
        for (Host host : HOSTS) {
            int x = (int) host.x(), z = (int) host.z();
            assertTrue(standable(x, (int) (FLOOR + host.y()), z), "host " + host.station() + " has a floor");
            Point landing = landing(host.station());
            assertEquals(host.station(), station(landing.x(), landing.z()), "station " + host.station());
            Spot front = facing(host, 3, 0);
            assertTrue(standable((int) front.x(), FLOOR, (int) front.z()), "landing of host " + host.station());
        }
        assertEquals(TRENING, station(DUMMY.x() + 3, DUMMY.z()));
        assertEquals(-1, station(0, 0));
        assertEquals(-1, station(0, 56));
    }

    @Test
    void everyEggHasItsOwnPedestalLandingAndPlaque() {
        Set<Point> pedestals = new HashSet<>();
        for (int id = 0; id < 100; id++) {
            Point egg = egg(id);
            assertTrue(pedestals.add(egg), "egg " + id + " has its own pedestal");
            assertEquals(id, eggAt(egg.x(), egg.z()));
            assertEquals(id / 10, terrace(egg.x(), egg.z()), "egg " + id + " on its region's terrace");
            int top = FLOOR + pedestalTop(id);
            assertEquals(Lobby.PEDESTALS[id / 20], block(egg.x(), top, egg.z()), "pedestal of egg " + id);
            for (int h = 1; h <= 3; h++) assertTrue(passable(block(egg.x(), top + h, egg.z())), "room above " + id);
            Point landing = eggLanding(id);
            assertTrue(
                    standable(landing.x(), FLOOR + floorRise(landing.x(), landing.z()), landing.z()), "landing " + id);
            assertEquals(id, eggNear(landing.x(), floorRise(landing.x(), landing.z()), landing.z(), 0, 0));
            Spot look = eggSpot(id);
            double yaw = Math.toDegrees(Math.atan2(-(egg.x() - landing.x()), egg.z() - landing.z()));
            assertEquals(0, Math.abs(Math.IEEEremainder(yaw - look.yaw(), 360)), 1);
            for (int other = 0; other < id; other++) {
                Point o = egg(other);
                if (other / 10 == id / 10)
                    assertTrue(Math.hypot(o.x() - egg.x(), o.z() - egg.z()) >= 2, id + "/" + other);
                Spot a = plaque(id), b = plaque(other);
                assertTrue(
                        Math.hypot(a.x() - b.x(), a.z() - b.z()) > .8 || Math.abs(a.y() - b.y()) > .5,
                        "plaques of " + id + " and " + other + " overlap");
            }
        }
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

    /** True when something stands between the eye and the point: a block, another egg or a plaque. */
    private static String blocked(double[] eye, double[] target, int self) {
        double dx = target[0] - eye[0], dy = target[1] - eye[1], dz = target[2] - eye[2];
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        for (double t = .3; t < length - .05; t += .05) {
            double x = eye[0] + dx * t / length, y = eye[1] + dy * t / length, z = eye[2] + dz * t / length;
            // Block coordinates: the local block x covers x - .5 .. x + .5 (the centre is the middle of a block).
            String b = block((int) Math.floor(x + .5), (int) Math.floor(y), (int) Math.floor(z + .5));
            if (!passable(b) && !base(b).contains("lantern")) return "block " + b;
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

    @Test
    void everyEggIsInSightFromTheHatcheryEntrance() {
        Spot spot = spot(Stand.HATCHERY);
        double[] eye = {spot.x(), FLOOR + 1 + spot.y() + 1.62, spot.z()};
        double fov = 70, aspect = 16 / 9.0;
        double halfWide = Math.toDegrees(Math.atan(Math.tan(Math.toRadians(fov / 2)) * aspect));
        for (int id = 0; id < 100; id++) {
            for (double[] point : samples(id, eye)) {
                String hit = blocked(eye, point, id);
                assertNull(hit, "egg " + id + " is hidden by " + hit);
                double dx = point[0] - eye[0], dz = point[2] - eye[2], dy = point[1] - eye[1];
                double yaw = Math.toDegrees(Math.atan2(-dx, dz));
                double pitch = -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
                assertTrue(Math.abs(Math.IEEEremainder(yaw - spot.yaw(), 360)) < halfWide - 3, "egg " + id + " wide");
                assertTrue(Math.abs(pitch - spot.pitch()) < fov / 2 - 3, "egg " + id + " high");
            }
        }
    }

    @Test
    void labelsAndFloatingModelsKeepTheEggsInSight() {
        Spot spot = spot(Stand.HATCHERY);
        double[] eye = {spot.x(), FLOOR + 1 + spot.y() + 1.62, spot.z()};
        for (int id = 0; id < 100; id++)
            for (double[] point : samples(id, eye)) {
                for (Showpiece piece : SHOWPIECES)
                    assertFalse(
                            crosses(eye, point, piece.x(), FLOOR + 1 + piece.y(), piece.z(), piece.scale() * .5),
                            piece.model() + " hides egg " + id);
                for (int row = 0; row < ROWS; row++)
                    for (int side : new int[] {-1, 1}) {
                        Spot label = rowLabel(row, side);
                        assertFalse(
                                crosses(eye, point, label.x(), FLOOR + 1 + label.y() + .15, label.z(), .6),
                                "row label " + row + " hides egg " + id);
                    }
                for (Sign sign : SIGNS)
                    assertFalse(
                            crosses(eye, point, sign.x(), FLOOR + 1 + sign.y() + .3, sign.z(), 1.6),
                            "a sign hides egg " + id);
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

    @Test
    void everyStandEggAndHostCanBeWalkedToFromTheSpawn() {
        Set<Long> seen = new HashSet<>();
        var queue = new ArrayDeque<int[]>();
        Spot spawn = spot(Stand.SPAWN);
        queue.add(new int[] {(int) spawn.x(), floorBlock(spawn), (int) spawn.z()});
        while (!queue.isEmpty()) {
            int[] at = queue.poll();
            if (!seen.add(key(at[0], at[1], at[2]))) continue;
            for (int[] step : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                for (int dy = -3; dy <= 1; dy++) {
                    int x = at[0] + step[0], y = at[1] + dy, z = at[2] + step[1];
                    if (contains(x, z) && standable(x, y, z) && !seen.contains(key(x, y, z)))
                        queue.add(new int[] {x, y, z});
                }
        }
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
            boolean near = false;
            for (int y = FLOOR; y <= FLOOR + 2; y++) near |= seen.contains(key(landing.x(), y, landing.z()));
            assertTrue(near, "host " + host.station() + " reachable");
        }
    }

    private static long key(int x, int y, int z) {
        return ((long) (x + 512) << 32) | ((long) (y + 512) << 16) | (z + 512);
    }

    @Test
    void wallsBastionsAndZonesFitTogether() {
        assertTrue(WALL_INNER < WALL_RADIUS);
        // The square is open: no wall block inside the ring except the buildings of the zones.
        assertEquals("air", block(0, FLOOR + 1, 0));
        for (int h = 1; h <= 9; h++) assertTrue(passable(block(0, FLOOR + h, WALL_INNER + 2)), "gate open " + h);
        assertEquals("iron_bars", base(block(0, FLOOR + 3, WALL_INNER + 4)), "portcullis");
        assertFalse(passable(block(0, FLOOR + WALL_HEIGHT, -WALL_INNER - 3)), "wall top in the north");
        assertFalse(passable(block(WALL_INNER + 3, FLOOR + WALL_HEIGHT, 0)), "wall top in the east");
        for (Bastion b : BASTIONS) {
            assertTrue(Math.hypot(b.x(), b.z()) > WALL_RADIUS, "bastion outside the ring");
            assertEquals(
                    0,
                    Math.abs(Math.IEEEremainder(Math.toDegrees(Math.atan2(b.x(), -b.z())) + 180 - b.yaw() - 180, 360)),
                    1);
            for (int dx = -b.half() + 1; dx < b.half(); dx++)
                for (int dz = -b.half() + 1; dz < b.half(); dz++) {
                    assertTrue(floor(block(b.x() + dx, FLOOR + b.top(), b.z() + dz)), "bastion roof");
                    assertTrue(passable(block(b.x() + dx, FLOOR + b.top() + 1, b.z() + dz)), "room on the bastion");
                }
        }
        for (Showpiece piece : SHOWPIECES)
            assertTrue(
                    passable(block((int) Math.rint(piece.x()), (int) Math.floor(FLOOR + 1 + piece.y()), (int)
                            Math.rint(piece.z()))),
                    piece.model() + " floats in the air");
        for (Sign sign : SIGNS)
            assertTrue(passable(block(
                    (int) Math.rint(sign.x()), (int) Math.floor(FLOOR + 1 + sign.y()), (int) Math.rint(sign.z()))));
        assertTrue(contains(DUMMY.x(), DUMMY.z()));
    }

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
