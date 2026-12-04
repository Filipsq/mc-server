package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void formatsNumbersWithPolishUnits() {
        assertEquals("0", Money.format(0));
        assertEquals("999", Money.format(999));
        assertEquals("1 tys.", Money.format(1_000));
        assertEquals("1,2 tys.", Money.format(1_234));
        assertEquals("99,9 tys.", Money.format(99_999));
        assertEquals("123 tys.", Money.format(123_456));
        assertEquals("1,5 mln", Money.format(1_500_000));
        assertEquals("12,3 mld", Money.format(12_340_000_000L));
        assertEquals("9,2 tryl.", Money.format(Long.MAX_VALUE));
        assertEquals("-1,2 tys.", Money.format(-1_234));
    }

    @Test
    void addClampsOverflow() {
        assertEquals(150, Money.add(100, 50));
        assertEquals(Long.MAX_VALUE, Money.add(Long.MAX_VALUE, 1));
    }

    @Test
    void timesClampsOverflowAndRejectsNegative() {
        assertEquals(600, Money.times(20, 30));
        assertEquals(0, Money.times(0, Long.MAX_VALUE));
        assertEquals(Long.MAX_VALUE, Money.times(Long.MAX_VALUE, 2));
        assertThrows(IllegalArgumentException.class, () -> Money.times(-1, 5));
        assertThrows(IllegalArgumentException.class, () -> Money.times(5, -1));
    }
}
