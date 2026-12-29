package pl.mchosting.server.api;

import java.util.List;
import java.util.UUID;

/**
 * A game a player can be sent to from the hub game menu, like Łowcy Okazów. Each mode plugin
 * registers its own instance in Bukkit's services manager (several can be registered at once); the
 * hub lists them all. Minigames with queues use {@link MinigameService} instead.
 *
 * <p>Call every method from the main server thread only.
 */
public interface PlayableGame {

    /** Stable id, the same as used for statistics (like {@link Stats#LOWY}). */
    String id();

    /** Players in the game right now. */
    int players();

    /** True if the player is in this game right now. */
    boolean isPlaying(UUID playerId);

    /** Takes an online player into the game. The game tells the player if it cannot. */
    void join(UUID playerId);

    /**
     * True if the game itself hides the world until the player has got it. For every other game the
     * hub puts up a loading screen before {@link #join} and calls {@link #arrived} when it is gone.
     */
    default boolean showsLoadingScreen() {
        return false;
    }

    /**
     * The loading screen of the hub is gone and the player sees the game. Titles shown earlier were
     * hidden by the screen, so a game that greets with one shows it (again) here.
     */
    default void arrived(UUID playerId) {}

    /**
     * Lines about the player's progress for the hub profile menu, in MiniMessage. Written by the
     * game itself, never with player text in them. Empty if the game has nothing to show.
     */
    default List<String> profileLines(UUID playerId) {
        return List.of();
    }
}
