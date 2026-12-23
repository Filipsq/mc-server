package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

class GateRegionTest {

    @Test
    void theWayOutLeadsTowardsThePointInFront() {
        GateRegion west = GateRegion.between("wyspy", -26, 101, 2, -24, 104, 10);
        assertArrayEquals(new int[] {1, 0}, west.wayOut(0.5, -6.5));
        assertArrayEquals(new int[] {-1, 0}, west.wayOut(-60, 6));
        GateRegion south = GateRegion.between("wyspy", -4, 101, 20, 4, 104, 22);
        assertArrayEquals(new int[] {0, -1}, south.wayOut(0.5, -6.5));
        assertArrayEquals(new int[] {0, 1}, south.wayOut(0.5, 40));
    }
}
