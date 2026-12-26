package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    @Test
    void backpackStaysUntilLookingAlmostStraightDown() {
        assertFalse(AuraPattern.hidePack(false, 40, 0));
        assertFalse(AuraPattern.hidePack(false, 70, 0));
        assertTrue(AuraPattern.hidePack(false, 75, 0));
        assertTrue(AuraPattern.hidePack(true, 70, 0));
        assertFalse(AuraPattern.hidePack(true, 60, 0));
        assertTrue(AuraPattern.hidePack(false, 0, 80));
    }

    @Test
    void theWearerSeesTheirWholeBackpackUntilTheyLookDownAtIt() {
        assertFalse(AuraPattern.nearPack(false, 30, 0));
        assertTrue(AuraPattern.nearPack(false, 50, 0));
        assertTrue(AuraPattern.nearPack(true, 44, 0), "no trembling at the edge");
        assertFalse(AuraPattern.nearPack(true, 40, 0));
        assertTrue(AuraPattern.nearPack(false, 30, -50), "sooner with the head turned over a shoulder");
        assertFalse(AuraPattern.nearPack(false, 0, 50));
    }

    @Test
    void aTurningCapeIsALittleAheadAndNeverFarPastTheBody() {
        assertEquals(90, AuraPattern.capeYaw(90, 0), 1e-3);
        assertEquals(93, AuraPattern.capeYaw(90, 2), 1e-3);
        assertEquals(87, AuraPattern.capeYaw(90, -2), 1e-3);
        assertEquals(98, AuraPattern.capeYaw(90, 45), 1e-3, "a quick turn that may end at any moment");
        assertEquals(82, AuraPattern.capeYaw(90, -45), 1e-3);
    }
}
