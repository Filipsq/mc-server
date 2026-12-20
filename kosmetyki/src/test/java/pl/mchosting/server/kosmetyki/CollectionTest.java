package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CollectionTest {

    @Test
    void everyCollectionIsBootsGlovesCapeAndWingsAndNoPartIsShared() {
        Set<Cosmetic> seen = new HashSet<>();
        for (Collection collection : Collection.values()) {
            List<Cosmetic> parts = collection.parts();
            assertEquals(Slot.BUTY, parts.get(0).slot());
            assertEquals(Slot.REKAWICE, parts.get(1).slot());
            assertEquals(BackMount.CAPE, parts.get(2).mount());
            assertTrue(parts.get(3).name().startsWith("SKRZYDLA_"));
            for (Cosmetic part : parts) {
                assertTrue(seen.add(part), part.name());
                assertEquals(collection, Collection.of(part).orElseThrow());
            }
            long apart = parts.stream().mapToLong(Cosmetic::price).sum();
            assertEquals(150 + 200 + 300 + 500, apart, collection.name());
            assertTrue(Collection.PRICE < apart);
        }
        assertTrue(Collection.of(Cosmetic.AUREOLA).isEmpty());
    }

    @Test
    void progressCountsTheOwnedParts() {
        Collection feniks = Collection.FENIKS;
        Set<Cosmetic> mine = Set.of(Cosmetic.BUTY_OGNISTE, Cosmetic.REKAWICE_OGNISTE, Cosmetic.AUREOLA);
        assertEquals(2, feniks.owned(mine::contains));
        assertEquals(List.of(Cosmetic.PELERYNA_FENIKSA, Cosmetic.SKRZYDLA_FENIKSA), feniks.missing(mine::contains));
        assertEquals(0, Collection.LODOWIEC.owned(mine::contains));
    }

    @Test
    void theRestCostsTheCollectionLessWhatWasAlreadyPaid() {
        Collection feniks = Collection.FENIKS;
        assertEquals(899, feniks.priceOfTheRest(c -> false));
        assertEquals(749, feniks.priceOfTheRest(Set.of(Cosmetic.BUTY_OGNISTE)::contains));
        // With the wings and the cape (800 paid) 899 - 800 = 99 would be less than the gloves alone, so the
        // boots and the gloves cost what the gloves cost (200) instead of 350.
        assertEquals(
                200, feniks.priceOfTheRest(Set.of(Cosmetic.SKRZYDLA_FENIKSA, Cosmetic.PELERYNA_FENIKSA)::contains));
        // The last missing part is never free: only the boots are missing, so they cost their own price.
        assertEquals(
                150,
                feniks.priceOfTheRest(Set.of(
                        Cosmetic.SKRZYDLA_FENIKSA, Cosmetic.PELERYNA_FENIKSA, Cosmetic.REKAWICE_OGNISTE)::contains));
        assertEquals(0, feniks.priceOfTheRest(c -> true));
    }

    @Test
    void theSharesOfTheMissingPartsMakeThePriceOfTheRest() {
        for (Collection collection : Collection.values()) {
            assertEquals(List.of(0L, 99L, 300L, 500L), collection.shares(c -> false));
            Set<Cosmetic> mine = Set.of(collection.parts().get(3));
            List<Long> shares = collection.shares(mine::contains);
            assertEquals(3, shares.size());
            assertEquals(
                    collection.priceOfTheRest(mine::contains),
                    shares.stream().mapToLong(Long::longValue).sum());
            assertTrue(shares.stream().allMatch(share -> share >= 0));
        }
    }
}
