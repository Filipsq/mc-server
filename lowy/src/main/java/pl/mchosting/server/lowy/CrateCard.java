package pl.mchosting.server.lowy;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * A reward of a crate as a card: its picture, two short lines of words and its chance.
 *
 * @param big what it gives, very short: "×2", "30 min"
 * @param small the rest of it: "15 min", "zarobku"
 * @param chance from 0 to 1
 */
record CrateCard(Kind kind, String big, String small, double chance) {

    /** The pictures of the cards, named as in the resource pack. */
    enum Kind {
        MONETY("Monety"),
        ZASIEG("Zasięg"),
        SZCZESCIE("Szczęście"),
        WSZYSTKO("Wszystko"),
        WOREK("Worek monet");

        private final String displayName;

        Kind(String displayName) {
            this.displayName = displayName;
        }

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        String displayName() {
            return displayName;
        }
    }

    private static final int MINUTES_IN_HOUR = 60;
    /** The ends of large numbers of coins, every one a thousand times the one before. */
    private static final List<String> THOUSANDS = List.of("", "tys. ", "mln ", "mld ", "bln ");

    static CrateCard of(Crate crate, Crate.Entry entry) {
        double chance = crate.chance(entry);
        return switch (entry.reward()) {
            case CrateReward.Boost boost ->
                new CrateCard(
                        switch (boost.kind()) {
                            case PIENIADZE -> Kind.MONETY;
                            case ZASIEG -> Kind.ZASIEG;
                            case SZCZESCIE -> Kind.SZCZESCIE;
                        },
                        Boosts.format(boost.hundredths()),
                        time(boost.seconds() / 60),
                        chance);
            case CrateReward.AllBoost all ->
                new CrateCard(Kind.WSZYSTKO, Boosts.format(all.hundredths()), time(all.seconds() / 60), chance);
            case CrateReward.Purse purse -> new CrateCard(Kind.WOREK, time(purse.minutes()), "zarobku", chance);
            case CrateReward.Coins coins -> coins(coins.amount(), chance);
        };
    }

    private static CrateCard coins(BigInteger amount, double chance) {
        BigDecimal left = new BigDecimal(amount);
        int step = 0;
        while (left.compareTo(BigDecimal.valueOf(1000)) >= 0 && step < THOUSANDS.size() - 1) {
            left = left.movePointLeft(3);
            step++;
        }
        String number = left.setScale(1, RoundingMode.DOWN).stripTrailingZeros().toPlainString();
        return new CrateCard(Kind.WOREK, number.replace('.', ','), THOUSANDS.get(step) + "monet", chance);
    }

    /** All rewards of a crate, the likely ones first. */
    static List<CrateCard> all(Crate crate) {
        return crate.rewards().stream()
                .sorted(Comparator.comparingLong(Crate.Entry::weight).reversed())
                .map(entry -> of(crate, entry))
                .toList();
    }

    CrateRank rank() {
        return CrateRank.of(chance);
    }

    /** "8,3%". */
    String percent() {
        // The letters of the cards have no sign for "less than".
        return CrateLook.percent(Math.max(chance, .0001));
    }

    /** What was won, in a few words: "Szczęście ×2", "Worek monet". */
    String title() {
        return kind == Kind.WOREK ? kind.displayName : kind.displayName + " " + big;
    }

    /** What that means: "przez 30 minut", "2 godziny zarobku zagrody", "100 tys. monet". */
    String story() {
        if (kind != Kind.WOREK) {
            return "przez " + spoken(small);
        }
        return small.endsWith("monet") ? big + " " + small : spoken(big) + " zarobku zagrody";
    }

    /** "45 min", "1 h", "1 h 30 min". */
    static String time(long minutes) {
        long whole = Math.max(1, minutes);
        if (whole < MINUTES_IN_HOUR) {
            return whole + " min";
        }
        long rest = whole % MINUTES_IN_HOUR;
        return whole / MINUTES_IN_HOUR + " h" + (rest == 0 ? "" : " " + rest + " min");
    }

    /** "1 h 30 min" as one says it: "1 godzinę 30 minut". */
    private static String spoken(String time) {
        String[] words = time.split(" ");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i + 1 < words.length; i += 2) {
            long count = Long.parseLong(words[i]);
            boolean hours = words[i + 1].equals("h");
            out.append(i == 0 ? "" : " ")
                    .append(count)
                    .append(' ')
                    .append(
                            hours
                                    ? counted(count, "godzinę", "godziny", "godzin")
                                    : counted(count, "minutę", "minuty", "minut"));
        }
        return out.toString();
    }

    /** The Polish form of a noun after a number: 1 klucz, 2 klucze, 5 kluczy. */
    static String counted(long count, String one, String few, String many) {
        if (count == 1) {
            return one;
        }
        long last = count % 10;
        long teens = count % 100;
        return last >= 2 && last <= 4 && (teens < 12 || teens > 14) ? few : many;
    }
}
