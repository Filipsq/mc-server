package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The next rod and the next boat, and whether it is time to go back to the port for them. */
final class GoalsTest {

    @Test
    void theNextRodIsAlwaysABetterOneForSale() {
        Journal journal = new Journal();
        Rod before = Rod.PATYK;
        for (Optional<Rod> next; (next = Goals.rod(journal)).isPresent(); ) {
            Rod rod = next.get();
            assertTrue(rod.compareTo(before) > 0 && rod.price > 0, rod.label);
            journal.rods.add(rod);
            before = rod;
        }
        // Whoever has the best one for sale gets no advice to buy the ones they skipped.
        Journal skipped = new Journal();
        skipped.rods.add(before);
        assertEquals(Optional.empty(), Goals.rod(skipped));
    }

    @Test
    void theNextBoatIsDearerThanAllOthers() {
        Journal journal = new Journal();
        long before = 0;
        int boats = 0;
        for (Optional<Boat> next; (next = Goals.boat(journal)).isPresent(); boats++) {
            Boat boat = next.get();
            assertTrue(boat.price > before, boat.label);
            before = boat.price;
            journal.boats.add(boat);
        }
        assertTrue(boats > 5);
    }

    @Test
    void fishOnBoardCount() {
        Journal journal = new Journal();
        journal.purse = new Purse(700);
        assertEquals(Goals.Reach.NOW, Goals.reach(journal, 700));
        assertEquals(Goals.Reach.LATER, Goals.reach(journal, 701));
        assertEquals(1, Goals.missing(journal, 701));
        journal.net.add(new Catch(
                Species.of(Island.PORT, Rarity.values()[0]).getFirst().id(),
                Island.PORT,
                Rarity.values()[0],
                500,
                100,
                Optional.empty(),
                false,
                false));
        long worth = Shop.worth(journal);
        assertTrue(worth > 0);
        assertEquals(Goals.Reach.WITH_FISH, Goals.reach(journal, 700 + worth));
        assertEquals(0, Goals.missing(journal, 700 + worth));
        assertEquals(Goals.Reach.LATER, Goals.reach(journal, 701 + worth));
        assertFalse(Goals.missing(journal, 800 + worth) != 100);
    }
}
