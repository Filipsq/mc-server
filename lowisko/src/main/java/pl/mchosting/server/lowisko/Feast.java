package pl.mchosting.server.lowisko;

import com.google.gson.JsonObject;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * What a float brings at an {@link Occasion}, and how much a player has caught there: a part of the {@link Journal}. The
 * fish are those of the waters around and three guests of the event, but all are paid like at the farthest island the
 * player knows. So it is worth coming back for everybody. {@code FeastTest} watches over how much.
 */
final class Feast {

    /** Every so many bites one is a guest. */
    static final int GUEST = 4;

    /** So many fish in one event bring a treasure map. */
    static final int MAP = 15;

    /** For how many fish a big fish and a chest count. */
    static final int GIANT = 4;

    static final int CHEST = 2;

    /** In the golden shoal a fish comes so many times faster, but never before {@link #SOONEST} ticks. */
    static final int SHOAL = 6;

    static final int SOONEST = 8;

    /** The longest wait in the light of a star, in ticks. */
    static final int STARLIGHT = 16;

    /** Every fish in the light of a star is at least epic, and one in so many is at least legendary. */
    static final int STARBORN = 3;

    /** One fish of the golden shoal in so many is golden. */
    static final int GOLDEN = 8;

    /** The shoal is so dense that at one bite in so many a second fish hangs on the line. */
    static final int DENSE = 3;

    /** Shells in a chest of the galleon with the prices of the port; luck makes all of them bigger. */
    static final long CHEST_LEAST = 150;

    static final long CHEST_MOST = 340;

    /** How much likelier heavy fish are around the whirlpool, and in the light of a star. */
    static final int HEFT = 100;

    static final int STARRY = 60;

    /** The big fish get dizzy in the whirlpool: whoever fights them there has so much more strength, see {@link Might}. */
    static final int DIZZY = 12;

    /**
     * Shells for a big fish of the whirlpool with the prices of the port, times its rounds and again times its rounds: a
     * strong one takes longer in every single round.
     */
    static final long PRIZE = 60;

    /** The big fish of the islands, from the easiest to the hardest. */
    private static final List<Giant> GIANTS = List.of(Giant.values()).stream()
            .filter(giant -> giant.island != null)
            .toList();

    /** The event the player was at last; the count is only good for this one. */
    private long number = -1;

    private int points;

    /** Bites since the last guest. */
    private int waited;

    /** What the player has caught at an event so far, counted in fish. */
    int points(Almanac.Entry entry) {
        return entry.number() == number ? points : 0;
    }

    /**
     * Something was caught at an event.
     *
     * @param worth for how many fish it counts
     * @return true once in every event: now the player has earned the map
     */
    boolean count(Almanac.Entry entry, int worth) {
        int before = points(entry);
        number = entry.number();
        points = before + worth;
        return before < MAP && points >= MAP;
    }

    /** Ticks until the bite at an event, from those it would take anywhere else. */
    static int wait(Occasion occasion, boolean lit, int ticks) {
        return switch (occasion) {
            case LAWICA -> Math.min(ticks, Math.max(SOONEST, ticks / SHOAL));
            case GWIAZDY -> lit ? Math.min(ticks, STARLIGHT) : ticks;
            case GALEON, WIR -> ticks;
        };
    }

    /**
     * The next bite at an event.
     *
     * @param lit the float lies in the light of a star, see {@link Stars}
     * @param waters whose fish swim there, see {@link Voyage#waters}
     * @param grounds never near an island: an event brings the fish of the open sea with it
     */
    static Knack.Bite bite(
            Occasion occasion,
            boolean lit,
            Island waters,
            Grounds grounds,
            Journal journal,
            Knack knack,
            RandomGenerator random) {
        Feast feast = journal.feast;
        feast.waited++;
        Island market = journal.farthest();
        boolean starlit = occasion == Occasion.GWIAZDY && lit;
        Rarity least = !starlit ? Rarity.ZWYKLA : random.nextInt(STARBORN) == 0 ? Rarity.LEGENDARNA : Rarity.EPICKA;
        Grounds here = grounds.heavier(occasion == Occasion.WIR ? HEFT : starlit ? STARRY : 0);
        int luck = journal.luck() + here.luck();
        Knack.Bite bite = knack.bite(waters, market, least, here, journal, random);
        if (bite.skull().isPresent()) {
            // Neither the guest nor the chest is lost: they come with the next bite.
            feast.waited--;
            return bite;
        }
        Fish fish = bite.fish();
        // From a mythic one on a fish is better than every guest: the guest waits for the next bite.
        if (feast.waited >= GUEST && fish.species().rarity.compareTo(Rarity.MITYCZNA) < 0) {
            feast.waited = 0;
            Fish guest = Knack.pull(
                    guest(occasion, fish.species().rarity, luck, random),
                    fish.mutation(),
                    journal.rod.power,
                    Knack.heft(here, journal),
                    random);
            fish = journal.klaser.helps(guest, journal.album, random);
        }
        if (occasion == Occasion.LAWICA
                && random.nextInt(GOLDEN) == 0
                && fish.mutation().filter(Mutation.WIDMOWA::equals).isEmpty()) {
            fish = new Fish(fish.species(), fish.kilograms(), Optional.of(Mutation.ZLOTA));
        }
        // In the middle between two guests.
        long chest = occasion == Occasion.GALEON && feast.waited == GUEST / 2
                ? random.nextLong(CHEST_LEAST, CHEST_MOST + 1) * market.worth * (100 + journal.luck()) / 10_000
                : bite.chest();
        Optional<Fish> second = bite.second();
        if (occasion == Occasion.LAWICA && second.isEmpty() && random.nextInt(DENSE) == 0) {
            second = Optional.of(knack.bite(waters, grounds, journal, random).fish());
        }
        return new Knack.Bite(fish, second, chest, bite.skull(), bite.sign() || chest > 0, market);
    }

    /** One of the three guests, never a worse one than the fish whose place it takes. Luck calls the two rarer ones. */
    private static Species guest(Occasion occasion, Rarity least, int luck, RandomGenerator random) {
        List<Species> guests = Species.of(occasion).stream()
                .filter(guest -> guest.rarity.compareTo(least) >= 0)
                .toList();
        int left = random.nextInt(
                guests.stream().mapToInt(guest -> weight(guest, luck)).sum());
        for (Species guest : guests) {
            left -= weight(guest, luck);
            if (left < 0) {
                return guest;
            }
        }
        throw new IllegalStateException("no guest");
    }

    private static int weight(Species guest, int luck) {
        return guest.rarity.chance * (guest.rarity == Rarity.RZADKA ? 100 : 100 + luck);
    }

    /**
     * Three kinds of big fish that swim around the whirlpool: an easy one for the player who has seen least of the sea, a
     * hard one for the one who has seen most, and one between them.
     *
     * @param farthest the farthest island of every player there
     */
    static List<Giant> around(Collection<Island> farthest) {
        int low = farthest.stream()
                .min(Comparator.naturalOrder())
                .orElse(Island.PORT)
                .ordinal();
        int high = farthest.stream()
                .max(Comparator.naturalOrder())
                .orElse(Island.PORT)
                .ordinal();
        int easy = Math.clamp(2L * low - 1, 0, GIANTS.size() - 3);
        int hard = Math.clamp(2L * high + 1, easy + 2, GIANTS.size() - 1);
        return List.of(GIANTS.get(easy), GIANTS.get((easy + hard) / 2), GIANTS.get(hard));
    }

    /**
     * Shells for a big fish of the whirlpool: like everything there with the prices of the farthest island of the player.
     * The first picture of a fish from waters they know brings what it brings everywhere.
     */
    static long pays(Giant giant, Journal journal) {
        long prize = PRIZE * giant.rounds * giant.rounds * journal.farthest().worth / 100;
        return Voyage.knows(journal, giant.island) ? Math.max(prize, giant.pays(journal)) : prize;
    }

    JsonObject write() {
        JsonObject out = new JsonObject();
        if (number >= 0) {
            out.addProperty("number", number);
            out.addProperty("points", points);
            out.addProperty("waited", waited);
        }
        return out;
    }

    /** Never throws; what cannot be read is counted in {@code in} and left out. */
    void read(Journal.Parts in) {
        number = in.whole("number", 0, Long.MAX_VALUE, -1);
        points = (int) in.whole("points", 0, Integer.MAX_VALUE, 0);
        waited = (int) in.whole("waited", 0, Integer.MAX_VALUE, 0);
    }
}
