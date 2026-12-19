package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ZoneFenceTest {

    @Test
    void wholeBodyStaysOffTheGatesAndWalls() {
        for (Zone zone : Zone.values()) {
            for (double half : new double[] {0.25, 0.45, 0.975}) {
                ZoneFence fence = ZoneFence.of(zone, half);
                assertTrue(fence.minZ() - half > Layout.zoneStartZ(zone) + Layout.GATE_DEPTH + 0.99);
                assertTrue(fence.maxZ() + half < Layout.zoneEndZ(zone) + 0.01);
                assertTrue(fence.minX() - half > Layout.FIELD_MIN_X);
                assertTrue(fence.maxX() + half < Layout.FIELD_MAX_X + 1);
            }
        }
    }

    @Test
    void clampPutsAnAnimalBackInside() {
        ZoneFence fence = ZoneFence.of(Zone.LAS, 0.5);
        assertEquals(fence.maxZ(), fence.clampZ(Layout.zoneStartZ(Zone.SAWANNA) + 2));
        assertEquals(fence.minZ(), fence.clampZ(Layout.zoneEndZ(Zone.LAKA)));
        assertEquals(fence.minX(), fence.clampX(-40));
        assertEquals(3.25, fence.clampX(3.25));
    }

    @Test
    void onlyTheRimTurnsAnimalsBack() {
        ZoneFence fence = ZoneFence.of(Zone.LAKA, 0.5);
        double middleZ = (fence.minZ() + fence.maxZ()) / 2;
        assertFalse(fence.nearEdge(0, middleZ));
        assertTrue(fence.nearEdge(0, fence.maxZ() - 1));
        assertTrue(fence.nearEdge(fence.minX() + 1, middleZ));
    }
}
