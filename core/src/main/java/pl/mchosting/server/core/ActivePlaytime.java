package pl.mchosting.server.core;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import pl.mchosting.server.api.AccountXp;

/**
 * Counts minutes of active play: a minute counts when the player's position or view changed since the
 * minute before, so standing still (AFK) gives nothing. Every {@link AccountXp#PLAYTIME_MINUTES} active
 * minutes earn {@link AccountXp#PLAYTIME} account XP.
 */
final class ActivePlaytime {

    private record State(long lastPose, int minutes) {}

    private final Map<UUID, State> players = new HashMap<>();

    /**
     * One minute passed for the player.
     *
     * @param pose a number that changes when the player moves or looks around
     * @return XP earned now, 0 most of the time
     */
    long minute(UUID playerId, long pose) {
        State before = players.get(playerId);
        if (before == null) {
            players.put(playerId, new State(pose, 0));
            return 0;
        }
        int minutes = before.minutes() + (before.lastPose() != pose ? 1 : 0);
        long xp = 0;
        if (minutes >= AccountXp.PLAYTIME_MINUTES) {
            minutes -= AccountXp.PLAYTIME_MINUTES;
            xp = AccountXp.PLAYTIME;
        }
        players.put(playerId, new State(pose, minutes));
        return xp;
    }

    /** Drops players who left; their minutes start again from zero next time. */
    void keepOnly(Set<UUID> online) {
        players.keySet().retainAll(online);
    }
}
