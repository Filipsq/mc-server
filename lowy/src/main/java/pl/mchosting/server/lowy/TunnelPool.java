package pl.mchosting.server.lowy;

import java.util.Map;
import java.util.OptionalInt;

/**
 * Which copies of the map are awake: active tunnel index to reserved seats. One empty copy is always kept ready, so
 * nobody waits for a map (Fiq 2026-12-23). Sleeping tunnels do not need a runtime object.
 */
final class TunnelPool {
    /** An empty copy that is not the one in stock goes to sleep after this long. */
    static final int IDLE_SECONDS = 30;
    /** A copy with fewer free seats than this counts as full: the next one gets ready before its last hunter comes. */
    static final int ROOMY_SEATS = 2;

    private TunnelPool() {}

    /** The copy for the next hunter: with others if there is a seat, else the empty one, else one to wake or build. */
    static int next(Map<Integer, Integer> seats) {
        int shared = Integer.MAX_VALUE;
        int empty = Integer.MAX_VALUE;
        for (var entry : seats.entrySet()) {
            if (entry.getValue() == 0) {
                empty = Math.min(empty, entry.getKey());
            } else if (Layout.hasRoom(entry.getValue())) {
                shared = Math.min(shared, entry.getKey());
            }
        }
        if (shared != Integer.MAX_VALUE) {
            return shared;
        }
        return empty != Integer.MAX_VALUE ? empty : asleep(seats);
    }

    /** The copy for friends who move together: the empty one, else one with a seat for each. Nothing if none is ready. */
    static OptionalInt together(Map<Integer, Integer> seats, int friends) {
        OptionalInt empty = spare(seats);
        return empty.isPresent()
                ? empty
                : seats.entrySet().stream()
                        .filter(entry -> entry.getValue() + friends <= Layout.PLOT_COUNT)
                        .mapToInt(Map.Entry::getKey)
                        .min();
    }

    /** The first copy that is not awake. Fills holes in the saved sequence before extending the world. */
    static int asleep(Map<Integer, Integer> seats) {
        int index = 0;
        while (seats.containsKey(index)) {
            index++;
        }
        return index;
    }

    /** True when another copy has to get ready now: none is awake, or each has one free seat at most. */
    static boolean needsAnother(Map<Integer, Integer> seats) {
        return seats.values().stream().noneMatch(taken -> taken <= Layout.PLOT_COUNT - ROOMY_SEATS);
    }

    /** The empty copy that stays awake however long nobody comes; the other empty ones may go to sleep. */
    static OptionalInt spare(Map<Integer, Integer> seats) {
        return seats.entrySet().stream()
                .filter(entry -> entry.getValue() == 0)
                .mapToInt(Map.Entry::getKey)
                .min();
    }
}
