package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MotionTest {

    private static final long MS = 1_000_000;
    private static final Posture.Doing NOTHING =
            new Posture.Doing(false, false, Posture.Grip.EMPTY, Posture.Grip.EMPTY, false, 0, 0);

    private final Motion motion = new Motion();
    private long now = 1_000 * MS;

    /** One tick of the server; the player's game had one, too, some time before. */
    private void tick(double way, int ping) {
        tick(NOTHING, way, ping);
    }

    private void tick(Posture.Doing doing, double way, int ping) {
        motion.step(way, now + 30 * MS);
        now += 50 * MS;
        motion.tick(false, now);
        motion.hold(doing, way, false, ping, now);
    }

    @Test
    void theOthersSeeAStrikeAsTheServerCountsIt() {
        motion.swing(true, true, Swing.TICKS, now + 40 * MS);
        tick(0, 0);
        assertFalse(motion.swinging(), "they hear of it only now");
        tick(0, 0);
        assertTrue(motion.swinging());
        assertTrue(motion.seen().right().x() < -1);
        for (int i = 0; i < Swing.TICKS; i++) {
            tick(0, 0);
        }
        assertEquals(Posture.REST, motion.seen());
    }

    @Test
    void theyAreATickAheadWhenTheyHeardOfItLongBeforeTheTick() {
        motion.swing(true, true, Swing.TICKS, now + 5 * MS);
        tick(0, 0);
        assertTrue(motion.swinging());
    }

    @Test
    void anArmIsUpOnceForEverySwing() {
        int up = 0;
        for (int i = 0; i < 20; i++) {
            if (i == 2 || i == 3 || i == 12) {
                motion.swing(false, true, Swing.TICKS, now + 40 * MS); // the second one finds the first one still going
            }
            tick(0, 0);
            if (motion.struck()) {
                up++;
                assertFalse(motion.rightSwings());
                assertTrue(motion.seen().left().x() < -1, "the fist is out in front");
            }
        }
        assertEquals(2, up);
    }

    /** Where a strike has everything once this much of it is over. */
    private static Posture strike(float over) {
        Swing swing = new Swing();
        swing.start(true, true, Swing.TICKS);
        return Posture.of(NOTHING, Steps.Stride.NONE, swing, over);
    }

    @Test
    void thePlayersOwnGameIsAheadByTheWayThereAndBack() {
        motion.swing(true, true, Swing.TICKS, now + 5 * MS);
        tick(0, 0);
        // Its last word is 20 ms old, and the answer waits for half a tick.
        assertEquals(strike(.9f / Swing.TICKS).right().x(), motion.own().right().x(), 1e-3);
        tick(0, 100);
        assertEquals(
                strike(3.9f / Swing.TICKS).right().x(), motion.own().right().x(), 1e-3);
        tick(0, 100);
        tick(0, 100);
        tick(0, 100);
        assertEquals(Posture.REST, motion.own(), "over by the time the player sees it");
        assertTrue(motion.swinging(), "but the others still see it");
    }

    @Test
    void onlyTheirOwnStepsAreKnown() {
        for (int i = 0; i < 12; i++) {
            tick(.216, 40);
        }
        assertTrue(motion.own().right().x() != 0 && motion.own().left().x() != 0);
        assertEquals(-motion.own().right().x(), motion.own().left().x(), 1e-5);
        assertEquals(Posture.REST, motion.seen());
        assertFalse(motion.stance.arms());
    }

    @Test
    void whoAimsDoesNotHaveTheirOwnPauldronsBeforeTheirEyes() {
        Posture.Doing aims = new Posture.Doing(false, false, Posture.Grip.DRAWS, Posture.Grip.EMPTY, false, 0, 0);
        for (int i = 0; i < 3; i++) {
            tick(aims, .216, 40);
        }
        assertEquals(Posture.REST, motion.own());
        assertFalse(motion.ownRests(), "they walk, so their view still bobs");
        assertTrue(motion.seen().right().x() < -1.5 && motion.seen().left().x() < -1.5);
    }

    @Test
    void aGameThatSaysNothingDoesNotMove() {
        motion.swing(true, true, Swing.TICKS, now);
        motion.tick(false, now);
        motion.hold(NOTHING, 0, false, 40, now);
        assertEquals(Posture.REST, motion.own(), "a bot never tells of its ticks");
        tick(0, 40);
        now += 3_000 * MS;
        motion.tick(false, now);
        motion.hold(NOTHING, 0, false, 40, now);
        assertEquals(Posture.REST, motion.own());
    }

    @Test
    void theArmsRestOnceTheStepsHaveFadedOut() {
        tick(0, 40);
        assertTrue(motion.ownRests());
        for (int i = 0; i < 12; i++) {
            tick(.216, 40);
            assertFalse(motion.ownRests());
        }
        tick(0, 40);
        assertFalse(motion.ownRests());
        for (int i = 0; i < 9; i++) {
            tick(0, 40);
        }
        assertTrue(motion.ownRests());
        motion.swing(true, true, Swing.TICKS, now);
        tick(0, 40);
        assertFalse(motion.ownRests());
    }

    @Test
    void theLimbsOfANewBodyHangStill() {
        for (int i = 0; i < 12; i++) {
            tick(.216, 40);
        }
        motion.stop();
        tick(0, 40);
        assertEquals(Posture.REST, motion.own());
    }
}
