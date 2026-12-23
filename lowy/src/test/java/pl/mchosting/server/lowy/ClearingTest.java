package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The camera stands six blocks east of the catch. */
class ClearingTest {
    private static final double RING = 4;

    private static boolean before(double x, double z) {
        return Clearing.before(x, z, 6, 0, RING);
    }

    @Test
    void nothingGrowsBetweenTheCatchAndTheCamera() {
        assertTrue(before(3, 0), "halfway");
        assertTrue(before(5.5, 1.5), "next to the camera");
        assertTrue(before(7, 1), "right behind the camera, which still moves");
    }

    @Test
    void nothingGrowsInTheRingAroundTheCatch() {
        assertTrue(before(0, 3.5), "at its side");
        assertTrue(before(-3.5, 0), "behind it");
    }

    @Test
    void theRestOfTheZoneStaysGreen() {
        assertFalse(before(-5, 0), "behind the ring");
        assertFalse(before(6, 4), "far beside the camera");
        assertFalse(before(9, 0), "far behind the camera");
    }

    @Test
    void aCameraRightOverTheCatchLeavesOnlyTheRing() {
        assertTrue(Clearing.before(1, 1, 0, 0, RING));
        assertFalse(Clearing.before(5, 0, 0, 0, RING));
    }
}
