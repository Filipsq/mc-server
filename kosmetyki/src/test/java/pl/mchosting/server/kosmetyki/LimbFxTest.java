package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class LimbFxTest {

    @Test
    void theRightSideOfAPlayerLookingSouthIsToTheWest() {
        AuraPattern.Offset hand = LimbFx.place(new Vector3f(.35f, .7f, -.2f), 0);
        assertEquals(-.35, hand.x(), 1e-6);
        assertEquals(.7, hand.y(), 1e-6);
        assertEquals(.2, hand.z(), 1e-6, "ahead of somebody who looks south");
        AuraPattern.Offset west = LimbFx.place(new Vector3f(.35f, .7f, -.2f), 90);
        assertEquals(-.35, west.z(), 1e-6, "the right side of somebody who looks west is north");
        assertEquals(-.2, west.x(), 1e-6);
    }

    @Test
    void feetAreCloseTogetherOnTheGround() {
        List<AuraPattern.Offset> feet = LimbFx.feet(90);
        assertEquals(2, feet.size());
        AuraPattern.Offset foot = feet.getFirst();
        assertEquals(LimbFx.FOOT_SIDE, Math.hypot(foot.x(), foot.z()), 1e-6);
        assertEquals(LimbFx.FOOT_HEIGHT, foot.y(), 1e-6);
        assertEquals(-foot.z(), feet.get(1).z(), 1e-6);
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
}
