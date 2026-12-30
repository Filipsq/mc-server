package pl.mchosting.server.lowisko;

/**
 * Strength, one number for the angler and one for the fish. The rod gives most of it, better bait, the winch of the boat and what hangs
 * and lives on board the rest. Whoever has at least as much as a fish needs fights with it as it is; for everybody else it is the
 * wilder the more they lack, until nobody holds it any more.
 */
final class Might {

    /** What the better fish in the waters of the islands need, one after the other. */
    private static final int[] WATERS = {10, 34, 46, 58, 70};

    /** How much more or less the rarer ones need than a legendary one, from a rare fish on. */
    private static final int[] RARER = {-12, -8, -4, 0, 5, 9, 12};

    /** What everybody else on the line of the same big fish adds for all of them, and the most that they add together. */
    static final int FRIEND = 6;

    static final int FRIENDS = 18;

    /** With so much more strength than its waters ask for a rod is once more as fast as a stick. */
    private static final double TOO_STRONG = 40;

    /** With so much missing one can still be lucky. */
    private static final int NEARLY = 6;

    /** What a player reads about a fight before it begins. */
    enum Odds {
        GOOD("Dasz radę!", 0x6BEB6B),
        HARD("Będzie trudno!", 0xFFD84A),
        NONE("Masz za mało Siły!", 0xFF8A7A);

        final String words;
        final int colour;

        Odds(String words, int colour) {
            this.words = words;
            this.colour = colour;
        }

        /** Something in its colour. */
        String coloured(Object words) {
            return String.format("<#%06x>%s</#%06x>", colour, words, colour);
        }
    }

    private Might() {}

    /** How strong an angler is with everything they have. */
    static int of(Journal journal) {
        return journal.rod.might
                + journal.lure.might
                + Upgrade.STRONGER * journal.level(Upgrade.WYCIAGARKA)
                + journal.value(Stat.SILA);
    }

    /** What a fish from the waters of an island needs; nothing if it is one of the easy ones on the bar. */
    static int needs(Rarity rarity, Island waters) {
        return Tussle.fights(rarity) ? Math.max(0, WATERS[waters.ordinal()] + RARER[Tussle.tough(rarity)]) : 0;
    }

    /**
     * How many times faster than with a stick an easy fish comes in: a quick rod reels fast, and one that is much too strong for the
     * waters just lifts it out.
     */
    static double pull(Rod rod, Island waters) {
        return rod.pull() + Math.max(0, rod.might - WATERS[waters.ordinal()]) / TOO_STRONG;
    }

    /** How much an angler lacks for a fish. */
    static int lacks(int needs, int might) {
        return Math.max(0, needs - might);
    }

    /**
     * What it brings to hold a fish in the field that is too strong, compared with one that is not: less with every point that is
     * missing. From some number of them on it is the fish that pulls, however well somebody plays.
     *
     * @param hopeless that number
     */
    static double hold(int lacks, int hopeless) {
        return lacks < hopeless ? 1 - lacks / (double) hopeless : -0.1 - (lacks - hopeless) / 100.0;
    }

    static Odds odds(int needs, int might) {
        int lacks = lacks(needs, might);
        return lacks == 0 ? Odds.GOOD : lacks <= NEARLY ? Odds.HARD : Odds.NONE;
    }

    /** What the others on the line add, with so many lines on one fish. */
    static int friends(int lines) {
        return Math.min(FRIENDS, FRIEND * Math.max(0, lines - 1));
    }
}
