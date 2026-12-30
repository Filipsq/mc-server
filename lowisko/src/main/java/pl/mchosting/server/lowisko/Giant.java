package pl.mchosting.server.lowisko;

import java.util.Locale;
import java.util.random.RandomGenerator;

/**
 * The big fish. Their shadow swims under the open water, they pull the boat behind them and need several rounds. Nobody
 * keeps one: the angler gets a picture for the album and shells, and it swims away.
 */
enum Giant {
    SUM_OLBRZYM("Sum Olbrzym", Island.PORT, 160, 420, 2, 4.5, 350),
    TUNCZYK("Tuńczyk Błękitny", Island.PORT, 220, 680, 2, 4, 450),
    MANTA("Królewska Manta", Island.ZATOKA, 500, 1_800, 2, 6, 1_200),
    REKIN_MLOT("Rekin Młot", Island.ZATOKA, 230, 580, 3, 5, 1_500),
    NARWAL("Narwal", Island.FIORD, 800, 1_600, 3, 6, 4_500),
    ORKA("Orka", Island.FIORD, 3_000, 6_000, 3, 8, 5_500),
    MURENA("Lawowa Murena", Island.WULKAN, 400, 900, 3, 7, 14_000),
    REKIN_ZAR("Magmowy Rekin", Island.WULKAN, 1_200, 2_400, 4, 7, 17_000),
    KALAMARNICA("Wielka Kałamarnica", Island.MIASTO, 300, 750, 4, 9, 40_000),
    MEGALODON("Megalodon", Island.MIASTO, 20_000, 48_000, 4, 11, 50_000),
    /** Swims between all islands. */
    PLETWAL("Płetwal Błękitny", null, 80_000, 150_000, 4, 14, 30_000),
    /** Comes to the Abyss now and then, for everybody at once. */
    LEWIATAN("Lewiatan", null, 200_000, 400_000, 6, 18, 75_000);

    /** A rod is weak for a fish that is this many times heavier than what it carries. */
    private static final int HEAVY = 400;

    /** How much stronger {@link Power#HARPUN} makes an angler, in percent. */
    static final int HARPOON = 50;

    /** How much slower a weak rod tires it out. */
    private static final double WEAK = 0.8;

    /** How much slower Lewiatan gets tired than the others. */
    private static final double MIGHTY = 0.75;

    final String label;

    /** In whose waters it swims; null for the open sea. */
    final Island island;

    final int lightest;
    final int heaviest;

    /** How many times it has to be tired out. */
    final int rounds;

    /** From nose to tail in blocks. */
    final double length;

    /** Every picture of a kind after the first brings so many percent of its shells: about what fishing brings in the same time. */
    static final int AGAIN = 40;

    /** Shells for the first picture, in the open sea for somebody who has been to the last island; see {@link #pays}. */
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

    /** How hard it fights compared to the others, 0 to 1. */
    private double might() {
        return switch (this) {
            case SUM_OLBRZYM -> 0;
            case TUNCZYK -> 0.1;
            case MANTA -> 0.2;
            case REKIN_MLOT -> 0.3;
            case NARWAL -> 0.4;
            case ORKA, PLETWAL -> 0.5;
            case MURENA -> 0.58;
            case REKIN_ZAR -> 0.64;
            case KALAMARNICA -> 0.72;
            case MEGALODON -> 0.8;
            case LEWIATAN -> 0.85;
        };
    }

    /**
     * How it swims on the bar in one round of the fight, a little wilder every time.
     *
     * @param won rounds it has already lost
     * @param tires how many times faster the angler tires it out, see {@link #tires}
     */
    Rarity.Fight fight(int won, double tires) {
        double hard = Math.min(1, might() + 0.05 * won);
        return new Rarity.Fight(
                0.010 + 0.008 * hard,
                (int) (24 - 9 * hard),
                (int) (48 - 20 * hard),
                0.16 + 0.10 * hard,
                0.42 + 0.32 * hard,
                (0.74 - 0.08 * hard) * tires);
    }

    /** What the winch of the boat, the harpoon and the trophies add to the strength of an angler, and what a weak rod takes away. */
    double tires(Journal journal) {
        double strong = strength(journal) / 100.0;
        if (this == LEWIATAN) {
            // The aim of the game: strength helps only half as much, and a weak rod is no reason to pull for ten
            // minutes and lose.
            return MIGHTY * (1 + (strong - 1) / 2);
        }
        return strains(journal.rod) ? strong * WEAK : strong;
    }

    /** How strong an angler is with everything they have, in percent of somebody without anything. */
    static int strength(Journal journal) {
        return 100
                + Upgrade.STRONGER * journal.level(Upgrade.WYCIAGARKA)
                + (journal.rod.power == Power.HARPUN ? HARPOON : 0)
                + journal.value(Stat.SILA);
    }

    /** The whale and Lewiatan are too much for a small rod: they can be won with it, but it takes much longer. */
    boolean strains(Rod rod) {
        return rod.carries < lightest / HEAVY;
    }

    /**
     * Shells for a picture with it now. The fish of the open sea come to beginners as well: they pay everybody like the
     * farthest island they have been to, so that nobody gets the best boat for one lucky catch. It is the same with those
     * of an island for a guest in the boat of somebody else, see {@link Voyage#sails}.
     */
    long pays(Journal journal) {
        int known = journal.farthest().worth;
        long first = shells;
        if (island == null) {
            first = shells * known / Island.MIASTO.worth;
        } else if (!Voyage.knows(journal, island)) {
            first = shells * Math.min(known, island.worth) / island.worth;
        }
        return journal.giants.containsKey(this) ? first * AGAIN / 100 : first;
    }

    /** The weight of one of them in kilograms; very heavy ones are rare. */
    int weigh(RandomGenerator random) {
        return (int) Math.round(lightest + (heaviest - lightest) * Math.pow(random.nextDouble(), 1.8));
    }

    /**
     * What it says when it is tired out. Nobody takes a big fish home, and it says so itself: here is the trophy, now it has to go.
     *
     * @param trophy whether it brings one; the third fish of a kind only brings shells
     */
    String says(boolean trophy) {
        if (!trophy) {
            return this == LEWIATAN
                    ? "Znowu Ty? Dobrze, dobrze, masz łuskę. Jeszcze wrócę!"
                    : "Znowu Ty? Dobrze, dobrze, masz muszelki, a ja zmykam!";
        }
        return switch (this) {
            case SUM_OLBRZYM -> "Uff, godny z Ciebie przeciwnik! Trzymaj trofeum, a ja płynę się zdrzemnąć w mule.";
            case TUNCZYK -> "Nikt mnie jeszcze nie dogonił! Masz trofeum, bo za minutę mam wyścig.";
            case MANTA -> "Królowa się kłania! Trofeum dla Ciebie, a ja lecę... to znaczy płynę.";
            case REKIN_MLOT -> "Au, moja głowa! Bierz trofeum, muszę jeszcze wbić parę gwoździ.";
            case NARWAL -> "Nie jestem jednorożcem, ile razy mam mówić! Trzymaj trofeum i ani słowa.";
            case ORKA -> "Brawo, brawo! Trofeum jest Twoje, a mnie mama woła na obiad.";
            case MURENA -> "Gorąco było! Masz trofeum, wracam do lawy, zanim mi wystygnie.";
            case REKIN_ZAR -> "Prawie mi zgasła płetwa! Trzymaj trofeum, płynę się podgrzać.";
            case KALAMARNICA -> "Dziesięć ramion i nic nie pomogło! Bierz trofeum, ja się muszę rozplątać.";
            case MEGALODON -> "Przez miliony lat nikt mnie nie pokonał! Masz trofeum, płynę szukać zęba.";
            case PLETWAL -> "A ja myślałem, że to komar ciągnie! Trzymaj trofeum, robię miejsce na morzu.";
            case LEWIATAN -> "No dobrze, wygrywasz... tym razem. Trofeum i łuska są Twoje. Wrócę!";
        };
    }

    /** The colour of the fish on the bar: of its island, and gold in the open sea. */
    int colour() {
        return island == null ? 0xFFC93C : island.colour;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
