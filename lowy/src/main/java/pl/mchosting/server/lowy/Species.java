package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Animals of each zone. The last one in a zone is its rare animal: it shows up less often and pays
 * the most. {@code income} is coins per second of a plain animal in the pen.
 */
enum Species {
    KURCZAK("Kurczak", false, Zone.LAKA, 1, 40),
    SWINIA("Świnia", true, Zone.LAKA, 2, 30),
    OWCA("Owca", true, Zone.LAKA, 3, 20),
    KROWA("Krowa", true, Zone.LAKA, 5, 15),
    KROLIK("Królik", false, Zone.LAKA, 12, 5),

    LIS("Lis", false, Zone.LAS, 25, 45),
    WILK("Wilk", false, Zone.LAS, 40, 35),
    OCELOT("Ocelot", false, Zone.LAS, 90, 10),

    KON("Koń", false, Zone.SAWANNA, 250, 45),
    LAMA("Lama", true, Zone.SAWANNA, 350, 35),
    PANCERNIK("Pancernik", false, Zone.SAWANNA, 800, 10),

    MUL("Muł", false, Zone.PUSTYNIA, 2_500, 45),
    WIELBLAD("Wielbłąd", false, Zone.PUSTYNIA, 4_000, 35),
    WESZYCIEL("Węszyciel", false, Zone.PUSTYNIA, 10_000, 10),

    KOZA("Koza", true, Zone.TUNDRA, 30_000, 45),
    NIEDZWIEDZ("Niedźwiedź polarny", false, Zone.TUNDRA, 50_000, 35),
    BALWAN("Bałwan", false, Zone.TUNDRA, 120_000, 10),

    ZABA("Żaba", true, Zone.BAGNO, 400_000, 45),
    ZOLW("Żółw", false, Zone.BAGNO, 650_000, 35),
    PANDA("Panda", true, Zone.BAGNO, 1_500_000, 10);

    private final String displayName;
    private final boolean feminine;
    private final Zone zone;
    private final long income;
    private final int weight;

    Species(String displayName, boolean feminine, Zone zone, long income, int weight) {
        this.displayName = displayName;
        this.feminine = feminine;
        this.zone = zone;
        this.income = income;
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

    /** Coins per second of a plain animal (no size or finish bonus). */
    long income() {
        return income;
    }

    /** How often it appears in its zone, against the other animals there. */
    int weight() {
        return weight;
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
}
