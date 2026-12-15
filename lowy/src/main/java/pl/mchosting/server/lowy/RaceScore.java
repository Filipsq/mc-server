package pl.mchosting.server.lowy;

import java.time.Clock;
import java.time.YearMonth;
import java.time.ZoneId;

/**
 * Coins a hunter earned in the monthly race for Minecraft Premium (Fiq 15.12.2026): first place at
 * the end of a month wins. Only coins from playing count (pen income, selling animals, the
 * tutorial), never coins from crates or admins, and a rebirth does not take them away. The last
 * finished month is kept too, so the winner can still be read after the month turned.
 *
 * @param month the month {@code earned} belongs to, like {@code 2026-12}, or empty for none
 * @param previousMonth the month before it that this hunter raced in, or empty
 */
record RaceScore(String month, long earned, String previousMonth, long previousEarned) {

    static final RaceScore NONE = new RaceScore("", 0, "", 0);

    /** Months turn at midnight Polish time. */
    static final ZoneId ZONE = ZoneId.of("Europe/Warsaw");

    /** The month being raced now. */
    static YearMonth currentMonth(Clock clock) {
        return YearMonth.now(clock.withZone(ZONE));
    }

    RaceScore {
        earned = Math.max(0, earned);
        previousEarned = Math.max(0, previousEarned);
    }

    /** The same score in the month {@code current}: a new month starts from zero. */
    RaceScore in(YearMonth current) {
        String key = current.toString();
        if (key.equals(month)) {
            return this;
        }
        return month.isEmpty()
                ? new RaceScore(key, 0, previousMonth, previousEarned)
                : new RaceScore(key, 0, month, earned);
    }

    /** Adds coins earned this month; nothing for zero or less. */
    RaceScore plus(long amount) {
        return amount <= 0 ? this : new RaceScore(month, Money.add(earned, amount), previousMonth, previousEarned);
    }

    /** Coins earned in {@code wanted}, zero for a month this hunter did not race in. */
    long earnedIn(YearMonth wanted) {
        String key = wanted.toString();
        if (key.equals(month)) {
            return earned;
        }
        return key.equals(previousMonth) ? previousEarned : 0;
    }
}
