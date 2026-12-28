package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class ClimateTest {

    @Test
    void everyIslandHasItsOwnLight() {
        assertEquals(Climate.WIECZOR, Climate.of(Harbour.START_X, Harbour.START_Z));
        assertEquals(Climate.POLUDNIE, Climate.of(Island.ZATOKA.x, Island.ZATOKA.z));
        assertEquals(Climate.ZORZA, Climate.of(Island.FIORD.x, Island.FIORD.z));
        assertEquals(Climate.POZOGA, Climate.of(Island.WULKAN.x, Island.WULKAN.z));
        assertEquals(Climate.SZTORM, Climate.of(Island.MIASTO.x, Island.MIASTO.z));
        assertEquals(Climate.OTCHLAN, Climate.of(Sea.ABYSS_X, Sea.ABYSS_Z));
    }

    /** A dark shadow on dark water is none: there a fish has to glow. */
    @Test
    void shadowsAreOnlySeenInThePortAndInTheBay() {
        assertFalse(Climate.WIECZOR.night());
        assertFalse(Climate.POLUDNIE.night());
        for (Climate dark :
                new Climate[] {Climate.ZORZA, Climate.POZOGA, Climate.SZTORM, Climate.OTCHLAN, Climate.GWIAZDY}) {
            assertTrue(dark.night(), dark + "");
        }
    }

    @Test
    void theDayMovesStepByStepTheShorterWayRound() {
        for (Climate from : Climate.values()) {
            for (Climate to : Climate.values()) {
                int time = from.time;
                int steps = 0;
                while (time != to.time) {
                    int next = Climate.step(time, to.time);
                    int moved = Math.floorMod(next - time, 24000);
                    assertTrue(moved <= Climate.SPEED || moved >= 24000 - Climate.SPEED, from + " to " + to);
                    time = next;
                    steps++;
                }
                assertTrue(steps <= 12000 / Climate.SPEED, from + " to " + to + " took " + steps);
            }
        }
        assertEquals(23996, Climate.step(4, 20000));
    }
}
