package pl.mchosting.server.lowy;

/**
 * Things to buy for a pen. They change how the pen looks and how animals stand in it, never what
 * it earns. Each is bought once and stays. Names are saved, so old ones stay (see {@link #forSale}).
 */
enum PenDecor {
    KWIATY("Kwiaty", "Kwiaty na trawie między zwierzętami", 5_000_000),
    LATARNIE("Latarnie", "Latarnie na słupach i nad bramą", 100_000_000),
    MUR("Żywopłot", "Gęsty żywopłot z liści zamiast płotu", 2_000_000_000L),
    PRZEGRODY(
            "Przegrody",
            "Cztery zagródki z przejściem pośrodku. W menu zwierząt prawy klik wybiera sekcję",
            20_000_000_000L),
    SCIANY("Drewniane ściany", "Wysokie ściany z desek i belek dookoła", 300_000_000_000L),
    /** The old roof: the second floor replaced it (bigger pens get Poziom 2). */
    DACH("Dach", "Zastąpiony przez Poziom 2", 0),
    ZLOTA_POSADZKA("Złota posadzka", "Złote płytki w szachownicę", 50_000_000_000_000L);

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

    /** False for things no longer sold; they do nothing. */
    boolean forSale() {
        return this != DACH;
    }
}
