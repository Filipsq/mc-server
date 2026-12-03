package pl.mchosting.server.lowy;

/**
 * Size rolled when an animal is caught. {@code odds} is "1 in N" with luck 1; the animal also
 * looks bigger in the pen ({@code scale}).
 */
enum Size {
    ZWYKLY("", "", 1, 1, 1.0),
    DUZY("Duży", "Duża", 8, 2, 1.35),
    WIELKI("Wielki", "Wielka", 60, 5, 1.8),
    OLBRZYMI("Olbrzymi", "Olbrzymia", 500, 15, 2.5);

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
