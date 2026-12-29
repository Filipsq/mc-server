package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** The leap onto the boat of somebody of the own crew. */
final class SkiffTest {

    private static final long NOW = 1_900_000_000L;

    private static Journal with(int level) {
        Journal journal = new Journal();
        journal.perks = new Perks(Map.of(Perk.SZALUPA, level));
        return journal;
    }

    @Test
    void itRestsAsLongAsItsLevelSays() {
        for (int level = 1; level <= Perk.SZALUPA.most(); level++) {
            Journal journal = with(level);
            assertEquals(0, Skiff.rests(journal, NOW), "ready at once");
            Skiff.used(journal, NOW);
            int seconds = 60 * Perk.SZALUPA.amount(level);
            assertEquals(seconds, Skiff.rests(journal, NOW));
            assertEquals(1, Skiff.rests(journal, NOW + seconds - 1));
            assertEquals(0, Skiff.rests(journal, NOW + seconds));
            Journal back = Journal.read(journal.write()).journal();
            back.perks = journal.perks;
            assertEquals(seconds, Skiff.rests(back, NOW), "leaving the game does not help");
        }
    }

    @Test
    void nobodyWaitsLongerThanTheNewLevelTakes() {
        Journal journal = with(1);
        Skiff.used(journal, NOW);
        journal.perks = new Perks(Map.of(Perk.SZALUPA, 3));
        assertEquals(60 * Perk.SZALUPA.amount(3), Skiff.rests(journal, NOW));
        // The clock of the server was put back.
        assertEquals(60 * Perk.SZALUPA.amount(3), Skiff.rests(journal, NOW - 1_000_000));
    }

    @Test
    void itGoesOnlyWhereThePlayerCouldSailAlone() {
        Journal journal = with(3);
        assertTrue(Skiff.waters(journal, Island.PORT.x, Island.PORT.z).isEmpty());
        assertTrue(Skiff.waters(journal, Lagoon.middle(0), 0).isEmpty(), "everybody has a home");
        assertTrue(
                Skiff.waters(journal, Island.FIORD.x, Island.FIORD.z - Edge.RIM - 5)
                        .isEmpty(),
                "the open sea");
        assertEquals(
                "Na te wody trzeba mieć własną łódkę: Kuter.",
                Skiff.waters(journal, Island.FIORD.x, Island.FIORD.z).orElseThrow());
        journal.boats.add(Boat.KUTER);
        assertEquals(
                "Najpierw odkryj tę wyspę własną łódką.",
                Skiff.waters(journal, Island.FIORD.x, Island.FIORD.z).orElseThrow());
        journal.sights.add(Island.FIORD.id());
        assertTrue(Skiff.waters(journal, Island.FIORD.x, Island.FIORD.z).isEmpty());
        assertTrue(Skiff.waters(journal, Island.MIASTO.x, Island.MIASTO.z).isPresent());
    }
}
