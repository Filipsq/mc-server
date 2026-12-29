package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TogetherTest {

    private static final long MONDAY = LocalDate.of(2026, 12, 28).toEpochDay();
    private static final UUID ONE = new UUID(0, 1);
    private static final UUID TWO = new UUID(0, 2);
    private static final UUID LATE = new UUID(0, 3);
    private static final UUID GUEST = new UUID(0, 4);

    private static int fish(Together together, UUID id, int count, long day) {
        int reached = 0;
        for (int i = 0; i < count; i++) {
            reached += together.caught(id, "gracz" + id.getLeastSignificantBits(), day) ? 1 : 0;
        }
        return reached;
    }

    @Test
    void weeksBeginOnMonday() {
        assertEquals(DayOfWeek.MONDAY, LocalDate.ofEpochDay(MONDAY).getDayOfWeek());
        assertEquals(Together.week(MONDAY), Together.week(MONDAY + 6));
        assertEquals(Together.week(MONDAY) - 1, Together.week(MONDAY - 1));
    }

    @Test
    void everybodyWhoHelpedGetsSomethingOnceAlsoWhoComesLater() {
        Together together = new Together();
        assertEquals(0, fish(together, GUEST, Together.HELPS - 1, MONDAY));
        assertEquals(0, fish(together, TWO, Together.HELPS, MONDAY));
        assertEquals(1, fish(together, ONE, Together.EACH, MONDAY + 1));
        assertTrue(together.done());
        assertTrue(together.claim(ONE));
        assertFalse(together.claim(ONE));
        assertFalse(together.claim(GUEST));
        assertFalse(together.claim(LATE));
        fish(together, LATE, Together.HELPS + 5, MONDAY + 6);
        assertTrue(together.claim(LATE));
        assertFalse(together.claim(LATE));
        // Not there for two weeks: it still waits.
        together.turn(MONDAY + 15);
        assertTrue(together.claim(TWO));
    }

    @Test
    void theAimFollowsFromHowManyFishedTheWeekBefore() {
        Together together = new Together();
        fish(together, ONE, 250, MONDAY);
        fish(together, TWO, 250, MONDAY);
        fish(together, GUEST, 3, MONDAY);
        together.turn(MONDAY + 7);
        assertEquals(400, together.goal());
        assertEquals(0, together.sum());
        // A week in which nobody came makes it small again.
        together.turn(MONDAY + 14);
        assertEquals(Together.LEAST, together.goal());
        // One wild week does not spoil the next one, and a crowd does not either.
        assertEquals(Together.EACH, Together.goal(1, 4000));
        assertEquals(Together.EACH * Together.CROWD, Together.goal(5000, 900_000));
    }

    @Test
    void itIsTheSameAfterARestartAndKeepsWhatWasCaughtMeanwhile() {
        Together together = new Together();
        fish(together, ONE, 40, MONDAY);
        String saved = together.write().orElseThrow();
        Together again = new Together();
        fish(again, ONE, 2, MONDAY + 1);
        fish(again, TWO, 1, MONDAY + 1);
        again.restore(saved);
        assertEquals(43, again.sum());
        assertEquals(42, again.best(1).getFirst().fish());
        // The next start is in another week.
        Together later = new Together();
        fish(later, TWO, 1, MONDAY + 7);
        later.restore(saved);
        assertEquals(1, later.sum());
        assertEquals(Together.LEAST, later.goal());
    }

    /** It is a nice extra and no way to earn: less than eight minutes at an event bring, once a week. */
    @Test
    void itPaysLessThanAnEvent() {
        Journal journal = new Journal();
        assertEquals(200, Together.pays(journal));
        for (Island island : Island.values()) {
            journal.sights.add(island.id());
        }
        assertEquals(36_000, Together.pays(journal));
    }
}
