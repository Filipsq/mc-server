package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Locale;

/**
 * A page of the album with fish: one for every {@link Island}, one for the guests that only bite during an {@link Occasion} and
 * one for the kinds that are alone. The name in lower case is saved for the players, so it stays.
 */
enum Page {
    PORT(Island.PORT),
    ZATOKA(Island.ZATOKA),
    FIORD(Island.FIORD),
    WULKAN(Island.WULKAN),
    MIASTO(Island.MIASTO),
    GOSCIE("Ryby z eventów", 0xFFE27A, "Kapitan Przygody", 12),
    /** The oldest and rarest ones; they share the page of the big fish and are not in the {@link Klaser}. */
    PRADAWNE("Pradawne ryby", 0xFF8A3C, "Strażnik Pradawnych", 6);

    /** The pages of the {@link Klaser}: all fish that have versions. */
    static final List<Page> KLASER = List.of(PORT, ZATOKA, FIORD, WULKAN, MIASTO, GOSCIE);

    /** Whose fish these are; null for the last two pages. */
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
