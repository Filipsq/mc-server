package pl.mchosting.server.lowy;

/**
 * What an animal in the hunter's team helps with. Each species has one role; the bonus grows with
 * the animal's rarity, from 2% for a common one to 100% for an eternal one.
 */
enum Helper {
    SZCZESCIE("szczęścia"),
    MONETY("monet"),
    ZASIEG("zasięgu");

    private final String genitive;

    Helper(String genitive) {
        this.genitive = genitive;
    }

    /** "+12% szczęścia". */
    String genitive() {
        return genitive;
    }

    static Helper of(Species species) {
        return values()[species.ordinal() % values().length];
    }

    /** Bonus of one helper, in percent. */
    static int percent(Rarity rarity) {
        return switch (rarity) {
            case POSPOLITY -> 2;
            case RZADKI -> 4;
            case SUPER_RZADKI -> 7;
            case UNIKATOWY -> 10;
            case EPICKI -> 12;
            case MAGICZNY -> 16;
            case LEGENDARNY -> 20;
            case RELIKTOWY -> 25;
            case MITYCZNY -> 30;
            case NIEBIANSKI -> 37;
            case BOSKI -> 45;
            case ASTRALNY -> 55;
            case KOSMICZNY -> 65;
            case WYMIAROWY -> 82;
            case WIECZNY -> 100;
            case NIESKONCZONY -> 112;
            case PIERWOTNY -> 125;
        };
    }
}
