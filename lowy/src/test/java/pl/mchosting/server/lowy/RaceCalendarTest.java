package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class RaceCalendarTest {

    private static final YearMonth DECEMBER = YearMonth.of(2026, 12);
    private static final YearMonth JANUARY = YearMonth.of(2027, 1);
    private static final YearMonth FEBRUARY = YearMonth.of(2027, 2);

    @Test
    void theDecemberContestGoesOnUntilTheEndOf15January() {
        assertEquals(DECEMBER, at("2026-12-31T22:59:59Z"));
        assertEquals(DECEMBER, at("2026-12-31T23:00:00Z"));
        assertEquals(DECEMBER, at("2027-01-15T22:59:59Z"));
        assertEquals(LocalDate.of(2027, 1, 15), RaceCalendar.lastDay(DECEMBER));
        assertTrue(RaceCalendar.countsBalance(DECEMBER));
    }

    @Test
    void thenThereIsABreakUntilFebruary() {
        assertEquals(JANUARY, at("2027-01-15T23:00:00Z"));
        assertEquals(JANUARY, at("2027-01-31T22:59:59Z"));
        assertFalse(RaceCalendar.isContest(JANUARY));
        assertEquals(FEBRUARY, at("2027-01-31T23:00:00Z"));
        assertTrue(RaceCalendar.isContest(FEBRUARY));
        assertFalse(RaceCalendar.countsBalance(FEBRUARY));
        assertEquals(LocalDate.of(2027, 2, 28), RaceCalendar.lastDay(FEBRUARY));
    }

    @Test
    void aResultIsWorkedOutOnceTheContestIsOverAndNotAfterTheReset() {
        assertFalse(RaceCalendar.resultIsDue(DECEMBER, LocalDate.of(2027, 1, 1)));
        assertFalse(RaceCalendar.resultIsDue(DECEMBER, LocalDate.of(2027, 1, 15)));
        assertTrue(RaceCalendar.resultIsDue(DECEMBER, LocalDate.of(2027, 1, 16)));
        assertTrue(RaceCalendar.resultIsDue(DECEMBER, LocalDate.of(2027, 1, 29)));
        assertFalse(RaceCalendar.resultIsDue(DECEMBER, LocalDate.of(2027, 1, 31)));
        assertFalse(RaceCalendar.resultIsDue(JANUARY, LocalDate.of(2027, 2, 1)));
        assertTrue(RaceCalendar.resultIsDue(FEBRUARY, LocalDate.of(2027, 3, 1)));
    }

    private static YearMonth at(String instant) {
        return RaceCalendar.season(Clock.fixed(Instant.parse(instant), ZoneOffset.UTC));
    }
}
