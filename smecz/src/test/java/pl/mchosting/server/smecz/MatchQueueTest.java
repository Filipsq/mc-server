package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MatchQueueTest {

    @Test
    void startsWhenBothTeamsAreFull() {
        MatchQueue queue = new MatchQueue();
        List<UUID> players = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        for (int i = 0; i < 3; i++) {
            queue.join(players.get(i), Mode.DUO);
        }
        assertTrue(queue.poll(Mode.DUO).isEmpty());

        queue.join(players.get(3), Mode.DUO);
        MatchQueue.Teams teams = queue.poll(Mode.DUO).orElseThrow();

        assertEquals(List.of(players.get(0), players.get(2)), teams.blue());
        assertEquals(List.of(players.get(1), players.get(3)), teams.red());
        assertEquals(0, queue.waiting(Mode.DUO));
    }

    @Test
    void joiningAnotherQueueLeavesTheFirst() {
        MatchQueue queue = new MatchQueue();
        UUID player = UUID.randomUUID();
        queue.join(player, Mode.SOLO);
        queue.join(player, Mode.TRIO);

        assertEquals(0, queue.waiting(Mode.SOLO));
        assertEquals(Mode.TRIO, queue.modeOf(player).orElseThrow());
    }
}
