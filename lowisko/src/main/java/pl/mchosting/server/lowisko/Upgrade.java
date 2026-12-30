package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Locale;

/** What the shipwright fits to a boat, level by level. It stays when the player buys another boat. */
enum Upgrade {
    NAPED("Napęd", "Łódka płynie szybciej i zwinniej skręca.", 400, 1_800, 8_000, 32_000, 110_000),
    LADOWNIA(
            "Ładownia z lodem",
            "Mieści więcej ryb, a rybak płaci więcej za świeże.",
            600,
            2_600,
            11_000,
            42_000,
            140_000),
    LATARNIA("Latarnia", "Gdy płyniesz, mapa odkrywa się szerzej.", 500, 5_000, 40_000),
    ECHOSONDA(
            "Echosonda",
            "Strzałka nad paskiem prowadzi do wielkiej ryby, a im bliżej, tym szybciej dzwoni.",
            1_200,
            9_000,
            60_000),
    WYCIAGARKA("Wyciągarka", "Wielkie ryby szybciej się męczą.", 1_500, 8_000, 35_000, 120_000);

    /** By how many percent the hold of a boat is bigger with every level of {@link #LADOWNIA}. */
    static final int ROOMIER = 20;

    /** By how many percent a boat is faster with every level of {@link #NAPED}, and how much quicker it turns. */
    static final int FASTER = 8;

    static final int NIMBLER = 6;

    /** How much stronger every level of {@link #WYCIAGARKA} makes an angler against the big fish, in percent. */
    static final int STRONGER = 10;

    /** What the hold turns into, level by level, as on real boats. */
    private static final List<String> HOLDS = List.of(
            "Skrzynki z lodem",
            "Ocieplona ładownia",
            "Zimna woda z kruszonym lodem",
            "Zbiornik na żywe ryby",
            "Prawdziwa mroźnia");

    final String label;
    final String words;
    private final long[] prices;

    Upgrade(String label, String words, long... prices) {
        this.label = label;
        this.words = words;
        this.prices = prices;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The highest level; a boat starts with 0. */
    int most() {
        return prices.length;
    }

    /** What a level is called, empty for most of them. */
    String step(int level) {
        return this == LADOWNIA && level > 0 ? HOLDS.get(level - 1) : "";
    }

    /** Shells for the step up to this level, from 1 to {@link #most()}. */
    long price(int level) {
        return prices[level - 1];
    }
}
