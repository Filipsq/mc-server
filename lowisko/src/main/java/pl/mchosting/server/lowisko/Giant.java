package pl.mchosting.server.lowisko;

import java.util.Locale;
import java.util.random.RandomGenerator;

/**
 * The big fish. Their shadow swims under the open water, they pull the boat behind them and need several rounds. Nobody
 * keeps one: the angler gets a picture for the album and shells, and it swims away. Every one of them needs an angler with some
 * strength, see {@link Might}: with a stick nobody holds it.
 */
enum Giant {
    SUM_OLBRZYM("Sum Olbrzym", Island.PORT, 160, 420, 2, 4.5, 350, 22, 0.10),
    TUNCZYK("Tuńczyk Błękitny", Island.PORT, 220, 680, 2, 4, 450, 24, 0.14),
    MANTA("Królewska Manta", Island.ZATOKA, 500, 1_800, 2, 6, 1_200, 36, 0.24),
    REKIN_MLOT("Rekin Młot", Island.ZATOKA, 230, 580, 3, 5, 1_500, 40, 0.28),
    NARWAL("Narwal", Island.FIORD, 800, 1_600, 3, 6, 4_500, 48, 0.38),
    ORKA("Orka", Island.FIORD, 3_000, 6_000, 3, 8, 5_500, 54, 0.44),
    MURENA("Lawowa Murena", Island.WULKAN, 400, 900, 3, 7, 14_000, 64, 0.54),
    REKIN_ZAR("Magmowy Rekin", Island.WULKAN, 1_200, 2_400, 4, 7, 17_000, 68, 0.60),
    KALAMARNICA("Wielka Kałamarnica", Island.MIASTO, 300, 750, 4, 9, 40_000, 82, 0.74),
    MEGALODON("Megalodon", Island.MIASTO, 20_000, 48_000, 4, 11, 50_000, 86, 0.80),
    /** Swims between all islands. */
    PLETWAL("Płetwal Błękitny", null, 80_000, 150_000, 4, 14, 30_000, 66, 0.50),
    /** Comes to the Abyss now and then, for everybody at once. */
    LEWIATAN("Lewiatan", null, 200_000, 400_000, 6, 18, 75_000, 100, 0.88);

    /** How many times faster {@link Power#HARPUN} tires it out. */
    static final double HARPOON = 1.5;

    /** How much wilder it gets with every round it has lost, on the way from 0 to 1. Against many friends that would go on and on. */
    private static final double ANGRY = 0.02;

    private static final double ANGRIEST = 1.1;

    /** A strength that is missing counts for so much more: already one point can be felt. */
    private static final int STEP = 2;

    /** With so many points missing nobody tires it out any more, see {@link Might#hold}. */
    static final int HOPELESS = 9;

    /** The shortest rest of a fish that nobody can hold: a little longer than the time in which it shows where it is going. */
    private static final int REST = 7;

    /** The most that somebody who is too strong gets, and what is left to who is too weak, of the field. */
    private static final double WIDEST = 1.3;

    private static final double NARROWEST = 0.35;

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

    /** The strength an angler needs for it, see {@link Might}. */
    final int needs;

    /** How hard it fights compared to the others, 0 to 1. */
    private final double wild;

    Giant(
            String label,
            Island island,
            int lightest,
            int heaviest,
            int rounds,
            double length,
            long shells,
            int needs,
            double wild) {
        this.label = label;
        this.island = island;
        this.lightest = lightest;
        this.heaviest = heaviest;
        this.rounds = rounds;
        this.length = length;
        this.shells = shells;
        this.needs = needs;
        this.wild = wild;
    }

    /**
     * How it swims on the bar in one round of the fight, a little wilder every time. For somebody who is strong enough that is
     * hard, but it can be done. With every point that is missing it is faster, rests less and tires more slowly, until nobody holds
     * it any more.
     *
     * @param won rounds it has already lost
     * @param might how strong the angler is, see {@link Might}
     * @param harpoon whether the rod is made for big fish
     */
    Rarity.Fight fight(int won, int might, boolean harpoon) {
        double hard = Math.min(ANGRIEST, wild + ANGRY * won);
        int over = over(might);
        double hurry = 1 + 0.012 * over;
        double hold = Might.hold(Might.lacks(needs, might), HOPELESS);
        int least = Math.max(REST, (int) ((20 - 8 * hard) / hurry));
        return new Rarity.Fight(
                (0.0125 + 0.0085 * hard) * (1 + 0.03 * over),
                least,
                Math.max(least + REST, (int) ((38 - 16 * hard) / hurry)),
                0.18 + 0.10 * hard,
                0.46 + 0.34 * hard,
                (1 - 0.1 * hard) * hold * (harpoon && hold > 0 ? HARPOON : 1),
                2.2 * (1 + 0.01 * over),
                0);
    }

    /** What it leaves of the field of an angler: a wild one less, but more to somebody who is stronger than they have to be. */
    Grip grip(Grip usual, int might) {
        double weak = Math.max(NARROWEST, 1 - 0.012 * over(might));
        double strong = Math.min(WIDEST, 1 + 0.012 * Math.max(0, might - needs));
        return new Grip(usual.width() * (0.94 - 0.42 * wild) * weak * strong, usual.loss(), usual.yank());
    }

    private int over(int might) {
        int lacks = Might.lacks(needs, might);
        return lacks == 0 ? 0 : lacks + STEP;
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
