package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The numbers of the shipwright: what a boat does, beside the boat one sails now. */
final class SpecsTest {

    private static final double PLATE = 150;

    @Test
    void aNewPlayerSeesWhatTheNextBoatBrings() {
        Journal journal = new Journal();
        List<Specs.Row> own = Specs.rows(journal, Boat.TRATWA);
        assertEquals("10 węzłów", own.getFirst().value());
        own.forEach(row -> assertEquals("", row.more(), row.label()));
        List<Specs.Row> next = Specs.rows(journal, Boat.LODZ);
        assertEquals("14 węzłów", next.get(0).value());
        assertEquals("+40%", next.get(0).more());
        assertEquals("+1", next.get(1).more());
        assertEquals("6 ryb", next.get(2).value());
        assertEquals("+2", next.get(2).more());
        assertEquals("2 z 5", next.get(3).value());
        assertEquals("", next.get(3).more());
    }

    @Test
    void aSlowerBoatIsRedAndReachesMoreIslands() {
        Journal journal = new Journal();
        journal.boat = Boat.ZAGLOWKA;
        List<Specs.Row> rows = Specs.rows(journal, Boat.KUTER);
        assertEquals("–19%", rows.getFirst().more());
        assertEquals(WindowArt.RED, rows.getFirst().colour());
        assertEquals("+1", rows.getLast().more());
        assertEquals(WindowArt.GREEN, rows.getLast().colour());
    }

    @Test
    void theRowsFitOnThePlate() {
        for (Boat own : Boat.values()) {
            Journal journal = new Journal();
            journal.boat = own;
            for (Upgrade upgrade : Upgrade.values()) journal.upgrades.put(upgrade, upgrade.most());
            for (Boat boat : Boat.values()) {
                for (Specs.Row row : Specs.rows(journal, boat)) {
                    double label = WindowArt.width(WindowArt.Size.S, row.label());
                    double value = WindowArt.width(WindowArt.Size.S, row.value());
                    assertTrue(label + value <= 141.5 - 68 - 3, row.label() + " " + row.value());
                    assertTrue(WindowArt.width(WindowArt.Size.S, row.more()) <= 165 - 141.5 - 1.5, row.more());
                }
            }
        }
    }

    @Test
    void everyBoatTellsWhichOneSailsFarther() {
        assertEquals(Optional.of("Do Zamarzniętego Fiordu dopłynie Kuter."), Specs.farther(Boat.TRATWA));
        assertEquals(Optional.of("Do Zatopionego Miasta dopłynie Fregata."), Specs.farther(Boat.PAROWIEC));
        assertEquals(Optional.empty(), Specs.farther(Boat.FREGATA));
        for (Boat boat : Boat.values()) {
            assertEquals(Specs.farther(boat).isEmpty(), Specs.islands(boat) == Island.values().length);
        }
    }

    @Test
    void everyUpgradeTellsWhatItBringsInNumbers() {
        for (Boat boat : Boat.values()) {
            Journal journal = new Journal();
            journal.boat = boat;
            for (Upgrade upgrade : Upgrade.values()) {
                for (int level = 0; level <= upgrade.most(); level++) {
                    journal.upgrades.put(upgrade, level);
                    String next = Specs.next(journal, upgrade);
                    assertTrue(WindowArt.width(WindowArt.Size.S, next) <= PLATE, next);
                    if (level == upgrade.most()) {
                        assertEquals(Specs.now(journal, upgrade), next);
                    } else {
                        assertNotEquals(Specs.now(journal, upgrade), next);
                    }
                    assertTrue(Shelf.lines("", upgrade.words, 0, PLATE).size() <= 2, upgrade.words);
                }
            }
        }
        Journal journal = new Journal();
        assertEquals("Twoja łódka: z 9,7 na 10,5 węzła.", Specs.next(journal, Upgrade.NAPED));
        assertEquals("Odkryjesz 84 kratki dookoła, nie 56.", Specs.next(journal, Upgrade.LATARNIA));
        assertEquals("Usłyszy wielką rybę na 130 kratek.", Specs.next(journal, Upgrade.ECHOSONDA));
        journal.boat = Boat.LODZ;
        assertEquals("Twoja łódka: z 14 na 15 węzłów.", Specs.next(journal, Upgrade.NAPED));
    }
}
