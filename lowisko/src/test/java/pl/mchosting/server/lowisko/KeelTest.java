package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class KeelTest {

    @Test
    void thePartsTogetherCostExactlyTheBoat() {
        for (Boat boat : Boat.values()) {
            if (boat.price == 0) continue;
            Journal journal = new Journal();
            journal.purse = new Purse(boat.price);
            int payments = 0;
            while (!journal.boats.contains(boat)) {
                assertEquals(Shop.Answer.DONE, Shop.buy(journal, boat));
                payments++;
            }
            assertEquals(Math.max(1, Keel.parts(boat).size()), payments);
            assertEquals(0, journal.purse.shells());
            assertEquals(boat, journal.boat);
            assertEquals(Shop.Answer.OWNED, Shop.buy(journal, boat));
        }
    }

    @Test
    void aBoatThatIsNotReadyDoesNotSail() {
        Journal journal = new Journal();
        journal.purse = new Purse(Boat.FREGATA.price / 4 * 3 + 20_000);
        for (int part = 1; part <= 3; part++) {
            assertEquals(Shop.Answer.DONE, Shop.buy(journal, Boat.FREGATA));
            assertEquals(part, Keel.built(journal, Boat.FREGATA));
            assertTrue(Keel.begun(journal, Boat.FREGATA));
        }
        assertEquals(Shop.Answer.POOR, Shop.buy(journal, Boat.FREGATA));
        assertEquals(20_000, journal.purse.shells());
        assertEquals(Boat.TRATWA, journal.boat);
        assertFalse(journal.boats.contains(Boat.FREGATA));
        assertEquals(Optional.of("Żagle"), Keel.next(journal, Boat.FREGATA));
    }

    @Test
    void thePartsAreSaved() {
        Journal journal = new Journal();
        journal.purse = new Purse(Boat.FREGATA.price / 2 + Boat.PAROWIEC.price / 3);
        Shop.buy(journal, Boat.FREGATA);
        Shop.buy(journal, Boat.FREGATA);
        Shop.buy(journal, Boat.PAROWIEC);
        Journal.Read read = Journal.read(journal.write());
        assertEquals(0, read.repaired());
        assertEquals(2, Keel.built(read.journal(), Boat.FREGATA));
        assertEquals(1, Keel.built(read.journal(), Boat.PAROWIEC));
        assertEquals(0, read.journal().purse.shells());
    }

    @Test
    void whoHasTheBoatKeepsItAndOwesNothing() {
        Journal old = Journal.read("{\"version\":2,\"boats\":[\"parowiec\",\"fregata\"],\"boat\":\"fregata\"}")
                .journal();
        assertEquals(Boat.FREGATA, old.boat);
        assertFalse(Keel.begun(old, Boat.FREGATA));
        assertEquals(Shop.Answer.OWNED, Shop.buy(old, Boat.FREGATA));
        assertTrue(Keel.next(old, Boat.PAROWIEC).isEmpty());
        Journal fresh = Journal.read("{\"version\":2}").journal();
        assertEquals(0, Keel.built(fresh, Boat.FREGATA));
        Journal.Read broken = Journal.read("{\"version\":2,\"keel\":{\"fregata\":9}}");
        assertTrue(broken.damaged());
        assertEquals(0, Keel.built(broken.journal(), Boat.FREGATA));
    }

    @Test
    void everyStageHasItsPicture() {
        Path pack = Path.of("..", "resourcepack", "pack", "assets", "mchosting", "items", "lowisko");
        for (Boat boat : Boat.values()) {
            for (int built = 1; built < Keel.parts(boat).size(); built++) {
                String look = "budowa_lodz_" + boat.id() + "_" + built;
                assertTrue(Files.exists(pack.resolve(look + ".json")), look);
            }
        }
    }

    @Test
    void theNamesOfThePartsFit() {
        for (Boat boat : Boat.values()) {
            for (String part : Keel.parts(boat)) {
                assertTrue(
                        WindowArt.width(WindowArt.Size.S, part)
                                <= 150.0 / Keel.parts(boat).size() - 3,
                        part);
            }
        }
    }
}
