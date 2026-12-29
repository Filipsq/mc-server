package pl.mchosting.server.lowisko;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/**
 * The animals of a player: how many of every kind, for those who swap them with others, and in which order they want them on
 * their boat. A part of the {@link Journal}.
 */
final class Companions {

    /** Nobody has more of a kind than this. */
    static final int MOST = 99;

    /** One in so many bites is the fish an animal waits for, if it is one of the common ones, or a rare one. */
    static final int HELP = 6;

    static final int HARD_HELP = 12;

    private final Map<Animal, Integer> counted = new EnumMap<>(Animal.class);

    /** In the order in which the player wants them on the boat. */
    final Choice<Animal> order = new Choice<>();

    /** Seconds on the open sea since the last animal of the sea, see {@link Stray#comes}. */
    int since;

    /**
     * The fish that animals wait for right now, see {@link Stray}. Not saved, like the two below: they do not wait for somebody
     * who is not here.
     */
    private final List<Species> wanted = new ArrayList<>();

    /** Fish that have a star only because an animal waits for them. */
    private final List<Catch> kept = new ArrayList<>();

    /** One that is on its way to the boat and not there yet; null most of the time. */
    Animal coming;

    int count(Animal animal) {
        return counted.getOrDefault(animal, 0);
    }

    boolean has(Animal animal) {
        return count(animal) > 0;
    }

    int kinds() {
        return counted.size();
    }

    /** Whether there is room for one more of a kind. */
    boolean room(Animal animal) {
        return count(animal) < MOST;
    }

    /** One more. A new kind is aboard at once if there is room. */
    void add(Animal animal) {
        counted.merge(animal, 1, (before, one) -> Math.min(MOST, before + one));
        order.add(animal);
    }

    /**
     * One less, because somebody else gets it.
     *
     * @return false if the player has none
     */
    boolean take(Animal animal) {
        if (!has(animal)) {
            return false;
        }
        if (count(animal) == 1) {
            counted.remove(animal);
            order.remove(animal);
        } else {
            counted.merge(animal, -1, Integer::sum);
        }
        return true;
    }

    /** The same animals without some and with others. */
    Companions after(List<Animal> gone, List<Animal> come) {
        Companions after = new Companions();
        after.counted.putAll(counted);
        after.order.restore(order.all(), counted.keySet());
        gone.forEach(after::take);
        come.forEach(after::add);
        return after;
    }

    /** Who sails along on this boat. */
    List<Animal> aboard(Boat boat) {
        return order.first(Mount.animals(boat).size());
    }

    /** Those of them who can be seen there already. */
    List<Animal> seen(Boat boat) {
        return aboard(boat).stream().filter(animal -> animal != coming).toList();
    }

    // ---------------------------------------------------------------- the fish that others wait for

    /** An animal has asked for a fish. If it is on board already, it is kept for it. */
    void want(List<Catch> net, Species wish) {
        boolean more = lacks(net, wish);
        wanted.add(wish);
        if (!more) {
            net.stream()
                    .filter(fish -> fish.species().equals(wish.id()) && !fish.star())
                    .min(Comparator.comparingLong(Catch::value))
                    .ifPresent(fish -> net.set(net.indexOf(fish), keep(fish)));
        }
    }

    /** Whether an animal waits for a fish that is not on board. */
    boolean lacks(List<Catch> net, Species kind) {
        long wishes = wanted.stream().filter(kind::equals).count();
        return wishes
                > net.stream()
                        .filter(fish -> fish.species().equals(kind.id()) && gives(fish))
                        .count();
    }

    /** Whether an animal may have a fish: none with a star, unless it has the star only because an animal waits for it. */
    boolean gives(Catch fish) {
        // It may have been the best of its kind when it was put aside.
        return !fish.star() || kept.stream().anyMatch(one -> one.beaten().equals(fish.beaten()));
    }

    /** A fish for an animal gets a star: neither the fisherman nor the cook may have it. */
    Catch keep(Catch fish) {
        Catch star = fish.star(true);
        if (!fish.star()) {
            kept.add(star);
        }
        return star;
    }

    /** The animal has eaten or it has gone: other fish of the kind are fish like all others again. */
    void forget(List<Catch> net, Species wish) {
        wanted.remove(wish);
        kept.removeIf(fish -> {
            boolean free = fish.species().equals(wish.id()) && !wanted.contains(wish);
            int place = free ? net.indexOf(fish) : -1;
            if (place >= 0) {
                net.set(place, fish.star(false));
            }
            return free;
        });
    }

    /**
     * The fish an animal waits for bites more often than others, or nobody would ever be back in time. A really good fish is
     * never taken away for it.
     *
     * @param small near an island, where only the common ones come to the shore
     */
    Fish lures(List<Catch> net, Island waters, boolean small, Fish fish, RandomGenerator random) {
        for (Species wish : wanted) {
            boolean hard = wish.rarity.compareTo(Rarity.RZADKA) >= 0;
            if (wish.island == waters
                    && !(hard && small)
                    && fish.species().rarity.compareTo(Rarity.EPICKA) < 0
                    && lacks(net, wish)
                    && random.nextInt(hard ? HARD_HELP : HELP) == 0) {
                return Fish.of(wish, fish.mutation(), fish.share());
            }
        }
        return fish;
    }

    /** What those aboard give. */
    int value(Stat stat, Boat boat) {
        int sum = 0;
        for (Animal animal : aboard(boat)) {
            sum += animal.gives(stat);
        }
        return sum;
    }

    JsonObject write() {
        JsonObject out = new JsonObject();
        JsonObject kinds = new JsonObject();
        counted.forEach((animal, count) -> kinds.addProperty(animal.id(), count));
        out.add("kinds", kinds);
        out.add("order", order.write());
        out.addProperty("since", since);
        return out;
    }

    /** Never throws; what cannot be read is counted in {@code in} and left out. */
    static Companions read(Journal.Parts in) {
        Companions companions = new Companions();
        Journal.Parts kinds = new Journal.Parts(in.object("kinds"));
        for (Animal animal : Animal.values()) {
            int count = (int) kinds.whole(animal.id(), 0, MOST, 0);
            if (count > 0) {
                companions.counted.put(animal, count);
            }
        }
        in.repaired += kinds.repaired;
        companions.order.restore(in.all("order", Animal.class), companions.counted.keySet());
        companions.since = (int) in.whole("since", 0, Integer.MAX_VALUE, 0);
        return companions;
    }
}
