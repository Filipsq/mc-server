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
            Cosmetic.SKRZYDLA_KRYSZTALOWE),
    ZORZA(
            "Kolekcja Zorzy",
            Cosmetic.BUTY_ZORZY,
            Cosmetic.REKAWICE_ZORZY,
            Cosmetic.PELERYNA_ZORZY_POLARNEJ,
            Cosmetic.SKRZYDLA_ZORZY),
    NIETOPERZ(
            "Kolekcja Nietoperza",
            Cosmetic.BUTY_OTCHLANI,
            Cosmetic.REKAWICE_OTCHLANI,
            Cosmetic.PELERYNA_NOCNEGO_NIETOPERZA,
            Cosmetic.SKRZYDLA_NIETOPERZA),
    NIEBIOSA(
            "Kolekcja Niebios",
            Cosmetic.BUTY_NIEBIOS,
            Cosmetic.REKAWICE_NIEBIOS,
            Cosmetic.PELERYNA_NIEBIOS,
            Cosmetic.SKRZYDLA_ANIOLA),
    SAKURA(
            "Kolekcja Sakury",
            Cosmetic.BUTY_SAKURY,
            Cosmetic.REKAWICE_SAKURY,
            Cosmetic.PELERYNA_SAKURY,
            Cosmetic.SKRZYDLA_MOTYLA),
    BURZA(
            "Kolekcja Burzy",
            Cosmetic.BUTY_CYBER,
            Cosmetic.REKAWICE_CYBER,
            Cosmetic.PELERYNA_BURZY,
            Cosmetic.SKRZYDLA_CYBER),
    GALAKTYKA(
            "Kolekcja Galaktyki",
            Cosmetic.BUTY_GALAKTYKI,
            Cosmetic.REKAWICE_GALAKTYKI,
            Cosmetic.PELERYNA_GALAKTYKI,
            Cosmetic.SKRZYDLA_GALAKTYKI),
    TECZA(
            "Kolekcja Tęczy",
            Cosmetic.BUTY_TECZOWE,
            Cosmetic.REKAWICE_TECZOWE,
            Cosmetic.PELERYNA_TECZY,
            Cosmetic.SKRZYDLA_TECZY),
    DRZEWO_ZYCIA(
            "Kolekcja Drzewa Życia",
            Cosmetic.BUTY_NATURY,
            Cosmetic.REKAWICE_NATURY,
            Cosmetic.PELERYNA_DRZEWA_ZYCIA,
            Cosmetic.SKRZYDLA_DRZEWA_ZYCIA);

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
     * collection less what the owned parts cost, never more than the missing parts bought one by one, and
     * never less than the dearest missing part alone (Fiq 20.12: the last part of a collection is never free).
     */
    long priceOfTheRest(Predicate<Cosmetic> owns) {
        List<Cosmetic> missing = missing(owns);
        long ownedWorth = parts.stream().filter(owns).mapToLong(Cosmetic::price).sum();
        long missingWorth = missing.stream().mapToLong(Cosmetic::price).sum();
        long dearestMissing = missing.stream().mapToLong(Cosmetic::price).max().orElse(0);
        return Math.min(missingWorth, Math.max(dearestMissing, PRICE - ownedWorth));
    }

    /**
     * What each missing part costs when the rest is bought at once, in the order of {@link #missing}: the
     * parts' own prices with the discount taken off the first ones, so together they make
     * {@link #priceOfTheRest}.
     */
    List<Long> shares(Predicate<Cosmetic> owns) {
        List<Cosmetic> missing = missing(owns);
        long discount = missing.stream().mapToLong(Cosmetic::price).sum() - priceOfTheRest(owns);
        List<Long> shares = new java.util.ArrayList<>();
        for (Cosmetic part : missing) {
            long off = Math.min(part.price(), discount);
            discount -= off;
            shares.add(part.price() - off);
        }
        return List.copyOf(shares);
    }
}
