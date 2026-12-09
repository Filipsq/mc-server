package pl.mchosting.server.lowy;

/**
 * Starting over after the last zone. A rebirth takes the coins, range, weapon, target and
 * upgrades, keeps the animals, the pen and everything bought for mcoins, and gives for good: more
 * coins, luck and range, a bigger helper team, and a title with its own colour.
 */
final class Rebirth {

    static final int MAX = 10;
    /** Each rebirth adds this much to the coins of the pen, in percent. */
    static final int COINS_PERCENT = 50;
    /** And this much luck and training range. */
    static final int LUCK_PERCENT = 25;

    static final int RANGE_PERCENT = 25;
    /** Helpers in the team before the first rebirth. */
    static final int BASE_TEAM = 3;

    private static final String[] NUMERALS = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
    private static final String[] COLORS = {
        "#ffffff",
        "#7cdb4c",
        "#55aaff",
        "#c070ff",
        "#ffaa00",
        "#ff4040",
        "#ff6bf0",
        "#5ee8ff",
        "#fff27a",
        "#ff7a3d",
        Colors.RAINBOW
    };

    private Rebirth() {}

    /** True if a hunter with this range and rebirths may be reborn: the last zone is open. */
    static boolean allowed(long range, int rebirths) {
        return rebirths < MAX && Zone.values()[Zone.values().length - 1].isUnlocked(range);
    }

    /** Helpers a hunter may take: 3, then 4 after the first rebirth and 5 after the third. */
    static int teamSize(int rebirths) {
        return BASE_TEAM + (rebirths >= 1 ? 1 : 0) + (rebirths >= 3 ? 1 : 0);
    }

    /** "Odrodzony III", empty before the first rebirth. */
    static String title(int rebirths) {
        return rebirths <= 0 ? "" : "Odrodzony " + NUMERALS[Math.min(rebirths, MAX)];
    }

    /** Colour of the title: {@code #rrggbb} or {@link Colors#RAINBOW}. */
    static String color(int rebirths) {
        return COLORS[Math.clamp(rebirths, 0, MAX)];
    }
}
