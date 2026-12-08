package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PerfectClockTest {

    @Test
    void theHandGoesRoundOncePerTurn() {
        assertEquals(0.0, PerfectClock.hand(0), 1e-9);
        assertEquals(0.5, PerfectClock.hand(PerfectClock.TURN / 2), 1e-9);
        assertEquals(PerfectClock.hand(3), PerfectClock.hand(3 + PerfectClock.TURN), 1e-9);
    }

    @Test
    void aboutOneTickInSevenIsPerfect() {
        int perfect = 0;
        for (int age = 0; age < PerfectClock.TURN; age++) {
            if (PerfectClock.perfect(age)) {
                perfect++;
            }
        }
        assertEquals(2, perfect);
    }

    @Test
    void aClickRightAfterTheJumpIsNotPerfect() {
        assertFalse(PerfectClock.perfect(0));
        assertFalse(PerfectClock.perfect(1));
        assertFalse(PerfectClock.perfect(-1));
    }

    @Test
    void theGreenPartComesAgainOnTheNextTurn() {
        int first = -1;
        for (int age = 0; age < PerfectClock.TURN; age++) {
            if (PerfectClock.perfect(age)) {
                first = age;
                break;
            }
        }
        assertTrue(first > 0);
        assertTrue(PerfectClock.perfect(first + PerfectClock.TURN));
    }
}
