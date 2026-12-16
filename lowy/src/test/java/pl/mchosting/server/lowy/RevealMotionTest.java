package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RevealMotionTest {
    @Test
    void filmBeatsLeaveEveryRollAndLockVisible() {
        int previous = 0;
        for (var tier : Rarity.values()) {
            int i = tier.ordinal();
            int start = RevealMotion.start(i);
            assertEquals(previous + RevealMotion.scene(i), start);
            int cue = RevealMotion.cue(i);
            assertTrue(cue - start >= 8);
            assertEquals(RevealMotion.beat(i) - (i == 0 ? 0 : RevealMotion.beat(i - 1)), cue - start);
            previous = cue;
        }
        assertTrue(RevealMotion.scene(Rarity.RELIKTOWY.ordinal()) >= 20);
    }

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
