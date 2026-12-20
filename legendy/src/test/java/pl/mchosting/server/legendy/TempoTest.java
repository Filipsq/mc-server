package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class TempoTest {
    private static final int[] MOVES = {0, 1, 2, 3, 4, 5, Hazard.SIGNATURE};

    @Test
    void theNumbersOfTheFightStayTheSame() {
        // Warning and the time from one hit to the next warning, as the boss loop always had them.
        assertEquals(8, Tempo.of(0, false, false).warn());
        assertEquals(6, Tempo.of(0, true, false).warn());
        assertEquals(10, Tempo.of(Hazard.SIGNATURE, true, false).warn());
        assertEquals(6, Tempo.of(1, false, true).warn());
        assertEquals(5, Tempo.of(1, true, true).warn());
        assertEquals(15, Tempo.of(0, false, false).next(0));
        assertEquals(9, Tempo.of(0, true, false).next(0));
        assertEquals(8, Tempo.of(0, false, true).next(0));
        assertEquals(5, Tempo.of(0, true, true).next(0));
    }

    @Test
    void everyAttackHasThreeReadablePhases() {
        for (boolean rage : new boolean[] {false, true})
            for (boolean shadow : new boolean[] {false, true})
                for (int move : MOVES) {
                    Tempo tempo = Tempo.of(move, rage, shadow);
                    String what = move + " " + rage + " " + shadow;
                    assertTrue(tempo.warn() >= Tempo.LEAST_WARNING, "time to get away: " + what);
                    assertTrue(tempo.recover() >= 2, "a window to strike back: " + what);
                    assertTrue(tempo.rest() >= 1, "a breath before the next warning: " + what);
                }
    }

    @Test
    void theSignatureAttackWarnsLongest() {
        for (int move : MOVES)
            assertTrue(Tempo.of(Hazard.SIGNATURE, true, false).warn()
                    >= Tempo.of(move, true, false).warn());
    }

    @Test
    void theWindupFillsUpToTheHitAndTheBossRecoversAfterIt() {
        Tempo tempo = Tempo.of(0, false, false);
        int start = 100, impact = tempo.impact(start);
        assertEquals(108, impact);
        assertEquals(0, tempo.windup(start, start));
        assertTrue(tempo.windup(start, start + 4) > tempo.windup(start, start + 2));
        assertEquals(1, tempo.windup(start, impact));
        assertEquals(0, tempo.fatigue(impact, impact), "the hit frame itself is the blow, not the rest");
        assertEquals(1, tempo.fatigue(impact, impact + 1));
        assertTrue(tempo.fatigue(impact, impact + tempo.recover()) > 0);
        assertEquals(0, tempo.fatigue(impact, impact + tempo.recover() + 1));
        assertTrue(tempo.next(impact) > impact + tempo.recover());
    }
}
