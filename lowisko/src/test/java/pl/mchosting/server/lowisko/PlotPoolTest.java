package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Plots are lent: nobody shares one, and those of the first settlement are used first. */
final class PlotPoolTest {

    private final PlotPool pool = new PlotPool();

    private List<UUID> players(int count) {
        List<UUID> players = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            players.add(new UUID(7, i));
        }
        return players;
    }

    @Test
    void theThirteenthPlayerOpensTheSecondSettlement() {
        List<UUID> players = players(13);
        Set<Integer> numbers = new HashSet<>();
        players.forEach(player -> numbers.add(pool.take(player).number()));
        assertEquals(13, numbers.size());
        assertEquals(1, pool.of(players.getLast()).orElseThrow().settlement());
        assertEquals(0, pool.of(players.get(11)).orElseThrow().settlement());
    }

    @Test
    void whoComesAgainKeepsThePlotAndAFreeOneGoesToTheNext() {
        List<UUID> players = players(30);
        players.forEach(pool::take);
        assertEquals(pool.take(players.get(4)), pool.of(players.get(4)).orElseThrow());
        pool.release(players.get(9));
        pool.release(players.get(4));
        pool.release(players.get(4));
        assertTrue(pool.of(players.get(4)).isEmpty() && pool.owner(4).isEmpty());
        assertEquals(4, pool.take(new UUID(8, 1)).number());
        assertEquals(9, pool.take(new UUID(8, 2)).number());
        assertEquals(30, pool.take(new UUID(8, 3)).number());
        assertEquals(new UUID(8, 1), pool.owner(4).orElseThrow());
    }
}
