package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class WelcomeMessageTest {

    private static final YearMonth DECEMBER = YearMonth.of(2026, 12);

    @Test
    void namesOnlyTheOpenGamesAndTheContest() {
        String text = String.join(
                "\n",
                WelcomeMessage.lines(
                        List.of("Łowcy Okazów", "Smecz!"),
                        Optional.of(new WelcomeMessage.Contest("Łowcy Okazów", "Minecraft Premium", DECEMBER)),
                        LocalDate.of(2026, 12, 23)));
        assertTrue(text.contains("Łowcy Okazów, Smecz!"));
        assertTrue(text.contains("wygraj Minecraft Premium!"));
        assertTrue(text.contains("1 stycznia"));
        assertTrue(text.contains("zostało 9 dni"));
    }

    @Test
    void saysNothingAboutAContestThatIsNotThere() {
        String text = String.join("\n", WelcomeMessage.lines(List.of(), Optional.empty(), LocalDate.of(2026, 12, 23)));
        assertFalse(text.contains("KONKURS"));
        assertTrue(text.contains("wybierz grę kompasem"));
    }

    @Test
    void countsTheDaysLeft() {
        assertEquals("zostały 2 dni", WelcomeMessage.left(LocalDate.of(2026, 12, 30), DECEMBER));
        assertEquals("zostało 13 dni", WelcomeMessage.left(LocalDate.of(2026, 12, 19), DECEMBER));
        assertEquals("<red>ostatni dzień</red>", WelcomeMessage.left(LocalDate.of(2026, 12, 31), DECEMBER));
    }
}
