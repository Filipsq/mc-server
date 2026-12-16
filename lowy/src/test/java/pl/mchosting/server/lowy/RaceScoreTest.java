package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigInteger;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RaceScoreTest {

    private static final YearMonth DECEMBER = YearMonth.of(2026, 12);
    private static final YearMonth JANUARY = YearMonth.of(2027, 1);

    @Test
    void newMonthStartsFromZeroAndKeepsTheLastOne() {
        RaceScore score = RaceScore.NONE.in(DECEMBER).plus(500).plus(-20);
        assertEquals(BigInteger.valueOf(500), score.earnedIn(DECEMBER));
        RaceScore january = score.in(JANUARY).plus(7);
        assertEquals(BigInteger.valueOf(7), january.earnedIn(JANUARY));
        assertEquals(BigInteger.valueOf(500), january.earnedIn(DECEMBER));
    }

    @Test
    void rebirthKeepsTheRaceButNotTheCoins() {
        Hunter hunter = Hunter.fresh();
        hunter.raceIn(DECEMBER);
        hunter.earn(1_000);
        hunter.addMoney(5_000); // crates and admins do not count
        assertEquals(BigInteger.valueOf(6_000), hunter.money());
        assertEquals(BigInteger.valueOf(1_000), hunter.race().earnedIn(DECEMBER));
    }

    @Test
    void winnerIsWhoEarnedMostThatMonth() {
        Ranking.Entry ala = entry("Ala", new RaceScore("2027-01", 10, "2026-12", 900));
        Ranking.Entry bob = entry("Bob", new RaceScore("2026-12", 1_200, "", 0));
        Ranking.Entry cyryl = entry("Cyryl", new RaceScore("2027-01", 50, "", 0));
        RaceWinners.Result december =
                RaceWinners.of(List.of(ala, bob, cyryl), DECEMBER).orElseThrow();
        assertEquals("Bob", december.winner());
        assertEquals("Ala", december.second());
        assertEquals(List.of(december), RaceWinners.decode(List.of(RaceWinners.encode(december))));
    }

    @Test
    void ranksAndPersistsCoinsBeyondLongWithoutLosingOneCoinDifferences() {
        BigInteger amount = BigInteger.TEN.pow(42);
        RaceScore score = RaceScore.NONE.in(DECEMBER).plus(amount);
        Ranking.Entry first = new Ranking.Entry(UUID.randomUUID(), "Z", amount.add(BigInteger.ONE), 0, score.plus(1));
        Ranking.Entry second = new Ranking.Entry(UUID.randomUUID(), "A", amount, 0, score);
        var entries = List.of(second, first);
        assertEquals(first, Ranking.byMoney(entries).getFirst());
        var result = RaceWinners.of(entries, DECEMBER).orElseThrow();
        assertEquals(first.playerId(), result.winnerId());
        assertEquals(amount.add(BigInteger.ONE), result.earned());
        assertEquals(List.of(result), RaceWinners.decode(List.of(RaceWinners.encode(result))));
        assertEquals(amount, score.in(JANUARY).earnedIn(DECEMBER));
    }

    private static Ranking.Entry entry(String name, RaceScore race) {
        return new Ranking.Entry(UUID.randomUUID(), name, 0, 0, race);
    }
}
