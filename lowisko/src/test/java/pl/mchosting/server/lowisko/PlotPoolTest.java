package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Nobody shares a plot, friends live next to each other and the first settlement fills up before the second one. Without a house a
 * plot is only lent; with one it belongs to its owner, who may have chosen any free one for it.
 */
final class PlotPoolTest {

    private static final long NOW = 1_800_000_000;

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
        assertEquals(0, pool.free(0).count());
        assertEquals(49, pool.free(1).count());
    }

    @Test
    void theFirstOnesHaveTheMarketAndTheirBoatNearby() {
        int market = 0;
        for (UUID player : players(16)) {
            Plot plot = pool.take(player, Set.of());
            assertTrue(
                    plot.shore() <= 30, "the boat of house " + plot.label() + " lies " + plot.shore() + " blocks off");
            market += plot.market();
        }
        assertTrue(market / 16 < 125, "on average it is " + market / 16 + " blocks to the market");
        // The four behind the market have a long way around the harbour to their boats, so nobody is sent there.
        players(30).forEach(player -> pool.take(player, Set.of()));
        assertTrue(pool.owner(0).isEmpty() && pool.owner(3).isEmpty());
    }

    @Test
    void whoComesAgainKeepsThePlotAndAFreeOneGoesToTheNext() {
        List<UUID> players = players(30);
        players.forEach(player -> pool.take(player, Set.of()));
        Plot ninth = pool.of(players.get(9)).orElseThrow();
        Plot fourth = pool.of(players.get(4)).orElseThrow();
        assertEquals(pool.take(players.get(4), Set.of(players.get(20))), fourth);
        pool.release(players.get(9));
        pool.release(players.get(4));
        pool.release(players.get(4));
        assertTrue(
                pool.of(players.get(4)).isEmpty() && pool.owner(fourth.number()).isEmpty());
        assertEquals(fourth, pool.take(new UUID(8, 1), Set.of()));
        assertEquals(ninth, pool.take(new UUID(8, 2), Set.of()));
        assertEquals(new UUID(8, 1), pool.owner(fourth.number()).orElseThrow());
    }

    @Test
    void aFriendGetsTheNearestFreePlot() {
        List<UUID> players = players(60);
        players.forEach(player -> pool.take(player, Set.of()));
        // A friend in the full first settlement does not help; the one in the second does.
        UUID friend = players.get(55);
        Plot beside = pool.of(friend).orElseThrow();
        double least = pool.free(1)
                .mapToDouble(plot -> plot.away(beside.worldX(0.5, 0), beside.worldZ(0.5, 0)))
                .min()
                .orElseThrow();
        Plot plot = pool.take(new UUID(9, 1), Set.of(friend, new UUID(9, 9)));
        assertEquals(1, plot.settlement());
        assertEquals(least, plot.away(beside.worldX(0.5, 0), beside.worldZ(0.5, 0)), 1e-9);
        // As soon as a neighbour of the friend in the first settlement leaves, there is a nearer one.
        UUID old = pool.owner(3).orElseThrow();
        pool.release(pool.owner(2).orElseThrow());
        assertEquals(2, pool.take(new UUID(9, 2), Set.of(old)).number());
    }

    @Test
    void anyFreePlotCanBeChosen() {
        UUID player = new UUID(1, 1);
        UUID other = new UUID(1, 2);
        Plot first = pool.take(player, Set.of());
        assertTrue(pool.move(player, 37));
        assertEquals(37, pool.of(player).orElseThrow().number());
        assertTrue(pool.owner(first.number()).isEmpty());
        // Two want the same one: the first gets it, and the second stays where they were.
        Plot theirs = pool.take(other, Set.of());
        assertFalse(pool.move(other, 37));
        assertEquals(theirs, pool.of(other).orElseThrow());
        assertEquals(player, pool.owner(37).orElseThrow());
        // Their own one again is no mistake, and also somebody without any can choose.
        assertTrue(pool.move(player, 37));
        assertTrue(pool.move(new UUID(1, 3), 120));
        assertEquals(new UUID(1, 3), pool.owner(120).orElseThrow());
    }

    @Test
    void aPlotWithAHouseStaysWhenItsOwnerLeaves() {
        UUID player = new UUID(1, 1);
        pool.take(player, Set.of());
        pool.move(player, 22);
        pool.keep(player, "Ola", NOW, "");
        pool.release(player);
        assertEquals(22, pool.take(player, Set.of()).number());
        assertTrue(pool.owns(player));
        // It moves with them, and the old place is free for others.
        assertTrue(pool.move(player, 5));
        assertEquals(List.of(new PlotPool.Deed(5, player, "Ola", NOW, "")), List.copyOf(pool.deeds()));
        assertTrue(pool.move(new UUID(1, 2), 22));
        // Without a house it is lent again.
        pool.lend(player);
        pool.release(player);
        assertTrue(pool.of(player).isEmpty() && pool.owner(5).isEmpty());
    }

    @Test
    void aHouseNobodyComesBackToMakesRoomAfterAMonth() {
        List<UUID> players = players(3);
        for (int i = 0; i < 3; i++) {
            pool.take(players.get(i), Set.of());
            pool.keep(players.get(i), "Gracz" + i, NOW + i * 100L, "");
        }
        assertEquals(List.of(), pool.lapse(NOW + PlotPool.LAPSE, player -> false));
        // The first one plays right now, however long ago they came.
        assertEquals(
                List.of(players.get(1)),
                pool.lapse(NOW + PlotPool.LAPSE + 101, player -> player.equals(players.getFirst())));
        assertFalse(pool.owns(players.get(1)));
        assertTrue(pool.of(players.get(1)).isEmpty());
        assertTrue(pool.owns(players.get(2)) && pool.of(players.get(2)).isPresent());
        assertTrue(pool.owns(players.get(0)));
    }

    @Test
    void housesAreWhereTheyWereAfterARestart() {
        List<UUID> players = players(40);
        players.forEach(player -> pool.take(player, Set.of()));
        assertTrue(pool.write().isEmpty(), "nothing to save while plots are only lent");
        players.stream().skip(20).forEach(player -> pool.keep(player, "Gracz " + player, NOW, "twarz " + player));
        pool.move(players.get(25), 70);
        String saved = pool.write().orElseThrow();
        assertTrue(pool.write().isEmpty(), "saved a second time without a change");

        PlotPool again = new PlotPool();
        again.restore(saved);
        assertEquals(Set.copyOf(pool.deeds()), Set.copyOf(again.deeds()));
        assertEquals(20, again.deeds().size());
        assertTrue(again.of(players.get(3)).isEmpty());
        assertEquals(players.get(25), again.owner(70).orElseThrow());
        assertTrue(again.write().isEmpty(), "what was read does not have to be written");
    }

    @Test
    void whoCameBeforeTheFileWasReadMakesRoomForAHouse() {
        UUID early = new UUID(1, 1);
        UUID owner = new UUID(1, 2);
        UUID both = new UUID(1, 3);
        PlotPool before = new PlotPool();
        before.take(owner, Set.of());
        before.keep(owner, "Ola", NOW, "");
        before.move(both, 33);
        before.keep(both, "Kuba", NOW, "");
        String saved = before.write().orElseThrow();

        Plot lent = pool.take(early, Set.of());
        assertEquals(before.of(owner).orElseThrow(), lent);
        pool.take(both, Set.of());
        pool.restore(saved);
        assertEquals(lent, pool.of(owner).orElseThrow());
        assertEquals(33, pool.of(both).orElseThrow().number());
        assertTrue(pool.of(early).isEmpty());
        Plot next = pool.take(early, Set.of());
        assertFalse(next.equals(lent) || next.number() == 33);
    }

    @Test
    void aDamagedFileKeepsWhatCouldBeRead() {
        String good = "{\"number\":3,\"id\":\"" + new UUID(1, 1) + "\",\"name\":\"Ola\",\"seen\":5}";
        String twice = "{\"number\":3,\"id\":\"" + new UUID(1, 2) + "\",\"name\":\"Kuba\",\"seen\":5}";
        String far = "{\"number\":99999999,\"id\":\"" + new UUID(1, 4) + "\",\"name\":\"Ela\",\"seen\":5}";
        pool.restore("{\"plots\":[" + good + "," + twice + "," + far + "]}");
        assertEquals(List.of(new PlotPool.Deed(3, new UUID(1, 1), "Ola", 5, "")), pool.deeds());
        PlotPool other = new PlotPool();
        assertThrows(RuntimeException.class, () -> other.restore("{\"plots\":[" + good + ",{\"number\":4}]}"));
        assertEquals(1, other.deeds().size());
        assertThrows(RuntimeException.class, () -> other.restore("to nie jest plik"));
    }

    @Test
    void nobodyIsEverHomelessOrSharesAPlot() {
        Random random = new Random(4);
        List<UUID> players = players(80);
        for (int step = 0; step < 6000; step++) {
            UUID player = players.get(random.nextInt(players.size()));
            switch (random.nextInt(6)) {
                case 0 -> pool.take(player, Set.of(players.get(random.nextInt(80))));
                case 1 -> pool.release(player);
                case 2 -> pool.move(player, random.nextInt(120));
                case 3 -> pool.keep(player, "Gracz", NOW + step * 3600L, "");
                case 4 -> pool.lend(player);
                default -> pool.lapse(NOW + step * 3600L, one -> one.equals(player));
            }
            for (UUID one : players) {
                pool.of(one)
                        .ifPresent(plot ->
                                assertEquals(one, pool.owner(plot.number()).orElseThrow()));
                assertTrue(!pool.owns(one) || pool.of(one).isPresent());
            }
            assertEquals(
                    pool.deeds().size(),
                    pool.deeds().stream()
                            .sorted(Comparator.comparingInt(PlotPool.Deed::number))
                            .map(PlotPool.Deed::number)
                            .distinct()
                            .count());
            pool.deeds()
                    .forEach(deed ->
                            assertEquals(deed.owner(), pool.owner(deed.number()).orElseThrow()));
        }
    }
}
