package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class LandsTest {

    /** {@code y} counts from the floor of the tunnel and {@code z} from the gate of the zone. */
    private record Cell(int x, int y, int z) {}

    private static final Map<Zone, LandCanvas> LANDS = new EnumMap<>(Zone.class);
    /** The blocks that are really built. */
    private static final Map<Zone, Map<Cell, String>> BUILT = new EnumMap<>(Zone.class);

    @BeforeAll
    static void drawAll() {
        for (Zone zone : Zone.values()) {
            LandCanvas canvas = Lands.draw(zone);
            Map<Cell, String> blocks = new HashMap<>();
            int startZ = Layout.zoneStartZ(zone);
            canvas.copyTo(zone, (x, y, z, block) -> blocks.put(new Cell(x, y - Layout.FIELD_Y, z - startZ), block));
            LANDS.put(zone, canvas);
            BUILT.put(zone, blocks);
        }
    }

    @ParameterizedTest
    @EnumSource(Zone.class)
    void everyBlockExistsAndNothingStandsInTheWayOfShots(Zone zone) {
        Map<Cell, String> blocks = BUILT.get(zone);
        assertTrue(blocks.size() < 60_000, "a zone is built in a few seconds: " + blocks.size());
        blocks.forEach((cell, block) -> {
            assertNotNull(Material.matchMaterial(LandCanvas.name(block)), block);
            assertEquals(block.contains("["), block.endsWith("]"), block);
            assertTrue(cell.z >= 0 && cell.z < Layout.ZONE_DEPTH, cell + " " + block);
            assertTrue(Math.abs(cell.x) <= LandCanvas.WALL + 3, cell + " " + block);
            assertFalse(LandCanvas.open(cell.x, cell.y), cell + " " + block);
        });
    }

    @ParameterizedTest
    @EnumSource(Zone.class)
    void wallsAndCeilingHaveNoHoles(Zone zone) {
        LandCanvas land = LANDS.get(zone);
        for (int z = 0; z < Layout.ZONE_DEPTH; z++) {
            for (int y = 0; y < LandCanvas.CEILING; y++) {
                assertTrue(closed(land, -1, y, z), "west wall, y " + y + " z " + z);
                assertTrue(closed(land, 1, y, z), "east wall, y " + y + " z " + z);
            }
            for (int x = -LandCanvas.WALL; x <= LandCanvas.WALL; x++) {
                int y = LandCanvas.OPEN_TO + 1;
                while (y <= LandCanvas.CEILING && land.get(x, y, z) == null) y++;
                assertTrue(y <= LandCanvas.CEILING, "roof, x " + x + " z " + z);
            }
        }
    }

    /** A wall may have a niche, but something stands at its back. */
    private static boolean closed(LandCanvas land, int side, int y, int z) {
        for (int deep = 0; deep <= 3; deep++) {
            if (land.get(side * (LandCanvas.WALL + deep), y, z) != null) return true;
        }
        return false;
    }

    @ParameterizedTest
    @EnumSource(Zone.class)
    void animalsCanStandAndWalkInTheValley(Zone zone) {
        LandCanvas land = LANDS.get(zone);
        Set<Cell> dry = new HashSet<>();
        int all = 0;
        for (int x = -13; x <= 12; x++) {
            for (int z = Layout.GATE_DEPTH + 2; z < Layout.ZONE_DEPTH - 2; z++) {
                int y = land.top(x, z);
                assertEquals(Lands.groundY(zone, x, Layout.zoneStartZ(zone) + z), Layout.FIELD_Y + y);
                all++;
                if (LandCanvas.opaque(land.get(x, y, z)) && free(land, x, y + 1, z) && free(land, x, y + 2, z)) {
                    dry.add(new Cell(x, y, z));
                }
            }
        }
        assertTrue(dry.size() > all * .4, zone + ": " + dry.size() + " of " + all);
        // One walk over dry ground and through shallow water finds nearly all of it.
        ArrayDeque<Cell> queue = new ArrayDeque<>();
        Set<Cell> seen = new HashSet<>();
        Cell start =
                dry.stream().filter(cell -> Math.abs(cell.x) < 4).findFirst().orElseThrow();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty()) {
            Cell at = queue.remove();
            for (int[] step : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = at.x + step[0];
                int z = at.z + step[1];
                if (Math.abs(x) > 13 || z < Layout.GATE_DEPTH + 2 || z >= Layout.ZONE_DEPTH - 2) continue;
                Cell next = new Cell(x, land.top(x, z), z);
                boolean step1 = next.y - at.y <= 1 && at.y - next.y <= 3;
                if (step1 && free(land, x, next.y + 1, z) && free(land, x, next.y + 2, z) && seen.add(next)) {
                    queue.add(next);
                }
            }
        }
        long reached = dry.stream().filter(seen::contains).count();
        assertTrue(reached > dry.size() * .9, zone + ": " + reached + " of " + dry.size());
    }

    private static boolean free(LandCanvas land, int x, int y, int z) {
        String block = land.get(x, y, z);
        return block == null || !LandCanvas.opaque(block) && !block.startsWith("lava") && !block.startsWith("water");
    }

    @Test
    void everyZoneHasItsOwnShape() {
        List<Zone> zones = List.of(Zone.values());
        for (Zone one : zones) {
            for (Zone other : zones.subList(one.ordinal() + 1, zones.size())) {
                Set<Cell> shape = shape(one);
                Set<Cell> both = new HashSet<>(shape);
                Set<Cell> any = shape(other);
                both.retainAll(any);
                any.addAll(shape);
                double same = (double) both.size() / any.size();
                assertTrue(same < .45, one + " and " + other + " share " + Math.round(100 * same) + "%");
            }
        }
    }

    /** Everything over the ground of the valley and inside the walls. */
    private static Set<Cell> shape(Zone zone) {
        Set<Cell> shape = new HashSet<>();
        for (Map.Entry<Cell, String> block : BUILT.get(zone).entrySet()) {
            Cell cell = block.getKey();
            if (cell.y > 3 && cell.y < LandCanvas.CEILING && Math.abs(cell.x) < LandCanvas.WALL) shape.add(cell);
        }
        return shape;
    }

    @Test
    void roomsOfTheMachinesAreSeenFromTheMiddleOfTheTunnel() {
        for (Machine.Place place : Machine.allPlaces()) {
            LandCanvas land = LANDS.get(place.zone());
            int open = 0;
            int all = 0;
            for (double from = -10; from <= 10; from += 2) {
                for (double along = -3; along <= 3; along++) {
                    all++;
                    if (sees(land, 0, 9, Lands.MACHINE_Z + from, place.side() * 28, 9, Lands.MACHINE_Z + along)) open++;
                }
            }
            assertTrue(open > all * .6, place + ": " + open + " of " + all);
        }
    }

    private static boolean sees(LandCanvas land, double x, double y, double z, double toX, double toY, double toZ) {
        for (double t = 0; t < 1; t += .01) {
            String block =
                    land.get((int) Math.round(Noise.mix(x, toX, t)), (int) Math.round(Noise.mix(y, toY, t)), (int)
                            Math.round(Noise.mix(z, toZ, t)));
            if (block != null) return false;
        }
        return true;
    }

    @Test
    void theMarkOfTheNewTunnelComesLastAndStays() {
        List<MapPlan.Placement> tunnel = MapPlan.upgradedTunnel();
        assertEquals(MapPlan.TUNNEL_MARK, tunnel.getLast());
        assertEquals(MapPlan.TUNNEL_MARK, MapPlan.blocks().getLast());
        int[] chunks = Layout.chunkBounds();
        for (MapPlan.Placement block : tunnel) {
            assertTrue(block.z() >= Layout.TUNNEL_START_Z, "the tunnel leaves the stand alone: " + block);
            assertTrue(Math.floorDiv(block.x(), 16) >= chunks[0] && Math.floorDiv(block.x(), 16) <= chunks[2]);
            assertTrue(Math.floorDiv(block.z(), 16) <= chunks[3]);
        }
    }
}
