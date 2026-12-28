package pl.mchosting.server.lowisko;

import java.util.Locale;

/** An island with its waters, its own 24 fish and its own page of the album. Nobody buys a ticket: players sail there. */
enum Island {
    PORT("Port Latarnia", "Portu Latarnia", 0, 0, Water.CALM, 100, 0xFFC93C, "Latarnik"),
    ZATOKA("Koralowa Zatoka", "Koralowej Zatoki", -270, 150, Water.CALM, 350, 0xFF7FA8, "Poławiacz Pereł"),
    FIORD("Zamarznięty Fiord", "Zamarzniętego Fiordu", -330, -260, Water.ICE, 800, 0x8FE9FF, "Władca Lodu"),
    WULKAN("Wulkaniczna Grota", "Wulkanicznej Groty", -640, 130, Water.HOT, 1_800, 0xFF7A3C, "Serce Wulkanu"),
    MIASTO("Zatopione Miasto", "Zatopionego Miasta", -700, -220, Water.STORM, 4_000, 0x5FE0C8, "Odkrywca Głębin");

    /** Fish of every rarity on one island, from the commonest: together one page. The last ones are on {@link Page#PRADAWNE}. */
    private static final int[] SLOTS = {9, 6, 3, 2, 2, 1, 1, 0, 0};

    /** Fish on one page of the album. */
    static final int SPECIES = 24;

    final String label;

    /** The name after words like "od" and "koło". */
    final String of;

    /** The middle of the island in the world. */
    final int x;

    final int z;

    final Water water;

    /**
     * What fish are worth here, in percent of the prices of the port. Every new island brings about two and a half times
     * more, so that its boat and rods can be paid for in an hour or two; {@code GrowthTest} watches over that.
     */
    final int worth;

    /** Its colour in texts and on the map. */
    final int colour;

    /** The title for the full page; the board of the player shows it in these waters. */
    final String title;

    Island(String label, String of, int x, int z, Water water, int worth, int colour, String title) {
        this.label = label;
        this.of = of;
        this.x = x;
        this.z = z;
        this.water = water;
        this.worth = worth;
        this.colour = colour;
        this.title = title;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** How many fish of a rarity are on the page of every island. */
    static int slots(Rarity rarity) {
        return SLOTS[rarity.ordinal()];
    }

    double away(double toX, double toZ) {
        return Math.hypot(toX - x, toZ - z);
    }
}
