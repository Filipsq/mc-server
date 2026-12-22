package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class CrowdTest {
    @Test
    void morePlayersFaceMoreBlowsAtOnce() {
        assertEquals(3, Crowd.turns(1));
        assertEquals(5, Crowd.turns(2));
    }

    @Test
    void waitingEnemiesSettleOnTheRingAndGoRound() {
        for (double start : new double[] {1, 4.9}) {
            double x = start, z = 0, turned = 0, angle = 0;
            for (int i = 0; i < 40; i++) {
                double d = Math.hypot(x, z);
                double[] step = Crowd.circle(-x / d, -z / d, d, 1);
                x += step[0];
                z += step[1];
                double now = Math.atan2(z, x);
                turned += Math.abs(Math.IEEEremainder(now - angle, 2 * Math.PI));
                angle = now;
            }
            assertEquals(Crowd.RING, Math.hypot(x, z), .3);
            assertTrue(turned > 2, "went round by " + turned);
        }
    }
}
