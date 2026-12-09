package pl.mchosting.server.lowy;

import java.util.Optional;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.ActivitySource;
import pl.mchosting.server.api.FollowResult;
import pl.mchosting.server.api.PlayerActivity;

/** Friends see who hunts in Łowcy Okazów and can join them: into the game, right next to the friend. */
final class LowyActivity implements ActivitySource {

    private static final PlayerActivity HUNTING = new PlayerActivity("lowy", "Łowcy Okazów", true);

    private final HuntGame game;
    private final Server server;

    LowyActivity(HuntGame game, Server server) {
        this.game = game;
        this.server = server;
    }

    @Override
    public Optional<PlayerActivity> activity(UUID playerId) {
        Player player = server.getPlayer(playerId);
        return player != null && game.playing(player) ? Optional.of(HUNTING) : Optional.empty();
    }

    @Override
    public FollowResult follow(UUID joinerId, UUID friendId) {
        Player joiner = server.getPlayer(joinerId);
        Player friend = server.getPlayer(friendId);
        if (joiner == null || friend == null || !game.playing(friend)) {
            return FollowResult.NOT_POSSIBLE;
        }
        // Arriving in the game world puts the player into the game (GameListener#onChangedWorld).
        joiner.teleport(friend.getLocation());
        if (!game.playing(joiner)) {
            game.enter(joiner, false);
        }
        return game.playing(joiner) ? FollowResult.JOINED : FollowResult.NOT_POSSIBLE;
    }
}
