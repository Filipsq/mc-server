package pl.mchosting.server.lowy;

import java.math.BigInteger;
import java.util.List;

/**
 * What a hunter can be, one at a time ({@link HunterClasses}). Every class makes one thing better and is sold for
 * mcoins only (Fiq 23.12: "za mcoin only"), in three levels: the first is cheap and weak, the last one gives it all.
 * The bonus multiplies what the hunter has already, so it is worth the same before and after many rebirths.
 */
enum HunterClass {
    BOGACZ("Bogacz", "gold", List.of(15, 30, 50), "+", "monet z zagrody", "Twoje zwierzęta zarabiają więcej."),
    STRZELEC(
            "Strzelec",
            "aqua",
            List.of(30, 60, 100),
            "+",
            "zasięgu z treningu",
            "Każde trafienie w tarczę daje więcej zasięgu."),
    SZCZESCIARZ(
            "Szczęściarz", "green", List.of(30, 60, 100), "+", "szczęścia", "Częściej trafiasz na rzadkie zwierzęta."),
    KUPIEC(
            "Kupiec",
            "light_purple",
            List.of(15, 30, 50),
            "−",
            "ceny broni i ulepszeń",
            "Rusznikarz i Optyk sprzedają Ci taniej.");

    static final int MAX_LEVEL = 3;
    /** Mcoins for the first, second and third level, unless the crate file says otherwise. */
    static final List<Long> PRICES = List.of(100L, 300L, 900L);

    private final String displayName;
    private final String color;
    private final List<Integer> percents;
    private final String sign;
    private final String bonus;
    private final String description;

    HunterClass(
            String displayName, String color, List<Integer> percents, String sign, String bonus, String description) {
        this.displayName = displayName;
        this.color = color;
        this.percents = percents;
        this.sign = sign;
        this.bonus = bonus;
        this.description = description;
    }

    String displayName() {
        return displayName;
    }

    /** The name in the colour of the class, for chat and menus. */
    String fancyName() {
        return "<" + color + ">" + displayName + "</" + color + ">";
    }

    String description() {
        return description;
    }

    /** The bonus in percent; nothing below the first level. */
    int percent(int level) {
        return level < 1 ? 0 : percents.get(Math.min(level, MAX_LEVEL) - 1);
    }

    /** "+50% monet z zagrody". */
    String bonus(int level) {
        return sign + percent(level) + "% " + bonus;
    }

    /** What is left to pay of {@code price} with {@code percent} off, rounded up to a whole coin. */
    static BigInteger discounted(BigInteger price, int percent) {
        BigInteger hundred = BigInteger.valueOf(100);
        return price.multiply(BigInteger.valueOf(100L - percent))
                .add(BigInteger.valueOf(99))
                .divide(hundred);
    }
}
