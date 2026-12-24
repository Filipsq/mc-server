package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.Wilds.Shape;

final class SiegeTest {
    @Test
    void everyWaveComesFromAllFourSidesAtOnce() {
        for (int wave = 0; wave < 60; wave++)
            for (int size = 4; size <= 14; size++) {
                int[] sides = new int[4];
                for (int i = 0; i < size; i++) sides[Siege.side(wave, i)]++;
                int least = Arrays.stream(sides).min().orElseThrow(),
                        most = Arrays.stream(sides).max().orElseThrow();
                assertTrue(least >= 1 && most - least <= 1, Arrays.toString(sides));
            }
    }

    /** An enemy ends its way in on open ground, on the side it belongs to and not in a pillar. */
    @Test
    void enemiesArriveOnTheirSideOfTheRoom() {
        for (Shape shape : new Shape[] {Shape.HALL, Shape.ROUND})
            for (int region = 0; region < 10; region++)
                for (int wave = 1; wave < 13; wave++)
                    for (int i = 0; i < 13; i++) {
                        Entrance way = Siege.entrance(shape, region, wave, i, 100);
                        double x = way.x(way.end), z = way.z(way.end), angle = Siege.angle(Siege.side(wave, i));
                        String where = shape + " " + region + " " + way.way + " " + x + " " + z;
                        assertTrue(way.start >= 100 && way.end <= 125, where);
                        assertTrue(shape.edge(x, z) < -1.5, where);
                        assertTrue(Math.hypot(x, z) > 6, where);
                        assertTrue(x * Math.cos(angle) - z * Math.sin(angle) > .5 * Math.hypot(x, z), where);
                        for (int hall = 0; shape == Shape.HALL && hall < 3; hall++)
                            assertFalse(
                                    Vault.obstacle(hall, (int) Math.round(Math.abs(x)), (int) Math.round(Math.abs(z))),
                                    where);
                    }
    }

    @Test
    void mostOfAWaveGoesForTheCrystal() {
        assertTrue(Siege.raids(0, 1, true), "a shield bearer lets nothing distract it");
        assertFalse(Siege.raids(3, 50, true), "an assassin hunts players");
        assertTrue(Siege.raids(9, 5, true));
        assertFalse(Siege.raids(9, 3, true), "a player close by draws a guard off");
        assertFalse(Siege.raids(9, 5, false), "and it does not go back at once");
        assertTrue(Siege.raids(9, 7, false));
    }

    @Test
    void theCrystalCracksAndLosesItsStonesOnTheWayDown() {
        assertEquals(0, Siege.cracks(Siege.HEALTH));
        assertEquals(3, Siege.cracks(1));
        assertEquals(Siege.SHARDS, Siege.shards(Siege.HEALTH));
        assertEquals(1, Siege.shards(1));
        assertEquals(0, Siege.shards(0));
        for (int health = 1; health <= Siege.HEALTH; health++) {
            assertTrue(Siege.shards(health) >= Siege.shards(health - 1));
            assertTrue(Siege.cracks(health) <= Siege.cracks(health - 1));
        }
    }

    @Test
    void nobodyIsLostWhenARoundRoomIsSplitIntoWaves() {
        for (int count = 9; count <= Route.CROWD; count++) {
            int[][] waves = Siege.waves(7, 5, count);
            assertEquals(3, waves.length);
            assertEquals(count, Arrays.stream(waves).mapToInt(w -> w.length).sum());
        }
    }

    @Test
    void whoeverWalksThroughTheMiddleGoesRoundTheBase() {
        for (double angle = 0; angle < 6.3; angle += .1) {
            double x = 9 * Math.cos(angle), z = 9 * Math.sin(angle), goalX = -9, goalZ = 1;
            for (int step = 0; step < 90 && Math.hypot(goalX - x, goalZ - z) > .6; step++) {
                double far = Math.hypot(goalX - x, goalZ - z);
                double[] next = Siege.around(x, z, x + (goalX - x) / far * .57, z + (goalZ - z) / far * .57);
                x = next[0];
                z = next[1];
                assertTrue(Math.hypot(x, z) >= Siege.KEEP - 1e-9);
            }
            assertTrue(Math.hypot(goalX - x, goalZ - z) <= .6, "stuck at " + x + " " + z);
        }
    }

    @Test
    void theRewardIsNeverSmallerThanItWas() {
        for (int level = 0; level < 50; level++)
            assertTrue(Siege.reward(level / 5, Roster.prize(level, false)) >= 15 * (level / 5 + 1));
    }
}
