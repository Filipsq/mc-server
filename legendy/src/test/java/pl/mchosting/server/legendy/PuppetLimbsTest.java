package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.Puppet.Limbs;

final class PuppetLimbsTest {
    private static final double SIZE = 1.6;

    private static Puppet ready(int region, int role) {
        Puppet puppet = new Puppet(region, role, 3);
        puppet.step(10, 0, 0, SIZE, false);
        puppet.step(11, 0, 0, SIZE, false);
        return puppet;
    }

    @Test
    void legsSwingInTurnAndArmsAgainstThem() {
        Puppet puppet = ready(0, 0);
        float forwardRight = 0, forwardLeft = 0;
        for (int now = 12; now < 24; now++) {
            puppet.step(now, .57, .57, SIZE, false);
            Limbs l = puppet.limbs();
            assertEquals(-l.legR(), l.legL(), 1e-6, "one leg forward, the other back");
            assertTrue(l.armR() * l.legR() <= 0, "the right arm swings against the right leg");
            forwardRight = Math.min(forwardRight, l.legR());
            forwardLeft = Math.min(forwardLeft, l.legL());
        }
        assertTrue(forwardRight < -.2 && forwardLeft < -.2, "each leg steps forward in turn");
    }

    @Test
    void shieldBearerRaisesTheSwordBeforeTheBlowAndBringsItDown() {
        Puppet puppet = ready(0, 0);
        puppet.windup(12, 15);
        puppet.step(14, 0, 0, SIZE, false);
        float raised = puppet.limbs().armR();
        assertTrue(raised < -1.5, "sword arm up: " + raised);
        puppet.strike(15);
        puppet.step(15, 0, 0, SIZE, false);
        assertTrue(puppet.limbs().armR() > raised, "the blow brings the arm down");
    }

    @Test
    void standingStillKeepsTheLegsStraight() {
        Puppet puppet = ready(2, 0);
        for (int now = 12; now < 20; now++) {
            puppet.step(now, 0, 0, SIZE, false);
            assertEquals(0, puppet.limbs().legR());
            assertEquals(0, puppet.limbs().legL());
        }
    }

    @Test
    void aFlinchAndADeathMoveTheLimbs() {
        Puppet puppet = ready(0, 0);
        puppet.hurt();
        assertTrue(puppet.limbs().spreadR() > .3);
        puppet.die();
        assertTrue(puppet.limbs().armR() < -1, "arms fly up as it falls");
    }
}
