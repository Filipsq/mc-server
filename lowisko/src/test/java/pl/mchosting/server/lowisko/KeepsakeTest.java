package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.Set;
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

    /** Everything in the hotbar has a place of its own, so nothing ever comes or goes because of something else. */
    @Test
    void theHornAndTheGoldenFishLieBesideThem() {
        Journal journal = grown();
        journal.wishes = 1;
        journal.skills.put(Skill.ROG, 1);
        assertTrue(journal.can(Skill.ROG));
        assertTrue(Keepsake.yields(journal));
        assertEquals(Optional.of(Hotbar.HOME), Keepsake.HOME.slot(journal));
        assertEquals(Optional.of(Hotbar.BELL), Keepsake.BELL.slot(journal));
        Set<Integer> slots = Set.of(
                Hotbar.ROD,
                Hotbar.BAIT,
                Hotbar.BOAT,
                Hotbar.MAP,
                Hotbar.HOME,
                Hotbar.BELL,
                Hotbar.HORN,
                Hotbar.WISH,
                Hotbar.DOOR);
        assertEquals(9, slots.size());
    }

    @Test
    void whoeverStillLearnsDoesNotSeeThemYet() {
        Journal journal = new Journal();
        Course.skip(journal, Course.Step.DZWON);
        assertFalse(Keepsake.yields(journal));
        journal.schooling.course().finish();
        assertTrue(Keepsake.yields(journal));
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
    void oneClickIsNotAHeldButton() {
        Hold hold = new Hold(130, 5);
        assertTrue(hold.brief());
        hold.click(9);
        assertFalse(hold.brief());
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
