package pl.mchosting.server.api;

import java.util.Optional;
import java.util.UUID;

/**
 * A mode (the hub, minigames, Łowcy Okazów, ...) telling friends where its players are and letting a
 * friend follow them. Every mode registers its own source in Bukkit's services manager; the friends
 * plugin asks them from the highest priority down and takes the first answer. The hub registers
 * with the lowest priority, so a mode that also runs in the hub world (a queue) wins.
 *
 * <p>Main thread only.
 */
public interface ActivitySource {

    /** What the online player is doing in this mode, or empty if they are not in it. */
    Optional<PlayerActivity> activity(UUID playerId);

    /**
     * Moves {@code joinerId} to where {@code friendId} is. Only called when {@link #activity} of the
     * friend came from this source and was joinable, and the joiner is in the lobby or
     * {@link #reachable} says yes. The source may
     * tell the joiner more itself (for example why a queue is closed).
     */
    FollowResult follow(UUID joinerId, UUID friendId);

    /** True if the joiner can follow the friend right from where they play now, without going to the lobby first. */
    default boolean reachable(UUID joinerId, UUID friendId) {
        return false;
    }
}
