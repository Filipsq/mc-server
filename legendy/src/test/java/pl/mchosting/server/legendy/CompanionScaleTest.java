package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.act.Size;

final class CompanionScaleTest {
    @Test
    void onThePlazaNothingChangesAndInAFightSmallOnesStayAsTheyAre() {
        assertEquals(1, CompanionScale.of(new Size(3.5, 0, 7, 7), false));
        assertEquals(1, CompanionScale.of(new Size(2.4, 0, 3, 3), true));
        assertTrue(CompanionScale.of(new Size(2.8, 0, 3, 3), true) < 1);
    }

    @Test
    void inAFightTheBigOnesAreOnlyALittleSmaller() {
        for (int id = 0; id < Roster.NAMES.length; id++)
            for (int stars = 0; stars <= Roster.MAX_STARS; stars++) {
                double share = CompanionScale.of(id, stars, true);
                assertTrue(share >= .7 && share <= 1, Roster.NAMES[id] + " " + share);
            }
    }

    @Test
    void aBiggerOneStillLooksBigger() {
        double last = 0;
        for (double wide = 1; wide < 8; wide += .1) {
            double shown = CompanionScale.of(new Size(1, 0, wide, 1), true) * wide;
            assertTrue(shown > last);
            last = shown;
        }
    }

    @Test
    void onlyAnAttackFarFromEveryCameraGrowsAndNotAtOnce() {
        assertEquals(.5, CompanionScale.attacking(.5, .5, 1, CompanionScale.GROWS));
        double now = .5;
        for (int tick = 0; tick < 40; tick++) {
            double next = CompanionScale.attacking(now, .5, 1, 20);
            assertTrue(next - now <= .031);
            now = next;
        }
        assertEquals(1, now, 1e-9);
        assertTrue(CompanionScale.attacking(1, .5, 1, 0) < 1);
    }
}
