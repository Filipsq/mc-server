package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class SafariTest {
    @Test
    void existingGoldBooksKeepEveryBonus() {
        SpecimenBook book = new SpecimenBook();
        for (Species species : Species.values()) {
            if (!species.safari()) {
                book.record(new Specimen(species, Size.ZWYKLY, Finish.ZLOTY));
            }
        }
        SpecimenBook loaded = new SpecimenBook();
        loaded.decode(book.encode());
        assertEquals(Zone.values().length, loaded.pagesDone());
        assertEquals(Zone.values().length, loaded.goldPagesDone());
    }

    @Test
    void eventsRotateAndNeverDowngradeCoats() {
        Random random = new Random(12);
        Specimen rare = new Specimen(Species.SAFARI_LAS, Size.DUZY, Finish.GALAKTYCZNY);
        for (SafariEvent event : SafariEvent.values()) {
            assertNotEquals(event, SafariEvent.next(event, random));
            assertEquals(rare, event.reward(rare, random));
        }
        Specimen plain = new Specimen(Species.KROWA, Size.DUZY, Finish.ZWYKLY);
        assertEquals(Finish.SREBRNY, SafariEvent.GHOST.reward(plain, random).finish());
    }

    @Test
    void centralRouteStaysClearAcrossAllGates() {
        var blocks = MapPlan.blocks();
        assertTrue(blocks.stream().anyMatch(p -> p.z() == Layout.fieldsEndZ() + 1));
        assertTrue(blocks.stream()
                .noneMatch(p -> p.z() >= Layout.FIRST_ZONE_Z
                        && p.z() <= Layout.fieldsEndZ()
                        && Math.abs(p.x()) <= 8
                        && p.y() >= Layout.STAND_Y
                        && p.y() <= Layout.STAND_Y + 4));
    }
}
