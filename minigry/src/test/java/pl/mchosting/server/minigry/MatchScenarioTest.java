package pl.mchosting.server.minigry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.MatchResult;

class MatchScenarioTest {

    private static Match running(List<UUID> players) {
        Match match = new Match(players, 2, 1);
        match.tickCountdown();
        return match;
    }

    @Test
    void sixteenPlayersReceiveEveryPlacementExactlyOnce() {
        List<UUID> players = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            players.add(UUID.randomUUID());
        }
        Match match = running(players);

        for (int i = 0; i < 15; i++) {
            assertEquals(16 - i, match.eliminate(players.get(i), null).orElseThrow());
        }

        Map<UUID, MatchResult> results = match.results();
        assertEquals(16, results.size());
        assertEquals(1, results.get(players.get(15)).placement());
        for (int i = 0; i < 15; i++) {
            assertEquals(16 - i, results.get(players.get(i)).placement());
        }
        assertEquals(
                16,
                results.values().stream()
                        .map(MatchResult::placement)
                        .collect(java.util.stream.Collectors.toSet())
                        .size());
        assertTrue(results.values().stream().allMatch(result -> result.players() == 16));
    }

    @Test
    void playerLeavingDuringCountdownDoesNotGetAResult() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID leaving = UUID.randomUUID();
        Match match = new Match(List.of(first, second, leaving), 2, 1);

        match.eliminate(leaving, null);
        match.tickCountdown();

        assertEquals(2, match.starters());
        assertFalse(match.results().containsKey(leaving));
    }

    @Test
    void killerGetsCreditForEachElimination() {
        UUID killer = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID third = UUID.randomUUID();
        UUID fourth = UUID.randomUUID();
        UUID last = UUID.randomUUID();
        Match match = running(List.of(killer, second, third, fourth, last));

        match.eliminate(second, killer);
        match.eliminate(third, killer);
        match.eliminate(fourth, killer);
        match.eliminate(last, null);

        assertEquals(3, match.kills(killer));
        assertEquals(killer, match.winner().orElseThrow());
        assertEquals(new MatchResult(5, 1, 3), match.results().get(killer));
    }

    @Test
    void timeoutCanOnlyEndARunningMatch() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        Match countdown = new Match(List.of(first, second), 2, 1);
        assertThrows(IllegalStateException.class, countdown::endByTimeout);

        Match ended = running(List.of(first, second));
        ended.eliminate(first, null);
        assertThrows(IllegalStateException.class, ended::endByTimeout);
    }

    @Test
    void matchPointsUseTheExpectedFractions() {
        assertEquals(500, SkillRating.matchPoints(3, 2));
        assertEquals(667, SkillRating.matchPoints(4, 2));
        assertEquals(333, SkillRating.matchPoints(4, 3));
    }
}
