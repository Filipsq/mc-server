package pl.mchosting.server.znajomi;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import pl.mchosting.server.api.LobbyService;

/** Tells friends who came and left, and invites a player clicked while sneaking in the lobby. */
final class FriendListener implements Listener {

    private final Friends friends;

    FriendListener(Friends friends) {
        this.friends = friends;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onJoin(PlayerJoinEvent event) {
        friends.joined(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onQuit(PlayerQuitEvent event) {
        friends.left(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.NORMAL)
    void onSneakClick(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND
                || !player.isSneaking()
                || !(event.getRightClicked() instanceof Player target)
                || target.hasMetadata("NPC")) {
            return;
        }
        LobbyService lobby = player.getServer().getServicesManager().load(LobbyService.class);
        if (lobby == null || !lobby.isInLobby(player.getUniqueId())) {
            return;
        }
        event.setCancelled(true);
        if (friends.areFriends(player.getUniqueId(), target.getUniqueId())) {
            friends.openMenu(player.getUniqueId());
        } else {
            friends.invite(player, target);
        }
    }
}
