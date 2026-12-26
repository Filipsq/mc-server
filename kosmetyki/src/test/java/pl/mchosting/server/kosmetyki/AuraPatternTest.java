package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AuraPatternTest {

    @Test
    void ringHasPointsOnTheRadius() {
        int points = 8;
        int rising = 3;
        double radius = 1.2;
        var offsets = AuraPattern.ring(0, points, radius, 0.1, rising);
        assertEquals(points + rising, offsets.size());
        for (int i = 0; i < points; i++) {
            AuraPattern.Offset point = offsets.get(i);
            double distance = Math.hypot(point.x(), point.z());
            assertEquals(radius, distance, 1e-9);
        }
    }

    @Test
    void petAtYawZeroIsRightAndBehind() {
        AuraPattern.Offset pet = AuraPattern.pet(0, 0);
        assertTrue(pet.x() < 0);
        assertTrue(pet.z() < 0);
    }

    @Test
    void aFlyingPetTurnsUntilItLooksWhereItsPlayerDoes() {
        float yaw = 170;
        for (int tick = 0; tick < 30; tick++) {
            float next = AuraPattern.petYaw(yaw, -100);
            assertTrue(AuraPattern.turnBetween(yaw, next) >= 0, "the short way around");
            yaw = next;
        }
        assertEquals(-100, yaw, 0.1);
    }

    @Test
    void aheadIsWhereSomebodyLooks() {
        var from = new AuraPattern.Offset(1, 5, 1);
        // Yaw 0 looks along +z, yaw 90 along -x.
        assertEquals(2, AuraPattern.ahead(from, new AuraPattern.Offset(1, 0, 3), 0), 1e-9);
        assertEquals(2, AuraPattern.ahead(from, new AuraPattern.Offset(-1, 0, 1), 90), 1e-9);
        assertEquals(-2, AuraPattern.ahead(from, new AuraPattern.Offset(3, 0, 1), 90), 1e-9);
        assertEquals(0, AuraPattern.ahead(from, new AuraPattern.Offset(3, 0, 1), 0), 1e-9);
    }

    /** A ball as big as an ornament on its way around the head never comes into the view of somebody who looks ahead. */
    @Test
    void anOrnamentCirclesOutOfTheView() {
        double size = 0.34;
        double yaw = 130;
        double least = 90;
        for (int tick = 0; tick < 4000; tick++) {
            AuraPattern.Offset at = AuraPattern.orbit(tick, false, yaw);
            double ahead = -Math.sin(Math.toRadians(yaw)) * at.x() + Math.cos(Math.toRadians(yaw)) * at.z();
            double up = at.y() - 1.62;
            assertTrue(up > 0.5 && up < 1.2, "over the shoulders and not far off: " + up);
            if (ahead > 0) {
                double angle = Math.atan2(up, ahead) - Math.asin(size / Math.hypot(up, ahead));
                least = Math.min(least, Math.toDegrees(angle));
            }
        }
        assertTrue(least > 40, "it comes down to " + least + " degrees over the middle of the view");
    }
}
