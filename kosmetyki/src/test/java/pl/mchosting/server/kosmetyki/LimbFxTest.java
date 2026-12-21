package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class LimbFxTest {

    @Test
    void rightHandOfAPlayerLookingSouthIsToTheWest() {
        List<AuraPattern.Offset> hands = LimbFx.points(false, 0, false);
        assertEquals(-LimbFx.HAND_SIDE, hands.get(0).x(), 1e-9);
        assertEquals(LimbFx.HAND_SIDE, hands.get(1).x(), 1e-9);
        assertEquals(0, hands.get(0).z(), 1e-9);
        assertEquals(LimbFx.HAND_HEIGHT, hands.get(0).y(), 1e-9);
    }

    @Test
    void feetAreCloserAndLowerThanHandsAndSneakingLowersTheHands() {
        AuraPattern.Offset foot = LimbFx.points(true, 90, false).get(0);
        assertEquals(LimbFx.FOOT_SIDE, Math.hypot(foot.x(), foot.z()), 1e-9);
        assertEquals(LimbFx.FOOT_HEIGHT, foot.y(), 1e-9);
        assertTrue(LimbFx.points(false, 90, true).get(0).y()
                < LimbFx.points(false, 90, false).get(0).y());
    }

    @Test
    void spikeGrowsAPointATickThenWaits() {
        int longest = 0;
        int empty = 0;
        for (long tick = 0; tick < 2L * LimbFx.SPIKE_TICKS; tick++) {
            List<AuraPattern.Offset> spike = LimbFx.spike(tick, 0);
            longest = Math.max(longest, spike.size());
            if (spike.isEmpty()) {
                empty++;
            }
            for (int i = 1; i < spike.size(); i++) {
                assertTrue(spike.get(i).y() > spike.get(i - 1).y());
            }
        }
        assertEquals(LimbFx.SPIKE_TICKS, longest);
        assertEquals(LimbFx.SPIKE_TICKS, empty);
    }

    @Test
    void orbitStaysOnItsCircle() {
        for (long tick = 0; tick < 40; tick++) {
            AuraPattern.Offset point = LimbFx.orbit(tick, 20, 0.2, 0.5);
            assertEquals(0.2, Math.hypot(point.x(), point.z()), 1e-9);
        }
    }

    @Test
    void ankleWingStaysOpenAndSweepsBackOnlyWhenRunning() {
        for (long tick = 0; tick < 200; tick++) {
            LimbFx.AnkleWing standing = LimbFx.ankleWing(tick, 0, 0);
            LimbFx.AnkleWing running = LimbFx.ankleWing(tick, 0.3, 1);
            assertEquals(0, standing.sweep(), 1e-9);
            assertTrue(standing.splay() > 0.3 && standing.splay() < 0.8);
            assertTrue(running.splay() > 0.1 && running.splay() < 1.0);
            assertEquals(0.75, running.sweep(), 1e-9);
        }
    }
}
