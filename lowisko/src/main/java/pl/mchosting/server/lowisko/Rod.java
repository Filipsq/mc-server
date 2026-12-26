package pl.mchosting.server.lowisko;

import java.util.Locale;

/**
 * All rods. Those of one island are sold there and cost about the same: they differ in their {@link Power}. The numbers
 * of a rod never go down later: somebody already paid for it.
 */
enum Rod {
    PATYK("Patyk z żyłką", Island.PORT, Power.BRAK, 0, 0, 0, 5, 0),
    BAMBUSOWA("Wędka Bambusowa", Island.PORT, Power.BRAK, 10, 0, 5, 15, 0),
    PORTOWA("Wędka Portowa", Island.PORT, Power.BRAK, 20, 10, 10, 60, 1_200),
    LATARNIKA("Wędka Latarnika", Island.PORT, Power.SWIATLO, 15, 10, 15, 60, 2_000),
    SZCZESCIARZA("Wędka Szczęściarza", Island.PORT, Power.KONICZYNA, 15, 20, 5, 60, 2_600),
    KORALOWA("Wędka Koralowa", Island.ZATOKA, Power.KORAL, 30, 20, 15, 150, 4_500),
    PODWOJNA("Wędka Podwójna", Island.ZATOKA, Power.DWA_HACZYKI, 25, 20, 15, 150, 6_000),
    PERLOWA("Wędka Perłowa", Island.ZATOKA, Power.PERLA, 25, 25, 20, 150, 7_500),
    LODOWA("Wędka Lodowa", Island.FIORD, Power.MROZ, 35, 30, 20, 400, 16_000),
    WIELORYBNIKA("Wędka Wielorybnika", Island.FIORD, Power.HARPUN, 35, 25, 25, 900, 20_000),
    MAGNETYCZNA("Wędka Magnetyczna", Island.FIORD, Power.MAGNES, 40, 30, 20, 400, 24_000),
    MAGMOWA("Wędka Magmowa", Island.WULKAN, Power.ZAR, 45, 35, 25, 1_000, 55_000),
    OBSYDIANOWA("Wędka Obsydianowa", Island.WULKAN, Power.OBSYDIAN, 40, 35, 35, 1_200, 65_000),
    BURZOWA("Wędka Burzowa", Island.WULKAN, Power.BURZA, 50, 40, 25, 1_000, 80_000),
    WIDMOWA("Wędka Widmowa", Island.MIASTO, Power.DUCHY, 50, 45, 30, 2_000, 180_000),
    SYRENIA("Wędka Syreny", Island.MIASTO, Power.SPIEW, 60, 40, 30, 2_000, 220_000),
    TROJZAB("Trójząb", Island.MIASTO, Power.TROJZAB, 55, 50, 35, 3_000, 280_000),
    // Not for sale: the ten kinds of big fish, ten scales of Lewiatan and the full album.
    TYTANA("Wędka Tytana", Island.MIASTO, Power.TYTAN, 60, 50, 40, 100_000, 0),
    LEWIATANA("Wędka Lewiatana", Island.MIASTO, Power.GLEBIA, 65, 55, 40, 100_000, 0),
    TECZOWA("Wędka Tęczowa", Island.PORT, Power.TECZA, 65, 60, 45, 100_000, 0);

    /** From this many kilograms on a rod pulls out everything that swims. */
    static final int ANY = 100_000;

    final String label;

    /** Where it is sold. */
    final Island island;

    final Power power;

    /** Szybkość: by how many percent the wait for a bite is shorter. */
    final int speed;

    /** Szczęście: by how many percent rare and better fish bite more often, see {@link Luck}. */
    final int luck;

    /** Kontrola: by how many percent the field of the fight is wider. */
    final int control;

    /** Udźwig: the heaviest fish it pulls out, in kilograms. */
    final int carries;

    /** Shells in the shop; 0 for a rod that is given, not sold. */
    final long price;

    Rod(String label, Island island, Power power, int speed, int luck, int control, int carries, long price) {
        this.label = label;
        this.island = island;
        this.power = power;
        this.speed = speed;
        this.luck = luck;
        this.control = control;
        this.carries = carries;
        this.price = price;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The ticks to wait for a bite, from the ticks a player without a rod would wait. */
    int wait(int ticks) {
        return Math.max(1, ticks * (100 - speed) / 100);
    }

    /** The width of the field in a fight, from the width of the chosen {@link FightLevel}. */
    double field(double width) {
        return width * (100 + control) / 100;
    }

    /** True for a fish that is more than this rod pulls out. */
    boolean strains(Fish fish) {
        return fish.kilograms() > limit(fish.species());
    }

    /**
     * The fish as it comes out of the water. Nothing is ever lost to a weak rod: of a fish that is too heavy it lands
     * the heaviest one it can pull, or the smallest of its kind. A stronger rod brings bigger ones and new records.
     */
    Fish land(Fish fish) {
        return strains(fish) ? new Fish(fish.species(), limit(fish.species()), fish.mutation()) : fish;
    }

    private double limit(Species species) {
        return Math.max(carries, species.lightest);
    }
}
