package pl.mchosting.server.smecz;

import java.util.Optional;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.ActivitySource;
import pl.mchosting.server.api.FollowResult;
import pl.mchosting.server.api.PlayerActivity;

/** Friends see who plays or waits for Smecz!; joining a friend in a queue joins the same queue. */
final class SmeczActivity implements ActivitySource {

    private static final PlayerActivity PLAYING = new PlayerActivity("smecz", "Smecz! (mecz)", false);
    private static final PlayerActivity LOBBY = new PlayerActivity("smecz", "Smecz! (lobby)", true);

    private final SmeczGame game;
    private final Server server;

    SmeczActivity(SmeczGame game, Server server) {
        this.game = game;
        this.server = server;
    }

    @Override
    public Optional<PlayerActivity> activity(UUID playerId) {
        if (game.inMatch(playerId)) {
            return Optional.of(PLAYING);
        }
        Optional<PlayerActivity> queued = game.queued(playerId)
                .map(mode -> new PlayerActivity("smecz", "W kolejce: Smecz! " + mode.displayName(), true));
        if (queued.isPresent() || !game.inLobby(playerId)) {
            return queued;
        }
        return Optional.of(LOBBY);
    }

    @Override
    public FollowResult follow(UUID joinerId, UUID friendId) {
        Player joiner = server.getPlayer(joinerId);
        if (joiner == null || !game.inLobby(friendId)) {
            return FollowResult.NOT_POSSIBLE;
        }
        Optional<Mode> mode = game.queued(friendId);
        // Ranked matches are not for friends to play each other on purpose.
        if (mode.isPresent() && !mode.get().ranked()) {
            game.choose(joiner, mode.get());
            return game.inMatch(joinerId) ? FollowResult.JOINED : FollowResult.QUEUED;
        }
        game.enter(joiner);
        return game.inLobby(joinerId) ? FollowResult.JOINED : FollowResult.NOT_POSSIBLE;
    }
}
