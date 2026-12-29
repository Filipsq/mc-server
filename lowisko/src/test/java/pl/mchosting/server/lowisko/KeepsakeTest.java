package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The house and the bell in the hotbar: who has them, where they lie, and how long the button has to be held. */
final class KeepsakeTest {

    private static Journal grown() {
        Journal journal = new Journal();
        journal.schooling.course().finish();
        journal.home.stage = 1;
        return journal;
    }

    @Test
    void theHouseComesWithTheFirstHouseAndTheBellWithTheEndOfTheLessons() {
        Journal journal = new Journal();
        assertEquals(Optional.empty(), Keepsake.HOME.slot(journal));
        assertEquals(Optional.empty(), Keepsake.BELL.slot(journal));
        Course.skip(journal, Course.Step.AKWARIUM);
        assertEquals(Optional.of(Hotbar.HOME), Keepsake.HOME.slot(journal));
        assertEquals(Optional.empty(), Keepsake.BELL.slot(journal));
        journal = new Journal();
        Course.skip(journal, Course.Step.DZWON);
        assertEquals(Optional.of(Hotbar.HOME), Keepsake.HOME.slot(journal));
        assertEquals(Optional.of(Hotbar.BELL), Keepsake.BELL.slot(journal));
        assertEquals(Optional.of(Keepsake.BELL), Keepsake.in(journal, Hotbar.BELL));
        assertEquals(Optional.empty(), Keepsake.in(journal, Hotbar.ROD));
    }

    /** Whoever played before there were lessons and has no house yet has only the bell. */
    @Test
    void withoutAHouseThereIsNoWayHome() {
        Journal journal = grown();
        journal.home.stage = 0;
        assertEquals(Optional.empty(), Keepsake.HOME.slot(journal));
        assertEquals(Optional.of(Hotbar.BELL), Keepsake.BELL.slot(journal));
    }

    @Test
    void theHornAndTheGoldenFishKeepTheirSlots() {
        Journal journal = grown();
        journal.wishes = 1;
        assertEquals(Optional.of(Hotbar.HOME), Keepsake.HOME.slot(journal));
        assertEquals(Optional.empty(), Keepsake.BELL.slot(journal));
        journal.skills.put(Skill.ROG, 1);
        assertTrue(journal.can(Skill.ROG));
        assertEquals(Optional.empty(), Keepsake.HOME.slot(journal));
        assertEquals(Optional.empty(), Keepsake.BELL.slot(journal));
        journal.wishes = 0;
        assertEquals(Optional.of(Hotbar.WISH), Keepsake.HOME.slot(journal), "home is worth more than the bell");
        assertEquals(Optional.empty(), Keepsake.BELL.slot(journal));
    }

    /** The lessons ask for both of them, so there they always are. */
    @Test
    void whoeverStillLearnsHasThemInstead() {
        Journal journal = new Journal();
        Course.skip(journal, Course.Step.DZWON);
        journal.wishes = 1;
        journal.skills.put(Skill.ROG, 1);
        assertEquals(Optional.of(Hotbar.HOME), Keepsake.HOME.slot(journal));
        assertEquals(Optional.of(Hotbar.BELL), Keepsake.BELL.slot(journal));
        journal.schooling.course().finish();
        assertEquals(Optional.empty(), Keepsake.HOME.slot(journal));
    }

    // ---- the button

    @Test
    void theButtonHasToBeHeldToTheEnd() {
        Hold hold = new Hold(60, 100);
        for (int now = 100; now <= 160; now++) {
            if (now % 4 == 0) {
                hold.click(now);
            }
            assertFalse(hold.released(now));
            assertEquals((now - 100) / 60.0, hold.done(now), 1e-9);
        }
        assertEquals(3, hold.seconds(100));
        assertEquals(3, hold.seconds(119));
        assertEquals(1, hold.seconds(159));
        assertEquals(0, hold.seconds(160));
        assertEquals(1, hold.done(400));
    }

    @Test
    void aShortGapIsNoRelease() {
        Hold hold = new Hold(130, 0);
        assertFalse(hold.released(Hold.GAP));
        assertTrue(hold.released(Hold.GAP + 1));
        hold.click(Hold.GAP);
        assertFalse(hold.released(2 * Hold.GAP));
    }

    @Test
    void theBellTakesSixToSevenSeconds() {
        assertTrue(Keepsake.BELL.ticks >= 120 && Keepsake.BELL.ticks <= 140);
        assertTrue(Keepsake.HOME.ticks < Keepsake.BELL.ticks);
    }
}
