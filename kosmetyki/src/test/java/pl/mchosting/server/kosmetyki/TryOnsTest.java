package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.Cosmetics;

class TryOnsTest {

    private static final UUID KUBA = new UUID(0, 1);
    private static final UUID OLA = new UUID(0, 2);

    private final TryOns tryOns = new TryOns();

    @Test
    void oneThingIsTriedOnForFifteenSeconds() {
        assertEquals(15_000, tryOns.start(KUBA, List.of(Cosmetic.BUTY_LODOWE), 1_000));
        assertEquals(List.of(Cosmetic.BUTY_LODOWE), tryOns.current(KUBA, 1_000));
        assertEquals(List.of(Cosmetic.BUTY_LODOWE), tryOns.current(KUBA, 15_999));
        assertEquals(List.of(), tryOns.current(KUBA, 16_000));
        assertEquals(List.of(), tryOns.current(OLA, 1_000));
    }

    @Test
    void aCollectionShowsItsCapeAndThenItsWings() {
        List<Cosmetic> parts = Collection.FENIKS.parts();
        assertEquals(30_000, tryOns.start(KUBA, parts, 0));
        Set<Cosmetic> first = Set.copyOf(tryOns.current(KUBA, 14_999));
        assertEquals(5, first.size());
        assertTrue(first.contains(Cosmetic.PELERYNA_FENIKSA) && !first.contains(Cosmetic.SKRZYDLA_FENIKSA));
        Set<Cosmetic> second = Set.copyOf(tryOns.current(KUBA, 15_000));
        assertEquals(5, second.size());
        assertTrue(second.contains(Cosmetic.SKRZYDLA_FENIKSA) && !second.contains(Cosmetic.PELERYNA_FENIKSA));
        assertTrue(second.contains(Cosmetic.ZBROJA_FENIKSA) && second.contains(Cosmetic.GLOWA_HELM_FENIKSA));
        assertEquals(List.of(), tryOns.current(KUBA, 30_000));
    }

    @Test
    void endedOnesAreToldOnceAndAStoppedOneNever() {
        tryOns.start(KUBA, List.of(Cosmetic.BUTY_LODOWE), 0);
        tryOns.start(OLA, List.of(Cosmetic.BUTY_LODOWE), 0);
        assertEquals(List.of(), tryOns.expire(14_999));
        tryOns.stop(OLA);
        assertEquals(List.of(KUBA), tryOns.expire(15_000));
        assertEquals(List.of(), tryOns.expire(15_001));
    }

    @Test
    void buyingEndsATryOnOnlyWhenEverythingInItWasBought() {
        List<Cosmetic> parts = Collection.FENIKS.parts();
        assertFalse(tryOns.only(KUBA, parts), "tries nothing on");
        tryOns.start(KUBA, List.of(Cosmetic.BUTY_OGNISTE), 0);
        assertTrue(tryOns.only(KUBA, List.of(Cosmetic.BUTY_OGNISTE)));
        assertTrue(tryOns.only(KUBA, parts));
        assertFalse(tryOns.only(KUBA, List.of(Cosmetic.BUTY_LODOWE)));
        tryOns.start(KUBA, parts, 0);
        assertTrue(tryOns.only(KUBA, parts));
        assertFalse(tryOns.only(KUBA, List.of(Cosmetic.BUTY_OGNISTE)), "the rest is still only tried on");
    }

    @Test
    void triedThingsReplaceOnlyWhatIsInTheirPlace() {
        Cosmetics own = Cosmetics.NONE
                .withOwned(Cosmetic.BUTY_LODOWE.id())
                .withWorn(Slot.BUTY.id(), Optional.of(Cosmetic.BUTY_LODOWE.id()))
                .withOwned(Cosmetic.AURA_GALAKTYKI.id())
                .withWorn(Cosmetic.AURA_GALAKTYKI.slot().id(), Optional.of(Cosmetic.AURA_GALAKTYKI.id()));
        Cosmetics shown = TryOns.apply(own, List.of(Cosmetic.BUTY_OGNISTE, Cosmetic.ZBROJA_FENIKSA));
        assertEquals(Optional.of(Cosmetic.BUTY_OGNISTE.id()), shown.worn(Slot.BUTY.id()));
        assertEquals(Optional.of(Cosmetic.ZBROJA_FENIKSA.id()), shown.worn(Slot.ZBROJA.id()));
        assertEquals(
                Optional.of(Cosmetic.AURA_GALAKTYKI.id()),
                shown.worn(Cosmetic.AURA_GALAKTYKI.slot().id()));
        assertEquals(own, TryOns.apply(own, List.of()));
    }
}
