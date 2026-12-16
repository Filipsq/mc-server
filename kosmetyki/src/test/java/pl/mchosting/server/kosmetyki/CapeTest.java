package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CapeTest {
    @Test
    void hideOnlyWhenCameraApproachesShoulderAndAvoidFlicker() {
        assertTrue(AuraPattern.hideCape(false, 40, 0));
        assertTrue(AuraPattern.hideCape(true, 18, 0));
        assertFalse(AuraPattern.hideCape(false, 18, 0));
        assertTrue(AuraPattern.hideCape(false, 0, -60));
        assertFalse(AuraPattern.hideCape(true, 0, 0));
    }
}
