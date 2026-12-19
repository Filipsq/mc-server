package pl.mchosting.server.kosmetyki;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * The premium collections: boots, gloves, a cape and wings of one theme. A player who has all four has
 * completed the collection; the whole collection costs less than its parts.
 */
enum Collection {
    FENIKS(
            "Kolekcja Feniksa",
            Cosmetic.BUTY_OGNISTE,
            Cosmetic.REKAWICE_OGNISTE,
            Cosmetic.PELERYNA_FENIKSA,
            Cosmetic.SKRZYDLA_FENIKSA),
    LODOWIEC(
            "Kolekcja Lodowca",
            Cosmetic.BUTY_LODOWE,
            Cosmetic.REKAWICE_LODOWE,
            Cosmetic.PELERYNA_LODOWEGO_STRAZNIKA,
            Cosmetic.SKRZYDLA_KRYSZTALOWE);

    /** Mcoins for a whole collection bought at once. */
    static final long PRICE = 899;

    private final String title;
    private final List<Cosmetic> parts;

    Collection(String title, Cosmetic boots, Cosmetic gloves, Cosmetic cape, Cosmetic wings) {
        this.title = title;
        this.parts = List.of(boots, gloves, cape, wings);
    }

    String title() {
        return title;
    }

    /** Boots, gloves, cape, wings. */
    List<Cosmetic> parts() {
        return parts;
    }

    static Optional<Collection> of(Cosmetic cosmetic) {
        return Arrays.stream(values())
                .filter(collection -> collection.parts.contains(cosmetic))
                .findFirst();
    }

    /** How many of the four parts the player has. */
    int owned(Predicate<Cosmetic> owns) {
        return (int) parts.stream().filter(owns).count();
    }

    List<Cosmetic> missing(Predicate<Cosmetic> owns) {
        return parts.stream().filter(owns.negate()).toList();
    }

    /**
     * What the rest of the collection costs a player who already has some of it: the price of the whole
     * collection less what the owned parts cost, and never more than the missing parts bought one by one.
     */
    long priceOfTheRest(Predicate<Cosmetic> owns) {
        long ownedWorth = parts.stream().filter(owns).mapToLong(Cosmetic::price).sum();
        long missingWorth = missing(owns).stream().mapToLong(Cosmetic::price).sum();
        return Math.max(0, Math.min(missingWorth, PRICE - ownedWorth));
    }
}
