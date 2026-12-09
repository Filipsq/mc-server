package pl.mchosting.server.lowy;

import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * One kind of crate from the crate file: its name, the mcoin price of its key and rewards with
 * weights. A crate opens with one key. The chance of a reward is its weight divided by the sum of
 * all weights in the crate.
 *
 * @param id key in the crate file, also used in saves ("drewniana")
 * @param displayName name for menus, as MiniMessage
 * @param icon Minecraft item name for the menu ("CHEST")
 * @param keyPrice mcoins for one key
 * @param keyDropOdds a catch gives a free key with chance 1 in this; 0 = never
 * @param rewards rewards with weights, at least one
 */
record Crate(String id, String displayName, String icon, long keyPrice, long keyDropOdds, List<Entry> rewards) {

    /** A reward and its weight (bigger = more often). */
    record Entry(CrateReward reward, long weight) {

        Entry {
            Objects.requireNonNull(reward, "reward");
            if (weight <= 0) {
                throw new IllegalArgumentException("Weight must be positive");
            }
        }
    }

    Crate {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(icon, "icon");
        if (keyPrice < 0 || keyDropOdds < 0) {
            throw new IllegalArgumentException("Price and odds must not be negative");
        }
        rewards = List.copyOf(rewards);
        if (rewards.isEmpty()) {
            throw new IllegalArgumentException("Crate " + id + " has no rewards");
        }
        long total = 0;
        for (Entry entry : rewards) {
            // Throws when the weights together do not fit in a long.
            total = Math.addExact(total, entry.weight());
        }
    }

    long totalWeight() {
        long total = 0;
        for (Entry entry : rewards) {
            total += entry.weight();
        }
        return total;
    }

    /** Chance of this entry, from 0 to 1. */
    double chance(Entry entry) {
        return (double) entry.weight() / totalWeight();
    }

    /** Whether a catch drops a free key to this crate. */
    boolean dropsKey(RandomGenerator random) {
        return keyDropOdds > 0 && random.nextLong(keyDropOdds) == 0;
    }

    /** Draws one reward by weight. */
    Entry roll(RandomGenerator random) {
        long ticket = random.nextLong(totalWeight());
        for (Entry entry : rewards) {
            ticket -= entry.weight();
            if (ticket < 0) {
                return entry;
            }
        }
        return rewards.getLast();
    }
}
