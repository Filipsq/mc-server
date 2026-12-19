package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AimDriveTest {

    private static final double EPS = 1e-9;

    private static void assertPush(double x, double z, AimDrive.Push push) {
        assertEquals(x, push.x(), EPS);
        assertEquals(z, push.z(), EPS);
    }

    @Test
    void lookingDownTheTunnelKeysWorkAsBefore() {
        assertPush(0, 1, AimDrive.push(0f, 1, 0, 1.0));
        assertPush(0, -1, AimDrive.push(0f, -1, 0, 1.0));
        assertPush(1, 0, AimDrive.push(0f, 0, 1, 1.0));
        assertPush(-1, 0, AimDrive.push(0f, 0, -1, 1.0));
    }

    @Test
    void forwardFollowsTheLook() {
        // Turned around (looking north): forward goes back towards the stand.
        assertPush(0, -2.5, AimDrive.push(180f, 1, 0, 2.5));
        // Looking west (-x): forward goes west, left goes south.
        assertPush(-1, 0, AimDrive.push(90f, 1, 0, 1.0));
        assertPush(0, 1, AimDrive.push(90f, 0, 1, 1.0));
        // Looking east (+x), also as a negative yaw.
        assertPush(1, 0, AimDrive.push(-90f, 1, 0, 1.0));
        assertPush(1, 0, AimDrive.push(270f, 1, 0, 1.0));
    }

    @Test
    void diagonalIsNotFaster() {
        AimDrive.Push push = AimDrive.push(37f, 1, -1, 2.5);
        assertEquals(2.5, Math.hypot(push.x(), push.z()), EPS);
    }

    @Test
    void noKeysOrOppositeKeysStandStill() {
        assertPush(0, 0, AimDrive.push(123f, 0, 0, 1.0));
        assertEquals(0, AimDrive.axis(true, true));
        assertEquals(0, AimDrive.axis(false, false));
        assertEquals(1, AimDrive.axis(true, false));
        assertEquals(-1, AimDrive.axis(false, true));
    }
}
