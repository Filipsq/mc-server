package pl.mchosting.server.lowy;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * The seasons of the contest for Minecraft Premium. A season is a month and is named after it, in
 * the saves and in {@code zwyciezcy.txt}, with one exception (Fiq 29.12.2026): the December contest
 * goes on until 15 January 2027 and is won by the most coins a player has at its end. Then there is
 * no contest until the full reset of 31 January, and from February every month has its own again.
 */
final class RaceCalendar {

    private static final YearMonth LONG_CONTEST = YearMonth.of(2026, 12);
    private static final LocalDate LONG_CONTEST_END = LocalDate.of(2027, 1, 15);
    /** What is left of January after the long contest: a season without a contest. */
    private static final YearMonth BREAK = YearMonth.of(2027, 1);

    /** A result is only worked out this many days after a contest: never from saves of after the reset. */
    private static final int RESULT_DAYS = 14;

    private RaceCalendar() {}

    /** The season of the current day; days turn at midnight Polish time. */
    static YearMonth season(Clock clock) {
        return season(today(clock));
    }

    static YearMonth season(LocalDate day) {
        YearMonth month = YearMonth.from(day);
        return month.equals(BREAK) && !day.isAfter(LONG_CONTEST_END) ? LONG_CONTEST : month;
    }

    static LocalDate today(Clock clock) {
        return LocalDate.now(clock.withZone(RaceScore.ZONE));
    }

    /** False for the break, when nobody can win anything. */
    static boolean isContest(YearMonth season) {
        return !season.equals(BREAK);
    }

    /** False while the contest still runs, so nobody can have won it. */
    static boolean isOver(YearMonth season, LocalDate day) {
        return day.isAfter(lastDay(season));
    }

    /** The last day of a contest; coins count until its midnight. */
    static LocalDate lastDay(YearMonth season) {
        return season.equals(LONG_CONTEST) ? LONG_CONTEST_END : season.atEndOfMonth();
    }

    /** True if the contest is won by the coins a player has, not by the coins earned during it. */
    static boolean countsBalance(YearMonth season) {
        return season.equals(LONG_CONTEST);
    }

    /** True if on {@code day} the contest is over, but not for longer than {@link #RESULT_DAYS}. */
    static boolean resultIsDue(YearMonth season, LocalDate day) {
        return isContest(season)
                && isOver(season, day)
                && !day.isAfter(lastDay(season).plusDays(RESULT_DAYS));
    }
}
