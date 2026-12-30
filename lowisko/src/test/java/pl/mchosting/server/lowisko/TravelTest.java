package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The bell learns the way to the islands a player knows: from when on, for how much, and where to it goes then. */
final class TravelTest {

    /** Somebody who has done all lessons and has been to these islands with a boat that sails everywhere. */
    private static Journal sailor(Island... islands) {
        Journal journal = new Journal();
        journal.schooling.course().finish();
        journal.home.stage = 1;
        journal.boats.add(Boat.FREGATA);
        for (Island island : islands) {
            journal.sights.add(island.id());
        }
        return journal;
    }

    @Test
    void onlyWhoKnowsThreeIslandsMayPayForIt() {
        Journal journal = sailor(Island.ZATOKA);
        journal.purse = new Purse(1_000_000);
        assertEquals(2, Travel.known(journal), "the port is one of them");
        assertFalse(Travel.offered(journal));
        assertEquals(Shop.Answer.NOT_SOLD, Travel.buy(journal));
        assertEquals(1_000_000, journal.purse.shells());
        journal.sights.add(Island.FIORD.id());
        assertTrue(Travel.offered(journal));
    }

    @Test
    void itIsPaidOnce() {
        Journal journal = sailor(Island.ZATOKA, Island.FIORD);
        journal.purse = new Purse(Travel.SHELLS - 1);
        assertEquals(Shop.Answer.POOR, Travel.buy(journal));
        assertFalse(Travel.owned(journal));
        journal.purse = new Purse(Travel.SHELLS + 5);
        assertEquals(Shop.Answer.DONE, Travel.buy(journal));
        assertEquals(5, journal.purse.shells());
        assertEquals(Optional.of(Travel.Paid.MUSZELKI), journal.travels);
        journal.purse = new Purse(Travel.SHELLS);
        assertEquals(Shop.Answer.OWNED, Travel.buy(journal));
        assertEquals(Travel.SHELLS, journal.purse.shells());
    }

    /** The bell of everybody goes to the port and nowhere else before that. */
    @Test
    void itGoesOnlyWhereThePlayerHasBeen() {
        Journal journal = sailor(Island.ZATOKA, Island.FIORD);
        assertTrue(Travel.goes(journal, Island.PORT));
        assertFalse(Travel.goes(journal, Island.ZATOKA));
        journal.travels = Optional.of(Travel.Paid.MCOINY);
        assertTrue(Travel.goes(journal, Island.ZATOKA));
        assertTrue(Travel.goes(journal, Island.FIORD));
        assertFalse(Travel.goes(journal, Island.WULKAN));
        assertFalse(Travel.goes(journal, Island.MIASTO));
    }

    @Test
    void whoeverStillLearnsHasNoBell() {
        Journal journal = new Journal();
        assertFalse(Travel.goes(journal, Island.PORT));
        assertEquals(Optional.empty(), Travel.tag(journal));
    }

    @Test
    void everyPlaceSaysWhyItCannotBeChosen() {
        Journal journal = sailor(Island.ZATOKA, Island.FIORD);
        Optional<Travel.Stop> nowhere = Optional.empty();
        assertEquals(Travel.Way.OPEN, Travel.way(journal, Travel.Stop.DOM, nowhere));
        assertEquals(Travel.Way.OPEN, Travel.way(journal, Travel.Stop.PORT, nowhere));
        assertEquals(Travel.Way.LOCKED, Travel.way(journal, Travel.Stop.FIORD, nowhere));
        assertEquals(Travel.Way.UNKNOWN, Travel.way(journal, Travel.Stop.MIASTO, nowhere));
        assertEquals(Travel.Way.HERE, Travel.way(journal, Travel.Stop.FIORD, Optional.of(Travel.Stop.FIORD)));
        journal.travels = Optional.of(Travel.Paid.MUSZELKI);
        assertEquals(Travel.Way.OPEN, Travel.way(journal, Travel.Stop.FIORD, nowhere));
        assertEquals(Travel.Way.UNKNOWN, Travel.way(journal, Travel.Stop.MIASTO, nowhere));
        journal.home.stage = 0;
        assertEquals(Travel.Way.UNKNOWN, Travel.way(journal, Travel.Stop.DOM, nowhere));
    }

    @Test
    void everyIslandHasItsPostcard() {
        for (Island island : Island.values()) {
            Travel.Stop stop = Travel.Stop.of(island);
            assertEquals(island.name(), stop.name());
            assertEquals(island, Ports.pier(island).island());
        }
        assertEquals("Portu", Travel.Stop.PORT.to());
        assertEquals("Zamarzniętego Fiordu", Travel.Stop.FIORD.to());
        assertEquals("domu", Travel.Stop.DOM.to());
    }

    /** What was paid stays when the game is saved. */
    @Test
    void itIsSaved() {
        for (Travel.Paid paid : Travel.Paid.values()) {
            Journal journal = sailor();
            journal.travels = Optional.of(paid);
            Journal.Read read = Journal.read(journal.write());
            assertFalse(read.damaged());
            assertEquals(Optional.of(paid), read.journal().travels);
        }
        assertEquals(Optional.empty(), Journal.read(new Journal().write()).journal().travels);
    }
}
