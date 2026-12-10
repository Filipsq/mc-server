package pl.mchosting.server.minigry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LeaderboardTest {

    private static Leaderboard.Entry entry(UUID playerId, String name, long millis, long setAt) {
        return new Leaderboard.Entry(playerId, name, millis, setAt);
    }

    @Test
    void ranksFasterTimesAndKeepsOneEntryPerPlayer() {
        Leaderboard board = new Leaderboard(List.of());
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();

        Leaderboard.Entry aliceFirst = entry(alice, "Alice", 20_000, 100);
        assertEquals(1, board.submit(aliceFirst));

        Leaderboard.Entry bobFaster = entry(bob, "Bob", 15_000, 200);
        assertEquals(1, board.submit(bobFaster));
        assertEquals(List.of(bobFaster, aliceFirst), board.entries());

        assertEquals(0, board.submit(entry(alice, "Alice", 25_000, 300)));
        assertEquals(List.of(bobFaster, aliceFirst), board.entries());

        Leaderboard.Entry aliceRecord = entry(alice, "Alice", 12_000, 400);
        assertEquals(1, board.submit(aliceRecord));
        assertEquals(List.of(aliceRecord, bobFaster), board.entries());
    }

    @Test
    void equalTimesKeepEarlierTimestampAhead() {
        Leaderboard board = new Leaderboard(List.of());
        Leaderboard.Entry earlier = entry(UUID.randomUUID(), "Gracz1", 10_000, 100);
        Leaderboard.Entry later = entry(UUID.randomUUID(), "Gracz2", 10_000, 200);

        assertEquals(1, board.submit(later));
        assertEquals(1, board.submit(earlier));
        assertEquals(List.of(earlier, later), board.entries());
    }

    @Test
    void capsBoardAtTenEntriesAndMatchesWouldPlace() {
        Leaderboard board = new Leaderboard(List.of());
        for (int i = 1; i <= Leaderboard.SIZE; i++) {
            board.submit(entry(UUID.randomUUID(), "P" + i, i * 1_000L, i));
        }
        assertEquals(Leaderboard.SIZE, board.entries().size());
        assertFalse(board.wouldPlace(10_500));
        assertFalse(board.wouldPlace(10_000));
        assertTrue(board.wouldPlace(9_500));

        assertEquals(0, board.submit(entry(UUID.randomUUID(), "Slow", 10_500, 99)));
        assertEquals(Leaderboard.SIZE, board.entries().size());

        Leaderboard.Entry contender = entry(UUID.randomUUID(), "Fast", 9_500, 100);
        assertEquals(10, board.submit(contender));
        assertEquals(Leaderboard.SIZE, board.entries().size());
        assertEquals(contender, board.entries().getLast());
    }

    @Test
    void constructorSortsAndDeduplicatesInput() {
        UUID same = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        Leaderboard.Entry slowSame = entry(same, "Ala", 30_000, 10);
        Leaderboard.Entry fastSame = entry(same, "Ala", 15_000, 20);
        Leaderboard.Entry middleOther = entry(other, "Jan", 20_000, 30);

        Leaderboard board = new Leaderboard(List.of(slowSame, middleOther, fastSame));
        assertEquals(List.of(fastSame, middleOther), board.entries());
    }

    @Test
    void entryRejectsZeroOrNegativeTime() {
        UUID id = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class, () -> entry(id, "Ala", 0, 1));
        assertThrows(IllegalArgumentException.class, () -> entry(id, "Ala", -5, 1));
    }
}
