package pl.mchosting.server.lowisko;

import java.util.Optional;

/**
 * A caught fish in the keepnet. It is saved with everything its price needs, so it keeps its worth even if its
 * species is renamed or taken out of the game later.
 *
 * @param species {@link Species#id()}
 * @param share where the weight lies between the lightest (0) and the heaviest (1000) of its kind
 * @param first the first fish of its species the player caught
 * @param best the heaviest fish of its species the player caught so far
 */
record Catch(
        String species,
        Island island,
        Rarity rarity,
        int grams,
        int share,
        Optional<Mutation> mutation,
        boolean first,
        boolean best) {

    long value() {
        return Prices.value(island, rarity, share, mutation);
    }

    /** A fish "sell all" leaves in the net: a first catch, a record or a mutation is only sold one by one. */
    boolean kept() {
        return first || best || mutation.isPresent();
    }
}
