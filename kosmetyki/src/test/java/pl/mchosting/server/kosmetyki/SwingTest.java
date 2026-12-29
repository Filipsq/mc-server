package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SwingTest {

    private final Swing swing = new Swing();

    @Test
    void goesFromItsStartToItsEndLikeInTheGame() {
        assertEquals(0, swing.over(0));
        assertTrue(swing.start(true, true, Swing.TICKS));
        for (int i = 0; i <= Swing.TICKS; i++) {
            swing.tick();
            assertTrue(swing.going());
            assertEquals(i / (float) Swing.TICKS, swing.over(0), 1e-6);
        }
        swing.tick();
        assertFalse(swing.going());
        assertEquals(0, swing.over(0));
    }

    @Test
    void anotherClickStartsItAnewOnlyInItsSecondHalf() {
        swing.start(true, true, Swing.TICKS);
        swing.tick();
        swing.tick();
        assertFalse(swing.start(false, true, Swing.TICKS));
        assertTrue(swing.right());
        swing.tick();
        swing.tick();
        assertTrue(swing.start(false, true, Swing.TICKS));
        assertFalse(swing.right());
    }

    @Test
    void looksAheadUntilItIsOver() {
        swing.start(true, true, 6);
        swing.tick();
        assertEquals(.25f, swing.over(1.5), 1e-6);
        assertEquals(0, swing.over(7), "it will be over by then");
        assertEquals(0, new Swing().over(2));
    }

    @Test
    void aSwingOfNoTimeIsNone() {
        swing.start(true, true, 0);
        swing.tick();
        assertEquals(0, swing.over(0));
        swing.tick();
        assertFalse(swing.going());
    }
}
