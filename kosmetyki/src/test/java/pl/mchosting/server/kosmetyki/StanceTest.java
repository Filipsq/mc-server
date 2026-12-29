package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StanceTest {

    private final Stance stance = new Stance();

    private void stand(int ticks) {
        for (int i = 0; i < ticks; i++) {
            stance.tick(0, false, false, false);
        }
    }

    @Test
    void shellsWaitUntilTheLimbsAreStill() {
        stand(Stance.STEP - 1);
        assertFalse(stance.legs() || stance.arms());
        stand(1);
        assertTrue(stance.legs() && stance.arms());
        stance.tick(.1, false, false, false);
        assertFalse(stance.legs() || stance.arms(), "gone with the first step");
        stand(Stance.STEP);
        stance.tick(0, true, false, false);
        assertFalse(stance.legs(), "a blow shakes the legs again");
    }

    @Test
    void aSwingTakesOnlyThePlayersOwnGloves() {
        stand(Stance.CALM);
        assertTrue(stance.ownArms());
        stance.tick(0, false, true, false);
        assertTrue(stance.arms(), "the others see the glove go with the arm");
        assertFalse(stance.ownArms());
        stand(Stance.CALM - 1);
        assertFalse(stance.ownArms(), "somebody who strikes again and again would see them come and go");
        stand(1);
        assertTrue(stance.ownArms());
    }

    @Test
    void nothingCanBeHeldAtArmsThatAim() {
        stand(Stance.CALM);
        stance.tick(0, false, false, true);
        assertTrue(stance.legs());
        assertFalse(stance.arms() || stance.ownArms());
    }
}
