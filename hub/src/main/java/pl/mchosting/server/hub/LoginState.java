package pl.mchosting.server.hub;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Require two authenticated samples five ticks apart before issuing the hotbar once. */
final class LoginState {
    private final Map<UUID, Boolean> sessions = new HashMap<>();

    boolean ready(UUID id) {
        return Boolean.TRUE.equals(sessions.get(id));
    }

    boolean sample(UUID id, boolean authenticated) {
        if (!authenticated) {
            sessions.remove(id);
            return false;
        }
        if (ready(id)) return false;
        boolean settled = sessions.containsKey(id);
        sessions.put(id, settled);
        return settled;
    }
}
