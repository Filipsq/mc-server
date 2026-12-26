package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Plots are lent: nobody shares one, friends live next to each other and the first settlement fills up before the second one. */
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
    void fiftyPlayersLiveTogetherAndTheNextOpensTheSecondSettlement() {
        List<UUID> players = players(51);
        Set<Integer> numbers = new HashSet<>();
        players.forEach(player -> numbers.add(pool.take(player, Set.of()).number()));
        assertEquals(51, numbers.size());
        assertEquals(1, pool.of(players.getLast()).orElseThrow().settlement());
        assertEquals(0, pool.of(players.get(49)).orElseThrow().settlement());
    }

    @Test
    void whoComesAgainKeepsThePlotAndAFreeOneGoesToTheNext() {
        List<UUID> players = players(30);
        players.forEach(player -> pool.take(player, Set.of()));
        assertEquals(
                pool.take(players.get(4), Set.of(players.get(20))),
                pool.of(players.get(4)).orElseThrow());
        pool.release(players.get(9));
        pool.release(players.get(4));
        pool.release(players.get(4));
        assertTrue(pool.of(players.get(4)).isEmpty() && pool.owner(4).isEmpty());
        assertEquals(4, pool.take(new UUID(8, 1), Set.of()).number());
        assertEquals(9, pool.take(new UUID(8, 2), Set.of()).number());
        assertEquals(30, pool.take(new UUID(8, 3), Set.of()).number());
        assertEquals(new UUID(8, 1), pool.owner(4).orElseThrow());
    }

    @Test
    void aFriendGetsTheNearestFreePlot() {
        List<UUID> players = players(60);
        players.forEach(player -> pool.take(player, Set.of()));
        // A friend in the full first settlement does not help; the one in the second does.
        UUID friend = players.get(55);
        Plot plot = pool.take(new UUID(9, 1), Set.of(friend, new UUID(9, 9)));
        Plot beside = pool.of(friend).orElseThrow();
        assertEquals(1, plot.settlement());
        double away = plot.away(beside.worldX(0.5, 0), beside.worldZ(0.5, 0));
        for (int number = Plot.PLACES; number < 2 * Plot.PLACES; number++) {
            Plot other = new Plot(number);
            if (pool.owner(number).isEmpty()) {
                assertTrue(other.away(beside.worldX(0.5, 0), beside.worldZ(0.5, 0)) >= away, "plot " + number);
            }
        }
        // As soon as a neighbour of the friend in the first settlement leaves, there is a nearer one.
        UUID old = players.get(3);
        pool.release(players.get(2));
        assertEquals(2, pool.take(new UUID(9, 2), Set.of(old)).number());
    }
}
