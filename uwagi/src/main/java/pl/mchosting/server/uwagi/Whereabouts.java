package pl.mchosting.server.uwagi;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import pl.mchosting.server.api.ActivitySource;
import pl.mchosting.server.api.PlayerActivity;

/** Where a player is, asked from the modes like the friends list does. Main thread only. */
final class Whereabouts {

    private final Server server;

    Whereabouts(Server server) {
        this.server = server;
    }

    /** The game as friends see it ("Łowcy Okazów"), or the world's name outside of all games. */
    String game(Player player) {
        for (RegisteredServiceProvider<ActivitySource> source :
                server.getServicesManager().getRegistrations(ActivitySource.class)) {
            var activity = source.getProvider().activity(player.getUniqueId());
            if (activity.isPresent()) {
                return activity.map(PlayerActivity::label).get();
            }
        }
        return player.getWorld().getName();
    }

    /** The game and the exact spot, to go and look at what the player means. */
    String spot(Player player) {
        Location at = player.getLocation();
        return game(player) + ", " + player.getWorld().getName() + " " + at.getBlockX() + " " + at.getBlockY() + " "
                + at.getBlockZ();
    }
}
