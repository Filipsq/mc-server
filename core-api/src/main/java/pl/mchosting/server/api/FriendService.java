package pl.mchosting.server.api;

import java.util.Set;
import java.util.UUID;

/**
 * Friends shared by every mode on this server. The friends plugin provides it through Bukkit's
 * services manager; the hub uses it for its hotbar item. Main thread only.
 */
public interface FriendService {

    /** Friends of a player, online or not. Empty for unknown players. */
    Set<UUID> friends(UUID playerId);

    boolean areFriends(UUID first, UUID second);

    /** The last known nick of a player, online or not. */
    String name(UUID playerId);

    /** Where a player is, as the friends menu says it: "Lobby", "W kolejce: Spleef", "Offline, był(a) 5 min temu". */
    String describe(UUID playerId);

    /** Sends a friend request between two online players; both are told on the chat what came of it. */
    void request(UUID from, UUID to);

    /** Opens the friends menu for an online player. */
    void openMenu(UUID playerId);

    /** Opens the menu for inviting online players (with a hint about {@code /znajomi dodaj}). */
    void openAddFriend(UUID playerId);
}
