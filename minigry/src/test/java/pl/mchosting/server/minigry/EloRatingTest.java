package pl.mchosting.server.minigry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EloRatingTest {

    @Test
    void expectedProbabilitiesAreSymmetric() {
        assertEquals(0.5, EloRating.expected(1000, 1000), 1e-9);
        assertEquals(1.0, EloRating.expected(1200, 1000) + EloRating.expected(1000, 1200), 1e-9);
    }

    @Test
    void changeUsesHigherKForNewcomersAndZeroOnEqualDraw() {
        assertEquals(20, EloRating.change(1000, 1000, 1, 0));
        assertEquals(10, EloRating.change(1000, 1000, 1, 10));
        assertEquals(-10, EloRating.change(1000, 1000, 0, 10));
        assertEquals(0, EloRating.change(1000, 1000, 0.5, 0));
        assertEquals(0, EloRating.change(1000, 1000, 0.5, 10));
    }

    @Test
    void beatingStrongerPaysMoreAndLosingToStrongerCostsLess() {
        int winVsWeaker = EloRating.change(1000, 800, 1, 10);
        int winVsStronger = EloRating.change(1000, 1200, 1, 10);
        assertTrue(winVsWeaker < winVsStronger);

        int lossVsStronger = EloRating.change(1000, 1200, 0, 10);
        int lossVsWeaker = EloRating.change(1000, 800, 0, 10);
        assertTrue(Math.abs(lossVsStronger) < Math.abs(lossVsWeaker));
    }

    @Test
    void changeNeverDropsRatingBelowZero() {
        int delta = EloRating.change(5, 1500, 0, 0);
        assertTrue(delta >= -5);
    }

    @Test
    void rejectsInvalidScoreOrNegativeRating() {
        assertThrows(IllegalArgumentException.class, () -> EloRating.change(1000, 1000, 0.3, 0));
        assertThrows(IllegalArgumentException.class, () -> EloRating.change(-1, 1000, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> EloRating.change(1000, -1, 1, 0));
    }

    @Test
    void computesRatingFromCountersAndRejectsNegative() {
        assertEquals(1000, EloRating.rating(0, 0));
        assertEquals(1030, EloRating.rating(50, 20));
        assertEquals(0, EloRating.rating(0, 5000));
        assertThrows(IllegalArgumentException.class, () -> EloRating.rating(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> EloRating.rating(0, -1));
    }
}
