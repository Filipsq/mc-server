package pl.mchosting.server.kosmetyki;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * The premium collections: a helmet, armour, gloves, boots, a cape and wings of one theme. A player who has
 * all six has completed the collection; the whole collection costs less than its parts. The last one is not for
 * sale: it is what the owner of the server wears.
 */
enum Collection {
    FENIKS(
            "Kolekcja Feniksa",
            Cosmetic.GLOWA_HELM_FENIKSA,
            Cosmetic.ZBROJA_FENIKSA,
            Cosmetic.REKAWICE_OGNISTE,
            Cosmetic.BUTY_OGNISTE,
            Cosmetic.PELERYNA_FENIKSA,
            Cosmetic.SKRZYDLA_FENIKSA),
    LODOWIEC(
            "Kolekcja Lodowca",
            Cosmetic.GLOWA_HELM_LODOWCA,
            Cosmetic.ZBROJA_LODOWCA,
            Cosmetic.REKAWICE_LODOWE,
            Cosmetic.BUTY_LODOWE,
            Cosmetic.PELERYNA_LODOWEGO_STRAZNIKA,
            Cosmetic.SKRZYDLA_KRYSZTALOWE),
    ZORZA(
            "Kolekcja Zorzy",
            Cosmetic.GLOWA_HELM_ZORZY,
            Cosmetic.ZBROJA_ZORZY,
            Cosmetic.REKAWICE_ZORZY,
            Cosmetic.BUTY_ZORZY,
            Cosmetic.PELERYNA_ZORZY_POLARNEJ,
            Cosmetic.SKRZYDLA_ZORZY),
    NIETOPERZ(
            "Kolekcja Nietoperza",
            Cosmetic.GLOWA_HELM_NIETOPERZA,
            Cosmetic.ZBROJA_NIETOPERZA,
            Cosmetic.REKAWICE_OTCHLANI,
            Cosmetic.BUTY_OTCHLANI,
            Cosmetic.PELERYNA_NOCNEGO_NIETOPERZA,
            Cosmetic.SKRZYDLA_NIETOPERZA),
    NIEBIOSA(
            "Kolekcja Niebios",
            Cosmetic.GLOWA_HELM_NIEBIOS,
            Cosmetic.ZBROJA_NIEBIOS,
            Cosmetic.REKAWICE_NIEBIOS,
            Cosmetic.BUTY_NIEBIOS,
            Cosmetic.PELERYNA_NIEBIOS,
            Cosmetic.SKRZYDLA_ANIOLA),
    SAKURA(
            "Kolekcja Sakury",
            Cosmetic.GLOWA_HELM_SAKURY,
            Cosmetic.ZBROJA_SAKURY,
            Cosmetic.REKAWICE_SAKURY,
            Cosmetic.BUTY_SAKURY,
            Cosmetic.PELERYNA_SAKURY,
            Cosmetic.SKRZYDLA_MOTYLA),
    BURZA(
            "Kolekcja Burzy",
            Cosmetic.GLOWA_HELM_BURZY,
            Cosmetic.ZBROJA_BURZY,
            Cosmetic.REKAWICE_CYBER,
            Cosmetic.BUTY_CYBER,
            Cosmetic.PELERYNA_BURZY,
            Cosmetic.SKRZYDLA_CYBER),
    GALAKTYKA(
            "Kolekcja Galaktyki",
            Cosmetic.GLOWA_HELM_GALAKTYKI,
            Cosmetic.ZBROJA_GALAKTYKI,
            Cosmetic.REKAWICE_GALAKTYKI,
            Cosmetic.BUTY_GALAKTYKI,
            Cosmetic.PELERYNA_GALAKTYKI,
            Cosmetic.SKRZYDLA_GALAKTYKI),
    TECZA(
            "Kolekcja Tęczy",
            Cosmetic.GLOWA_HELM_TECZY,
            Cosmetic.ZBROJA_TECZY,
            Cosmetic.REKAWICE_TECZOWE,
            Cosmetic.BUTY_TECZOWE,
            Cosmetic.PELERYNA_TECZY,
            Cosmetic.SKRZYDLA_TECZY),
    DRZEWO_ZYCIA(
            "Kolekcja Drzewa Życia",
            Cosmetic.GLOWA_HELM_DRZEWA_ZYCIA,
            Cosmetic.ZBROJA_DRZEWA_ZYCIA,
            Cosmetic.REKAWICE_NATURY,
            Cosmetic.BUTY_NATURY,
            Cosmetic.PELERYNA_DRZEWA_ZYCIA,
            Cosmetic.SKRZYDLA_DRZEWA_ZYCIA),
    /** Comes with the owner's rank ({@link RankGifts}). It has no wings; its cape is the one everybody can buy. */
    WLASCICIEL(
            "Strój Właściciela",
            Cosmetic.GLOWA_KORONA_WLASCICIELA,
            Cosmetic.ZBROJA_WLASCICIELA,
            Cosmetic.REKAWICE_WLASCICIELA,
            Cosmetic.BUTY_WLASCICIELA,
            Cosmetic.PELERYNA_MCHOSTING);

    /** Mcoins for a whole collection bought at once. */
    static final long PRICE = 1299;

    private final String title;
    private final List<Cosmetic> parts;

    Collection(String title, Cosmetic... parts) {
        this.title = title;
        this.parts = List.of(parts);
    }

    String title() {
        return title;
    }

    /** Helmet, armour, gloves, boots, cape, wings: the order in which the resource pack draws them. */
    List<Cosmetic> parts() {
        return parts;
    }

    /** The collections of the shop. */
    static List<Collection> sold() {
        return Arrays.stream(values()).filter(Collection::forSale).toList();
    }

    /** Whether the shop sells all of it. What it does not sell shows only to those who have it. */
    boolean forSale() {
        return parts.stream().allMatch(Cosmetic::forSale);
    }

    /** Whether it goes on in two ways: with its cape or with its wings. */
    boolean winged() {
        return parts.stream().filter(part -> part.slot() == Slot.PELERYNA).count() > 1;
    }

    /** The one that came with the rank of a player who {@code owns} these. */
    static Optional<Collection> given(Predicate<Cosmetic> owns) {
        return Arrays.stream(values())
                .filter(collection -> !collection.forSale())
                .filter(collection -> collection.missing(owns).isEmpty())
                .findFirst();
    }

    /** The collection of a thing, for a player who {@code owns} these. */
    static Optional<Collection> of(Cosmetic cosmetic, Predicate<Cosmetic> owns) {
        return Arrays.stream(values())
                .filter(collection -> collection.parts.contains(cosmetic))
                .filter(collection ->
                        collection.forSale() || collection.missing(owns).isEmpty())
                .findFirst();
    }

    /** How many of the parts the player has. */
    int owned(Predicate<Cosmetic> owns) {
        return (int) parts.stream().filter(owns).count();
    }

    List<Cosmetic> missing(Predicate<Cosmetic> owns) {
        return parts.stream().filter(owns.negate()).toList();
    }

    /**
     * What someone puts on to wear the whole collection: a thing for every place on the body. The cape and the wings
     * share the back, so there it is the one they wear already, else the wings.
     */
    List<Cosmetic> outfit(Predicate<Cosmetic> worn) {
        Map<Slot, Cosmetic> outfit = new EnumMap<>(Slot.class);
        for (Cosmetic part : parts) {
            outfit.merge(part.slot(), part, (before, now) -> worn.test(before) ? before : now);
        }
        return List.copyOf(outfit.values());
    }

    /** Whether the player wears the whole collection. */
    boolean worn(Predicate<Cosmetic> worn) {
        return outfit(worn).stream().allMatch(worn);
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
