package pl.mchosting.server.lowisko;

/**
 * When Lewiatan comes to the Abyss: at every full and every half hour of the clock, so that players can agree on it. It
 * stays for a few minutes; a fight that has begun is always finished.
 */
final class Tide {

    enum Turn {
        /** Three minutes before: everybody is told where to sail. */
        CALLS,
        /** One minute before. */
        SOON,
        COMES,
        GOES,
        NOTHING
    }

    static final int EVERY = 30 * 60;
    static final int CALL = 3 * 60;
    static final int LAST_CALL = 60;
    static final int STAYS = 8 * 60;

    private static final String[] WAYS = {
        "na południe",
        "na południowy wschód",
        "na wschód",
        "na północny wschód",
        "na północ",
        "na północny zachód",
        "na zachód",
        "na południowy zachód"
    };

    private long told = -1;

    /** What happens now; the same turn is told only once. */
    Turn turn(long second) {
        if (second == told) {
            return Turn.NOTHING;
        }
        told = second;
        long since = Math.floorMod(second, EVERY);
        return since == EVERY - CALL
                ? Turn.CALLS
                : since == EVERY - LAST_CALL
                        ? Turn.SOON
                        : since == 0 ? Turn.COMES : since == STAYS ? Turn.GOES : Turn.NOTHING;
    }

    /** Whether players sail to Lewiatan now: they have been told to, or it is there. */
    static boolean calls(long second) {
        long since = Math.floorMod(second, EVERY);
        return since >= EVERY - CALL || since < STAYS;
    }

    /** "za 3 minuty" until it comes, and that it is there as long as it stays. */
    static String when(long second) {
        long since = Math.floorMod(second, EVERY);
        return since < STAYS ? "właśnie się wynurzył" : "za " + Notices.length(EVERY - since);
    }

    /** "na północny zachód" for a way on the map; z grows to the south, x to the east. */
    static String way(double x, double z) {
        int eighth = (int) Math.round(Math.atan2(x, z) / (Math.PI / 4));
        return WAYS[Math.floorMod(eighth, 8)];
    }
}
