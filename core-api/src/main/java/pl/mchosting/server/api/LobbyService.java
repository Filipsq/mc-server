package pl.mchosting.server.api;

import java.util.UUID;

/**
 * Sends players back to the hub. The hub plugin provides it; modes call it when a match ends or
 * a player leaves. On the hub server it means the spawn with a fresh hotbar.
 */
public interface LobbyService {

    /** Sends an online player to the hub spawn and gives them the hub hotbar again. */
    void sendToLobby(UUID playerId);

    /**
     * Gives an online player who is already in the hub world its hotbar again, where they stand. For something played
     * inside the hub that took the items away.
     */
    void stayInLobby(UUID playerId);

    /** True if the online player is in the hub itself, not in a match or another mode's world. */
    boolean isInLobby(UUID playerId);
}
