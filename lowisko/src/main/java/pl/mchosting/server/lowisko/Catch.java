package pl.mchosting.server.lowisko;

import java.util.Optional;

/**
 * A caught fish the player has with them. It is saved with everything its price needs, so it keeps its worth even if its
 * species is renamed or taken out of the game later.
 *
 * @param species {@link Species#id()}
 * @param share where the weight lies between the lightest (0) and the usual heaviest (1000) of its kind; {@link Weight} knows
 *     heavier ones
 * @param first the first fish of its species the player caught
 * @param best the heaviest fish of its species the player caught so far
 * @param star the player wants to keep it: "sell all" leaves it, and it is the last one to go when there is no room
 * @param ordered it waits for a dish in the {@link Tavern}: "sell all" leaves it, too
 * @param pays percent of the price: more than 100 after a good fight, see {@link Tussle#LADDER}, and less for a stolen one, see
 *     {@link Theft#HALF}
 */
record Catch(
        String species,
        Island island,
        Rarity rarity,
        int grams,
        int share,
        Optional<Mutation> mutation,
        boolean first,
        boolean best,
        boolean star,
        boolean ordered,
        int pays) {

    /** The price of a fish that was only pulled out, in percent. */
    static final int PLAIN = 100;

    /** A fish as it comes out of the water: the rarest ones and mutations have a star from the beginning. */
    Catch(
            String species,
            Island island,
            Rarity rarity,
            int grams,
            int share,
            Optional<Mutation> mutation,
            boolean first,
            boolean best) {
        this(species, island, rarity, grams, share, mutation, first, best, precious(rarity, mutation), false, PLAIN);
    }

    static boolean precious(Rarity rarity, Optional<Mutation> mutation) {
        return mutation.isPresent() || rarity.compareTo(Rarity.LEGENDARNA) >= 0;
    }

    long value() {
        return Math.max(1, Prices.value(island, rarity, share, mutation) * pays / PLAIN);
    }

    /** What it looks like; nothing if its kind is not in the game any more. */
    Optional<Fish> seen() {
        return Species.of(species).map(kind -> Fish.of(kind, mutation, share / (double) Weight.WHOLE));
    }

    /** The class of its weight. */
    Weight weight() {
        return Weight.of(share);
    }

    /** The same fish with a star or without; what has a star is not for the cook. */
    Catch star(boolean kept) {
        return new Catch(species, island, rarity, grams, share, mutation, first, best, kept, !kept && ordered, pays);
    }

    /** The same fish, kept for the cook of the tavern or not. */
    Catch ordered(boolean waits) {
        return new Catch(species, island, rarity, grams, share, mutation, first, best, star, waits, pays);
    }

    /** The same fish for another price: it is worth more after a good fight. */
    Catch paid(int percent) {
        return new Catch(species, island, rarity, grams, share, mutation, first, best, star, ordered, percent);
    }

    /** Whether it is the same fish, though it may be kept for something else by now. */
    boolean same(Catch other) {
        return star(false).ordered(false).equals(other.star(false).ordered(false));
    }

    /** The same fish for somebody who has not caught it: no first one and no record, and nobody waits for it yet. */
    Catch given() {
        return new Catch(
                species, island, rarity, grams, share, mutation, false, false, precious(rarity, mutation), false, pays);
    }

    /** "Sell all" leaves it on board. */
    boolean stays() {
        return star || ordered;
    }

    /** The same fish after a heavier one of its kind was caught. */
    Catch beaten() {
        return new Catch(species, island, rarity, grams, share, mutation, first, false, star, ordered, pays);
    }
}
