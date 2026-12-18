package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Animals of each zone. The last one in a zone is its rare animal: it shows up less often and pays
 * the most. {@code incomeTenths} is the income against the zone's {@link Zone#baseIncome()}, in
 * tenths (25 = 2.5 times).
 */
enum Species {
    KURCZAK("Kurczak", false, Zone.LAKA, 10, 40),
    SWINIA("Świnia", true, Zone.LAKA, 15, 30),
    OWCA("Owca", true, Zone.LAKA, 20, 20),
    KROWA("Krowa", true, Zone.LAKA, 30, 15),
    KROLIK("Królik", false, Zone.LAKA, 60, 6),

    LIS("Lis", false, Zone.LAS, 10, 45),
    WILK("Wilk", false, Zone.LAS, 18, 35),
    PSZCZOLA("Pszczoła", true, Zone.LAS, 50, 10),

    KON("Koń", false, Zone.SAWANNA, 10, 40),
    OSIOL("Osioł", false, Zone.SAWANNA, 15, 30),
    LAMA("Lama", true, Zone.SAWANNA, 20, 20),
    PANCERNIK("Pancernik", false, Zone.SAWANNA, 60, 8),

    MUL("Muł", false, Zone.PUSTYNIA, 10, 40),
    POSUCH("Posuch", false, Zone.PUSTYNIA, 15, 30),
    WIELBLAD("Wielbłąd", false, Zone.PUSTYNIA, 25, 20),
    WESZYCIEL("Węszyciel", false, Zone.PUSTYNIA, 60, 8),

    PAPUGA("Papuga", true, Zone.DZUNGLA, 10, 45),
    OCELOT("Ocelot", false, Zone.DZUNGLA, 18, 35),
    PANDA("Panda", true, Zone.DZUNGLA, 50, 10),

    ZABA("Żaba", true, Zone.BAGNO, 10, 45),
    SZLAM("Szlam", false, Zone.BAGNO, 18, 35),
    WIEDZMA("Wiedźma", true, Zone.BAGNO, 50, 10),

    MUUCHOMOR("Muuchomor", false, Zone.GRZYBY, 10, 45),
    ZOLW("Żółw", false, Zone.GRZYBY, 18, 35),
    MUUCHOMOR_BRAZOWY("Muuchomor brązowy", false, Zone.GRZYBY, 50, 10),

    LIS_SNIEZNY("Lis śnieżny", false, Zone.TAJGA, 10, 45),
    KROLIK_SNIEZNY("Królik śnieżny", false, Zone.TAJGA, 18, 35),
    KOT("Kot", false, Zone.TAJGA, 50, 10),

    KOZA("Koza", true, Zone.SZCZYTY, 10, 45),
    NIETOPERZ("Nietoperz", false, Zone.SZCZYTY, 18, 35),
    BRYZA("Bryza", true, Zone.SZCZYTY, 50, 10),

    NIEDZWIEDZ("Niedźwiedź polarny", false, Zone.TUNDRA, 10, 45),
    TULACZ("Tułacz", false, Zone.TUNDRA, 18, 35),
    BALWAN("Bałwan", false, Zone.TUNDRA, 50, 10),

    PAJAK("Pająk", false, Zone.JASKINIE, 10, 45),
    SZKIELET("Szkielet", false, Zone.JASKINIE, 18, 35),
    CREEPER("Creeper", false, Zone.JASKINIE, 50, 10),

    ZOMBIE("Zombie", false, Zone.GLEBINY, 10, 45),
    BAGNIAK("Bagniak", false, Zone.GLEBINY, 18, 35),
    WARDEN("Warden", false, Zone.GLEBINY, 50, 10),

    HOGLIN("Hoglin", false, Zone.KARMAZYNOWY, 10, 45),
    PIGLIN("Piglin", false, Zone.KARMAZYNOWY, 18, 35),
    PIGLIN_BRUTAL("Piglin-brutal", false, Zone.KARMAZYNOWY, 50, 10),

    STRIDER("Strider", false, Zone.WYPACZONY, 10, 45),
    ZOMBIE_PIGLIN("Zombie-piglin", false, Zone.WYPACZONY, 18, 35),
    ZOGLIN("Zoglin", false, Zone.WYPACZONY, 50, 10),

    KOSTKA_MAGMY("Kostka magmy", true, Zone.DOLINA_DUSZ, 10, 45),
    SZKIELET_WITHERA("Szkielet Withera", false, Zone.DOLINA_DUSZ, 18, 35),
    PLOMYK("Płomyk", false, Zone.DOLINA_DUSZ, 50, 10),

    ENDERMIT("Endermit", false, Zone.END, 10, 45),
    ENDERMAN("Enderman", false, Zone.END, 18, 35),
    SHULKER("Shulker", false, Zone.END, 50, 10),

    SAFARI_LAS("Świetlik boru", false, Zone.LAS, 70, 2),
    SAFARI_SAWANNA("Bawół sawanny", false, Zone.SAWANNA, 70, 2),
    SAFARI_PUSTYNIA("Rumak mirażu", false, Zone.PUSTYNIA, 70, 2),
    SAFARI_DZUNGLA("Strażnik ruin", false, Zone.DZUNGLA, 70, 2),
    SAFARI_BAGNO("Pająk torfowy", false, Zone.BAGNO, 70, 2),
    SAFARI_GRZYBY("Tropiciel zarodników", false, Zone.GRZYBY, 70, 2),
    SAFARI_TAJGA("Rumak tajgi", false, Zone.TAJGA, 70, 2),
    SAFARI_SZCZYTY("Szybowiec chmur", false, Zone.SZCZYTY, 70, 2),
    SAFARI_TUNDRA("Król lodowca", false, Zone.TUNDRA, 70, 2),
    SAFARI_JASKINIE("Kryształowy łuskowiec", false, Zone.JASKINIE, 70, 2),
    SAFARI_GLEBINY("Strażnik echa", false, Zone.GLEBINY, 70, 2),
    SAFARI_KARMAZYNOWY("Zaklinacz żaru", false, Zone.KARMAZYNOWY, 70, 2),
    SAFARI_WYPACZONY("Iluzjonista mgły", false, Zone.WYPACZONY, 70, 2),
    SAFARI_DOLINA_DUSZ("Duch popiołu", false, Zone.DOLINA_DUSZ, 70, 2),
    SAFARI_END("Wędrowiec pustki", false, Zone.END, 70, 2);

    boolean safari() {
        return ordinal() >= SAFARI_LAS.ordinal();
    }

    private final String displayName;
    private final boolean feminine;
    private final Zone zone;
    private final long incomeTenths;
    private final int weight;

    Species(String displayName, boolean feminine, Zone zone, long incomeTenths, int weight) {
        this.displayName = displayName;
        this.feminine = feminine;
        this.zone = zone;
        this.incomeTenths = incomeTenths;
        this.weight = weight;
    }

    String displayName() {
        return displayName;
    }

    /** Polish grammatical gender, for "Złota Krowa" against "Złoty Lis". */
    boolean feminine() {
        return feminine;
    }

    Zone zone() {
        return zone;
    }

    /** Coins per second of a plain animal (no size or coat bonus). */
    long income() {
        return exactIncome().longValueExact();
    }

    java.math.BigInteger exactIncome() {
        return java.math.BigInteger.valueOf(zone.baseIncome())
                .multiply(java.math.BigInteger.valueOf(incomeTenths))
                .divide(java.math.BigInteger.TEN)
                .max(java.math.BigInteger.ONE);
    }

    /** How often it appears in its zone, against the other animals there. */
    int weight() {
        return weight;
    }

    /** True for the zone's rare animal (the last one). */
    boolean isRareKind() {
        List<Species> list = in(zone);
        return list.getLast() == this;
    }

    /** "1 na N" chance of meeting this animal among the zone's animals. */
    long spawnOdds() {
        int total = in(zone).stream().mapToInt(Species::weight).sum();
        return Math.max(1, Math.round((double) total / weight));
    }

    static List<Species> in(Zone zone) {
        List<Species> list = new ArrayList<>();
        for (Species species : values()) {
            if (species.zone == zone) {
                list.add(species);
            }
        }
        return list;
    }

    /** A random animal of the zone, picked by {@link #weight()}. */
    static Species pick(Zone zone, RandomGenerator random) {
        List<Species> list = in(zone);
        int total = list.stream().mapToInt(Species::weight).sum();
        int roll = random.nextInt(total);
        for (Species species : list) {
            roll -= species.weight;
            if (roll < 0) {
                return species;
            }
        }
        return list.getLast();
    }

    static String countLabel(Zone zone) {
        int count = Species.in(zone).size();
        if (count == 1) {
            return "1 gatunek";
        }
        int last = count % 10;
        boolean few = last >= 2 && last <= 4 && (count % 100 < 12 || count % 100 > 14);
        return count + (few ? " gatunki" : " gatunków");
    }
}
