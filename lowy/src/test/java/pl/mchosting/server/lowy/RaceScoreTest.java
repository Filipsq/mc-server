package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigInteger;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RaceScoreTest {

    private static final YearMonth MARCH = YearMonth.of(2027, 3);
    private static final YearMonth APRIL = YearMonth.of(2027, 4);

    @Test
    void newMonthStartsFromZeroAndKeepsTheLastOne() {
        RaceScore score = RaceScore.NONE.in(MARCH).plus(500).plus(-20);
        assertEquals(BigInteger.valueOf(500), score.earnedIn(MARCH));
        RaceScore april = score.in(APRIL).plus(7);
        assertEquals(BigInteger.valueOf(7), april.earnedIn(APRIL));
        assertEquals(BigInteger.valueOf(500), april.earnedIn(MARCH));
    }

    @Test
    void rebirthKeepsTheRaceButNotTheCoins() {
        Hunter hunter = Hunter.fresh();
        hunter.raceIn(MARCH);
        hunter.earn(1_000);
        hunter.addMoney(5_000); // crates and admins do not count
        assertEquals(BigInteger.valueOf(6_000), hunter.money());
        assertEquals(BigInteger.valueOf(1_000), hunter.race().earnedIn(MARCH));
    }

    @Test
    void winnerIsWhoEarnedMostThatMonth() {
        Ranking.Entry ala = entry("Ala", new RaceScore("2027-04", 10, "2027-03", 900));
        Ranking.Entry bob = entry("Bob", new RaceScore("2027-03", 1_200, "", 0));
        Ranking.Entry cyryl = entry("Cyryl", new RaceScore("2027-04", 50, "", 0));
        RaceWinners.Result march =
                RaceWinners.of(List.of(ala, bob, cyryl), MARCH).orElseThrow();
        assertEquals("Bob", march.winner());
        assertEquals("Ala", march.second());
        assertEquals(List.of(march), RaceWinners.decode(List.of(RaceWinners.encode(march))));
    }

    @Test
    void ranksAndPersistsCoinsBeyondLongWithoutLosingOneCoinDifferences() {
        BigInteger amount = BigInteger.TEN.pow(42);
        RaceScore score = RaceScore.NONE.in(MARCH).plus(amount);
        Ranking.Entry first = new Ranking.Entry(UUID.randomUUID(), "Z", amount.add(BigInteger.ONE), 0, score.plus(1));
        Ranking.Entry second = new Ranking.Entry(UUID.randomUUID(), "A", amount, 0, score);
        var entries = List.of(second, first);
        assertEquals(first, Ranking.byMoney(entries).getFirst());
        var result = RaceWinners.of(entries, MARCH).orElseThrow();
        assertEquals(first.playerId(), result.winnerId());
        assertEquals(amount.add(BigInteger.ONE), result.score());
        assertEquals(List.of(result), RaceWinners.decode(List.of(RaceWinners.encode(result))));
        assertEquals(amount, score.in(APRIL).earnedIn(MARCH));
    }

    /** Fiq 29.12.2026: the contest until 15 January goes to the most coins a player has at its end. */
    @Test
    void theLongContestIsWonByTheCoinsAPlayerHas() {
        YearMonth december = YearMonth.of(2026, 12);
        Ranking.Entry earner =
                new Ranking.Entry(UUID.randomUUID(), "Ala", 5, 0, new RaceScore("2026-12", 9_000, "", 0));
        Ranking.Entry saver = new Ranking.Entry(UUID.randomUUID(), "Bob", 700, 0, RaceScore.NONE);
        Ranking.Entry broke = new Ranking.Entry(UUID.randomUUID(), "Cyryl", 0, 90, new RaceScore("2026-12", 80, "", 0));
        List<Ranking.Entry> entries = List.of(earner, broke, saver);
        assertEquals(List.of(saver, earner), Ranking.race(entries, december));
        RaceWinners.Result result = RaceWinners.of(entries, december).orElseThrow();
        assertEquals("Bob", result.winner());
        assertEquals(BigInteger.valueOf(700), result.score());
        assertEquals("Ala", result.second());
        assertEquals("", result.third());
    }

    private static Ranking.Entry entry(String name, RaceScore race) {
        return new Ranking.Entry(UUID.randomUUID(), name, 0, 0, race);
    }
}
