package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class FacingTest {
    @Test
    void yawsFollowMinecraft() {
        assertEquals(0, Facing.yaw(0, 1), 1e-4, "south");
        assertEquals(90, Facing.yaw(-1, 0), 1e-4, "west");
        assertEquals(-90, Facing.yaw(1, 0), 1e-4, "east");
        assertEquals(180, Math.abs(Facing.yaw(0, -1)), 1e-4, "north");
    }

    @Test
    void aTurnIsLimitedPerFrame() {
        assertEquals(65, Facing.turn(0, 120, 65), 1e-4);
        assertEquals(-65, Facing.turn(0, -120, 65), 1e-4);
        assertEquals(30, Facing.turn(0, 30, 65), 1e-4, "a small turn is made at once");
    }

    @Test
    void turnsTheShortWayAcrossTheSeam() {
        assertEquals(-170, Facing.turn(170, -170, 65), 1e-4, "20 degrees across ±180, not 340 back");
        assertEquals(-170, Facing.turn(-170, 190, 65), 1e-4, "190 is the same as -170");
        assertEquals(-55, Facing.turn(10, -100, 65), 1e-4);
        assertEquals(175, Facing.turn(-175, 170, 10), 1e-4);
    }

    @Test
    void aHalfTurnTakesAFewFramesAndThenHolds() {
        float yaw = 10;
        int frames = 0;
        while (Math.abs(Facing.delta(yaw, -170)) > 1e-3) {
            float next = Facing.turn(yaw, -170, Facing.ENEMY);
            assertTrue(Math.abs(Facing.delta(yaw, next)) <= Facing.ENEMY + 1e-3);
            yaw = next;
            frames++;
        }
        assertEquals(3, frames);
        assertEquals(yaw, Facing.turn(yaw, -170, Facing.ENEMY), 1e-4);
    }

    @Test
    void anglesStayInRange() {
        for (float a = -720; a <= 720; a += 7.5f) {
            float w = Facing.wrap(a);
            assertTrue(w >= -180 && w < 180, "wrap " + a);
            float d = Facing.delta(0, a);
            assertTrue(d > -180 && d <= 180, "delta " + a);
        }
    }
}
