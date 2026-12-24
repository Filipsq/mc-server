package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CollectionTest {

    @Test
    void everyCollectionIsAWholeOutfitAndNoPartIsShared() {
        Set<Cosmetic> seen = new HashSet<>();
        assertEquals(10, Collection.sold().size());
        for (Collection collection : Collection.sold()) {
            assertTrue(collection.winged(), collection.name());
            List<Cosmetic> parts = collection.parts();
            assertEquals(
                    List.of(Slot.GLOWA, Slot.ZBROJA, Slot.REKAWICE, Slot.BUTY, Slot.PELERYNA, Slot.PELERYNA),
                    parts.stream().map(Cosmetic::slot).toList(),
                    collection.name());
            assertEquals(BackMount.CAPE, parts.get(4).mount());
            assertTrue(parts.get(5).name().startsWith("SKRZYDLA_"));
            for (Cosmetic part : parts) {
                assertTrue(seen.add(part), part.name());
                assertEquals(collection, Collection.of(part, c -> false).orElseThrow());
            }
            long apart = parts.stream().mapToLong(Cosmetic::price).sum();
            assertEquals(250 + 400 + 200 + 150 + 300 + 500, apart, collection.name());
            assertTrue(Collection.PRICE < apart);
        }
        assertTrue(Collection.of(Cosmetic.AUREOLA, c -> true).isEmpty());
    }

    /** The shop never shows the owner's outfit, also not behind its cape, which everybody can buy. */
    @Test
    void theOutfitOfTheOwnerShowsOnlyToWhoHasIt() {
        Collection own = Collection.WLASCICIEL;
        assertFalse(own.forSale());
        assertFalse(own.winged());
        assertFalse(Collection.sold().contains(own));
        assertEquals(
                List.of(Slot.GLOWA, Slot.ZBROJA, Slot.REKAWICE, Slot.BUTY, Slot.PELERYNA),
                own.parts().stream().map(Cosmetic::slot).toList());
        Set<Cosmetic> all = Set.copyOf(own.parts());
        for (Cosmetic part : own.parts()) {
            assertTrue(Collection.of(part, c -> false).isEmpty(), part.name());
            assertTrue(Collection.of(part, Set.of(part)::contains).isEmpty(), part.name());
            assertEquals(own, Collection.of(part, all::contains).orElseThrow());
        }
        assertEquals(own, Collection.given(all::contains).orElseThrow());
        assertTrue(
                Collection.given(Set.of(Cosmetic.PELERYNA_MCHOSTING)::contains).isEmpty());
        // On at once and whole: there is only one thing for the back.
        assertEquals(all, Set.copyOf(own.outfit(c -> false)));
        assertTrue(own.worn(all::contains));
        assertEquals(0, own.priceOfTheRest(all::contains));
    }

    @Test
    void progressCountsTheOwnedParts() {
        Collection feniks = Collection.FENIKS;
        Set<Cosmetic> mine =
                Set.of(Cosmetic.BUTY_OGNISTE, Cosmetic.REKAWICE_OGNISTE, Cosmetic.ZBROJA_FENIKSA, Cosmetic.AUREOLA);
        assertEquals(3, feniks.owned(mine::contains));
        assertEquals(
                List.of(Cosmetic.GLOWA_HELM_FENIKSA, Cosmetic.PELERYNA_FENIKSA, Cosmetic.SKRZYDLA_FENIKSA),
                feniks.missing(mine::contains));
        assertEquals(0, Collection.LODOWIEC.owned(mine::contains));
    }

    @Test
    void theRestCostsTheCollectionLessWhatWasAlreadyPaid() {
        Collection feniks = Collection.FENIKS;
        assertEquals(1299, feniks.priceOfTheRest(c -> false));
        assertEquals(1149, feniks.priceOfTheRest(Set.of(Cosmetic.BUTY_OGNISTE)::contains));
        assertEquals(
                499, feniks.priceOfTheRest(Set.of(Cosmetic.SKRZYDLA_FENIKSA, Cosmetic.PELERYNA_FENIKSA)::contains));
        // Someone with all four things of the time before the helmet and the armour (1150 paid): 1299 - 1150 = 149
        // would be less than the armour alone, so the two cost what the armour costs (400) instead of 650.
        assertEquals(
                400,
                feniks.priceOfTheRest(Set.of(
                        Cosmetic.BUTY_OGNISTE,
                        Cosmetic.REKAWICE_OGNISTE,
                        Cosmetic.PELERYNA_FENIKSA,
                        Cosmetic.SKRZYDLA_FENIKSA)::contains));
        // The last missing part is never free: it costs its own price.
        for (Cosmetic last : feniks.parts()) {
            assertEquals(last.price(), feniks.priceOfTheRest(c -> c != last), last.name());
        }
        assertEquals(0, feniks.priceOfTheRest(c -> true));
    }

    @Test
    void theSharesOfTheMissingPartsMakeThePriceOfTheRest() {
        for (Collection collection : Collection.sold()) {
            assertEquals(List.of(0L, 149L, 200L, 150L, 300L, 500L), collection.shares(c -> false));
            List<Cosmetic> parts = collection.parts();
            // Every choice of parts someone may have already.
            for (int have = 0; have < 1 << parts.size(); have++) {
                Set<Cosmetic> mine = new HashSet<>();
                for (int i = 0; i < parts.size(); i++) {
                    if ((have >> i & 1) != 0) {
                        mine.add(parts.get(i));
                    }
                }
                List<Long> shares = collection.shares(mine::contains);
                assertEquals(parts.size() - mine.size(), shares.size());
                assertEquals(
                        collection.priceOfTheRest(mine::contains),
                        shares.stream().mapToLong(Long::longValue).sum());
                assertTrue(shares.stream().allMatch(share -> share >= 0));
            }
        }
    }

    @Test
    void theOutfitHasOneThingForEveryPlaceAndKeepsWhatIsOnTheBack() {
        Collection zorza = Collection.ZORZA;
        List<Cosmetic> winged = List.of(
                Cosmetic.GLOWA_HELM_ZORZY,
                Cosmetic.ZBROJA_ZORZY,
                Cosmetic.REKAWICE_ZORZY,
                Cosmetic.BUTY_ZORZY,
                Cosmetic.SKRZYDLA_ZORZY);
        assertEquals(Set.copyOf(winged), Set.copyOf(zorza.outfit(c -> false)));
        assertEquals(5, zorza.outfit(c -> false).size());
        List<Cosmetic> caped = zorza.outfit(Set.of(Cosmetic.PELERYNA_ZORZY_POLARNEJ)::contains);
        assertTrue(caped.contains(Cosmetic.PELERYNA_ZORZY_POLARNEJ));
        assertFalse(caped.contains(Cosmetic.SKRZYDLA_ZORZY));
        assertEquals(5, caped.size());
    }

    @Test
    void aCollectionIsWornWithItsCapeOrWithItsWings() {
        Collection sakura = Collection.SAKURA;
        for (Cosmetic back : List.of(Cosmetic.PELERYNA_SAKURY, Cosmetic.SKRZYDLA_MOTYLA)) {
            Set<Cosmetic> worn = new HashSet<>(Set.of(
                    Cosmetic.GLOWA_HELM_SAKURY,
                    Cosmetic.ZBROJA_SAKURY,
                    Cosmetic.REKAWICE_SAKURY,
                    Cosmetic.BUTY_SAKURY));
            assertFalse(sakura.worn(worn::contains), "without anything on the back");
            worn.add(back);
            assertTrue(sakura.worn(worn::contains), back.name());
            worn.remove(Cosmetic.ZBROJA_SAKURY);
            assertFalse(sakura.worn(worn::contains), "without the armour");
        }
        assertFalse(sakura.worn(c -> false));
    }
}
