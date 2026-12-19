package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BodyYawTest {

    @Test
    void standingBodyFollowsTheHeadOnlyPastFiftyDegrees() {
        assertEquals(0, BodyYaw.next(0, 30, 0, 0, false), 0.001);
        assertEquals(20, BodyYaw.next(0, 70, 0, 0, false), 0.001);
        assertEquals(-20, BodyYaw.next(0, -70, 0, 0, false), 0.001);
    }

    @Test
    void walkingTurnsTheBodyTowardsTheWay() {
        float body = 0;
        // Walking towards -x is yaw 90.
        for (int i = 0; i < 40; i++) {
            body = BodyYaw.next(body, 60, -0.2, 0, false);
        }
        assertEquals(90, body, 0.5);
    }

    @Test
    void walkingBackwardsKeepsTheBodyForwards() {
        float body = 0;
        // Looking to +z (yaw 0) while moving to -z.
        for (int i = 0; i < 40; i++) {
            body = BodyYaw.next(body, 0, 0, -0.2, false);
        }
        assertEquals(0, body, 0.5);
    }

    @Test
    void swingingFacesWhereThePlayerLooks() {
        float body = 0;
        for (int i = 0; i < 40; i++) {
            body = BodyYaw.next(body, 40, 0, 0, true);
        }
        assertEquals(40, body, 0.5);
    }

    @Test
    void anglesStayWrapped() {
        float body = BodyYaw.next(170, -170, 0, 0, true);
        assertTrue(body >= -180 && body < 180);
        assertEquals(176, body, 0.001);
        assertEquals(-180, BodyYaw.wrap(180), 0.001);
    }

    @Test
    void fallingLiftsTheCape() {
        double still = AuraPattern.capeSwing(0, 0, false, 0);
        assertTrue(AuraPattern.capeSwing(0, 0, false, -0.5) > still + 0.5);
        assertTrue(AuraPattern.capeSwing(0, 0, false, 0.4) < still);
    }
}
