package pl.mchosting.server.lowy;

/**
 * How lucky a catch was, from the "1 in N" odds of its size and coat together. Rarer catches get
 * a longer roll animation and bigger effects; from {@link #LEGENDARNY} everyone in the game hears
 * about it.
 */
enum Rarity {
    POSPOLITY("Pospolity", "#aaaaaa", 1),
    RZADKI("Rzadki", "#55aaff", 10),
    SUPER_RZADKI("Super rzadki", "#c070ff", 100),
    UNIKATOWY("Unikatowy", "#24ef9c", 500L),
    EPICKI("Epicki", "#9b30ff", 1_000),
    MAGICZNY("Magiczny", "#ff74bc", 2500L),
    LEGENDARNY("Legendarny", "#ffaa00", 10_000),
    RELIKTOWY("Reliktowy", "#ff8447", 50000L),
    MITYCZNY("Mityczny", "#ff4040", 100_000),
    NIEBIANSKI("Niebiański", "#90faff", 250000L),
    BOSKI("Boski", Colors.RAINBOW, 1_000_000),
    ASTRALNY("Astralny", "#51f2ff", 10000000L),
    KOSMICZNY("Kosmiczny", Colors.RAINBOW, 100_000_000),
    WYMIAROWY("Wymiarowy", "#b68aff", 5000000000L),
    WIECZNY("Wieczny", Colors.RAINBOW, 10_000_000_000L),
    NIESKONCZONY("Nieskończony", "#ffd458", 2000000000000L),
    PIERWOTNY("Pierwotny", "#ff63e3", 5_000_000_000_000L);

    private final String displayName;
    private final String color;
    private final long minOdds;

    Rarity(String displayName, String color, long minOdds) {
        this.displayName = displayName;
        this.color = color;
        this.minOdds = minOdds;
    }

    String displayName() {
        return displayName;
    }

    String color() {
        return color;
    }

    /** Lowest "1 in N" that counts as this rarity: 10, 100, 1000... */
    long minOdds() {
        return minOdds;
    }

    /** Announced to everyone in the game. */
    boolean isAnnounced() {
        return compareTo(LEGENDARNY) >= 0;
    }

    static Rarity of(long odds) {
        Rarity best = POSPOLITY;
        for (Rarity rarity : values()) {
            if (odds >= rarity.minOdds) {
                best = rarity;
            }
        }
        return best;
    }
}
