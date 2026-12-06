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
        return game.queued(playerId)
                .map(mode -> new PlayerActivity("smecz", "W kolejce: Smecz! " + mode.displayName(), true));
    }

    @Override
    public FollowResult follow(UUID joinerId, UUID friendId) {
        Player joiner = server.getPlayer(joinerId);
        Optional<Mode> mode = game.queued(friendId);
        if (joiner == null || mode.isEmpty() || mode.get() == Mode.BOT) {
            return FollowResult.NOT_POSSIBLE;
        }
        game.choose(joiner, mode.get());
        return game.inMatch(joinerId) ? FollowResult.JOINED : FollowResult.QUEUED;
    }
}
