package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShotKindTest {

    @Test
    void attacksAndServesCrossTheNet() {
        assertTrue(ShotKind.SPIKE.crossesTheNet());
        assertTrue(ShotKind.QUICK.crossesTheNet());
        assertTrue(ShotKind.HIT.crossesTheNet());
        assertTrue(ShotKind.LOB.crossesTheNet());
        assertTrue(ShotKind.SERVE.crossesTheNet());
        assertTrue(ShotKind.FAST_SERVE.crossesTheNet());
    }

    @Test
    void passesStayForTeammates() {
        assertFalse(ShotKind.SET.crossesTheNet());
        assertFalse(ShotKind.DIG.crossesTheNet());
        assertFalse(ShotKind.BLOCK.crossesTheNet());
    }
}
