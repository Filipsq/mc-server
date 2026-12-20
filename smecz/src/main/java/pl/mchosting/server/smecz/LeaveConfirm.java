package pl.mchosting.server.smecz;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Leaving a match takes two right clicks on the barrier close together. A right click is also the
 * set, so one stray click after scrolling to the last slot must never end a (ranked) match.
 */
final class LeaveConfirm {

    static final long WINDOW_MILLIS = 3000;

    private final Map<UUID, Long> armed = new HashMap<>();

    /** True when this click confirms an earlier one; false when it only asks for the second click. */
    boolean click(UUID player, long nowMillis) {
        armed.values().removeIf(first -> nowMillis - first > WINDOW_MILLIS);
        if (armed.remove(player) != null) {
            return true;
        }
        armed.put(player, nowMillis);
        return false;
    }
}
