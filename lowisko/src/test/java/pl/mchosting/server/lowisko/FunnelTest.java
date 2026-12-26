package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class FunnelTest {

    @Test
    void theWaterIsFlatAtTheRimAndDeepInTheMiddle() {
        assertTrue(Funnel.water(Funnel.RIM, 1).still());
        assertTrue(Funnel.water(2, 0).still());
        assertEquals(6, Funnel.water(0.1, 1).empty());
        double before = -1;
        for (double away = Funnel.RIM; away > 0; away -= 0.1) {
            Funnel.Water water = Funnel.water(away, 1);
            double low = water.empty() + (8 - water.ninths()) / 9.0;
            assertTrue(low >= before - 1e-9, "the water rises again at " + away);
            assertTrue(water.level() >= 0 && water.level() <= 7, "level " + water.level());
            // Half a ninth of rounding, and a ninth where a full block of water ends below its top.
            assertEquals(Funnel.down(away, 1), low, 1.5 / 9 + 1e-9, "at " + away);
            before = low;
        }
    }

    /** The slowest raft makes 0.27 blocks a tick. */
    @Test
    void theCurrentIsWeakerThanARaftAndPushesOutOfTheHole() {
        for (double away = 0; away < 30; away += 0.25) {
            double[] flows = Funnel.current(away, 1);
            assertTrue(Math.hypot(flows[0], flows[1]) < 0.16, "at " + away);
            assertTrue(away > Funnel.RIM || flows[0] > 0, "it holds a boat at " + away);
        }
        assertEquals(0, Funnel.current(20, 1)[1]);
        assertEquals(0, Funnel.current(10, 0)[1]);
    }
}
