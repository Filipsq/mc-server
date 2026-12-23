package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RollRingTest {

    @Test
    void theHuntersSideStaysOpen() {
        for (int of : new int[] {RollRing.ANIMALS, RollRing.BLOCKS}) {
            Set<Double> places = new HashSet<>();
            for (int i = 0; i < of; i++) {
                double angle = RollRing.angle(i, of);
                assertTrue(Math.abs(angle) > Math.toRadians(45) && Math.abs(angle) < Math.PI);
                assertTrue(places.add(angle));
            }
        }
    }

    @Test
    void theRingGrowsWithEveryRarityUpToItsSize() {
        for (int step = 1; step < Rarity.values().length; step++) {
            assertTrue(RollRing.blocks(step) >= RollRing.blocks(step - 1));
            assertTrue(RollRing.animals(step) >= RollRing.animals(step - 1));
        }
        assertEquals(RollRing.BLOCKS, RollRing.blocks(16));
        assertEquals(RollRing.ANIMALS, RollRing.animals(16));
        assertTrue(RollRing.animals(1) > RollRing.animals(0));
    }

    @Test
    void jumpsStartAndEndOnTheGround() {
        assertEquals(0, RollRing.rise(0));
        assertEquals(1, RollRing.rise(RollRing.RISE_TICKS));
        for (int i = 0; i < 80; i++) {
            assertTrue(RollRing.idle(i, 3) >= 0);
            assertTrue(RollRing.cheer(i, 3) >= 0);
        }
        assertEquals(0, RollRing.wave(-1, 1, 1));
        assertEquals(0, RollRing.wave(40, Math.PI, 1));
    }
}
