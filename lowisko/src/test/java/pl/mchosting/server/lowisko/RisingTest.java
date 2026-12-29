package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class RisingTest {

    @ParameterizedTest
    @EnumSource
    void everyBoatComesUpFromBelowAndThenLiesStill(Boat boat) {
        double tall = BoatLook.of(boat).height();
        Rising rising = Rising.of(tall);
        assertTrue(tall + rising.height() < 0, "the top looks out before it begins: " + rising.height());
        assertTrue(rising.lasts() >= 20 && rising.lasts() <= 60, "it takes " + rising.lasts() + " ticks");
        double before = rising.height();
        double pace = 0;
        double nose = rising.nose();
        double highest = -99;
        int breaks = 0;
        int ticks = 0;
        while (rising.on()) {
            breaks += rising.tick() ? 1 : 0;
            ticks++;
            double now = rising.height() - before;
            assertTrue(Math.abs(now) < 0.75, "it jumps by " + now + " in tick " + ticks);
            assertTrue(Math.abs(now - pace) < 0.16, "it jerks by " + (now - pace) + " in tick " + ticks);
            assertTrue(Math.abs(rising.nose() - nose) < 2, "the bow jumps in tick " + ticks);
            before = rising.height();
            nose = rising.nose();
            pace = now;
            highest = Math.max(highest, before);
        }
        assertEquals(rising.lasts(), ticks);
        assertEquals(1, breaks, "one splash");
        assertTrue(highest > 0.25 && highest < 0.4, "it leaps a little over the water: " + highest);
        assertEquals(0, rising.height(), 1e-9);
        assertEquals(0, rising.nose(), 1e-9);
    }

    @Test
    void aBoatThatIsThereAlreadyDoesNotMove() {
        Rising rising = Rising.done();
        assertFalse(rising.on());
        assertEquals(0, rising.height());
        assertEquals(0, rising.nose());
    }
}
