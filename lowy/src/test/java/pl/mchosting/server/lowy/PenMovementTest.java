package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PenMovementTest {
    @Test
    void penEndermenStayPutWithoutFreezingOrdinaryAnimalsOrWildEndermen() {
        assertFalse(SpeciesLook.walksInPen(Species.ENDERMAN));
        assertFalse(SpeciesLook.walksInPen(Species.SHULKER));
        assertFalse(SpeciesLook.walksInPen(Species.PAPUGA));
        assertTrue(SpeciesLook.walksInPen(Species.KROWA));
        assertFalse(SpeciesLook.standsStill(Species.ENDERMAN));
    }
}
