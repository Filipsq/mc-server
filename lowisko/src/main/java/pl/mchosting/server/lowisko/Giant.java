package pl.mchosting.server.lowisko;

import java.util.Locale;

/**
 * The big fish. Their shadow swims under the open water, they pull the boat behind them and need several rounds. Nobody
 * keeps one: the angler gets a picture for the album and shells, and it swims away.
 */
enum Giant {
    SUM_OLBRZYM("Sum Olbrzym", Island.PORT, 160, 420, 2, 4.5, 350),
    TUNCZYK("Tuńczyk Błękitny", Island.PORT, 220, 680, 2, 4, 450),
    MANTA("Królewska Manta", Island.ZATOKA, 500, 1_800, 2, 6, 900),
    REKIN_MLOT("Rekin Młot", Island.ZATOKA, 230, 580, 3, 5, 1_100),
    NARWAL("Narwal", Island.FIORD, 800, 1_600, 3, 6, 2_600),
    ORKA("Orka", Island.FIORD, 3_000, 6_000, 3, 8, 3_200),
    MURENA("Lawowa Murena", Island.WULKAN, 400, 900, 3, 7, 7_000),
    REKIN_ZAR("Magmowy Rekin", Island.WULKAN, 1_200, 2_400, 4, 7, 8_500),
    KALAMARNICA("Wielka Kałamarnica", Island.MIASTO, 300, 750, 4, 9, 18_000),
    MEGALODON("Megalodon", Island.MIASTO, 20_000, 48_000, 4, 11, 22_000),
    /** Swims between all islands. */
    PLETWAL("Płetwal Błękitny", null, 80_000, 150_000, 4, 14, 12_000),
    /** Comes to the Abyss now and then, for everybody at once. */
    LEWIATAN("Lewiatan", null, 200_000, 400_000, 6, 18, 40_000);

    final String label;

    /** In whose waters it swims; null for the open sea. */
    final Island island;

    final int lightest;
    final int heaviest;

    /** How many times it has to be tired out. */
    final int rounds;

    /** From nose to tail in blocks. */
    final double length;

    /** Shells for the first picture; later ones bring a fifth. */
    final long shells;

    Giant(String label, Island island, int lightest, int heaviest, int rounds, double length, long shells) {
        this.label = label;
        this.island = island;
        this.lightest = lightest;
        this.heaviest = heaviest;
        this.rounds = rounds;
        this.length = length;
        this.shells = shells;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
