package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PostureTest {

    private static final Swing RIGHT = swing(true, true);

    private static Swing swing(boolean right, boolean strikes) {
        Swing swing = new Swing();
        swing.start(right, strikes, Swing.TICKS);
        return swing;
    }

    private static Posture.Doing doing(Posture.Grip right, Posture.Grip left) {
        return new Posture.Doing(false, false, right, left, false, 0, 0);
    }

    private static final Posture.Doing NOTHING = doing(Posture.Grip.EMPTY, Posture.Grip.EMPTY);

    @Test
    void somebodyWhoStandsLetsTheirArmsHang() {
        assertEquals(Posture.REST, Posture.of(NOTHING, Steps.Stride.NONE, RIGHT, 0));
        Posture holds = Posture.of(doing(Posture.Grip.HOLDS, Posture.Grip.EMPTY), Steps.Stride.NONE, RIGHT, 0);
        assertEquals(-Math.PI / 10, holds.right().x(), 1e-6);
        assertEquals(0, holds.left().x(), 1e-6);
    }

    @Test
    void aStrikeTurnsTheTrunkAndLiftsOneArm() {
        Posture strikes = Posture.of(NOTHING, Steps.Stride.NONE, RIGHT, .2f);
        assertTrue(strikes.twist() > .05, "towards the side of the arm");
        assertTrue(strikes.right().x() < -1, "up in front");
        assertTrue(Math.abs(strikes.left().x()) < .3);
        Posture other = Posture.of(NOTHING, Steps.Stride.NONE, swing(false, true), .2f);
        assertEquals(-strikes.twist(), other.twist(), 1e-6);
        assertTrue(other.left().x() < -1);
        Posture turns = Posture.of(NOTHING, Steps.Stride.NONE, swing(true, false), .2f);
        assertEquals(strikes.twist(), turns.twist(), 1e-6, "with some things only the body turns");
        assertEquals(0, turns.right().x(), 1e-6);
    }

    @Test
    void bothArmsAimWithABow() {
        Posture draws = Posture.of(doing(Posture.Grip.DRAWS, Posture.Grip.EMPTY), Steps.Stride.NONE, RIGHT, 0);
        assertEquals(-Math.PI / 2, draws.right().x(), 1e-6);
        assertEquals(-Math.PI / 2, draws.left().x(), 1e-6);
        assertTrue(draws.left().y() > draws.right().y(), "the other hand reaches across");
        Posture left = Posture.of(doing(Posture.Grip.EMPTY, Posture.Grip.DRAWS), Steps.Stride.NONE, RIGHT, 0);
        assertEquals(-draws.right().y(), left.left().y(), 1e-6);
        assertEquals(-draws.left().y(), left.right().y(), 1e-6);
    }

    @Test
    void armsThatAimAreBusy() {
        assertFalse(NOTHING.busy());
        assertFalse(doing(Posture.Grip.HOLDS, Posture.Grip.HOLDS).busy());
        assertTrue(doing(Posture.Grip.AIMS, Posture.Grip.EMPTY).busy());
        assertTrue(doing(Posture.Grip.HOLDS, Posture.Grip.LOOKS_THROUGH).busy());
        assertTrue(new Posture.Doing(false, false, Posture.Grip.HOLDS, Posture.Grip.EMPTY, true, 0, 0).busy());
    }

    @Test
    void sneakingAndSittingMoveTheArms() {
        Posture.Doing sneaks = new Posture.Doing(true, false, Posture.Grip.EMPTY, Posture.Grip.EMPTY, false, 0, 0);
        assertEquals(.4, Posture.of(sneaks, Steps.Stride.NONE, RIGHT, 0).left().x(), 1e-6);
        Posture.Doing sits = new Posture.Doing(false, true, Posture.Grip.EMPTY, Posture.Grip.EMPTY, false, 0, 0);
        assertEquals(
                -Math.PI / 5,
                Posture.of(sits, Steps.Stride.NONE, RIGHT, 0).left().x(),
                1e-6);
    }
}
