package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import org.junit.jupiter.api.Test;

class CourtPlanTest {

    @Test
    void netStandsOnTheMiddleRow() {
        long net = CourtPlan.blocks().stream()
                .filter(p -> p.z() == 0 && p.y() == 0 && p.block().endsWith("_PANE"))
                .count();
        assertEquals(2 * CourtPlan.POST_X - 1, net);
    }

    @Test
    void linesAreInsideTheCourt() {
        assertEquals("WHITE_CONCRETE", CourtPlan.floor(9, 2));
        assertEquals("WHITE_CONCRETE", CourtPlan.floor(1, 17));
        assertEquals("WHITE_CONCRETE", CourtPlan.floor(1, 6));
        assertEquals("ORANGE_CONCRETE", CourtPlan.floor(1, 2));
        assertEquals("ORANGE_TERRACOTTA", CourtPlan.floor(1, 10));
        assertEquals("CYAN_CONCRETE", CourtPlan.floor(10, 2));
        assertTrue(Court.inBounds(9.5, 17.5));
    }

    @Test
    void matchHallsFitBetweenNeighboursAndLeaveTheBallAndReplayCameraClear() {
        assertTrue(2 * CourtPlan.HALL_X < Arenas.SPACING);
        var blocks = new HashMap<Vec3, String>();
        for (var p : CourtPlan.blocks()) {
            assertTrue(Math.abs(p.x()) <= CourtPlan.HALL_X && Math.abs(p.z()) <= CourtPlan.HALL_Z);
            assertNull(blocks.put(new Vec3(p.x(), p.y(), p.z()), p.block()));
            if (Math.abs(p.x()) < CourtPlan.WALL_X && Math.abs(p.z()) < CourtPlan.WALL_Z && p.z() != 0) {
                assertTrue(p.y() < 0 || p.y() >= 24);
            }
        }
        for (int x = -CourtPlan.HALL_X; x <= CourtPlan.HALL_X; x++) {
            for (int z = -CourtPlan.HALL_Z; z <= CourtPlan.HALL_Z; z++) {
                assertEquals(CourtPlan.floor(x, z), blocks.get(new Vec3(x, -1, z)));
                assertTrue(blocks.containsKey(new Vec3(x, HallPlan.roof(x), z)));
            }
        }
        for (int y = 0; y < CourtPlan.WALL_HEIGHT; y++) {
            for (int x = -CourtPlan.WALL_X; x <= CourtPlan.WALL_X; x++) {
                assertTrue(blocks.containsKey(new Vec3(x, y, 0)));
                for (int side : new int[] {-1, 1}) {
                    assertEquals("BARRIER", blocks.get(new Vec3(x, y, side * CourtPlan.WALL_Z)));
                }
            }
            for (int z = -CourtPlan.WALL_Z; z <= CourtPlan.WALL_Z; z++) {
                for (int side : new int[] {-1, 1}) {
                    assertEquals("BARRIER", blocks.get(new Vec3(side * CourtPlan.WALL_X, y, z)));
                }
            }
        }
    }
}
