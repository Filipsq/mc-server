package pl.mchosting.server.tab;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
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
        LocalDate lastDay = LocalDate.of(2027, 1, 15);
        assertEquals("15 stycznia", Polish.day(lastDay));
        assertEquals(18, Polish.daysLeft(LocalDate.of(2026, 12, 29), lastDay));
        assertEquals(1, Polish.daysLeft(LocalDate.of(2027, 1, 15), lastDay));
        assertEquals("ostatni dzień!", Polish.daysLeftText(1));
        assertEquals("zostały 2 dni", Polish.daysLeftText(2));
        assertEquals("zostało 17 dni", Polish.daysLeftText(17));
    }
}
