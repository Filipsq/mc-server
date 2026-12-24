package pl.mchosting.server.kosmetyki;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Who does not see whom: the hub or a game hid a player from another one. What a player wears is made of entities of its
 * own, and the server would go on showing them around nobody, so {@link Wearers} hides them together with the player.
 * Plain logic, main thread only.
 */
final class Unseen {

    /** By the player who is hidden: from whom. */
    private final Map<UUID, Set<UUID>> viewers = new HashMap<>();

    void hide(UUID viewer, UUID owner) {
        viewers.computeIfAbsent(owner, id -> new HashSet<>()).add(viewer);
    }

    void show(UUID viewer, UUID owner) {
        Set<UUID> of = viewers.get(owner);
        if (of != null && of.remove(viewer) && of.isEmpty()) {
            viewers.remove(owner);
        }
    }

    /** Those who do not see {@code owner}. */
    Set<UUID> from(UUID owner) {
        return viewers.getOrDefault(owner, Set.of());
    }

    /** A player left the server: their game starts anew when they are back. Whoever hid them still hides them. */
    void forget(UUID viewer) {
        viewers.values().removeIf(of -> of.remove(viewer) && of.isEmpty());
    }
}
