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
}
