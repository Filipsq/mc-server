package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.BitSet;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

final class ArchipelagoTest {
    private static final Map<Archipelago.Shape, Archipelago.Stop> STOPS_BY_SHAPE =
            Archipelago.STOPS.stream().collect(Collectors.toMap(Archipelago.Stop::shape, stop -> stop));

    @Test
    void oldChartsStayAtTheirWorldCoordinatesAndRewardsStayPaid() {
        BitSet old = new BitSet();
        for (int i = 0; i < 1024; i += 3) old.set(i);
        String hex = HexFormat.of().formatHex(old.toByteArray());
        Journal j = Journal.read("{\"chart\":\"" + hex + "\",\"charted\":4,\"sights\":[\"wrak_kutra\"]}")
                .journal();
        for (int i = 0; i < 1024; i++) {
            assertEquals(old.get(i), j.chart.get(Sea.cell(-832 + i % 32 * 32, -512 + i / 32 * 32)));
        }
        assertEquals(old.cardinality(), j.chart.cardinality());
        j.chart.set(Sea.cell(Sea.WEST, Sea.NORTH));
        j.chart.set(Sea.cell(Sea.EAST - 1, Sea.SOUTH - 1));
        String saved = j.write();
        assertTrue(saved.contains("\"chart\":\"" + hex + "\""));
        Journal back = Journal.read(saved).journal();
        assertEquals(j.chart, back.chart);
        assertEquals(4, back.charted);
        assertTrue(back.sights.contains("wrak_kutra"));
        assertTrue(Voyage.look(back, Sea.sights(), 0, 0).quarters().isEmpty());
    }

    @Test
    void fullMapAndAllChannelsFit() {
        assertEquals(Sea.EAST - Sea.WEST, Sea.SOUTH - Sea.NORTH);
        assertEquals(127, ChartArt.pixelX(Sea.EAST - 0.01));
        assertEquals(127, ChartArt.pixelY(Sea.SOUTH - 0.01));
        for (Archipelago.Stop stop : Archipelago.STOPS) {
            Isle.Dock dock = stop.dock();
            assertTrue(Sea.docks(stop.x()).contains(dock));
            assertFalse(Sea.docks().contains(dock));
            for (int u = -6; u <= 6; u++)
                for (int v = -50; v <= 50; v++) {
                    int x = stop.wx(u, v), z = stop.wz(u, v);
                    assertEquals(u, stop.localX(x, z));
                    assertEquals(v, stop.localZ(x, z));
                    assertTrue(HarbourTest.deep(x, z), stop.name() + " " + x + "," + z);
                    assertTrue(Edge.at(x, z, Boat.TRATWA).isEmpty(), stop.name());
                }
        }
    }

    @Test
    void theWaterAroundAStopIsNoDeepSea() {
        for (Archipelago.Stop stop : Archipelago.STOPS) {
            Isle.Dock dock = stop.dock();
            assertEquals(Reach.MORZE, Sea.reach(stop.x(), stop.z()), stop.name());
            assertEquals(Reach.MORZE, Sea.reach(dock.x(), dock.z()), stop.name());
        }
        Archipelago.Stop fort = STOPS_BY_SHAPE.get(Archipelago.Shape.FORT);
        assertEquals(Reach.MORZE, Sea.reach(fort.x() - Archipelago.CALM + 1, fort.z()));
        assertEquals(
                Reach.GLEBIA, Sea.reach(fort.x() - Archipelago.CALM - 1, fort.z()), "west of it is deep sea again");
    }

    @Test
    void laddersLeadOntoTheUpperDecksAndBridges() {
        for (Archipelago.Stop stop : Archipelago.STOPS) {
            switch (stop.shape()) {
                case GATE, ICE -> climb(stop, -14, 0, 1, 20);
                case GORGE -> climb(stop, -14, 0, 1, 18);
                case CAVE -> climb(stop, -14, 0, 1, 23);
                case MILL -> climb(stop, -25, -1, 1, 9);
                case LIGHT -> climb(stop, -25, -1, 1, 21);
                case SKY -> climb(stop, -25, -1, 1, 12);
                case BELLS -> climb(stop, -25, -1, 1, 14);
                case WRECK -> climb(stop, -23, -3, 1, 17);
                case LAGOON -> climb(stop, -20, 0, 1, 11);
                case FORGE -> climb(stop, -24, 4, 2, 16);
                case TEMPLE, VILLAGE, FALLS, FORT -> {} // Stairs, jumping stones or a level walk.
            }
        }
    }

    private static void climb(Archipelago.Stop stop, int u, int v, int start, int top) {
        int x = stop.wx(u + 1, v), z = stop.wz(u + 1, v);
        for (int h = start + 1; h <= top; h++) {
            assertEquals("ladder", HarbourTest.id(HarbourTest.at(x, Sea.LEVEL + h, z)), stop.name() + " " + h);
        }
        for (int h = top + 1; h <= top + 2; h++) {
            assertTrue(HarbourTest.free(x, Sea.LEVEL + h, z), stop.name());
            assertTrue(HarbourTest.free(stop.wx(u, v), Sea.LEVEL + h, stop.wz(u, v)), stop.name());
        }
    }

    @Test
    void stepOffTheBoatAndWalkToTheStartOfEachClimb() {
        for (Archipelago.Stop stop : Archipelago.STOPS) {
            Isle.Dock dock = stop.dock();
            int x = (int) Math.floor(dock.x()), z = (int) Math.floor(dock.z());
            assertTrue(Joins.solid(HarbourTest.at(x, Sea.LEVEL + 1, z)), stop.name());
            for (int i = 2; i <= 3; i++) assertTrue(HarbourTest.free(x, Sea.LEVEL + i, z), stop.name());
            Set<HarbourTest.Stand> path = HarbourTest.reach(dock.x(), dock.y(), dock.z(), 38);
            switch (stop.shape()) {
                case GATE, ICE, GORGE, CAVE -> check(path, stop, -13, 0, 1);
                case MILL, LIGHT, SKY, BELLS -> check(path, stop, -24, -1, 1);
                case WRECK -> check(path, stop, -22, -3, 1);
                case VILLAGE -> {
                    for (int v : new int[] {-13, 0, 13}) check(path, stop, -26, v, 1);
                }
                case FALLS -> check(path, stop, -25, 0, 1);
                case LAGOON -> check(path, stop, -19, 0, 1);
                case FORT -> check(path, stop, -30, 2, 10);
                case TEMPLE -> check(path, stop, -18, 0, 1);
                case FORGE -> check(path, stop, -23, 4, 2);
            }
        }
    }

    @Test
    void thePillarsLeadFromTheLandingToTheAltar() {
        Archipelago.Stop temple = STOPS_BY_SHAPE.get(Archipelago.Shape.TEMPLE);
        int[][] ways = {{-20, 0, 2}, {-24, 2, 3}, {-28, 0, 4}, {-32, -2, 5}, {-36, 0, 6}, {-42, 0, 6}};
        int from = -19, height = 1;
        for (int[] way : ways) {
            int near = way[0] == -42 ? -42 : way[0] - 1;
            assertTrue(from - near <= 3, "a gap of two blocks at most before " + near);
            assertTrue(way[2] - height <= 1, "one block up at most before " + near);
            for (int u = near; u >= near - 2; u--) {
                int x = temple.wx(u, way[1]), z = temple.wz(u, way[1]);
                assertTrue(
                        Joins.solid(HarbourTest.at(x, Sea.LEVEL + way[2], z)),
                        u + " " + HarbourTest.at(x, Sea.LEVEL + way[2], z));
                for (int h = 1; h <= 3; h++) assertTrue(HarbourTest.free(x, Sea.LEVEL + way[2] + h, z), u + " " + h);
            }
            from = near - 2;
            height = way[2];
        }
        for (int u = -43; u >= -45; u--) {
            assertTrue(Joins.solid(HarbourTest.at(temple.wx(u, 0), Sea.LEVEL + 6, temple.wz(u, 0))));
        }
        assertEquals("gold_block", HarbourTest.at(temple.wx(-50, 0), Sea.LEVEL + 8, temple.wz(-50, 0)));
    }

    @Test
    void everyMarkStandsOnTheGround() {
        // Coral, rocks, bones and the beacon used to stand on poles that one could see through the water.
        for (int[] mark : new int[][] {{23, 254}, {-315, 327}, {-544, 305}, {-759, 247}}) {
            assertTrue(Sea.floor(mark[0], mark[1]) >= Sea.LEVEL - 4, mark[0] + "," + mark[1]);
        }
    }

    private static void check(Set<HarbourTest.Stand> path, Archipelago.Stop stop, int u, int v, int height) {
        assertTrue(
                path.contains(new HarbourTest.Stand(stop.wx(u, v), stop.wz(u, v), Sea.LEVEL + height + 1)),
                stop.name());
    }
}
