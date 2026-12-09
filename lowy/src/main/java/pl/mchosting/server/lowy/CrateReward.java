package pl.mchosting.server.lowy;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Optional;

/**
 * What a crate can give. In the crate file a reward is written as an id:
 *
 * <ul>
 *   <li>{@code pieniadze-100k}, {@code pieniadze-1m}, {@code pieniadze-10000000m}: coins (k =
 *       thousand, m = million),
 *   <li>{@code mnoznik-pieniedzy-x1.5}: more coins from the pen for a while,
 *   <li>{@code mnoznik-zasiegu-x2}: more range from training for a while.
 * </ul>
 */
sealed interface CrateReward {

    String MONEY_PREFIX = "pieniadze-";
    String MONEY_BOOST_PREFIX = "mnoznik-pieniedzy-x";
    String RANGE_BOOST_PREFIX = "mnoznik-zasiegu-x";

    /** The id as written in the crate file. */
    String id();

    /** Polish name for menus, as MiniMessage. */
    String displayName();

    /** Coins given at once. */
    record Coins(long amount) implements CrateReward {

        public Coins {
            if (amount <= 0) {
                throw new IllegalArgumentException("Reward must be positive");
            }
        }

        @Override
        public String id() {
            if (amount % 1_000_000 == 0) {
                return MONEY_PREFIX + amount / 1_000_000 + "m";
            }
            if (amount % 1_000 == 0) {
                return MONEY_PREFIX + amount / 1_000 + "k";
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
            String prefix = kind == Boosts.Kind.PIENIADZE ? MONEY_BOOST_PREFIX : RANGE_BOOST_PREFIX;
            return prefix
                    + BigDecimal.valueOf(hundredths, 2).stripTrailingZeros().toPlainString();
        }

        @Override
        public String displayName() {
            String color = kind == Boosts.Kind.PIENIADZE ? "<gold>" : "<aqua>";
            return color + "Mnożnik " + kind.genitive() + " " + Boosts.format(hundredths) + " <gray>("
                    + Math.max(1, seconds / 60) + " min)";
        }
    }

    /** One more level of an upgrade (the main prize of the banker's wheel). */
    record Level(Upgrade upgrade) implements CrateReward {

        @Override
        public String id() {
            return "poziom-" + upgrade.name().toLowerCase(Locale.ROOT);
        }

        @Override
        public String displayName() {
            return "<light_purple>+1 poziom: " + upgrade.displayName();
        }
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
            if (text.startsWith(MONEY_PREFIX)) {
                long amount = amount(text.substring(MONEY_PREFIX.length()));
                return amount > 0 ? Optional.of(new Coins(amount)) : Optional.empty();
            }
        } catch (NumberFormatException | ArithmeticException e) {
            return Optional.empty();
        }
        return Optional.empty();
    }

    private static Optional<CrateReward> boost(Boosts.Kind kind, String multiplier, long seconds) {
        int hundredths = new BigDecimal(multiplier).movePointRight(2).intValueExact();
        if (hundredths <= Boosts.NONE || seconds <= 0) {
            return Optional.empty();
        }
        return Optional.of(new Boost(kind, hundredths, seconds));
    }

    /** "100k" = 100 000, "10m" = 10 000 000, "250" = 250. */
    private static long amount(String text) {
        long unit = 1;
        String digits = text;
        if (text.endsWith("k")) {
            unit = 1_000;
            digits = text.substring(0, text.length() - 1);
        } else if (text.endsWith("m")) {
            unit = 1_000_000;
            digits = text.substring(0, text.length() - 1);
        }
        return Math.multiplyExact(Long.parseLong(digits), unit);
    }
}
