package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.SidebarPanel;

/** What players read about an animal that waits fits where it stands, whichever fish it wants. */
final class ErrandTest {

    private static final List<Rarity> SEA = List.of(Rarity.RZADKA);

    private static final List<Rarity> ISLAND = List.of(Rarity.ZWYKLA, Rarity.NIEZWYKLA);

    private static Stray stray(Animal animal) {
        Island island = animal.island == null ? Island.FIORD : animal.island;
        return new Stray(animal, island.x + 0.5, 64, island.z + 0.5, 0, 1);
    }

    /** Every animal with every fish it may ever want, and before it has said anything. */
    private static List<Errand> all() {
        List<Errand> all = new ArrayList<>();
        for (Animal animal : Animal.values()) {
            Stray stray = stray(animal);
            all.add(new Errand(stray, Errand.State.SEEKS, null, 599));
            for (Island island : Island.values()) {
                for (Rarity rarity : animal.rare() ? SEA : ISLAND) {
                    for (Species fish : Species.of(island, rarity)) {
                        all.add(new Errand(stray, Errand.State.CATCHES, fish, 899));
                        all.add(new Errand(stray, Errand.State.BRINGS, fish, 61));
                    }
                }
            }
        }
        return all;
    }

    private static void fits(Bubble.Line line) {
        assertTrue(
                WindowArt.width(line.size(), line.words()) <= Bubble.WIDE,
                line.words() + " is " + WindowArt.width(line.size(), line.words()) + " pixels wide");
        line.words()
                .codePoints()
                .filter(code -> code != ' ')
                .forEach(code -> assertTrue(
                        WindowArt.knows(line.size(), code), "no letter " + Character.toString(code) + " in " + line));
    }

    @Test
    void everyCloudCanBeRead() {
        for (Errand errand : all()) {
            if (errand.state() != Errand.State.SEEKS) {
                errand.lines(true).forEach(ErrandTest::fits);
                errand.lines(false).forEach(ErrandTest::fits);
            }
        }
        for (String nick : List.of("WWWWWWWWWWWWWWWW", "Zosia_2012")) {
            String shown = WindowArt.cut(WindowArt.Size.S, nick, Bubble.WIDE);
            fits(new Bubble.Line(Bubble.fits(shown), shown, Bubble.INK, false));
        }
    }

    @Test
    void everyRowFitsTheBoard() {
        for (Errand errand : all()) {
            for (boolean pack : new boolean[] {true, false}) {
                assertTrue(SidebarPanel.fits(errand.row(pack)), errand.row(pack));
            }
        }
    }

    @Test
    void theArrowLeadsWhereOneHasToGo() {
        Stray dog = new Stray(Animal.PIESEK, Island.ZATOKA.x, 64, Island.ZATOKA.z, 0, 1);
        Species wish = Species.NAJEZKA;
        Errand seeks = new Errand(dog, Errand.State.SEEKS, null, 500);
        Errand catches = new Errand(dog, Errand.State.CATCHES, wish, 500);
        Errand brings = new Errand(dog, Errand.State.BRINGS, wish, 500);
        // From the bay to the port, where the fish is, and back; nowhere while one is there already.
        assertEquals(dog.x, seeks.goal(0, 0).orElseThrow().x());
        assertEquals(wish.island.x, catches.goal(dog.x, dog.z).orElseThrow().x());
        assertEquals(Optional.empty(), catches.goal(wish.island.x, wish.island.z));
        assertEquals(
                dog.x, brings.goal(wish.island.x, wish.island.z).orElseThrow().x());
        // One of an island is only heard: there is no arrow before it was found.
        assertEquals(Optional.empty(), new Errand(stray(Animal.KOTEK), Errand.State.SEEKS, null, 500).goal(0, 0));
    }

    @Test
    void whatIsMostUrgentComesFirst() {
        Stray dog = stray(Animal.PIESEK);
        Errand seeks = new Errand(dog, Errand.State.SEEKS, null, 5);
        Errand late = new Errand(dog, Errand.State.CATCHES, Species.NAJEZKA, 30);
        Errand early = new Errand(dog, Errand.State.CATCHES, Species.NAJEZKA, 300);
        Errand brings = new Errand(dog, Errand.State.BRINGS, Species.NAJEZKA, 600);
        assertEquals(
                List.of(brings, late, early, seeks),
                Arrays.asList(seeks, early, brings, late).stream()
                        .sorted(Errand.URGENT)
                        .toList());
    }

    @Test
    void timesAreGoodPolish() {
        assertEquals("30 sekund", Errand.minutes(30));
        assertEquals("1 minutę", Errand.minutes(60));
        assertEquals("2 minuty", Errand.minutes(120));
        assertEquals("15 minut", Errand.minutes(899));
    }
}
