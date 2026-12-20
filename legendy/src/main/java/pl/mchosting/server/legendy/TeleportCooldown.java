package pl.mchosting.server.legendy;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Per player pause between two compass jumps, so the compass cannot be spammed. */
final class TeleportCooldown {
    static final long DEFAULT_MILLIS = 2000;

    private final long millis;
    private final Map<UUID, Long> ready = new HashMap<>();

    TeleportCooldown(long millis) {
        this.millis = millis;
    }

    /** Milliseconds until {@code id} may jump again (0: now). */
    long remaining(UUID id, long now) {
        return Math.max(0, ready.getOrDefault(id, 0L) - now);
    }

    /** Records a jump at {@code now}. */
    void use(UUID id, long now) {
        ready.put(id, now + millis);
    }

    /** Jumps if allowed; true when the jump may happen. */
    boolean tryUse(UUID id, long now) {
        if (remaining(id, now) > 0) return false;
        use(id, now);
        return true;
    }

    void forget(UUID id) {
        ready.remove(id);
    }

    /** Whole seconds to show for {@code millis} left (rounded up, at least 1). */
    static int seconds(long millis) {
        return (int) Math.max(1, (millis + 999) / 1000);
    }
}
