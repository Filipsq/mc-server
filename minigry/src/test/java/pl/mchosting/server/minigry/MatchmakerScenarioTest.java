package pl.mchosting.server.minigry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MatchmakerScenarioTest {

    private static final Instant T0 = Instant.parse("2026-11-27T18:00:00Z");
    private static final MatchmakingRules RULES = MatchmakingRules.DEFAULT;

    private static QueueEntry player(int rating, boolean newcomer, int joinedSecond) {
        return new QueueEntry(UUID.randomUUID(), rating, newcomer, T0.plusSeconds(joinedSecond));
    }

    private static Set<UUID> ids(List<QueueEntry> entries) {
        Set<UUID> ids = new HashSet<>();
        for (QueueEntry entry : entries) {
            ids.add(entry.playerId());
        }
        return ids;
    }

    @Test
    void fortyPlayersFormTwoFullMatchesThenWaitForTheLastOne() {
        Matchmaker queue = new Matchmaker(2, 16, RULES);
        List<QueueEntry> players = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            QueueEntry player = player(500, false, 0);
            players.add(player);
            queue.add(player);
        }

        List<QueueEntry> first = queue.nextMatch(T0).orElseThrow();
        List<QueueEntry> second = queue.nextMatch(T0).orElseThrow();
        assertEquals(16, first.size());
        assertEquals(16, second.size());
        assertTrue(queue.nextMatch(T0).isEmpty());

        List<QueueEntry> last = queue.nextMatch(T0.plus(RULES.fillWait())).orElseThrow();
        assertEquals(8, last.size());

        Set<UUID> matched = ids(first);
        matched.addAll(ids(second));
        matched.addAll(ids(last));
        assertEquals(ids(players), matched);
        assertEquals(40, matched.size());
    }

    @Test
    void removedPlayerNeverReachesAMatch() {
        Matchmaker queue = new Matchmaker(2, 2, RULES);
        QueueEntry removed = player(500, false, 0);
        QueueEntry first = player(500, false, 0);
        QueueEntry second = player(500, false, 0);
        queue.add(removed);
        queue.add(first);
        queue.add(second);

        assertTrue(queue.remove(removed.playerId()));
        Set<UUID> matched = ids(queue.nextMatch(T0).orElseThrow());
        assertFalse(matched.contains(removed.playerId()));
        assertEquals(Set.of(first.playerId(), second.playerId()), matched);
    }

    @Test
    void matchedPlayerCanJoinTheQueueAgain() {
        Matchmaker queue = new Matchmaker(2, 2, RULES);
        QueueEntry first = player(500, false, 0);
        QueueEntry second = player(500, false, 0);
        queue.add(first);
        queue.add(second);

        queue.nextMatch(T0).orElseThrow();
        assertFalse(queue.contains(first.playerId()));
        assertTrue(queue.add(first));
        assertTrue(queue.contains(first.playerId()));
    }

    @Test
    void distantRatingGroupsStaySeparate() {
        Matchmaker queue = new Matchmaker(2, 10, RULES);
        List<QueueEntry> low = new ArrayList<>();
        List<QueueEntry> high = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            QueueEntry lowPlayer = player(100, false, 0);
            QueueEntry highPlayer = player(900, false, 0);
            low.add(lowPlayer);
            high.add(highPlayer);
            queue.add(lowPlayer);
            queue.add(highPlayer);
        }

        Set<UUID> first = ids(queue.nextMatch(T0).orElseThrow());
        Set<UUID> second = ids(queue.nextMatch(T0).orElseThrow());
        assertEquals(10, first.size());
        assertEquals(10, second.size());
        assertTrue(Set.of(ids(low), ids(high)).contains(first));
        assertTrue(Set.of(ids(low), ids(high)).contains(second));
        assertFalse(first.equals(second));
    }

    @Test
    void newcomersAndVeteransGetSeparateMatches() {
        Matchmaker queue = new Matchmaker(2, 16, RULES);
        List<QueueEntry> newcomers = new ArrayList<>();
        List<QueueEntry> veterans = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            QueueEntry newcomer = player(500, true, 0);
            QueueEntry veteran = player(500, false, 0);
            newcomers.add(newcomer);
            veterans.add(veteran);
            queue.add(newcomer);
            queue.add(veteran);
        }

        Set<UUID> first = ids(queue.nextMatch(T0.plusSeconds(20)).orElseThrow());
        Set<UUID> second = ids(queue.nextMatch(T0.plusSeconds(20)).orElseThrow());
        assertEquals(Set.of(ids(newcomers), ids(veterans)), Set.of(first, second));
    }

    @Test
    void waitingBeforeJoiningIsZero() {
        QueueEntry entry = player(500, false, 10);
        assertEquals(Duration.ZERO, entry.waited(T0));
    }

    @Test
    void ratingWindowGrowsAtEachStep() {
        assertEquals(RULES.baseWindow(), RULES.window(Duration.ofSeconds(9)));
        assertEquals(RULES.baseWindow() + RULES.windowGrowth(), RULES.window(Duration.ofSeconds(10)));
        assertEquals(RULES.baseWindow() + 5 * RULES.windowGrowth(), RULES.window(Duration.ofSeconds(59)));
        assertEquals(Integer.MAX_VALUE, RULES.window(Duration.ofSeconds(60)));
    }
}
