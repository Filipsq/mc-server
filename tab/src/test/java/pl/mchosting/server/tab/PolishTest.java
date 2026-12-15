package pl.mchosting.server.tab;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;

class PolishTest {

    @Test
    void pluralForms() {
        assertEquals("gracz", Polish.plural(1, "gracz", "gracze", "graczy"));
        assertEquals("gracze", Polish.plural(3, "gracz", "gracze", "graczy"));
        assertEquals("graczy", Polish.plural(5, "gracz", "gracze", "graczy"));
        assertEquals("graczy", Polish.plural(12, "gracz", "gracze", "graczy"));
        assertEquals("gracze", Polish.plural(22, "gracz", "gracze", "graczy"));
        assertEquals("graczy", Polish.plural(0, "gracz", "gracze", "graczy"));
    }

    @Test
    void daysLeftCountsToday() {
        YearMonth december = YearMonth.of(2026, 12);
        assertEquals(17, Polish.daysLeft(LocalDate.of(2026, 12, 15), december));
        assertEquals(1, Polish.daysLeft(LocalDate.of(2026, 12, 31), december));
        assertEquals("ostatni dzień!", Polish.daysLeftText(1));
        assertEquals("zostały 2 dni", Polish.daysLeftText(2));
        assertEquals("zostało 17 dni", Polish.daysLeftText(17));
    }
}
