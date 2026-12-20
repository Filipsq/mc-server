package pl.mchosting.server.kosmetyki;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The "do you really buy it?" windows: what each player is asked about and since when. A "yes" counts
 * once, and only after a short moment, so a quick double click on "buy" (whose second click lands on
 * "yes" in the same place) never buys without really being asked. Plain logic, no Bukkit; main thread
 * only.
 */
final class Confirmations<T> {

    /** A "yes" sooner than this after the window opened is a leftover of the click that opened it. */
    static final long MIN_MILLIS = 400;

    private record Asked<T>(T what, long sinceMillis) {}

    private final Map<UUID, Asked<T>> asked = new HashMap<>();

    /** The player now looks at the window asking about {@code what}. */
    void ask(UUID player, T what, long nowMillis) {
        asked.put(player, new Asked<>(what, nowMillis));
    }

    /**
     * Whether this "yes" buys {@code what}: true once for the window that asks about it, never in its
     * first {@link #MIN_MILLIS} (then the window keeps asking).
     */
    boolean confirm(UUID player, T what, long nowMillis) {
        Asked<T> current = asked.get(player);
        if (current == null || !current.what().equals(what) || nowMillis - current.sinceMillis() < MIN_MILLIS) {
            return false;
        }
        asked.remove(player);
        return true;
    }

    void forget(UUID player) {
        asked.remove(player);
    }
}
