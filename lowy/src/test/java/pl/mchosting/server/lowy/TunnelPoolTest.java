package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class TunnelPoolTest {
    @Test
    void twoHundredArrivalsNeverOverbookOrSkipACopy() {
        Map<Integer, Integer> seats = new HashMap<>();
        for (int i = 0; i < 200; i++) {
            int tunnel = TunnelPool.next(seats);
            assertEquals(i / 5, tunnel);
            assertTrue(tunnel < Layout.MAX_ARENAS);
            assertTrue(seats.merge(tunnel, 1, Integer::sum) <= 5);
        }
        assertEquals(40, seats.size());
        assertEquals(5, seats.get(39));
        seats.put(33, 4);
        seats.remove(2);
        assertEquals(33, TunnelPool.next(seats));
        seats.put(33, 5);
        assertEquals(2, TunnelPool.next(seats));
        seats.put(2, 5);
        assertEquals(40, TunnelPool.next(seats));
    }

    @Test
    void sleepingCopiesReuseOffsetsAndNeverShareTickets() {
        int[] bounds = Layout.chunkBounds();
        assertTrue(bounds[2] < bounds[0] + Layout.arenaOffset(1) / 16);
        assertEquals(0, TunnelPool.next(Map.of()));
        assertEquals(1, TunnelPool.next(Map.of(0, 5, 2, 5)));
        assertEquals(1, TunnelPool.next(Map.of(0, 5, 1, 4, 2, 3)));
    }

    @Test
    void theNextCopyGetsReadyBeforeTheLastSeatIsTaken() {
        assertTrue(TunnelPool.needsAnother(Map.of()));
        assertFalse(TunnelPool.needsAnother(Map.of(0, 0)));
        assertFalse(TunnelPool.needsAnother(Map.of(0, 3)));
        assertTrue(TunnelPool.needsAnother(Map.of(0, 4)));
        assertTrue(TunnelPool.needsAnother(Map.of(0, 4, 1, 5)));
        assertFalse(TunnelPool.needsAnother(Map.of(0, 5, 1, 0)));
    }

    @Test
    void huntersMeetAndTheEmptyCopyStaysInStock() {
        assertEquals(1, TunnelPool.next(Map.of(0, 0, 1, 2)));
        assertEquals(0, TunnelPool.next(Map.of(0, 0, 1, 5)));
        assertEquals(OptionalInt.of(1), TunnelPool.spare(Map.of(0, 2, 1, 0, 2, 0, 3, 0)));
        assertEquals(OptionalInt.empty(), TunnelPool.spare(Map.of(0, 2)));
    }

    @Test
    void friendsMoveToTheEmptyCopyOrToOneWithRoomForBoth() {
        assertEquals(OptionalInt.of(2), TunnelPool.together(Map.of(0, 4, 1, 1, 2, 0), 2));
        assertEquals(OptionalInt.of(1), TunnelPool.together(Map.of(0, 4, 1, 3), 2));
        assertEquals(OptionalInt.empty(), TunnelPool.together(Map.of(0, 4, 1, 5), 2));
    }

    /** Hunters come one by one and leave: there is always a seat, and never more than one copy too many at rest. */
    @Test
    void nobodyWaitsWhileHuntersComeAndGo() {
        Map<Integer, Integer> seats = new HashMap<>();
        rest(seats);
        for (int i = 0; i < 60; i++) {
            int tunnel = TunnelPool.next(seats);
            assertTrue(seats.containsKey(tunnel), "hunter " + i + " has to wait");
            seats.merge(tunnel, 1, Integer::sum);
            rest(seats);
        }
        for (int i = 0; i < 60; i++) {
            int tunnel = seats.keySet().stream()
                    .filter(index -> seats.get(index) > 0)
                    .findFirst()
                    .orElseThrow();
            seats.merge(tunnel, -1, Integer::sum);
            rest(seats);
            assertTrue(seats.containsKey(TunnelPool.next(seats)));
        }
        assertEquals(1, seats.size());
    }

    /** What the game does between two arrivals. */
    private static void rest(Map<Integer, Integer> seats) {
        if (TunnelPool.needsAnother(seats)) {
            seats.put(TunnelPool.asleep(seats), 0);
        }
        OptionalInt spare = TunnelPool.spare(seats);
        seats.entrySet().removeIf(entry -> entry.getValue() == 0 && entry.getKey() != spare.orElseThrow());
    }
}
