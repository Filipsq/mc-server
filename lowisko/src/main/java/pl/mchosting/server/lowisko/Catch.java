package pl.mchosting.server.lowisko;

import java.util.Optional;

/**
 * A caught fish the player has with them. It is saved with everything its price needs, so it keeps its worth even if its
 * species is renamed or taken out of the game later.
 *
 * @param species {@link Species#id()}
 * @param share where the weight lies between the lightest (0) and the heaviest (1000) of its kind
 * @param first the first fish of its species the player caught
 * @param best the heaviest fish of its species the player caught so far
 * @param star the player wants to keep it: "sell all" leaves it, and it is the last one to go when there is no room
 * @param ordered it waits for a dish in the {@link Tavern}: "sell all" leaves it, too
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
        boolean ordered) {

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
        this(species, island, rarity, grams, share, mutation, first, best, precious(rarity, mutation), false);
    }

    static boolean precious(Rarity rarity, Optional<Mutation> mutation) {
        return mutation.isPresent() || rarity.compareTo(Rarity.LEGENDARNA) >= 0;
    }

    long value() {
        return Prices.value(island, rarity, share, mutation);
    }

    /** One of the very big ones, for which the fisherman pays more. */
    boolean big() {
        return share >= Prices.BIG;
    }

    /** The same fish with a star or without; what has a star is not for the cook. */
    Catch star(boolean kept) {
        return new Catch(species, island, rarity, grams, share, mutation, first, best, kept, !kept && ordered);
    }

    /** The same fish, kept for the cook of the tavern or not. */
    Catch ordered(boolean waits) {
        return new Catch(species, island, rarity, grams, share, mutation, first, best, star, waits);
    }

    /** "Sell all" leaves it on board. */
    boolean stays() {
        return star || ordered;
    }

    /** The same fish after a heavier one of its kind was caught. */
    Catch beaten() {
        return new Catch(species, island, rarity, grams, share, mutation, first, false, star, ordered);
    }
}
