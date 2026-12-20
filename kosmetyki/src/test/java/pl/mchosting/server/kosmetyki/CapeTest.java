package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CapeTest {
    @Test
    void hideOnlyWhenCameraApproachesShoulderAndAvoidFlicker() {
        assertTrue(AuraPattern.hideCape(false, 40, 0));
        assertTrue(AuraPattern.hideCape(true, 35, 0));
        assertFalse(AuraPattern.hideCape(false, 18, 0));
        assertTrue(AuraPattern.hideCape(false, 0, -80));
        // Standing and looking around: the body stays 50 degrees behind the head, the cape stays.
        assertFalse(AuraPattern.hideCape(false, 0, 50));
        assertFalse(AuraPattern.hideCape(false, 0, -50));
        assertFalse(AuraPattern.hideCape(true, 0, 0));
    }
}
