package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        assertEquals("WHITE_CONCRETE", CourtPlan.floor(4, 2));
        assertEquals("WHITE_CONCRETE", CourtPlan.floor(1, 8));
        assertEquals("BIRCH_PLANKS", CourtPlan.floor(1, 5));
        assertEquals("ORANGE_TERRACOTTA", CourtPlan.floor(5, 2));
        assertTrue(Court.inBounds(4.5, 8.5));
    }
}
