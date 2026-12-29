package pl.mchosting.server.lowy;

import java.math.BigInteger;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** The leaderboards: best players by coins and by range, from all saves. */
final class Ranking {

    /** One player's numbers on the boards. */
    record Entry(UUID playerId, String name, BigInteger money, long range, RaceScore race) {
        Entry(UUID playerId, String name, long money, long range, RaceScore race) {
            this(playerId, name, BigInteger.valueOf(money), range, race);
        }
    }

    static final int MONEY_PLACES = 25;
    static final int RANGE_PLACES = 10;
    /** The best by coins stand on the podium as figures in their skins. */
    static final int PODIUM_PLACES = 3;
    /** The coin board is split into columns of this many places. */
    static final int PER_COLUMN = 25;

    private Ranking() {}

    static List<Entry> byMoney(Collection<Entry> entries) {
        return top(entries, Comparator.comparing(Entry::money), MONEY_PLACES);
    }

    /** The players on the podium, the best first; fewer while not enough have played. */
    static List<Entry> podium(Collection<Entry> entries) {
        return top(entries, Comparator.comparing(Entry::money), PODIUM_PLACES);
    }

    static List<Entry> byRange(Collection<Entry> entries) {
        return top(entries, Comparator.comparingLong(Entry::range), RANGE_PLACES);
    }

    /** Everyone with a score in {@code season}, the most first (ties by name): places in the contest. */
    static List<Entry> race(Collection<Entry> entries, YearMonth season) {
        Comparator<Entry> byScore = Comparator.comparing((Entry entry) -> raceScore(entry, season))
                .reversed()
                .thenComparing(Entry::name, String.CASE_INSENSITIVE_ORDER);
        return entries.stream()
                .filter(entry -> raceScore(entry, season).signum() > 0)
                .sorted(byScore)
                .toList();
    }

    /**
     * What counts in the contest of {@code season}: the coins a player has at the moment, or the
     * coins they earned during it (see {@link RaceCalendar#countsBalance}).
     */
    static BigInteger raceScore(Entry entry, YearMonth season) {
        return RaceCalendar.countsBalance(season) ? entry.money() : entry.race().earnedIn(season);
    }

    /** Highest first; players with nothing yet are left out. Ties go by name. */
    static List<Entry> top(Collection<Entry> entries, Comparator<Entry> by, int places) {
        Comparator<Entry> order = by.reversed().thenComparing(Entry::name, String.CASE_INSENSITIVE_ORDER);
        return entries.stream()
                .filter(entry -> entry.money().signum() > 0 || entry.range() > 0)
                .sorted(order)
                .limit(places)
                .toList();
    }

    /**
     * Lines of one column of the coin board: places {@code from + 1} to {@code from + PER_COLUMN},
     * as MiniMessage with a {@code <pN>} placeholder for each name (names are players' text).
     */
    static List<String> moneyColumn(List<Entry> top, int from) {
        List<String> lines = new ArrayList<>();
        for (int place = from; place < from + PER_COLUMN; place++) {
            String number = placeColor(place) + (place + 1) + ".</color> ";
            if (place < top.size()) {
                lines.add(number + "<white><p" + place + "></white> <gold>"
                        + Money.format(top.get(place).money()));
            } else {
                lines.add(number + "<dark_gray>-");
            }
        }
        return lines;
    }

    /** Lines of the range board, with {@code <pN>} placeholders for the names. */
    static List<String> rangeLines(List<Entry> top) {
        List<String> lines = new ArrayList<>();
        for (int place = 0; place < RANGE_PLACES; place++) {
            String number = placeColor(place) + (place + 1) + ".</color> ";
            if (place < top.size()) {
                lines.add(number + "<white><p" + place + "></white> <aqua>"
                        + Text.number(top.get(place).range()));
            } else {
                lines.add(number + "<dark_gray>-");
            }
        }
        return lines;
    }

    private static String placeColor(int place) {
        return switch (place) {
            case 0 -> "<color:#ffd700>";
            case 1 -> "<color:#d8d8d8>";
            case 2 -> "<color:#cd7f32>";
            default -> "<color:#888888>";
        };
    }
}
