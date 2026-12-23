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
    private final FriendVisits visits;

    LowyActivity(HuntGame game, Server server, FriendVisits visits) {
        this.game = game;
        this.server = server;
        this.visits = visits;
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
        return visits.follow(joiner, friend);
    }

    /** From one copy of the map to the friend's, without going through the lobby. */
    @Override
    public boolean reachable(UUID joinerId, UUID friendId) {
        return game.playing(joinerId) && game.playing(friendId);
    }
}
