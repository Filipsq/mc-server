package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class CrossingTest {
    @Test
    void portalsStandInTheSameOrderAsThePathsOnTheMap() {
        assertTrue(Crossing.offset(0) < Crossing.offset(1));
        assertTrue(Crossing.offset(1) < Crossing.offset(2));
        assertEquals(0, Crossing.offset(Chart.MIDDLE));
        assertTrue(Crossing.direction(0).contains("Lewa"));
        assertTrue(Crossing.direction(2).contains("Prawa"));
    }

    @Test
    void onlyAnOpenPortalTakesThePlayer() {
        int[] exits = {0, 2};
        assertEquals(0, Crossing.stepped(exits, -5.3, .2));
        assertEquals(2, Crossing.stepped(exits, 4.6, -.5));
        assertEquals(-1, Crossing.stepped(exits, 0, 0), "no portal in the middle");
        assertEquals(-1, Crossing.stepped(exits, -5, 2), "standing in front of it");
        assertEquals(-1, Crossing.stepped(new int[0], 0, 0));
    }

    @Test
    void portalsStandOnFreeFloorInEveryRoom() {
        for (int floor = Chart.ENTRANCE; floor < Chart.BOSS_FLOOR; floor++)
            for (int lane = 0; lane < Chart.LANES; lane++)
                for (int exit = 0; exit < Chart.LANES; exit++)
                    // The frame covers three blocks across; players walk in from the south.
                    for (int dx = -1; dx <= 1; dx++)
                        for (int dz = 0; dz <= 1; dz++) {
                            WildCanvas room = Wilds.room(0, Vault.shape(0, floor), Vault.variant(floor, lane));
                            int x = (int) Crossing.offset(exit) + dx, z = dz - Crossing.DEPTH;
                            assertTrue(
                                    WildsTest.walkable(room.get(x, 1, z)) && WildsTest.walkable(room.get(x, 2, z)),
                                    "floor " + floor + " lane " + lane + " portal " + exit);
                        }
    }
}
