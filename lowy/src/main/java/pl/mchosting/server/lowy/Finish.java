package pl.mchosting.server.lowy;

/** Coat rolled when an animal is caught, independent of its {@link Size}. */
enum Finish {
    ZWYKLY("", "", "#ffffff", 1, 1),
    SREBRNY("Srebrny", "Srebrna", "#d5dde5", 8, 2),
    MIEDZIANY("Miedziany", "Miedziana", "#ef8742", 22, 3),
    ZLOTY("Złoty", "Złota", "#ffcc33", 50, 5),
    RUBINOWY("Rubinowy", "Rubinowa", "#ff2858", 150, 9),
    SZMARAGDOWY("Szmaragdowy", "Szmaragdowa", "#2ee66b", 400, 15),
    DIAMENTOWY("Diamentowy", "Diamentowa", "#5ee8ff", 3_000, 50),
    SZAFIROWY("Szafirowy", "Szafirowa", "#324fff", 9000, 100),
    NETHERYTOWY("Netherytowy", "Netherytowa", "#a35cff", 25_000, 200),
    TECZOWY("Tęczowy", "Tęczowa", Colors.RAINBOW, 200_000, 1_000),
    GWIEZDNY("Gwiezdny", "Gwiezdna", "#fff27a", 1_500_000, 4_000),
    ZORZOWY("Zorzowy", "Zorzowa", "#2cf6bf", 4500000, 10000),
    GALAKTYCZNY("Galaktyczny", "Galaktyczna", "#7a5cff", 10_000_000, 25_000),
    PUSTKOWY("Otchłanny", "Otchłanna", "#da45ff", 80_000_000, 80000);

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

    /** Colour of the animal's name: {@code #rrggbb} or {@link Colors#RAINBOW}. */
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
