package pl.mchosting.server.lowisko;

import java.util.Optional;

/**
 * What a fish is worth in shells: the price of its {@link Rarity} on its {@link Island}, times what its {@link Weight} and its
 * {@link Mutation} are worth. What the fight adds is in {@link Catch#pays}. Nothing else counts: the same fish always brings the
 * same, sold alone or with others.
 */
final class Prices {

    /** Shells for a fish of middling weight in the port, by rarity. */
    private static final int[] BASE = {9, 13, 19, 30, 50, 100, 350, 2_000, 10_000};

    private Prices() {}

    static int base(Rarity rarity) {
        return BASE[rarity.ordinal()];
    }

    /** The same on an island: what its rarity alone is worth there. */
    static long base(Island island, Rarity rarity) {
        return (long) base(rarity) * island.worth / 100;
    }

    /** What its weight is worth, in percent. */
    static int times(int share) {
        return (int) Math.round(Weight.worth(share));
    }

    /**
     * Counted only with numbers that the angler sees on the {@link FishCard}, so that everybody can count it again.
     *
     * @param share where the weight lies between the lightest (0) and the usual heaviest (1000) of its kind
     * @return the shells for the fish, rounded down, but never less than one
     */
    static long value(Island island, Rarity rarity, int share, Optional<Mutation> mutation) {
        long worth = base(island, rarity) * mutation.map(kind -> kind.worth).orElse(1);
        return Math.max(1, worth * times(share) / 100);
    }

    /** {@link Fish#share()} in parts of a thousand. */
    static int share(Fish fish) {
        return Math.clamp(Math.round(fish.share() * Weight.WHOLE), 0, Weight.MOST);
    }
}
