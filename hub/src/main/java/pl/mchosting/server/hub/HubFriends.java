package pl.mchosting.server.hub;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import pl.mchosting.server.api.ActivitySource;
import pl.mchosting.server.api.FriendService;
import pl.mchosting.server.api.PlayerActivity;

/** Friends of a player for the top row of the game menu, if the friends plugin is running. */
final class HubFriends {

    /** One friend: online friends carry what they are doing. */
    record Friend(UUID id, String name, boolean online, Optional<PlayerActivity> activity) {}

    private final Server server;

    HubFriends(Server server) {
        this.server = server;
    }

    Optional<FriendService> service() {
        return Optional.ofNullable(server.getServicesManager().load(FriendService.class));
    }

    /** Online friends first (those in a game before those in the lobby), then the rest, by name. */
    List<Friend> friends(UUID playerId) {
        Optional<FriendService> service = service();
        if (service.isEmpty()) {
            return List.of();
        }
        List<Friend> friends = new ArrayList<>();
        for (UUID friendId : service.get().friends(playerId)) {
            Player online = server.getPlayer(friendId);
            if (online != null) {
                friends.add(new Friend(friendId, online.getName(), true, activity(friendId)));
            } else {
                OfflinePlayer offline = server.getOfflinePlayer(friendId);
                String name = offline.getName() == null ? "?" : offline.getName();
                friends.add(new Friend(friendId, name, false, Optional.empty()));
            }
        }
        friends.sort(Comparator.comparing((Friend friend) -> !friend.online())
                .thenComparing(friend ->
                        !friend.activity().map(PlayerActivity::joinable).orElse(false))
                .thenComparing(Friend::name, String.CASE_INSENSITIVE_ORDER));
        return friends;
    }

    /** The first answer, from the highest priority source down (the hub itself answers last). */
    private Optional<PlayerActivity> activity(UUID playerId) {
        for (RegisteredServiceProvider<ActivitySource> registration :
                server.getServicesManager().getRegistrations(ActivitySource.class)) {
            Optional<PlayerActivity> activity = registration.getProvider().activity(playerId);
            if (activity.isPresent()) {
                return activity;
            }
        }
        return Optional.empty();
    }
}
