package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RallyPaceTest {

    @Test
    void theBallGetsFasterWithEveryCrossingUpToALimit() {
        assertEquals(1.0, RallyPace.speed(0), 1e-9);
        assertTrue(RallyPace.speed(4) > RallyPace.speed(3));
        assertEquals(RallyPace.speed(RallyPace.MAX_CROSSINGS), RallyPace.speed(50), 1e-9);
        assertEquals(1.35, RallyPace.speed(50), 1e-9);
    }

    @Test
    void fasterShotsFlyFewerTicksButNeverTooFew() {
        assertEquals(20, RallyPace.faster(20, 1.0));
        assertEquals(15, RallyPace.faster(20, 1.35));
        assertEquals(RallyPace.MIN_TICKS, RallyPace.faster(7, 1.35));
    }

    @Test
    void theRingShrinksAsTheBallComesDown() {
        assertEquals(RallyPace.MAX_RING, RallyPace.ringRadius(100), 1e-9);
        assertTrue(RallyPace.ringRadius(10) < RallyPace.ringRadius(20));
        assertEquals(RallyPace.MIN_RING, RallyPace.ringRadius(0), 1e-9);
        assertEquals(RallyPace.MIN_RING, RallyPace.ringRadius(-3), 1e-9);
    }

    @Test
    void theCheerGoesUpButStaysInRange() {
        assertTrue(RallyPace.cheerPitch(5) > RallyPace.cheerPitch(3));
        assertEquals(2.0f, RallyPace.cheerPitch(40), 1e-6);
    }
}
