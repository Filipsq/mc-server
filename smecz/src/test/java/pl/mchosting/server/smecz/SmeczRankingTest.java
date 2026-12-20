package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SmeczRankingTest {

    private static final UUID ANNA = new UUID(1, 1);
    private static final UUID BOLEK = new UUID(2, 2);
    private static final UUID CELA = new UUID(3, 3);

    @Test
    void winsCountOnlyAgainstPlayers() {
        SmeczRanking ranking = new SmeczRanking();

        ranking.played(ANNA, "Anna", false, true, 40);
        SmeczRanking.Entry entry = ranking.played(ANNA, "Anna", true, true, 30);

        assertEquals(1, entry.wins());
        assertEquals(1, entry.games());
        assertEquals(40, entry.bestSpike());
    }

    @Test
    void boardsAreSortedAndSkipEmptyRows() {
        SmeczRanking ranking = new SmeczRanking();
        ranking.played(ANNA, "Anna", true, true, 50);
        ranking.played(ANNA, "Anna", true, true, 0);
        ranking.played(BOLEK, "Bolek", true, true, 70);
        ranking.played(CELA, "Cela", true, false, 0);

        assertEquals(
                List.of(ANNA, BOLEK),
                ranking.topWins(10).stream().map(SmeczRanking.Entry::id).toList());
        assertEquals(
                List.of(BOLEK, ANNA),
                ranking.topSpikes(10).stream().map(SmeczRanking.Entry::id).toList());
        assertEquals(1, ranking.placeByWins(ANNA).orElseThrow());
        assertEquals(2, ranking.placeByWins(BOLEK).orElseThrow());
        assertTrue(ranking.placeByWins(CELA).isEmpty());
    }

    @Test
    void savedLinesComeBackAndAddToNewNumbers() {
        SmeczRanking saved = new SmeczRanking();
        saved.played(ANNA, "Anna", true, true, 55);
        List<String> lines = saved.lines();

        SmeczRanking ranking = new SmeczRanking();
        ranking.played(ANNA, "Anna", true, true, 40);
        ranking.merge(lines);
        ranking.merge(List.of("zepsuta linia", ""));

        SmeczRanking.Entry anna = ranking.of(ANNA).orElseThrow();
        assertEquals(2, anna.wins());
        assertEquals(55, anna.bestSpike());
    }

    @Test
    void extraColumnsFromNewerVersionsAreIgnored() {
        SmeczRanking ranking = new SmeczRanking();
        ranking.merge(List.of(ANNA + "\tAnna\t3\t5\t61\t1200\t4\tcos-nowego"));

        assertEquals(3, ranking.of(ANNA).orElseThrow().wins());
    }

    @Test
    void earlyWalkoverGivesTheWinnerNothingButStillCostsTheLeaver() {
        SmeczRanking ranking = new SmeczRanking();

        SmeczRanking.RankedResult result = ranking.ranked(ANNA, "Anna", BOLEK, "Bolek", false);

        assertEquals(0, result.winnerChange());
        assertEquals(-SmeczRanking.K / 2, result.loserChange());
        assertEquals(SmeczRanking.START_RATING, ranking.of(ANNA).orElseThrow().rating());
    }

    @Test
    void rankedWinTakesPointsAndLeaguesFollow() {
        SmeczRanking ranking = new SmeczRanking();

        SmeczRanking.RankedResult result = ranking.ranked(ANNA, "Anna", BOLEK, "Bolek", true);

        assertEquals(SmeczRanking.K / 2, result.winnerChange());
        assertEquals(-SmeczRanking.K / 2, result.loserChange());
        assertEquals(
                SmeczRanking.START_RATING + 16, ranking.of(ANNA).orElseThrow().rating());
        assertEquals(1, ranking.of(BOLEK).orElseThrow().rankedGames());
        assertEquals(
                List.of(ANNA, BOLEK),
                ranking.topRating(10).stream().map(SmeczRanking.Entry::id).toList());
        assertEquals(SmeczRanking.League.BRAZ, SmeczRanking.League.of(1099));
        assertEquals(SmeczRanking.League.SREBRO, SmeczRanking.League.of(1100));
        assertEquals(SmeczRanking.League.MISTRZ, SmeczRanking.League.of(5000));
    }

    @Test
    void beatingAStrongerPlayerGivesMorePoints() {
        int upset = SmeczRanking.ratingChange(1000, 1400, true);
        int expected = SmeczRanking.ratingChange(1400, 1000, true);

        assertTrue(upset > expected);
        assertTrue(expected >= 1);
        assertTrue(SmeczRanking.ratingChange(1400, 1000, false) < SmeczRanking.ratingChange(1000, 1400, false));
    }

    @Test
    void ratingIsSavedAndOldLinesStartAtTheStartRating() {
        SmeczRanking saved = new SmeczRanking();
        saved.ranked(ANNA, "Anna", BOLEK, "Bolek", true);
        SmeczRanking ranking = new SmeczRanking();
        ranking.merge(saved.lines());
        ranking.merge(List.of(CELA + "\tCela\t1\t1\t0"));

        assertEquals(
                SmeczRanking.START_RATING + 16, ranking.of(ANNA).orElseThrow().rating());
        assertEquals(SmeczRanking.START_RATING, ranking.of(CELA).orElseThrow().rating());
    }
}
