package pl.mchosting.server.lowisko;

import java.util.Locale;

/**
 * A page of the album with fish: one for every {@link Island}, and one for the guests that only bite during an
 * {@link Occasion}. The name in lower case is saved for the players, so it stays.
 */
enum Page {
    PORT(Island.PORT),
    ZATOKA(Island.ZATOKA),
    FIORD(Island.FIORD),
    WULKAN(Island.WULKAN),
    MIASTO(Island.MIASTO),
    GOSCIE("Ryby z eventów", 0xFFE27A, "Kapitan Przygody", 12);

    /** Whose fish these are; null for the guests. */
    final Island island;

    final String label;
    final int colour;

    /** The title for the full page. */
    final String title;

    /** Fish on this page. */
    final int species;

    Page(Island island) {
        this.island = island;
        this.label = island.label;
        this.colour = island.colour;
        this.title = island.title;
        this.species = Island.SPECIES;
    }

    Page(String label, int colour, String title, int species) {
        this.island = null;
        this.label = label;
        this.colour = colour;
        this.title = title;
        this.species = species;
    }

    static Page of(Island island) {
        return values()[island.ordinal()];
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
