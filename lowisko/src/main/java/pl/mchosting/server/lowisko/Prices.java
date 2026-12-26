package pl.mchosting.server.lowisko;

import java.util.Optional;

/**
 * What a fish is worth in shells. The price depends on the rarity, on the island, on how heavy the fish is for its
 * kind and on its mutation, and on nothing else: the same fish is always worth the same, sold alone or with others.
 */
final class Prices {

    /** Shells for a fish in the port, by rarity; the lightest of a kind brings half of it, the heaviest twice. */
    private static final int[] BASE = {10, 18, 40, 100, 220, 900};

    /** Percent of the price for the lightest fish of a kind. */
    static final int LIGHTEST = 50;

    /** Percent of the price for the heaviest fish of a kind. */
    static final int HEAVIEST = 200;

    private Prices() {}

    static int base(Rarity rarity) {
        return BASE[rarity.ordinal()];
    }

    /**
     * @param share where the weight lies between the lightest (0) and the heaviest (1000) of its kind
     * @return the shells for the fish, rounded down, but never less than one
     */
    static long value(Island island, Rarity rarity, int share, Optional<Mutation> mutation) {
        long weight = LIGHTEST * 1000L + (HEAVIEST - LIGHTEST) * (long) Math.clamp(share, 0, 1000);
        long times = mutation.map(kind -> kind.worth).orElse(1);
        return Math.max(1, base(rarity) * island.worth * weight * times / 10_000_000);
    }

    /** {@link Fish#share()} in parts of a thousand. */
    static int share(Fish fish) {
        return Math.clamp(Math.round(fish.share() * 1000), 0, 1000);
    }
}
