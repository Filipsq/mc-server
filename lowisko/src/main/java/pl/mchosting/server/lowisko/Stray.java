package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.random.RandomGenerator;

/**
 * An animal that waits somewhere for a fish: which one it wants from whom, and for how long. One of an island goes along with
 * everybody who brings theirs in time. One of the sea goes with a single player, and it waits for those who have found it. Only
 * the rules are here, so that they can be tested; {@link Strays} shows the animals. All times are in seconds.
 */
final class Stray {

    /** How long it waits for the fish, from the moment a player has seen which one it wants. */
    static final int WAITS = 10 * 60;

    static final int WAITS_AT_SEA = 15 * 60;

    /** How long it waits for somebody to come at all. */
    static final int ALONE = 10 * 60;

    /** After that it goes, however many players have found it. */
    static final int MOST = 30 * 60;

    /** It wants no fish from waters that are farther than this, there and back with the boat of the player. */
    private static final int TRIP = 4 * 60;

    /** Blocks around the shore on top of the straight way. */
    private static final int SHORE = 30;

    /**
     * How often an animal of the sea comes, counted only while a player is out on the open sea: never so soon after the last one,
     * then once in {@link #RARE} on average, and after {@link #SURE} for certain.
     */
    static final int REST = 30 * 60;

    static final int RARE = 3 * 60 * 60;

    static final int SURE = 6 * 60 * 60;

    /** How far ahead of a boat it comes into sight, in blocks. */
    private static final int NEAREST = 90;

    private static final int FARTHEST = 130;

    /** A place on the water. */
    record Place(int x, int z) {}

    /**
     * It has eaten.
     *
     * @param fish what the player gave for it
     * @param first the player had none of its kind before
     * @param aboard there is room for it on the boat
     */
    record Meal(Catch fish, boolean first, boolean aboard) {}

    final Animal animal;

    /** Where its paws are; for one of the sea the water below it. */
    final double x;

    final double y;
    final double z;

    /** Friends who know the same waters are asked for the same fish: all of it follows from this number. */
    private final long seed;

    private final int born;
    private int ends;
    private final Map<UUID, Species> wishes = new HashMap<>();
    private final Set<UUID> fed = new HashSet<>();

    Stray(Animal animal, double x, double y, double z, int now, long seed) {
        this.animal = animal;
        this.x = x;
        this.y = y;
        this.z = z;
        this.seed = seed;
        this.born = now;
        this.ends = now + ALONE;
    }

    /** Whether it would take a fish from this player. */
    boolean waits(UUID player) {
        return !fed.contains(player) && (!animal.rare() || wishes.isEmpty() || wishes.containsKey(player));
    }

    /** What it wants from a player who has asked. */
    Optional<Species> wish(UUID player) {
        return Optional.ofNullable(wishes.get(player));
    }

    /** Somebody knows what it wants. */
    boolean found() {
        return !wishes.isEmpty() || !fed.isEmpty();
    }

    /** Everybody who has asked and has not fed it yet. */
    Set<UUID> askers() {
        return Set.copyOf(wishes.keySet());
    }

    boolean fed(UUID player) {
        return fed.contains(player);
    }

    /** A player sees what it wants, and from now on it waits. One of the sea wants the same from everybody who has found it. */
    Species ask(UUID player, Journal journal, int now) {
        Species wish = wishes.get(player);
        if (wish != null) {
            return wish;
        }
        wish = animal.rare() && !wishes.isEmpty() ? wishes.values().iterator().next() : choose(journal);
        wishes.put(player, wish);
        ends = Math.max(ends, Math.min(born + MOST, now + (animal.rare() ? WAITS_AT_SEA : WAITS)));
        journal.companions.want(journal.net, wish);
        return wish;
    }

    /** One of the fish this player can bring in time. */
    private Species choose(Journal journal) {
        RandomGenerator random = new SplittableRandom(seed);
        Island here = Sea.zone(x, z);
        List<Island> waters = Arrays.stream(Island.values())
                .filter(island -> Voyage.knows(journal, island)
                        && (island == here || journal.boat.sails(island.water) && trip(journal, here, island) <= TRIP))
                .toList();
        Island from = waters.isEmpty() ? Island.PORT : waters.get(random.nextInt(waters.size()));
        Rarity rarity = animal.rare() ? Rarity.RZADKA : random.nextBoolean() ? Rarity.ZWYKLA : Rarity.NIEZWYKLA;
        List<Species> all = Species.of(from, rarity);
        // For the big prize one has to sail; with a kitten one may be lucky.
        List<Species> missing = all.stream()
                .filter(kind -> !animal.rare()
                        || journal.net.stream().noneMatch(fish -> fish.species().equals(kind.id())))
                .toList();
        List<Species> fish = missing.isEmpty() ? all : missing;
        return fish.get(random.nextInt(fish.size()));
    }

    /** Seconds this player needs to the waters of an island and back. Waters end in the middle between two islands. */
    private double trip(Journal journal, Island here, Island there) {
        double near = here.away(x, z);
        double far = there.away(x, z);
        double blocks = (far * far - near * near) / (2 * here.away(there.x, there.z));
        return 2 * (blocks + SHORE) / (journal.boat.speed * journal.speed(journal.boat) / 100);
    }

    /** The fish on board that it would get from this player: the one they miss least, and none with a star of theirs. */
    Optional<Catch> fish(UUID player, Journal journal) {
        return wish(player)
                .flatMap(wish -> journal.net.stream()
                        .filter(fish -> fish.species().equals(wish.id()) && journal.companions.gives(fish))
                        .min(Comparator.comparingLong(Catch::value)));
    }

    /** Whether all they have of its fish are some that they want to keep. */
    boolean precious(UUID player, Journal journal) {
        return fish(player, journal).isEmpty()
                && wish(player)
                        .filter(wish -> journal.net.stream()
                                .anyMatch(fish -> fish.species().equals(wish.id())))
                        .isPresent();
    }

    /** The player gives it the fish, and it belongs to them; empty if they do not have it or have too many of its kind. */
    Optional<Meal> feed(UUID player, Journal journal) {
        if (!waits(player) || !journal.companions.room(animal)) {
            return Optional.empty();
        }
        return fish(player, journal).map(fish -> {
            journal.net.remove(fish);
            boolean first = !journal.companions.has(animal);
            journal.companions.add(animal);
            forget(player, journal);
            fed.add(player);
            return new Meal(fish, first, journal.companions.aboard(journal.boat).contains(animal));
        });
    }

    /** It does not wait for this player any more. If nobody is left who has found it, anybody may find an animal of the sea. */
    void forget(UUID player, Journal journal) {
        Species wish = wishes.remove(player);
        if (wish != null) {
            journal.companions.forget(journal.net, wish);
        }
    }

    /** How long it still waits. */
    int left(int now) {
        return Math.max(0, ends - now);
    }

    /** Whether it is over: it has no more patience, or it is one of the sea and has gone with somebody. */
    boolean over(int now) {
        return now >= ends || animal.rare() && !fed.isEmpty();
    }

    // ---------------------------------------------------------------- how one of the sea comes

    /** Asked in every second that a player is on the open sea; {@code since} counts them since the last one. */
    static boolean comes(int since, RandomGenerator random) {
        return since >= SURE || since >= REST && random.nextInt(RARE) == 0;
    }

    /**
     * Free water in front of a boat; nothing if there is none, for example close to an island.
     *
     * @param yaw where the boat sails
     */
    static Optional<Place> ahead(double x, double z, double yaw, Boat boat, RandomGenerator random) {
        for (int attempt = 0; attempt < 80; attempt++) {
            double way = Math.toRadians(yaw + (random.nextDouble() * 2 - 1) * (35 + 2 * attempt));
            double away = NEAREST + random.nextDouble() * (FARTHEST - NEAREST);
            int atX = (int) Math.round(x - Math.sin(way) * away);
            int atZ = (int) Math.round(z + Math.cos(way) * away);
            Island zone = Sea.zone(atX, atZ);
            if (boat.sails(zone.water) && Flock.free(zone, atX, atZ)) {
                return Optional.of(new Place(atX, atZ));
            }
        }
        return Optional.empty();
    }
}
