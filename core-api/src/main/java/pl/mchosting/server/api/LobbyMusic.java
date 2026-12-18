package pl.mchosting.server.api;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** Per-lobby playback clock, independent of server tick rate. */
public final class LobbyMusic {
    public static final String TRACK = "mchosting:music.lobby";
    private final Map<UUID, Long> next = new HashMap<>();

    public boolean due(UUID id) {
        long now = System.nanoTime();
        Long deadline = next.get(id);
        if (deadline != null && now - deadline < 0) return false;
        next.put(id, now + TimeUnit.SECONDS.toNanos(48));
        return true;
    }

    public boolean forget(UUID id) {
        return next.remove(id) != null;
    }
}
