package pl.mchosting.server.lowy;

/**
 * Starting over, whenever the player wants once zone 6 (a third of the tunnel) is open; nobody has
 * to. A rebirth is a real fresh start: it takes the coins, range, weapon, target, upgrades, all
 * animals and the pen size, keeps the book, the pen's look, the rebirth shop and everything bought
 * for mcoins, and gives for good: more coins, luck and
 * range, rebirth points (more the farther the player got), a bigger helper team and a title with
 * its own colour.
 */
final class Rebirth {

    static final int MAX = 20;
    /** Each rebirth adds this much to the coins of the pen, in percent. */
    static final int COINS_PERCENT = 50;
    /** And this much luck and training range. */
    static final int LUCK_PERCENT = 25;

    static final int RANGE_PERCENT = 25;
    /** Helpers in the team before the first rebirth. */
    static final int BASE_TEAM = 3;

    private static final String[] NUMERALS = {
        "", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII", "XIII", "XIV", "XV", "XVI",
        "XVII", "XVIII", "XIX", "XX"
    };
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

    /** The zone that opens rebirths: zone 6, a third of the tunnel. */
    static final Zone FIRST_ZONE = Zone.values()[Zone.SECOND_STAGE];

    /** True if a hunter with this range and rebirths may be reborn: zone 6 is open. */
    static boolean allowed(long range, int rebirths) {
        return rebirths < MAX && FIRST_ZONE.isUnlocked(range);
    }

    /** Rebirth points a rebirth with this range gives: 1 from zone 6, 2 from zone 11, 3 from the last. */
    static int points(long range) {
        Zone[] zones = Zone.values();
        if (zones[zones.length - 1].isUnlocked(range)) {
            return 3;
        }
        if (zones[Zone.THIRD_STAGE].isUnlocked(range)) {
            return 2;
        }
        return FIRST_ZONE.isUnlocked(range) ? 1 : 0;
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
        return COLORS[Math.clamp(rebirths, 0, COLORS.length - 1)];
    }
}
