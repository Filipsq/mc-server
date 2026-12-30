package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** How loud the game says what to click, for somebody who learns it and for somebody who has long known it. */
final class SchoolingTest {

    private static Schooling after(int bites) {
        Schooling schooling = new Schooling();
        for (int i = 0; i < bites; i++) {
            schooling.hooked(false);
        }
        return schooling;
    }

    @Test
    void theCallGetsSmallAndThenItIsGone() {
        assertEquals(Schooling.Call.BIG, after(0).call());
        assertEquals(Schooling.Call.BIG, after(Schooling.SMALL_FROM - 1).call());
        assertEquals(Schooling.Call.SMALL, after(Schooling.SMALL_FROM).call());
        assertEquals(Schooling.Call.SMALL, after(Schooling.NONE_FROM - 1).call());
        assertEquals(Schooling.Call.NONE, after(Schooling.NONE_FROM).call());
        assertEquals(Schooling.Call.NONE, after(1000).call());
    }

    @Test
    void aQuickHandLearnsItInHalfTheTime() {
        Schooling schooling = new Schooling();
        int fish = 0;
        while (schooling.call() == Schooling.Call.BIG) {
            schooling.hooked(true);
            fish++;
        }
        assertEquals(Schooling.SMALL_FROM / 2, fish);
    }

    @Test
    void whoMissesSomeFishIsHelpedForAWhile() {
        Schooling schooling = after(Schooling.NONE_FROM);
        schooling.slipped();
        assertEquals(Schooling.Call.NONE, schooling.call(), "one can get away");
        schooling.slipped();
        assertEquals(Schooling.Call.SMALL, schooling.call());
        schooling.slipped();
        assertEquals(Schooling.Call.BIG, schooling.call());
        schooling.hooked(false);
        assertEquals(Schooling.Call.SMALL, schooling.call());
        for (int i = 0; i < 3; i++) {
            schooling.hooked(false);
        }
        assertEquals(Schooling.Call.NONE, schooling.call());
    }

    /** "Nie będzie denerwowało później po raz 1.500.000": neither those who can do it nor those who do not want to. */
    @Test
    void theHardPullIsExplainedSomeTimesAndNeverAgainWhenItWasDone() {
        Schooling never = new Schooling();
        for (int i = 0; i < Schooling.PULLS; i++) {
            assertTrue(never.explainsPull());
        }
        assertFalse(never.explainsPull());
        Schooling once = new Schooling();
        assertTrue(once.explainsPull());
        once.pulled();
        assertFalse(once.explainsPull());
        assertFalse(Schooling.read(new Journal.Parts(once.write())).explainsPull(), "it is forgotten after a night");
    }

    @Test
    void anOrderIsExplainedUntilItWasFollowedSomeTimes() {
        Schooling schooling = new Schooling();
        assertEquals(Set.of(), schooling.orders());
        schooling.moved(Order.LEFT);
        assertEquals(Set.of(Order.LEFT), schooling.orders(), "it does not wait any more");
        assertFalse(schooling.knows(Order.LEFT));
        schooling.moved(Order.LEFT);
        schooling.moved(Order.LEFT);
        assertTrue(schooling.knows(Order.LEFT));
        assertFalse(schooling.knows(Order.RIGHT));
    }

    @Test
    void theFirstFightIsALessonUntilAFishWasPulledOut() {
        Schooling schooling = new Schooling();
        assertFalse(schooling.fought());
        schooling.moved(Order.HOLD);
        schooling.moved(Order.LEFT);
        assertFalse(schooling.fought(), "it got away");
        schooling.moved(Order.LAND);
        assertTrue(schooling.fought());
    }

    /** The keys of a fight are new for everybody, but nobody has to learn again how to fish. */
    @Test
    void whoHasPlayedBeforeIsNotSentToSchool() {
        Schooling old = Schooling.before(400, true);
        assertEquals(Schooling.Call.NONE, old.call());
        assertEquals(Set.of(), old.orders());
        assertTrue(old.course().over());

        Schooling fresh = Schooling.before(0, false);
        assertEquals(Schooling.Call.BIG, fresh.call());
        assertEquals(Set.of(), fresh.orders());
        assertFalse(fresh.course().over());
    }

    /** Before 2026-12-30 a fight was fought with the mouse, and what was saved about that is nothing any more. */
    @Test
    void whatWasLearnedWithTheMouseIsForgotten() {
        Schooling schooling = after(12);
        JsonObject saved = schooling.write();
        JsonObject moves = new JsonObject();
        moves.addProperty("left", 3);
        moves.addProperty("strike", 3);
        saved.add("moves", moves);
        saved.remove("keys");
        Journal.Parts parts = new Journal.Parts(saved);
        Schooling back = Schooling.read(parts);
        assertEquals(0, parts.repaired);
        assertEquals(schooling.write(), back.write());
        assertEquals(Set.of(), back.orders());
    }

    @Test
    void itComesBackAsItWasSaved() {
        Schooling schooling = after(12);
        schooling.moved(Order.LEFT);
        schooling.moved(Order.LEFT);
        schooling.moved(Order.LAND);
        Journal.Parts parts = new Journal.Parts(schooling.write());
        Schooling back = Schooling.read(parts);
        assertEquals(0, parts.repaired);
        assertEquals(schooling.write(), back.write());
        back.moved(Order.LEFT);
        assertTrue(back.knows(Order.LEFT));
        assertTrue(back.fought());
    }
}
