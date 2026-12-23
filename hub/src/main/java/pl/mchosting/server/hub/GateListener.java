package pl.mchosting.server.hub;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.Vector;

/**
 * Walking into a game gate joins the game (or its queue). Checked a few times a second instead of
 * on every move event, so it also works for players who are teleported or flying into a gate.
 */
final class GateListener implements Listener {

    /** Blocks a tick at which a closed game throws a player back. */
    private static final double PUSH = 0.9;

    private static final double PUSH_UP = 0.3;

    private final Server server;
    private final HubSettings settings;
    private final HubGames games;
    /** Players who stand in a gate now, so each walk-in counts once. */
    private final Set<UUID> inside = new HashSet<>();

    GateListener(Server server, HubSettings settings, HubGames games) {
        this.server = server;
        this.settings = settings;
        this.games = games;
    }

    /** Looks at every online player; call from the main thread every few ticks. */
    void tick() {
        Map<String, GateRegion> gates = settings.gates();
        for (Player player : server.getOnlinePlayers()) {
            String gameId = gateAt(gates, player.getLocation());
            if (gameId == null || !settings.login.ready(player)) {
                inside.remove(player.getUniqueId());
            } else if (ClosedGames.closedFor(player, gameId)) {
                // Every time, not once, so nobody gets through by holding the key.
                pushOut(player, gates.get(gameId));
                if (inside.add(player.getUniqueId())) {
                    ClosedGames.refuse(player, gameId);
                }
            } else if (inside.add(player.getUniqueId())) {
                enter(player, gameId);
            }
        }
    }

    @EventHandler
    void onQuit(PlayerQuitEvent event) {
        inside.remove(event.getPlayer().getUniqueId());
    }

    /** Takes a player into a game from the hub, unless it is closed for them or not on the server. */
    void enter(Player player, String gameId) {
        if (ClosedGames.closedFor(player, gameId)) {
            ClosedGames.refuse(player, gameId);
            return;
        }
        if (games.isRunning(gameId)) {
            player.sendActionBar(HubText.text("<green>Wchodzisz do gry..."));
            games.join(player.getUniqueId(), gameId);
        } else {
            player.sendActionBar(HubText.text("<yellow>Ta gra będzie wkrótce!"));
        }
    }

    private void pushOut(Player player, GateRegion gate) {
        Location front = settings.spawn();
        int[] out = gate.wayOut(front.getX(), front.getZ());
        player.setVelocity(new Vector(out[0] * PUSH, PUSH_UP, out[1] * PUSH));
    }

    private static String gateAt(Map<String, GateRegion> gates, Location at) {
        if (at.getWorld() == null) {
            return null;
        }
        for (Map.Entry<String, GateRegion> gate : gates.entrySet()) {
            if (gate.getValue().contains(at.getWorld().getName(), at.getBlockX(), at.getBlockY(), at.getBlockZ())) {
                return gate.getKey();
            }
        }
        return null;
    }
}
