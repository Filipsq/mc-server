package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Optional;

/**
 * What a player fishes for: the next rod and the next boat, and whether there is enough for them. Whoever is out on the sea
 * wants to know if it is time to go back.
 */
final class Goals {

    /** How far away something is. */
    enum Reach {
        /** The shells are there. */
        NOW,
        /** They are there as soon as the fish on board are sold. */
        WITH_FISH,
        LATER
    }

    private Goals() {}

    /** The first rod for sale that is above the best one the player has; empty when the shops have nothing better. */
    static Optional<Rod> rod(Journal journal) {
        Rod best = journal.rods.stream().max(Comparator.naturalOrder()).orElse(Rod.PATYK);
        return Arrays.stream(Rod.values())
                .filter(rod -> rod.price > 0 && rod.compareTo(best) > 0)
                .findFirst();
    }

    /** The cheapest boat for sale that is dearer than every one the player has. */
    static Optional<Boat> boat(Journal journal) {
        long most = journal.boats.stream().mapToLong(boat -> boat.price).max().orElse(0);
        return Arrays.stream(Boat.values())
                .filter(boat -> boat.price > most && !journal.boats.contains(boat))
                .min(Comparator.comparingLong(boat -> boat.price));
    }

    /** The first rod the player does not have that nobody sells. */
    static Optional<Rod> given(Journal journal) {
        return Arrays.stream(Rod.values())
                .filter(rod -> RodShelf.given(rod) && !journal.rods.contains(rod))
                .findFirst();
    }

    /** The first deed that still brings a boat nobody sells. */
    static Optional<Deed> deed(Journal journal) {
        return Arrays.stream(Deed.values())
                .filter(deed -> !journal.boats.contains(deed.boat))
                .findFirst();
    }

    static Reach reach(Journal journal, long price) {
        long shells = journal.purse.shells();
        return shells >= price ? Reach.NOW : shells + Shop.worth(journal) >= price ? Reach.WITH_FISH : Reach.LATER;
    }

    /** Shells that are still missing when the fish on board are sold; 0 if there is enough. */
    static long missing(Journal journal, long price) {
        return Math.max(0, price - journal.purse.shells() - Shop.worth(journal));
    }
}
