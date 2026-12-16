package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RevealMotionTest {
    @Test
    void eachTierIsBiggerHigherAndFaster() {
        int interval = RevealMotion.beat(0);
        for (int i = 1; i < Rarity.values().length; i++) {
            int next = RevealMotion.beat(i) - RevealMotion.beat(i - 1);
            assertTrue(next >= 2 && next < interval);
            assertTrue(RevealMotion.growth(i) > RevealMotion.growth(i - 1));
            assertTrue(RevealMotion.pitch(i) > RevealMotion.pitch(i - 1));
            interval = next;
        }
    }
}
