package pl.mchosting.server.api;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class UnderConstructionTest {

    @Test
    void onlyStaffGoIntoAClosedGame() {
        assertTrue(UnderConstruction.includes("las"));
        assertFalse(UnderConstruction.mayEnter("las", permission -> false));
        assertTrue(UnderConstruction.mayEnter("las", UnderConstruction.ENTER::equals));
    }

    @Test
    void everyoneGoesIntoAnOpenGame() {
        assertFalse(UnderConstruction.includes(Stats.LOWY));
        assertTrue(UnderConstruction.mayEnter(Stats.LOWY, permission -> false));
        assertFalse(UnderConstruction.includes(FishingGame.ID));
        assertTrue(UnderConstruction.mayEnter(FishingGame.ID, permission -> false));
    }
}
