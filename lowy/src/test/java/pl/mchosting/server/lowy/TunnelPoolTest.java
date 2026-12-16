package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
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
}
