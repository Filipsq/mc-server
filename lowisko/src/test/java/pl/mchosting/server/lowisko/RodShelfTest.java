package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** All rods lie side by side, and every one tells why a player has it or how to get it. */
final class RodShelfTest {

    @Test
    void everyRodHasItsOwnPlace() {
        List<Integer> places = Arrays.stream(Rod.values()).map(RodShelf::place).toList();
        assertEquals(Rod.values().length, places.stream().distinct().count());
        places.forEach(place -> assertTrue(place >= 0 && place < 27));
        // The three great ones that nobody sells stand in the last row; the words about a rod need the rest of it.
        for (Rod rod : Rod.values()) {
            boolean great = RodShelf.given(rod) && rod.carries >= Rod.ANY;
            assertEquals(great, RodShelf.place(rod) >= 18, rod.label);
            assertTrue(RodShelf.place(rod) < 21, rod.label);
        }
    }

    @Test
    void aNewPlayerSeesTheNextRodAndTheLockedOnes() {
        Journal journal = new Journal();
        assertEquals(Shelf.Mark.USED, RodShelf.mark(journal, Rod.PATYK));
        Rod next = Goals.rod(journal).orElseThrow();
        assertEquals(Shelf.Mark.NEXT, RodShelf.mark(journal, next));
        for (Rod rod : Rod.values()) {
            if (rod.price == 0 && rod != Rod.PATYK || rod.island != Island.PORT) {
                assertEquals(Shelf.Mark.LOCKED, RodShelf.mark(journal, rod), rod.label);
            }
        }
        journal.purse = new Purse(next.price);
        assertEquals("Stać Cię!", RodShelf.note(journal, next).second());
    }

    @Test
    void farAwayRodsTellWhereTheyAreSold() {
        Journal journal = new Journal();
        for (Rod rod : Rod.values()) {
            if (rod.price > 0 && rod.island != Island.PORT) {
                assertEquals(rod.island.label, RodShelf.note(journal, rod).second());
            }
        }
        journal.sights.add(Island.ZATOKA.id());
        for (Rod rod : Rod.values()) {
            if (rod.price > 0) {
                assertEquals(rod.island.compareTo(Island.ZATOKA) <= 0, RodShelf.sold(journal, rod), rod.label);
            }
        }
    }

    @Test
    void whatNobodySellsTellsHowMuchOfTheDeedIsDone() {
        Journal journal = new Journal();
        for (Rod rod : Rod.values()) {
            if (RodShelf.given(rod) && rod != Rod.PATYK) {
                assertTrue(RodShelf.way(journal, rod).contains(": 0 z "), RodShelf.way(journal, rod));
            }
        }
        journal.scales = 4;
        assertEquals("Łuski Lewiatana: 4 z 10", RodShelf.way(journal, Rod.LEWIATANA));
    }
}
