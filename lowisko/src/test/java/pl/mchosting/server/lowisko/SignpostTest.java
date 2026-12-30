package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The one line that tells somebody new where to go next. */
final class SignpostTest {

    private static final long TODAY = 20_814;

    private static Optional<String> way(Journal journal, double x, double z) {
        return Signpost.way(journal, Tour.Own.AWAY, x, z, Harbour.START_YAW);
    }

    private static Optional<String> way(Journal journal, Tour.Own own) {
        return Signpost.way(journal, own, Harbour.START_X, Harbour.START_Z, Harbour.START_YAW);
    }

    private static Optional<String> way(Journal journal) {
        return way(journal, Harbour.START_X, Harbour.START_Z);
    }

    private static void fish(Journal journal, int many) {
        for (int i = 0; i < many; i++) {
            Species species = Species.of(Island.PORT).get(i);
            journal.net.add(
                    new Catch(species.id(), Island.PORT, species.rarity, 500, 10, Optional.empty(), false, false));
            journal.caught++;
        }
        Tasks.settle(journal);
    }

    @Test
    void firstTheRodThenTheFishermanThenTheBoat() {
        Journal journal = new Journal();
        assertTrue(way(journal).orElseThrow().contains("prawym przyciskiem"));
        fish(journal, 1);
        assertEquals(Optional.empty(), way(journal), "three fish are the first task, the board says so");
        fish(journal, 2);
        String line = way(journal).orElseThrow();
        assertTrue(line.contains("Rybak"), line);
        Isle.Stand fisherman = Sea.stands().stream()
                .filter(stand -> stand.role() == Isle.Role.RYBAK && stand.island() == Island.PORT)
                .findFirst()
                .orElseThrow();
        long far = Math.round(Math.hypot(fisherman.x() - Harbour.START_X, fisherman.z() - Harbour.START_Z));
        assertTrue(line.contains(" " + far + " m"), line);
        assertEquals(Optional.empty(), way(journal, fisherman.x() + 1, fisherman.z() + 1), "one sees them already");
        journal.net.clear();
        journal.sold = 3;
        Tasks.settle(journal);
        assertTrue(way(journal).orElseThrow().contains("kliknij nią wodę"));
        assertTrue(way(journal, Tour.Own.FAR).orElseThrow().contains("kliknij nią wodę"), "it comes nearer then");
        assertEquals(Optional.empty(), way(journal, Tour.Own.RISES), "one watches it");
        assertTrue(way(journal, Tour.Own.NEAR).orElseThrow().contains("wsiądź"), "it is in the water already");
        journal.offshore = 1;
        Tasks.settle(journal);
        assertEquals(Optional.empty(), way(journal), "whoever has been at sea knows the way");
    }

    @Test
    void whoeverCanCarryNoMoreIsShownTheFishermanOfTheirIsland() {
        Journal journal = new Journal();
        journal.tasks = Tasks.First.values().length;
        journal.sold = 1;
        fish(journal, 1);
        assertEquals(Optional.empty(), way(journal));
        while (!journal.full()) {
            fish(journal, 1);
        }
        assertTrue(way(journal).orElseThrow().contains("Rybak"));
        assertTrue(way(journal, Island.WULKAN.x, Island.WULKAN.z).orElseThrow().contains("Rybak"));
    }

    @Test
    void fishForTheCookLeadToTheHostAndNotToTheFisherman() {
        Journal journal = new Journal();
        journal.schooling.course().finish();
        journal.caught = 40;
        journal.sold = 20;
        journal.tasks = Tasks.First.values().length;
        assertTrue(Tavern.refresh(journal, TODAY));
        assertEquals(Optional.empty(), way(journal), "nothing is cooked without fish");
        journal.bag = Bag.values()[Bag.values().length - 1];
        for (int more = 0; more < 10 && !Tavern.ready(journal); more++) {
            for (Species species : Species.of(Island.PORT)) {
                Catch fish =
                        new Catch(species.id(), Island.PORT, species.rarity, 500, 10, Optional.empty(), false, false);
                if (!Tavern.ready(journal) && Tavern.lacks(journal, fish)) {
                    journal.net.add(fish);
                }
            }
        }
        assertTrue(Tavern.ready(journal), "there is a dish of ordinary fish");
        String line = way(journal).orElseThrow();
        assertTrue(line.contains("Gospodarz osady"), line);
        for (Island island : Island.values()) {
            Isle.Dock pier = Ports.pier(island);
            assertTrue(way(journal, pier.x(), pier.z()).orElseThrow().contains("Gospodarz osady"), island.label);
        }
        String there = way(journal, Lagoon.middle(1) + 0.5, Marina.NORTH - 1.5).orElseThrow();
        assertTrue(there.contains("Tawerna"), there);
    }

    @Test
    void onTheMarketOnlyWhoCanCarryNoMoreHearsOfTheFisherman() {
        Journal journal = new Journal();
        journal.schooling.course().finish();
        journal.tasks = Tasks.First.values().length;
        journal.sold = 1;
        fish(journal, 1);
        double x = Lagoon.middle(2) + 0.5;
        assertEquals(Optional.empty(), way(journal, x, Marina.NORTH - 1.5));
        while (!journal.full()) {
            fish(journal, 1);
        }
        String line = way(journal, x, Marina.NORTH - 1.5).orElseThrow();
        assertTrue(line.contains("Rybak") && line.contains(" 36 m"), line);
    }
}
