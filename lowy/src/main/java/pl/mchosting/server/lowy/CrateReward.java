package pl.mchosting.server.lowy;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Locale;
import java.util.Optional;

/**
 * What a crate can give. In the crate file a reward is written as an id:
 *
 * <ul>
 *   <li>{@code pieniadze-100k}, {@code pieniadze-1m}, {@code pieniadze-10000000m}: coins (k =
 *       thousand, m = million),
 *   <li>{@code mnoznik-pieniedzy-x1.5}: more coins from the pen for a while,
 *   <li>{@code mnoznik-zasiegu-x2}: more range from training for a while,
 *   <li>{@code mnoznik-szczescia-x2}: more luck for a while,
 *   <li>{@code wszystko-x2}: coins, range and luck together for a while,
 *   <li>{@code worek-30min}: coins the player's pen earns in that many minutes, so it grows with
 *       the player.
 * </ul>
 *
 * Boosts may end with their own time, {@code mnoznik-zasiegu-x2-30min}; without it they last as
 * long as the file's default.
 */
sealed interface CrateReward {

    String MONEY_PREFIX = "pieniadze-";
    String MONEY_BOOST_PREFIX = "mnoznik-pieniedzy-x";
    String RANGE_BOOST_PREFIX = "mnoznik-zasiegu-x";
    String LUCK_BOOST_PREFIX = "mnoznik-szczescia-x";
    String ALL_BOOST_PREFIX = "wszystko-x";
    String PURSE_PREFIX = "worek-";
    String MINUTES_SUFFIX = "min";

    /** The id as written in the crate file. */
    String id();

    /** Polish name for menus, as MiniMessage. */
    String displayName();

    /** Coins given at once. */
    record Coins(BigInteger amount) implements CrateReward {
        public Coins(long amount) {
            this(BigInteger.valueOf(amount));
        }

        public Coins {
            if (amount.signum() <= 0) {
                throw new IllegalArgumentException("Reward must be positive");
            }
        }

        @Override
        public String id() {
            if (amount.mod(BigInteger.valueOf(1_000_000)).signum() == 0) {
                return MONEY_PREFIX + amount.divide(BigInteger.valueOf(1_000_000)) + "m";
            }
            if (amount.mod(BigInteger.valueOf(1_000)).signum() == 0) {
                return MONEY_PREFIX + amount.divide(BigInteger.valueOf(1_000)) + "k";
            }
            return MONEY_PREFIX + amount;
        }

        @Override
        public String displayName() {
            return Text.coins(amount);
        }
    }

    /** A multiplier of {@code hundredths} (×1.5 = 150) for {@code seconds} of play. */
    record Boost(Boosts.Kind kind, int hundredths, long seconds) implements CrateReward {

        public Boost {
            if (hundredths <= Boosts.NONE || seconds <= 0) {
                throw new IllegalArgumentException("Boost must be over ×1 and last a while");
            }
        }

        @Override
        public String id() {
            String prefix = switch (kind) {
                case PIENIADZE -> MONEY_BOOST_PREFIX;
                case ZASIEG -> RANGE_BOOST_PREFIX;
                case SZCZESCIE -> LUCK_BOOST_PREFIX;
            };
            return prefix + multiplier(hundredths);
        }

        @Override
        public String displayName() {
            String color = switch (kind) {
                case PIENIADZE -> "<gold>";
                case ZASIEG -> "<aqua>";
                case SZCZESCIE -> "<green>";
            };
            return color + "Mnożnik " + kind.genitive() + " " + Boosts.format(hundredths) + " <gray>("
                    + minutes(seconds) + ")";
        }
    }

    /** Every boost at once, {@code hundredths} for {@code seconds}: coins, range and luck. */
    record AllBoost(int hundredths, long seconds) implements CrateReward {

        public AllBoost {
            if (hundredths <= Boosts.NONE || seconds <= 0) {
                throw new IllegalArgumentException("Boost must be over ×1 and last a while");
            }
        }

        @Override
        public String id() {
            return ALL_BOOST_PREFIX + multiplier(hundredths);
        }

        @Override
        public String displayName() {
            return "<light_purple><b>Wszystko " + Boosts.format(hundredths) + "</b> <gray>(monety, zasięg, szczęście, "
                    + minutes(seconds) + ")";
        }
    }

    /** Coins the pen earns in {@code minutes}, counted when the crate opens. */
    record Purse(int minutes) implements CrateReward {

        /** The least a purse counts per second, so an empty pen still gets something. */
        static final long MIN_PER_SECOND = 10;

        public Purse {
            if (minutes <= 0) {
                throw new IllegalArgumentException("Purse must hold some minutes");
            }
        }

        /** The coins for a pen earning {@code perSecond}. */
        BigInteger coins(BigInteger perSecond) {
            return perSecond.max(BigInteger.valueOf(MIN_PER_SECOND)).multiply(BigInteger.valueOf(minutes * 60L));
        }

        @Override
        public String id() {
            return PURSE_PREFIX + minutes + MINUTES_SUFFIX;
        }

        @Override
        public String displayName() {
            return "<gold>Worek monet <gray>(" + minutes + " min zarobku zagrody)";
        }
    }

    private static String multiplier(int hundredths) {
        return BigDecimal.valueOf(hundredths, 2).stripTrailingZeros().toPlainString();
    }

    /** "45 min", "1 h", "1 h 30 min". */
    private static String minutes(long seconds) {
        long minutes = Math.max(1, seconds / 60);
        if (minutes < 60) {
            return minutes + " min";
        }
        return minutes / 60 + " h" + (minutes % 60 == 0 ? "" : " " + minutes % 60 + " min");
    }

    /**
     * Reads an id from the crate file. Boosts last {@code boostSeconds}.
     *
     * @return empty if the id is not a known reward
     */
    static Optional<CrateReward> parse(String id, long boostSeconds) {
        String text = id.trim().toLowerCase(Locale.ROOT).replace(',', '.');
        try {
            if (text.startsWith(MONEY_BOOST_PREFIX)) {
                return boost(Boosts.Kind.PIENIADZE, text.substring(MONEY_BOOST_PREFIX.length()), boostSeconds);
            }
            if (text.startsWith(RANGE_BOOST_PREFIX)) {
                return boost(Boosts.Kind.ZASIEG, text.substring(RANGE_BOOST_PREFIX.length()), boostSeconds);
            }
            if (text.startsWith(LUCK_BOOST_PREFIX)) {
                return boost(Boosts.Kind.SZCZESCIE, text.substring(LUCK_BOOST_PREFIX.length()), boostSeconds);
            }
            if (text.startsWith(ALL_BOOST_PREFIX)) {
                return boost(null, text.substring(ALL_BOOST_PREFIX.length()), boostSeconds);
            }
            if (text.startsWith(PURSE_PREFIX) && text.endsWith(MINUTES_SUFFIX)) {
                int minutes = Integer.parseInt(
                        text.substring(PURSE_PREFIX.length(), text.length() - MINUTES_SUFFIX.length()));
                return minutes > 0 ? Optional.of(new Purse(minutes)) : Optional.empty();
            }
            if (text.startsWith(MONEY_PREFIX)) {
                BigInteger amount = amount(text.substring(MONEY_PREFIX.length()));
                return amount.signum() > 0 ? Optional.of(new Coins(amount)) : Optional.empty();
            }
        } catch (NumberFormatException | ArithmeticException e) {
            return Optional.empty();
        }
        return Optional.empty();
    }

    /** "2", "1.5" or with its own time "2-30min"; a null kind is every boost at once. */
    private static Optional<CrateReward> boost(Boosts.Kind kind, String text, long defaultSeconds) {
        String multiplier = text;
        long seconds = defaultSeconds;
        int dash = text.indexOf('-');
        if (dash >= 0) {
            String time = text.substring(dash + 1);
            if (!time.endsWith(MINUTES_SUFFIX)) {
                return Optional.empty();
            }
            multiplier = text.substring(0, dash);
            seconds =
                    Math.multiplyExact(Long.parseLong(time.substring(0, time.length() - MINUTES_SUFFIX.length())), 60L);
        }
        int hundredths = new BigDecimal(multiplier).movePointRight(2).intValueExact();
        if (hundredths <= Boosts.NONE || seconds <= 0) {
            return Optional.empty();
        }
        return Optional.of(kind == null ? new AllBoost(hundredths, seconds) : new Boost(kind, hundredths, seconds));
    }

    /** "100k" = 100 000, "10m" = 10 000 000, "250" = 250. */
    private static BigInteger amount(String text) {
        long unit = 1;
        String digits = text;
        if (text.endsWith("k")) {
            unit = 1_000;
            digits = text.substring(0, text.length() - 1);
        } else if (text.endsWith("m")) {
            unit = 1_000_000;
            digits = text.substring(0, text.length() - 1);
        }
        return new BigInteger(digits).multiply(BigInteger.valueOf(unit));
    }
}
