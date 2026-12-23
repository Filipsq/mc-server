package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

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
    void roomsOfOneDungeonNeverOverlapAndDungeonsKeepTheirOwnStretch() {
        assertTrue(Vault.ORIGIN + WildCanvas.HALF_Z < Route.z(49, 10) - 24);
        assertTrue(2 * WildCanvas.HALF_X >= 2 * Vault.HALF_X && Vault.LANE * Chart.LANES <= Colosseum.SPACING);
        for (int level = 0; level < 50; level++) {
            assertEquals(level, Vault.level(Vault.originZ(level) + WildCanvas.HALF_Z));
            assertEquals(level, Vault.level(Vault.originZ(level) - Vault.middle(Chart.BOSS_FLOOR) - WildCanvas.HALF_Z));
        }
        assertEquals(-1, Vault.level(Vault.ORIGIN + WildCanvas.HALF_Z + 1));
        assertEquals(-1, Vault.level(Route.z(49, 10)));
    }

    @Test
    void theWorldHasFlatGroundUnderEveryRoom() {
        for (int floor = Chart.ENTRANCE; floor < Chart.FLOORS; floor++)
            for (int lane = 0; lane < Chart.LANES; lane++) {
                int z = Vault.originZ(7) - Vault.middle(floor);
                var ground = new java.util.TreeMap<Integer, String>();
                Vault.column(7, Vault.roomX(floor, lane), z, ground::put);
                assertTrue(ground.containsKey(64), "ground of " + floor + "/" + lane);
                assertFalse(ground.containsKey(65), "room to stand in " + floor + "/" + lane);
            }
    }

    @Test
    void pillarsLeaveRoomForThePartyItsOffersAndTheNests() {
        java.util.Set<Integer> shapes = new java.util.HashSet<>();
        for (int hall = 0; hall < 6; hall++) {
            int pillars = 0;
            for (int u = 0; u <= Vault.HALF_X; u++)
                for (int v = 0; v <= Vault.HALF_Z; v++) {
                    if (!Vault.obstacle(hall, u, v)) continue;
                    pillars += 1 + u * 31 + v * 977;
                    assertTrue(u > 3 || v > 3, "pillar in the middle of hall " + hall);
                    assertFalse(u >= 5 && u <= 7 && v >= 1 && v <= 3, "pillar on an offer of hall " + hall);
                    for (int[] nest : Vault.NESTS)
                        assertTrue(
                                Math.hypot(u - Math.abs(nest[0]), v - Math.abs(nest[1])) > 2.5,
                                "pillar on a nest of hall " + hall);
                }
            assertTrue(pillars > 0);
            shapes.add(pillars);
        }
        assertEquals(3, shapes.size());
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
