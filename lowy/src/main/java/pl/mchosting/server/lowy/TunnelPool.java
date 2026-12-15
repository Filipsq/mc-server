package pl.mchosting.server.lowy;

import java.util.Map;

/** Active tunnel index to reserved seats. Sleeping tunnels do not need a runtime object. */
final class TunnelPool {
    static final int IDLE_SECONDS = 30;

    private TunnelPool() {}

    static int next(Map<Integer, Integer> seats) {
        int free = Integer.MAX_VALUE;
        for (var entry : seats.entrySet()) {
            if (Layout.hasRoom(entry.getValue())) {
                free = Math.min(free, entry.getKey());
            }
        }
        if (free != Integer.MAX_VALUE) {
            return free;
        }
        // Fill holes in the saved sequence before extending the world.
        int index = 0;
        while (seats.containsKey(index)) {
            index++;
        }
        return index;
    }
}
