package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class WelcomeMessageTest {

    private static final LocalDate END = LocalDate.of(2027, 1, 15);

    @Test
    void namesOnlyTheOpenGamesAndTheContest() {
        String text = String.join(
                "\n",
                WelcomeMessage.lines(
                        List.of("Łowcy Okazów", "Smecz!"),
                        Optional.of(new WelcomeMessage.Contest(
                                "Łowcy Okazów", "Minecraft Premium", "Liczą się monety.", END)),
                        LocalDate.of(2026, 12, 29)));
        assertTrue(text.contains("Łowcy Okazów, Smecz!"));
        assertTrue(text.contains("wygraj Minecraft Premium!"));
        assertTrue(text.contains("Trwa do <white>15 stycznia</white>"));
        assertTrue(text.contains("zostało 18 dni"));
        assertTrue(text.contains("Liczą się monety."));
    }

    @Test
    void saysNothingAboutAContestThatIsNotThere() {
        String text = String.join("\n", WelcomeMessage.lines(List.of(), Optional.empty(), LocalDate.of(2026, 12, 23)));
        assertFalse(text.contains("KONKURS"));
        assertTrue(text.contains("wybierz grę kompasem"));
    }

    @Test
    void countsTheDaysLeft() {
        assertEquals("zostały 2 dni", WelcomeMessage.left(LocalDate.of(2027, 1, 14), END));
        assertEquals("zostało 13 dni", WelcomeMessage.left(LocalDate.of(2027, 1, 3), END));
        assertEquals("<red>ostatni dzień</red>", WelcomeMessage.left(LocalDate.of(2027, 1, 15), END));
    }
}
