package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class CompanionVeilTest {
    private static CompanionVeil.Body at(double x, double z) {
        return new CompanionVeil.Body(x, -.5, z, 1);
    }

    @Test
    void itTurnsSeeThroughWhenAPlayerComesCloseAndBackALittleLater() {
        assertFalse(CompanionVeil.near(at(0, 2.3), false));
        assertTrue(CompanionVeil.near(at(0, 2.1), false));
        assertTrue(CompanionVeil.near(at(0, 2.4), true), "no flicker at the edge");
        assertFalse(CompanionVeil.near(at(0, 2.6), true));
        assertFalse(CompanionVeil.near(new CompanionVeil.Body(0, 4, 0, 1), false), "far over the head");
    }

    @Test
    void itIsGoneOnlyForACameraInItsBody() {
        assertTrue(CompanionVeil.inside(at(0, 1.2), 1, false));
        assertFalse(CompanionVeil.inside(at(0, 1.4), 1, false));
        assertTrue(CompanionVeil.inside(at(0, 1.6), 1, true), "no flicker at the edge");
        assertFalse(CompanionVeil.inside(at(0, 1.8), 1, true));
        // A small one at the feet and a bird over the head are not in front of the camera.
        assertFalse(CompanionVeil.inside(new CompanionVeil.Body(0, -1.3, 0, .4), .35, false));
        assertFalse(CompanionVeil.inside(new CompanionVeil.Body(0, 2, 0, 1), .8, true));
    }

    @Test
    void inAFightItDoesNotHideTheEnemy() {
        assertTrue(CompanionVeil.hides(at(.5, 4), 0, 0, 1, 9, false));
        assertFalse(CompanionVeil.hides(at(3, 4), 0, 0, 1, 9, false), "beside the line");
        assertFalse(CompanionVeil.hides(at(.5, -4), 0, 0, 1, 9, false), "behind the player");
        assertFalse(CompanionVeil.hides(at(.5, 8), 0, 0, 1, 9, false), "at the enemy");
        assertFalse(CompanionVeil.hides(at(.5, 4), 0, 0, 1, 0, false), "no enemy");
        assertTrue(CompanionVeil.hides(at(1.3, 4), 0, 0, 1, 9, true)
                && !CompanionVeil.hides(at(1.3, 4), 0, 0, 1, 9, false));
    }

    @Test
    void inAFightTheOneBehindStaysAsItIs() {
        assertTrue(CompanionVeil.before(at(0, 3), 0, 1, false));
        assertFalse(CompanionVeil.before(at(0, -3), 0, 1, true));
        assertFalse(CompanionVeil.before(at(3, 0), 0, 1, false));
    }

    @Test
    void theFightTurnsWithThePlayerOnlyWhenTheyReallyTurn() {
        var follow = new CompanionFollow();
        follow.update(0, 0, 0);
        for (int i = 0; i < 40; i++) follow.update(0, 0, i % 8 < 4 ? 40 : -40);
        assertEquals(1, follow.stanceZ(), 1e-9);
        for (int i = 0; i < 12; i++) follow.update(0, 0, 170);
        assertTrue(follow.stanceZ() < -.95);
    }
}
