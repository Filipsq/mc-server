package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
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

    @Test
    void anOrderIsExplainedUntilItWasFollowedSomeTimes() {
        Schooling schooling = new Schooling();
        assertEquals(Set.of(), schooling.moves());
        schooling.moved(Order.LEFT);
        assertEquals(Set.of(Order.LEFT), schooling.moves(), "it does not wait any more");
        assertFalse(schooling.knows(Order.LEFT));
        schooling.moved(Order.LEFT);
        schooling.moved(Order.LEFT);
        assertTrue(schooling.knows(Order.LEFT));
        assertFalse(schooling.knows(Order.RIGHT));
    }

    @Test
    void whoHasPlayedBeforeIsNotSentToSchool() {
        Schooling old = Schooling.before(400, 12, true);
        assertEquals(Schooling.Call.NONE, old.call());
        assertEquals(EnumSet.allOf(Order.class), old.moves());
        assertTrue(old.knows(Order.REEL));
        assertTrue(old.course().over());

        Schooling fresh = Schooling.before(0, 0, false);
        assertEquals(Schooling.Call.BIG, fresh.call());
        assertEquals(Set.of(), fresh.moves());
        assertFalse(fresh.course().over());
    }

    @Test
    void itComesBackAsItWasSaved() {
        Schooling schooling = after(12);
        schooling.moved(Order.LEFT);
        schooling.moved(Order.LEFT);
        schooling.moved(Order.STRIKE);
        Journal.Parts parts = new Journal.Parts(schooling.write());
        Schooling back = Schooling.read(parts);
        assertEquals(0, parts.repaired);
        assertEquals(schooling.write(), back.write());
        back.moved(Order.LEFT);
        assertTrue(back.knows(Order.LEFT));
    }
}
