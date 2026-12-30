package pl.mchosting.server.lowisko;

import java.util.Locale;

/**
 * What can happen out on the sea for some minutes; when and where is in the {@link Almanac}. The names and hints are read
 * by players; the name in lower case is used in commands and models.
 */
enum Occasion {
    LAWICA("Złota Ławica", 0xFFC93C, "Ryby biorą jedna za drugą, a część z nich jest złota."),
    GALEON("Tonący Galeon", 0xFF9A5C, "Z wraku wypadają skrzynie. Wyłów je, zanim zatonie."),
    GWIAZDY("Deszcz Gwiazd", 0xC4A8FF, "Zarzuć w krąg światła spadającej gwiazdy: weźmie coś wyjątkowego."),
    WIR(
            "Wielki Wir",
            0x5FE0C8,
            "Wielkie ryby krążą tu, aż im się kręci w głowie: masz na nie +" + Feast.DIZZY + " Siły.");

    final String label;

    /** Its colour in texts, on the map and in the light above it. */
    final int colour;

    final String hint;

    Occasion(String label, int colour, String hint) {
        this.label = label;
        this.colour = colour;
        this.hint = hint;
    }

    /** Whether a line of floats shows how far it reaches. The stars draw a circle each where one has to cast. */
    boolean floats() {
        return this != GWIAZDY;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
