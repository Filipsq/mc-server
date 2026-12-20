package pl.mchosting.server.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PendingMcoinsTest {

    @Test
    void ordersForOneNickAddUpWhateverTheLetterCase() {
        PendingMcoins pending = new PendingMcoins();
        pending.add("Fiq", 100);
        pending.add("fIQ", 50);
        assertEquals(150, pending.take("FIQ"));
        assertEquals(0, pending.take("fiq"));
        assertTrue(pending.isEmpty());
    }

    @Test
    void survivesWritingAndReading() {
        PendingMcoins pending = new PendingMcoins();
        pending.add("Gracz_1", 500);
        pending.add("Ktos", 20);
        PendingMcoins read = PendingMcoins.read(pending.write());
        assertEquals(500, read.take("gracz_1"));
        assertEquals(20, read.take("ktos"));
        assertTrue(read.isEmpty());
    }

    @Test
    void skipsBrokenLines() {
        PendingMcoins read = PendingMcoins.read("ok=10\n=5\nbad\nzle=abc\n\nok=1\n");
        assertEquals(11, read.take("ok"));
        assertTrue(read.isEmpty());
    }
}
