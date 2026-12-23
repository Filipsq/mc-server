package pl.mchosting.server.hub;

import java.util.Optional;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.permissions.Permissible;
import org.bukkit.plugin.RegisteredServiceProvider;
import pl.mchosting.server.api.MinigameService;
import pl.mchosting.server.api.PlayableGame;
import pl.mchosting.server.api.UnderConstruction;

/**
 * The games running on this server: minigame queues ({@link MinigameService}) and games registered
 * by mode plugins ({@link PlayableGame}). Looked up on every call, so plugins can come and go.
 */
final class HubGames {

    private final Server server;

    HubGames(Server server) {
        this.server = server;
    }

    Optional<MinigameService> minigames() {
        return Optional.ofNullable(server.getServicesManager().load(MinigameService.class));
    }

    Optional<PlayableGame> game(String gameId) {
        for (RegisteredServiceProvider<PlayableGame> registration :
                server.getServicesManager().getRegistrations(PlayableGame.class)) {
            if (registration.getProvider().id().equals(gameId)) {
                return Optional.of(registration.getProvider());
            }
        }
        return Optional.empty();
    }

    /** True if this player can join {@code gameId} right now; a game being built lets only staff in. */
    boolean isOpen(String gameId, Permissible player) {
        return isRunning(gameId) && UnderConstruction.mayEnter(gameId, player::hasPermission);
    }

    /** True if the game is on this server, also when it is still closed for players. */
    boolean isRunning(String gameId) {
        return game(gameId).isPresent()
                || minigames()
                        .map(service -> service.availableGames().contains(gameId))
                        .orElse(false);
    }

    /** Players in the game, queued players included. */
    int players(String gameId) {
        Optional<PlayableGame> game = game(gameId);
        if (game.isPresent()) {
            return game.get().players();
        }
        return minigames()
                .map(service -> service.playing(gameId) + service.queued(gameId))
                .orElse(0);
    }

    /** Players waiting in the queue, 0 for games without one. */
    int queued(String gameId) {
        if (game(gameId).isPresent()) {
            return 0;
        }
        return minigames().map(service -> service.queued(gameId)).orElse(0);
    }

    /** True if the player is in the game or waiting in its queue. */
    boolean isPlaying(UUID playerId, String gameId) {
        Optional<PlayableGame> game = game(gameId);
        if (game.isPresent()) {
            return game.get().isPlaying(playerId);
        }
        return minigames()
                .flatMap(service -> service.queuedGame(playerId))
                .map(gameId::equals)
                .orElse(false);
    }

    /** Sends the player into the game (or its queue). Call only if {@link #isOpen} is true. */
    void join(UUID playerId, String gameId) {
        Optional<PlayableGame> game = game(gameId);
        if (game.isPresent()) {
            game.get().join(playerId);
            return;
        }
        minigames().ifPresent(service -> service.join(playerId, gameId));
    }
}
