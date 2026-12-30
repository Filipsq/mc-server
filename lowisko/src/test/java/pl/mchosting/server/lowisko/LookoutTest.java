package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class LookoutTest {

    private static List<String> ids(List<Lookout.Goal> goals) {
        return goals.stream().map(Lookout.Goal::id).toList();
    }

    @Test
    void itIsToldOnceAndNotToWhoeverHadEnoughAllAlong() {
        Journal journal = new Journal();
        Set<String> far = new HashSet<>();
        assertEquals(List.of(), Lookout.reached(journal, far));
        assertEquals(new HashSet<>(ids(Lookout.goals(journal))), far);

        long rod = Goals.rod(journal).orElseThrow().price;
        journal.purse = journal.purse.plus(rod);
        List<Lookout.Goal> news = Lookout.reached(journal, far);
        assertTrue(
                ids(news).contains("wedka_" + Goals.rod(journal).orElseThrow().id()), news.toString());
        assertEquals(List.of(), Lookout.reached(journal, far));

        // Somebody comes back with shells for something: they know.
        assertEquals(List.of(), Lookout.reached(journal, new HashSet<>()));
    }

    @Test
    void fishOnBoardCountAsWell() {
        Journal journal = new Journal();
        Set<String> far = new HashSet<>();
        Lookout.reached(journal, far);
        long rod = Goals.rod(journal).orElseThrow().price;
        while (Shop.worth(journal) < rod) {
            journal.net.add(new Catch(
                    Species.PLOTKA.id(),
                    Island.PORT,
                    Species.PLOTKA.rarity,
                    1000,
                    100,
                    Optional.empty(),
                    false,
                    false));
        }
        List<Lookout.Goal> news = Lookout.reached(journal, far);
        assertTrue(news.size() > 0);
        assertTrue(news.getFirst()
                .words(Goals.reach(journal, news.getFirst().price()))
                .contains("Sprzedaj ryby"));
    }

    /** Nobody is sent back for a rod that no angler they know has. */
    @Test
    void aRodFromAnUnknownIslandIsNoGoalYet() {
        Journal journal = new Journal();
        for (Rod rod : Rod.values()) {
            if (rod.island == Island.PORT && rod.price > 0) {
                journal.rods.add(rod);
            }
        }
        assertTrue(ids(Lookout.goals(journal)).stream().noneMatch(id -> id.startsWith("wedka_")));
        journal.sights.add(Goals.rod(journal).orElseThrow().island.id());
        assertTrue(ids(Lookout.goals(journal)).stream().anyMatch(id -> id.startsWith("wedka_")));
    }

    @Test
    void theWordsFitTheScreen() {
        assertTrue(Texts.fits(Lookout.NEWS, true));
        assertTrue(Texts.fits(Creel.NEWS, true), "" + Texts.width(Creel.NEWS, true));
        Journal journal = new Journal();
        Arrays.stream(Island.values()).forEach(island -> journal.sights.add(island.id()));
        for (int i = 0; i < Rod.values().length; i++) {
            Rod rod = Rod.values()[i];
            Boat boat = Boat.values()[i % Boat.values().length];
            journal.rods.clear();
            journal.rods.add(rod);
            journal.boats.clear();
            journal.boats.add(boat);
            for (Lookout.Goal goal : Lookout.goals(journal)) {
                for (Goals.Reach reach : List.of(Goals.Reach.NOW, Goals.Reach.WITH_FISH)) {
                    String words = goal.words(reach).replaceAll("<[^>]*>", "");
                    assertTrue(Texts.width(words, false) * 2 + 40 <= Texts.SCREEN, words);
                }
            }
        }
    }
}
