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

    /** Opens the friends menu for an online player. */
    void openMenu(UUID playerId);

    /** Opens the menu for inviting online players (with a hint about {@code /znajomi dodaj}). */
    void openAddFriend(UUID playerId);
}
