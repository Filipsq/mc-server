package pl.mchosting.server.lowisko;

import java.util.Locale;
import java.util.Optional;

/**
 * What an angler carries fish in, from the little bag everybody starts with; one is bought after another. More fish lie in
 * the hold of the {@link Boat}. The name in lower case is saved for the players.
 */
enum Bag {
    TORBA("Torba u Pasa", "Taką noszą rybacy na Sri Lance, gdy łowią, siedząc na palach.", 8, 0),
    WIADRO("Blaszane Wiadro", "Z takimi wiadrami setki ludzi łowią z mostu w Stambule.", 12, 150),
    KOSZ("Kosz Wiklinowy", "Pleciony, z klapką. Żadna ryba z niego nie wyskoczy.", 16, 900),
    SIATKA("Długa Siatka", "W Anglii siatka na ryby musi mieć ponad dwa metry!", 21, 5_000),
    SKRZYNKA("Skrzynka z Lodem", "Japoński sposób: dużo lodu i trochę morskiej wody.", 27, 22_000),
    SKRZYNIA("Wielka Skrzynia", "Na kółkach, jak w wielkim porcie. Mieści prawie wszystko.", 34, 90_000);

    final String label;

    /** For the player, just for fun; how much it holds is told with a number. */
    final String words;

    /** Fish that fit in. */
    final int fish;

    /** Shells for the step from the one before to this one. */
    final long price;

    Bag(String label, String words, int fish, long price) {
        this.label = label;
        this.words = words;
        this.fish = fish;
        this.price = price;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The one that can be bought after this one. */
    Optional<Bag> next() {
        return ordinal() + 1 < values().length ? Optional.of(values()[ordinal() + 1]) : Optional.empty();
    }
}
