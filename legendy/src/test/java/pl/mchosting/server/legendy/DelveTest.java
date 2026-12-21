package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.Chart.Site;

final class DelveTest {
    @Test
    void everyMapLeadsFromTheEntranceToTheBossWithAChoiceOnTheWay() {
        for (long seed = 0; seed < 500; seed++) {
            Chart chart = Chart.draw(seed);
            assertTrue(chart.exits(Chart.ENTRANCE, Chart.MIDDLE).length >= 2, "first doors of map " + seed);
            assertTrue(chart.count(Site.ELITE) > 0, "elite room on map " + seed);
            assertEquals(Site.GUARDIAN, chart.site(Chart.GUARDIAN_FLOOR, Chart.MIDDLE));
            assertEquals(Site.BOSS, chart.site(Chart.BOSS_FLOOR, Chart.MIDDLE));
            for (int floor = 0; floor < Chart.BOSS_FLOOR; floor++)
                for (int lane = 0; lane < Chart.LANES; lane++) {
                    Site site = chart.site(floor, lane);
                    if (site == null) continue;
                    int[] exits = chart.exits(floor, lane);
                    assertTrue(exits.length > 0, "dead end on map " + seed);
                    for (int exit : exits) {
                        Site next = chart.site(floor + 1, exit);
                        assertNotNull(next, "door into nothing on map " + seed);
                        if (site != Site.FIGHT && site != Site.MYSTERY) assertNotEquals(site, next);
                        // Paths never cross between two floors.
                        if (exit > lane) assertFalse(chart.linked(floor, exit, lane));
                    }
                    if (floor == 0) assertEquals(Site.FIGHT, site);
                    if (floor == Chart.REST_FLOOR) assertEquals(Site.REST, site);
                }
        }
    }

    @Test
    void mapsDifferBetweenRuns() {
        Set<String> seen = new HashSet<>();
        for (long seed = 0; seed < 40; seed++) {
            StringBuilder text = new StringBuilder();
            Chart chart = Chart.draw(seed);
            for (int floor = 0; floor < Chart.FLOORS; floor++)
                for (int lane = 0; lane < Chart.LANES; lane++)
                    text.append(chart.site(floor, lane)).append(',');
            seen.add(text.toString());
        }
        assertTrue(seen.size() > 30);
    }

    @Test
    void everyRoomOfTheVaultCanBeWalkedToThroughItsDoors() {
        Set<Long> reached = new HashSet<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[] {0, 3});
        reached.add(3L << 20);
        while (!queue.isEmpty()) {
            int[] at = queue.poll();
            for (int[] step : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = at[0] + step[0], row = at[1] + step[1];
                Vault.Cell cell = Vault.cell(x, row);
                if (cell == Vault.Cell.NONE || cell == Vault.Cell.WALL || cell == Vault.Cell.PILLAR) continue;
                if (reached.add(((long) row << 20) + x + 1000)) queue.add(new int[] {x, row});
            }
        }
        for (int floor = 0; floor < Chart.FLOORS; floor++)
            for (int lane = 0; lane < Chart.LANES; lane++) {
                int x = Vault.roomX(floor, lane), row = Vault.middle(floor);
                assertEquals(Vault.Cell.FLOOR, Vault.cell(x, row));
                assertTrue(reached.contains(((long) row << 20) + x + 1000), "room " + floor + "/" + lane);
                assertEquals(Vault.Cell.DOOR, Vault.cell(x, Vault.south(floor)));
                assertEquals(
                        floor == Chart.BOSS_FLOOR ? Vault.Cell.NONE : Vault.Cell.DOOR,
                        Vault.cell(x, Vault.north(floor)));
                if (!Vault.arena(floor))
                    for (int[] nest : Vault.NESTS)
                        assertEquals(Vault.Cell.NEST, Vault.cell(x + nest[0], row + nest[1]));
            }
        // Pillars differ between halls but never stand where the party lands, shops or opens the chest.
        java.util.Set<Integer> shapes = new java.util.HashSet<>();
        for (int hall = 0; hall < Chart.FLOORS * Chart.LANES; hall++) {
            int pillars = 0;
            for (int u = 0; u <= Vault.HALF_X; u++)
                for (int v = 0; v <= Vault.HALF_Z; v++) {
                    if (!Vault.obstacle(hall, u, v)) continue;
                    pillars += 1 + u * 31 + v * 977;
                    assertTrue(u > 3 || v > 3, "pillar in the middle of hall " + hall);
                    assertTrue(u < Vault.HALF_X - 3 && v < Vault.HALF_Z - 3, "pillar at the wall of hall " + hall);
                    assertFalse(u >= 5 && u <= 7 && v >= 1 && v <= 3, "pillar on an offer of hall " + hall);
                    assertFalse(u >= 14 && v >= 9, "pillar on a nest of hall " + hall);
                }
            assertTrue(pillars > 0);
            shapes.add(pillars);
        }
        assertEquals(3, shapes.size());
        // Nothing can be walked on outside the walls: the flood never leaves the dungeon's stretch.
        for (long key : reached) assertTrue((key >> 20) < Vault.SPAN - Vault.MARGIN);
    }

    @Test
    void dungeonsStandNorthOfTheOldHallsAndDoNotOverlap() {
        assertTrue(Vault.ORIGIN + Vault.MARGIN < Route.z(49, 10) - 24);
        assertEquals(-1, Vault.level(Vault.ORIGIN + Vault.MARGIN + 1));
        for (int level = 0; level < 50; level++) {
            int far = Vault.originZ(level) - Vault.north(Chart.BOSS_FLOOR);
            assertEquals(level, Vault.level(Vault.originZ(level) + 1));
            assertEquals(level, Vault.level(far));
            assertEquals(Vault.north(Chart.BOSS_FLOOR), Vault.row(level, far));
        }
    }

    @Test
    void laterWavesWaitUntilTheRoomIsNearlyEmptyOrTimeRunsOut() {
        for (Site site : new Site[] {Site.FIGHT, Site.ELITE})
            for (int floor = 0; floor < Chart.BOSS_FLOOR; floor++) {
                int[] solo = Surge.sizes(site, floor, 1), duo = Surge.sizes(site, floor, 2);
                assertTrue(solo.length >= 3 && solo.length <= 5);
                for (int wave = 0; wave < solo.length; wave++) {
                    assertTrue(solo[wave] >= 7 && duo[wave] > solo[wave]);
                    for (int role : Surge.roles(3, site, floor, 2)[wave]) assertTrue(role >= 0 && role < 10);
                }
            }
        assertEquals(5, Surge.sizes(Site.ELITE, 4, 1).length);
        // The crowd of a hall has together about the health the fewer enemies had.
        for (Site site : new Site[] {Site.FIGHT, Site.ELITE})
            for (int floor = 0; floor < Chart.BOSS_FLOOR; floor++) {
                int crowd = java.util.Arrays.stream(Surge.sizes(site, floor, 1)).sum();
                int few = site == Site.ELITE ? 21 : floor <= 1 ? 9 + floor : 16 + floor % 2;
                double before = few * Surge.health(1400, site == Site.ELITE);
                double now = crowd * Surge.health(1400, site, floor);
                assertEquals(1, now / before, .06, site + " floor " + floor);
            }
        assertFalse(Surge.due(4, 6, 10));
        assertTrue(Surge.due(1, 6, 10));
        assertTrue(Surge.due(6, 6, Surge.PATIENCE));
        assertTrue(Surge.health(100, true) > Surge.health(100, false));
        for (int i = 0; i < 9; i++) assertTrue(Surge.nest(2, i, Vault.NESTS.length) < Vault.NESTS.length);
    }

    @Test
    void roomNamesShowMapProgressInsteadOfTenRooms() {
        Battle battle = new Battle(0, 1);
        assertEquals("Goblin • 1/10", battle.name());
        battle.progress = "pokój 2/8";
        assertEquals("Goblin • pokój 2/8", battle.name());
        battle.wave = 3;
        assertEquals("Strażnik bramy • pokój 2/8", battle.name());
    }
}
