package pl.mchosting.server.tab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.PrizeRace;

class TabTextTest {

    private static final LocalDate END = LocalDate.of(2027, 1, 15);
    private static final PrizeRace.Standing ALA = new PrizeRace.Standing(1, new UUID(0, 1), "Ala", 900);

    @Test
    void aRunningContestShowsItsEndAndItsRule() {
        TabText.Mini body = body(Optional.of(END), Optional.empty(), LocalDate.of(2026, 12, 29));
        assertTrue(body.text().contains("Trwa do <white>15 stycznia</white>"));
        assertTrue(body.text().contains("zostało 18 dni"));
        assertTrue(body.text().contains("Liczą się monety."));
        assertEquals("Ala", body.values().get("p0"));
    }

    @Test
    void aBreakShowsOnlyWhoWon() {
        TabText.Mini body =
                body(Optional.empty(), Optional.of(new PrizeRace.Winner(END, ALA)), LocalDate.of(2027, 1, 30));
        assertTrue(body.text().contains("Konkurs zakończony! Wygrywa"));
        assertEquals("Ala", body.values().get("w"));
        assertFalse(body.text().contains("Trwa do"));
        assertFalse(body.text().contains("Zarabiaj"));
    }

    @Test
    void theLastWinnerStaysAWeekIntoTheNextContest() {
        Optional<PrizeRace.Winner> winner = Optional.of(new PrizeRace.Winner(LocalDate.of(2027, 2, 28), ALA));
        Optional<LocalDate> march = Optional.of(LocalDate.of(2027, 3, 31));
        assertTrue(body(march, winner, LocalDate.of(2027, 3, 7)).values().containsKey("w"));
        assertFalse(body(march, winner, LocalDate.of(2027, 3, 8)).values().containsKey("w"));
    }

    private static TabText.Mini body(Optional<LocalDate> lastDay, Optional<PrizeRace.Winner> winner, LocalDate today) {
        TabText.RaceView race = new TabText.RaceView(
                "Łowcy Okazów",
                "Minecraft Premium",
                "Liczą się monety.",
                lastDay,
                lastDay.isPresent() ? List.of(ALA) : List.of(),
                Optional.empty(),
                winner,
                BigInteger::toString);
        return TabText.footerBody(new TabText.Footer(Optional.of(race), Optional.empty(), 0, 20, today, false));
    }
}
