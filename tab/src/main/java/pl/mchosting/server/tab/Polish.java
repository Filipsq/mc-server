package pl.mchosting.server.tab;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

/** Polish words that change with numbers and months. */
final class Polish {

    private static final String[] MONTHS_OF = {
        "stycznia",
        "lutego",
        "marca",
        "kwietnia",
        "maja",
        "czerwca",
        "lipca",
        "sierpnia",
        "września",
        "października",
        "listopada",
        "grudnia"
    };

    private static final String[] MONTHS = {
        "styczeń",
        "luty",
        "marzec",
        "kwiecień",
        "maj",
        "czerwiec",
        "lipiec",
        "sierpień",
        "wrzesień",
        "październik",
        "listopad",
        "grudzień"
    };

    private Polish() {}

    /** "1 gracz", "3 graczy"... picks {@code one}, {@code few} (2-4, 22-24...) or {@code many}. */
    static String plural(long count, String one, String few, String many) {
        long abs = Math.abs(count);
        if (abs == 1) {
            return one;
        }
        long tens = abs % 100;
        long units = abs % 10;
        return units >= 2 && units <= 4 && (tens < 12 || tens > 14) ? few : many;
    }

    /** "do końca grudnia" uses this: the month's name after "końca". */
    static String monthOf(YearMonth month) {
        return MONTHS_OF[month.getMonthValue() - 1];
    }

    /** "grudzień". */
    static String month(YearMonth month) {
        return MONTHS[month.getMonthValue() - 1];
    }

    /** Days of the month left, today included: 1 on the last day. */
    static long daysLeft(LocalDate today, YearMonth month) {
        return Math.max(1, ChronoUnit.DAYS.between(today, month.atEndOfMonth()) + 1);
    }

    /** "zostało 16 dni", "zostały 2 dni", "ostatni dzień!". */
    static String daysLeftText(long days) {
        if (days <= 1) {
            return "ostatni dzień!";
        }
        return plural(days, "został", "zostały", "zostało") + " " + days + " dni";
    }
}
