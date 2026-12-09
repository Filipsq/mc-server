package pl.mchosting.server.hub;

import java.util.Optional;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.ActivitySource;
import pl.mchosting.server.api.FollowResult;
import pl.mchosting.server.api.PlayerActivity;

/** Friends see "Lobby" for players walking in the valley and can teleport right next to them. */
final class HubActivity implements ActivitySource {

    private static final PlayerActivity IN_LOBBY = new PlayerActivity("hub", "Lobby", true);

    private final Server server;
    private final HubLobby lobby;

    HubActivity(Server server, HubLobby lobby) {
        this.server = server;
        this.lobby = lobby;
    }

    @Override
    public Optional<PlayerActivity> activity(UUID playerId) {
        return lobby.isInLobby(playerId) ? Optional.of(IN_LOBBY) : Optional.empty();
    }

    @Override
    public FollowResult follow(UUID joinerId, UUID friendId) {
        Player joiner = server.getPlayer(joinerId);
        Player friend = server.getPlayer(friendId);
        if (joiner == null || friend == null || !lobby.isInLobby(friendId)) {
            return FollowResult.NOT_POSSIBLE;
        }
        joiner.teleport(friend.getLocation());
        return FollowResult.JOINED;
    }
}
