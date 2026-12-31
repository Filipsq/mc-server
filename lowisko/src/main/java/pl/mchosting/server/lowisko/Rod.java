package pl.mchosting.server.lowisko;

import java.util.Locale;

/**
 * All rods. Those of one island are sold there and cost about the same: they differ in their {@link Power}. The numbers
 * of a rod never go down later: somebody already paid for it.
 */
enum Rod {
    PATYK("Patyk z żyłką", Island.PORT, Power.BRAK, 0, 0, 0, 5, 5, 0),
    BAMBUSOWA("Wędka Bambusowa", Island.PORT, Power.BRAK, 10, 0, 5, 15, 10, 0),
    PORTOWA("Wędka Portowa", Island.PORT, Power.BRAK, 20, 10, 10, 60, 22, 1_200),
    LATARNIKA("Wędka Latarnika", Island.PORT, Power.SWIATLO, 15, 10, 15, 60, 22, 2_000),
    SZCZESCIARZA("Wędka Szczęściarza", Island.PORT, Power.KONICZYNA, 15, 20, 5, 60, 22, 2_600),
    KORALOWA("Wędka Koralowa", Island.ZATOKA, Power.KORAL, 30, 20, 15, 150, 34, 3_000),
    PODWOJNA("Wędka Podwójna", Island.ZATOKA, Power.DWA_HACZYKI, 30, 20, 15, 150, 34, 3_600),
    PERLOWA("Wędka Perłowa", Island.ZATOKA, Power.PERLA, 35, 25, 20, 150, 36, 4_500),
    LODOWA("Wędka Lodowa", Island.FIORD, Power.MROZ, 35, 30, 20, 400, 46, 11_000),
    WIELORYBNIKA("Wędka Wielorybnika", Island.FIORD, Power.HARPUN, 35, 30, 25, 900, 54, 14_000),
    MAGNETYCZNA("Wędka Magnetyczna", Island.FIORD, Power.MAGNES, 40, 30, 20, 400, 46, 17_000),
    MAGMOWA("Wędka Magmowa", Island.WULKAN, Power.ZAR, 45, 35, 25, 1_000, 58, 40_000),
    OBSYDIANOWA("Wędka Obsydianowa", Island.WULKAN, Power.OBSYDIAN, 40, 35, 35, 1_200, 58, 48_000),
    BURZOWA("Wędka Burzowa", Island.WULKAN, Power.BURZA, 50, 40, 25, 1_000, 60, 58_000),
    WIDMOWA("Wędka Widmowa", Island.MIASTO, Power.DUCHY, 50, 45, 30, 2_000, 70, 140_000),
    SYRENIA("Wędka Syreny", Island.MIASTO, Power.SPIEW, 60, 50, 30, 2_000, 70, 165_000),
    TROJZAB("Trójząb", Island.MIASTO, Power.TROJZAB, 55, 50, 35, 3_000, 74, 200_000),
    // Not for sale: the ten kinds of big fish, ten scales of Lewiatan and the full album.
    TYTANA("Wędka Tytana", Island.MIASTO, Power.TYTAN, 60, 50, 40, 100_000, 84, 0),
    LEWIATANA("Wędka Lewiatana", Island.MIASTO, Power.GLEBIA, 65, 60, 40, 100_000, 86, 0),
    TECZOWA("Wędka Tęczowa", Island.PORT, Power.TECZA, 65, 60, 45, 100_000, 86, 0);

    /** From this many kilograms on a rod pulls out everything that swims. */
    static final int ANY = 100_000;

    final String label;

    /** Where it is sold. */
    final Island island;

    final Power power;

    /** Szybkość: by how many percent the wait for a bite is shorter; and an easy fish comes in faster, see {@link #pull}. */
    final int speed;

    /** Szczęście: by how many percent rare and better fish bite more often, see {@link Luck}. */
    final int luck;

    /** Kontrola: by how many percent the field of the fight is wider. */
    final int control;

    /** Udźwig: the heaviest fish it pulls out, in kilograms. */
    final int carries;

    /** Siła: how strong it makes an angler against the better and the big fish, see {@link Might}. */
    final int might;

    /** Shells in the shop; 0 for a rod that is given, not sold. */
    final long price;

    Rod(
            String label,
            Island island,
            Power power,
            int speed,
            int luck,
            int control,
            int carries,
            int might,
            long price) {
        this.label = label;
        this.island = island;
        this.power = power;
        this.speed = speed;
        this.luck = luck;
        this.control = control;
        this.carries = carries;
        this.might = might;
        this.price = price;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The ticks to wait for a bite, from the ticks a player without a rod would wait. */
    int wait(int ticks) {
        return Math.max(1, ticks * (100 - speed) / 100);
    }

    /** How many times faster than with a stick it reels in an easy fish of its own waters, see {@link Might#pull}. */
    double pull() {
        return 1 + speed / 50.0;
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
