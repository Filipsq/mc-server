package pl.mchosting.server.lowisko;

import java.util.Locale;

/** What the shipwright fits to a boat, level by level. It stays when the player buys another boat. */
enum Upgrade {
    NAPED("Napęd", "Łódka płynie szybciej i zwinniej skręca.", 400, 1_800, 8_000, 32_000, 110_000),
    LADOWNIA("Ładownia z lodem", "Mieści więcej ryb i rybak płaci za nie więcej.", 600, 2_600, 11_000, 42_000, 140_000),
    LATARNIA("Latarnia", "Odsłania na mapie większy kawałek morza.", 500, 5_000, 40_000),
    ECHOSONDA("Echosonda", "Pokazuje, gdzie pływa wielka ryba.", 1_200, 9_000, 60_000),
    WYCIAGARKA("Wyciągarka", "Wielkie ryby szybciej się męczą.", 1_500, 8_000, 35_000, 120_000);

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

    /** Shells for the step up to this level, from 1 to {@link #most()}. */
    long price(int level) {
        return prices[level - 1];
    }
}
