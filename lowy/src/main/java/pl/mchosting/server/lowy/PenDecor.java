package pl.mchosting.server.lowy;

/**
 * Things to buy for the look of a pen. They only change how the pen looks, never what it earns.
 * Each is bought once and stays.
 */
enum PenDecor {
    KWIATY("Kwiaty", "Kwiaty między zwierzętami", 20_000),
    LATARNIE("Latarnie", "Latarnie na rogach i bokach zagrody", 150_000),
    MUR("Kamienny mur", "Kamienny murek zamiast drewnianego płotu", 1_000_000),
    DACH("Dach", "Drewniany dach ze świetlikami nad zagrodą", 20_000_000),
    SCIANY("Szklane ściany", "Wysokie szklane ściany dookoła", 500_000_000),
    ZLOTA_POSADZKA("Złota posadzka", "Złote płytki w szachownicę", 50_000_000_000L);

    private final String displayName;
    private final String description;
    private final long price;

    PenDecor(String displayName, String description, long price) {
        this.displayName = displayName;
        this.description = description;
        this.price = price;
    }

    String displayName() {
        return displayName;
    }

    String description() {
        return description;
    }

    long price() {
        return price;
    }
}
