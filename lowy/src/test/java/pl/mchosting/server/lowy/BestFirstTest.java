package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BestFirstTest {

    private static final Specimen HEN = new Specimen(Species.KURCZAK, Size.ZWYKLY, Finish.ZWYKLY);
    private static final Specimen COW = new Specimen(Species.KROWA, Size.WIELKI, Finish.ZLOTY);
    private static final Specimen WARDEN = new Specimen(Species.WARDEN, Size.WIELKI, Finish.DIAMENTOWY);

    /** A hunter with a full pen of hens. */
    private static Hunter fullPen() {
        Hunter hunter = Hunter.fresh();
        for (int i = 0; i < hunter.slots(); i++) {
            hunter.addCatch(HEN);
        }
        return hunter;
    }

    private static boolean placed(Hunter hunter, Specimen specimen) {
        return hunter.placed().contains(specimen);
    }

    @Test
    void offUntilThePlayerWantsIt() {
        Hunter hunter = fullPen();
        assertFalse(hunter.bestFirst());
        assertEquals(Hunter.CatchOutcome.STORED, hunter.addCatch(COW));
        assertFalse(placed(hunter, COW));
        hunter.setBestFirst(true);
        assertTrue(placed(hunter, COW));
        assertEquals(hunter.slots(), hunter.placed().size());
    }

    @Test
    void aBetterCatchMovesInByItself() {
        Hunter hunter = fullPen();
        hunter.setBestFirst(true);
        assertEquals(Hunter.CatchOutcome.PLACED, hunter.addCatch(COW));
        assertEquals(Hunter.CatchOutcome.PLACED, hunter.addCatch(WARDEN));
        assertTrue(placed(hunter, COW) && placed(hunter, WARDEN));
        assertEquals(Hunter.CatchOutcome.STORED, hunter.addCatch(HEN));
    }

    @Test
    void aSoldAnimalLeavesItsPlaceToTheNextBest() {
        Hunter hunter = fullPen();
        hunter.setBestFirst(true);
        hunter.addCatch(COW);
        long cow = id(hunter, COW);
        int waiting = hunter.animals().size() - hunter.slots();
        assertEquals(1, waiting);
        hunter.sell(cow);
        assertEquals(hunter.slots(), hunter.placed().size());
    }

    /** Fiq's players place animals by hand too: the game must not undo that. */
    @Test
    void aChoiceByHandSwitchesItOff() {
        Hunter hunter = fullPen();
        hunter.addCatch(COW);
        hunter.setBestFirst(true);
        assertEquals(Hunter.Toggle.REMOVED, hunter.toggle(id(hunter, COW)));
        assertFalse(hunter.bestFirst());
        assertFalse(placed(hunter, COW));
        hunter.addCatch(WARDEN);
        assertFalse(placed(hunter, COW));
    }

    @Test
    void aBiggerPenKeepsTheChosenAnimalsAndFillsTheNewPlaces() {
        Hunter hunter = fullPen();
        hunter.addCatch(COW);
        hunter.addCatch(WARDEN);
        hunter.addMoney(1_000_000);
        assertEquals(Hunter.Purchase.BOUGHT, hunter.buySlots());
        assertEquals(10, hunter.slots());
        // All eight hens stay, and the two best of the others move in.
        assertEquals(8, hunter.placed().stream().filter(HEN::equals).count());
        assertTrue(placed(hunter, COW) && placed(hunter, WARDEN));
    }

    @Test
    void theSwitchIsSaved() {
        Hunter hunter = fullPen();
        hunter.setBestFirst(true);
        Map<String, String> saved = HunterCodec.encode(hunter);
        assertTrue(HunterCodec.decode(saved).bestFirst());
        hunter.setBestFirst(false);
        assertFalse(HunterCodec.decode(HunterCodec.encode(hunter)).bestFirst());
        // Saves from before the switch.
        Map<String, String> old = new java.util.HashMap<>(saved);
        old.remove("bestFirst");
        assertFalse(HunterCodec.decode(old).bestFirst());
    }

    @Test
    void placesAreCountedInPolish() {
        assertEquals("10 miejsc", PenUpgrade.places(10));
        assertEquals("12 miejsc", PenUpgrade.places(12));
        assertEquals("14 miejsc", PenUpgrade.places(14));
        assertEquals("24 miejsca", PenUpgrade.places(24));
        assertEquals("30 miejsc", PenUpgrade.places(30));
        assertEquals("42 miejsca", PenUpgrade.places(42));
    }

    private static long id(Hunter hunter, Specimen specimen) {
        Optional<OwnedAnimal> found = hunter.animals().stream()
                .filter(animal -> animal.specimen().equals(specimen))
                .findFirst();
        return found.orElseThrow().id();
    }
}
