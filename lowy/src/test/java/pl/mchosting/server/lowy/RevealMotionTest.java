package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RevealMotionTest {
    @Test
    void orbitAndTransitionsStayContinuous() {
        for (int i = 1; i <= RevealMotion.cue(Rarity.values().length - 1); i++) {
            assertTrue(Math.abs(RevealMotion.orbit(i) - RevealMotion.orbit(i - 1)) < .015);
            assertTrue(RevealMotion.release(i) <= RevealMotion.release(i - 1));
        }
        assertEquals(1, RevealMotion.release(0));
        assertEquals(0, RevealMotion.release(9));
        float angle = 179;
        for (int i = 14; i >= 0; i--) {
            float next = RevealMotion.turn(angle, -179, i);
            assertTrue(next >= angle && next - angle < 1);
            angle = next;
        }
        assertEquals(181f, angle, .001);
    }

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

    @Test
    void legendaryShowMovesSmoothlyAndEnds() {
        assertEquals(0, RevealMotion.waveRadius(0));
        assertEquals(6, RevealMotion.waveRadius(RevealMotion.WAVE_TICKS), 1e-9);
        assertEquals(1, RevealMotion.gemFall(-20));
        assertEquals(0, RevealMotion.gemFall(RevealMotion.GEM_FALL_TICKS));
        for (int i = 1; i < 2000; i++) {
            assertTrue(Math.abs(RevealMotion.swing(i) - RevealMotion.swing(i - 1)) < .03);
            for (int k = 0; k < 4; k++) {
                double height = RevealMotion.spiralHeight(i, k);
                assertTrue(height >= 0 && height < 1);
            }
        }
    }
}
