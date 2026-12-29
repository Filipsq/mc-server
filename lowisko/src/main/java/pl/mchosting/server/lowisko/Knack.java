package pl.mchosting.server.lowisko;

import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * What the {@link Power} of a rod and the {@link Skill}s of the angler do with the fish that bite and with a fight that is
 * over. It counts the fish and the perfect fights of one player since they came in; what changes during a fight is in
 * {@link Reel}.
 */
final class Knack {

    /** With {@link Power#KONICZYNA} every so many fish one is at least rare. */
    static final int CLOVER = 7;

    /** With {@link Power#GLEBIA} every so many fish one is at least epic. */
    static final int DEPTH = 3;

    /** With {@link Power#TECZA} every so many fish one has a mutation. */
    static final int RAINBOW = 3;

    /** With {@link Power#DWA_HACZYKI} every so many bites two fish hang on the line. */
    static final int TWINS = 3;

    /** With {@link Power#SPIEW} every so many bites a second fish follows the song. */
    static final int SISTER = 2;

    /** With {@link Power#OBSYDIAN} a fish that was fought for brings so many percent more. */
    static final int HOOKED = 60;

    /** With {@link Power#HARPUN} heavy fish are so many percent likelier. */
    static final int WHALER = 60;

    /** With {@link Power#MAGNES} every so many bites on average it is a chest. */
    static final int CHEST = 8;

    /** With {@link Power#BURZA} the storm grows by one with a fish and by {@link #THUNDER} with a perfect one, up to this. */
    static final int STORM = 9;

    static final int THUNDER = 3;

    /** Percent of the price that every fish brings on top with {@link Power#TROJZAB}, and {@link #KING} a perfect one. */
    static final int HEIR = 50;

    static final int KING = 100;

    /** Percent of the price that a fish fried by {@link Power#ZAR} brings on top. */
    static final int FRIED = 40;

    /** Shells for the pearl of {@link Power#PERLA} in the port; more on richer islands. */
    static final int PEARL = 25;

    /** With {@link Skill#LAWICA} one of so many perfect fights brings a shoal, and so many fish are in it. */
    static final int SHOAL = 6;

    static final int SWARM = 5;

    private static final long CHEST_LEAST = 60;
    private static final long CHEST_MOST = 200;

    /**
     * What hangs on the line.
     *
     * @param second the fish on the other hook
     * @param chest shells in a chest that came instead of a fish, or 0
     * @param skull what came instead of a fish from the bottom of these waters
     * @param sign whether the power of the rod or a skill did something for this bite
     * @param market the island whose prices are paid for the fish
     */
    record Bite(Fish fish, Optional<Fish> second, long chest, Optional<Trophy> skull, boolean sign, Island market) {

        /** A fish and nothing else. */
        static Bite of(Fish fish, Island market) {
            return new Bite(fish, Optional.empty(), 0, Optional.empty(), false, market);
        }

        /** Something from the bottom hangs on the line, and no fish. */
        boolean sunken() {
            return chest > 0 || skull.isPresent();
        }

        /** It is a better fish that is fought in a {@link Tussle}, and not on the bar. */
        boolean better() {
            return !sunken() && Tussle.fights(fish.species().rarity);
        }

        /** How it pulls on the bar; null for what is {@link #better}. What comes from the bottom is only heavy. */
        Rarity.Fight pulls() {
            if (sunken()) {
                return Rarity.NIEZWYKLA.fight;
            }
            Rarity.Fight calm = fish.species().rarity.fight;
            return calm == null ? null : Gait.of(fish.species()).fight(calm, market);
        }

        /** Its colour on the bar and above the float. */
        int colour() {
            return sunken() ? WindowArt.GOLD : fish.species().rarity.colour;
        }
    }

    /**
     * What a power gives for a fight that was won.
     *
     * @param shells on top of the fish
     * @param words for the angler; empty when nothing happened
     */
    record Bonus(long shells, String words) {

        static final Bonus NONE = new Bonus(0, "");
    }

    /** What the rod has counted for the powers that bring something with every so many bites, see {@link #back}. */
    record Count(int bites, boolean stormy) {}

    private int bites;
    /** How far the storm of {@link Power#BURZA} has grown. */
    private int storm;

    private boolean stormy;
    private boolean sings;
    private int swarm;

    Count count() {
        return new Count(bites, stormy);
    }

    /** The fish that was on its way since then has not taken the hook: it does not count. */
    void back(Count count) {
        bites = count.bites;
        stormy = count.stormy;
    }

    /** The next bite on the open sea around an island, paid with its own prices. */
    Bite bite(Island island, Journal journal, RandomGenerator random) {
        return bite(island, Grounds.of(Reach.MORZE), journal, random);
    }

    /** The next bite at a place in the waters of an island. */
    Bite bite(Island island, Grounds grounds, Journal journal, RandomGenerator random) {
        return grounds.small()
                ? small(island, grounds, journal, random)
                : bite(island, island, Rarity.ZWYKLA, grounds, journal, random);
    }

    /** Near an island bites a small fish, whatever rod it is. Powers and skills wait for the open sea and do not even count. */
    private static Bite small(Island island, Grounds grounds, Journal journal, RandomGenerator random) {
        Fish fish = Fish.small(island, journal.bite(island, grounds, random), random);
        Fish asked = Tavern.lures(journal, fish, random);
        return Bite.of(journal.companions.lures(journal.net, island, true, asked, random), island);
    }

    /**
     * The next bite away from the shore. Every rod counts on: who changes rods for one cast gains nothing.
     *
     * @param island whose fish swim there
     * @param market whose prices are paid
     * @param place nothing less rare bites at this place
     */
    Bite bite(Island island, Island market, Rarity place, Grounds grounds, Journal journal, RandomGenerator random) {
        bites++;
        Power power = journal.rod.power;
        int pull = heft(grounds, journal);
        int odd = journal.value(Stat.ODMIANY);
        Rarity swims = journal.bite(island, grounds, random);
        Rarity rolled = swims.compareTo(place) < 0 ? place : swims;
        Rarity least = stormy || power == Power.GLEBIA && bites % DEPTH == 0
                ? Rarity.EPICKA
                : power == Power.KONICZYNA && bites % CLOVER == 0 ? Rarity.RZADKA : Rarity.ZWYKLA;
        stormy = false;
        Rarity rarity = rolled.compareTo(least) < 0 ? least : rolled;
        boolean sign = rarity != rolled;
        Fish asked = Tavern.lures(journal, fish(island, rarity, power, odd, pull, random), random);
        Fish fish = journal.companions.lures(journal.net, island, false, asked, random);
        if (power == Power.TECZA && bites % RAINBOW == 0 && fish.mutation().isEmpty()) {
            fish = new Fish(fish.species(), fish.kilograms(), Optional.of(Mutation.any(random)));
            sign = true;
        }
        fish = journal.klaser.helps(fish, journal.album, random);
        int sunken = journal.value(Skill.SKARBY);
        boolean heavy = power == Power.MAGNES && random.nextInt(CHEST) == 0;
        boolean lucky = random.nextInt(1000) < journal.value(Stat.SKRZYNIE);
        long chest = heavy || lucky || sunken > 0 && random.nextInt(sunken) == 0 ? sunken(market, random) : 0;
        boolean pair = random.nextInt(100) < journal.value(Stat.PARY);
        Optional<Fish> second =
                pair || power == Power.DWA_HACZYKI && bites % TWINS == 0 || power == Power.SPIEW && bites % SISTER == 0
                        ? Optional.of(fish(island, journal.bite(island, grounds, random), power, odd, pull, random))
                        : Optional.empty();
        sign |= power == Power.KORAL && fish.mutation().isPresent()
                || power == Power.DUCHY && fish.mutation().equals(Optional.of(Mutation.WIDMOWA));
        Optional<Trophy> skull = journal.trophies.bites(island, random);
        if (skull.isPresent()) {
            // The skull holds the hook alone.
            return new Bite(fish, Optional.empty(), 0, skull, true, market);
        }
        return new Bite(fish, second, chest, skull, sign || chest > 0 || second.isPresent(), market);
    }

    /** How much likelier heavy fish are here for this player, see {@link Fish#of}. */
    static int heft(Grounds grounds, Journal journal) {
        return grounds.heft()
                + journal.lure.heft
                + journal.value(Stat.WAGA)
                + (journal.rod.power == Power.HARPUN ? WHALER : 0);
    }

    /** The shells in a chest from the bottom of these waters. */
    static long sunken(Island market, RandomGenerator random) {
        return random.nextLong(CHEST_LEAST, CHEST_MOST + 1) * market.worth / 100;
    }

    private static Fish fish(Island island, Rarity rarity, Power power, int odd, int heft, RandomGenerator random) {
        Fish fish = Fish.roll(island, rarity, power, odd, random);
        return pull(fish.species(), fish.mutation(), power, heft, random);
    }

    /** One of a kind as this rod brings it: with {@link Power#TYTAN} the heavier one of two. */
    static Fish pull(Species species, Optional<Mutation> mutation, Power power, int heft, RandomGenerator random) {
        Fish fish = Fish.of(species, mutation, heft, random);
        if (power != Power.TYTAN) {
            return fish;
        }
        for (int more = 0; more < 2; more++) {
            Fish other = Fish.of(species, mutation, heft, random);
            fish = other.kilograms() > fish.kilograms() ? other : fish;
        }
        return fish;
    }

    /** The next fish comes twice as fast; asked once for every wait. */
    boolean calls(Power power) {
        boolean now = sings && power == Power.SPIEW;
        sings = false;
        return now;
    }

    /** A fish is out of the water. {@link #storm()} tells afterwards whether the lightning strikes. */
    Bonus caught(Power power, Catch fish, boolean flawless) {
        sings = true;
        if (power == Power.BURZA) {
            storm = Math.min(STORM, storm + (flawless ? THUNDER : 1));
        }
        return switch (power) {
            case PERLA ->
                flawless ? pays("<#ffe3f1><b>Perła!</b>", (long) PEARL * fish.island().worth / 100) : Bonus.NONE;
            case TROJZAB ->
                pays(
                        flawless
                                ? "<#5fe0c8><b>Trójząb króla!</b> <white>Drugie tyle:"
                                : "<#5fe0c8><b>Trójząb króla!</b>",
                        Math.max(1, fish.value() * (flawless ? KING : HEIR) / 100));
            case ZAR -> pays("<#ff7a3c><b>Usmażona!</b>", Math.max(1, fish.value() * FRIED / 100));
            case OBSYDIAN ->
                Tussle.fights(fish.rarity())
                        ? pays("<#b48cff><b>Nie do zerwania!</b>", Math.max(1, fish.value() * HOOKED / 100))
                        : Bonus.NONE;
            case BURZA ->
                storm < STORM
                        ? new Bonus(0, "<#c9b6ff><b>Burza rośnie:</b> <white>" + storm + " z " + STORM)
                        : Bonus.NONE;
            default -> Bonus.NONE;
        };
    }

    private static Bonus pays(String words, long shells) {
        return new Bonus(shells, words + " <#ffc93c>+" + Texts.shells(shells));
    }

    /** True once when the storm has grown up; the next fish is then at least epic. */
    boolean storm(Power power) {
        if (power != Power.BURZA || storm < STORM) {
            return false;
        }
        storm = 0;
        stormy = true;
        return true;
    }

    /** After every fish: whether a shoal comes now. There is never a second one before the first is gone. */
    boolean gathers(Journal journal, boolean flawless, RandomGenerator random) {
        if (!flawless || swarm > 0 || !journal.can(Skill.LAWICA) || random.nextInt(SHOAL) > 0) {
            return false;
        }
        swarm = SWARM;
        return true;
    }

    /**
     * Asked once for every cast: takes one fish out of the shoal, and it bites at once.
     *
     * @return the fish of the shoal with this one, or 0 when there is none
     */
    int swarm() {
        return swarm == 0 ? 0 : swarm--;
    }

    /** What the player reads when something special bites. */
    static String sign(Power power, Bite bite) {
        if (bite.skull().isPresent()) {
            return "<#ffd257><b>Coś z samego dna!</b> <white>To nie jest ryba";
        }
        if (bite.chest() > 0 && power != Power.MAGNES) {
            return "<#ffd257><b>Skarb z dna!</b> <white>Coś ciężkiego na haczyku";
        }
        if (bite.second().isPresent() && power != Power.DWA_HACZYKI) {
            return "<#ff7fa8><b>Dwie naraz!</b> <white>Na żyłce wiszą dwie ryby";
        }
        return switch (power) {
            case KONICZYNA -> "<#6beb6b><b>Czterolistna koniczyna!</b> <white>Coś rzadkiego";
            case GLEBIA -> "<#5fe0c8><b>Gniew głębin!</b> <white>Coś wyjątkowego";
            case BURZA -> "<#c9b6ff><b>Burza przyciągnęła coś wyjątkowego!";
            case TECZA -> "<rainbow><b>Tęcza!</b></rainbow> <white>Ryba z mutacją";
            case KORAL -> "<#ff7fa8><b>Koralowy blask!</b> <white>Ryba z mutacją";
            case DUCHY -> "<#7dffd9><b>Duch w wodzie!</b> <white>Widmowa ryba";
            case DWA_HACZYKI -> "<#ff7fa8><b>Dwa haczyki!</b> <white>Biorą dwie naraz";
            case MAGNES -> "<#ff5c5c><b>Magnes!</b> <white>Coś ciężkiego i metalowego";
            default -> "";
        };
    }
}
