package pl.mchosting.server.lowy;

/**
 * Size rolled when an animal is caught. {@code odds} is "1 in N" with luck 1; the animal also
 * looks that much bigger in the pen ({@code scale}).
 */
enum Size {
    ZWYKLY("", "", 1, 1, 1.0),
    DUZY("Duży", "Duża", 5, 2, 1.3),
    WIELKI("Wielki", "Wielka", 25, 4, 1.65),
    OGROMNY("Ogromny", "Ogromna", 150, 10, 2.1),
    OLBRZYMI("Olbrzymi", "Olbrzymia", 1_000, 30, 2.7),
    KOLOSALNY("Kolosalny", "Kolosalna", 10_000, 100, 3.5),
    TYTANICZNY("Tytaniczny", "Tytaniczna", 100_000, 300, 4.3);

    private final String masculine;
    private final String feminine;
    private final long odds;
    private final long multiplier;
    private final double scale;

    Size(String masculine, String feminine, long odds, long multiplier, double scale) {
        this.masculine = masculine;
        this.feminine = feminine;
        this.odds = odds;
        this.multiplier = multiplier;
        this.scale = scale;
    }

    /** Adjective for the animal's gender, empty for a plain size. */
    String adjective(boolean feminineNoun) {
        return feminineNoun ? feminine : masculine;
    }

    long odds() {
        return odds;
    }

    long multiplier() {
        return multiplier;
    }

    double scale() {
        return scale;
    }
}
