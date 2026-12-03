package pl.mchosting.server.lowy;

/** Coat rolled when an animal is caught, independent of its {@link Size}. */
enum Finish {
    ZWYKLY("", "", "white", 1, 1),
    ZLOTY("Złoty", "Złota", "gold", 25, 3),
    SZMARAGDOWY("Szmaragdowy", "Szmaragdowa", "green", 300, 10),
    NETHERYTOWY("Netherytowy", "Netherytowa", "dark_purple", 4_000, 50);

    private final String masculine;
    private final String feminine;
    private final String color;
    private final long odds;
    private final long multiplier;

    Finish(String masculine, String feminine, String color, long odds, long multiplier) {
        this.masculine = masculine;
        this.feminine = feminine;
        this.color = color;
        this.odds = odds;
        this.multiplier = multiplier;
    }

    String adjective(boolean feminineNoun) {
        return feminineNoun ? feminine : masculine;
    }

    /** MiniMessage colour of the animal's name. */
    String color() {
        return color;
    }

    long odds() {
        return odds;
    }

    long multiplier() {
        return multiplier;
    }
}
