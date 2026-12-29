package pl.mchosting.server.hub;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.Vector;

/**
 * Walking into the portal of a game joins the game (or its queue). Checked every tick instead of
 * on every move event, so it also works for players who are teleported or flying into a gate.
 */
final class GateListener implements Listener {

    /** Blocks a tick at which a closed game throws a player back. */
    private static final double PUSH = 0.9;

    private static final double PUSH_UP = 0.3;

    /** Ticks after which somebody whom the game did not take comes out of the portal again. */
    static final int LEFT_BEHIND = 60;

    private final Server server;
    private final HubSettings settings;
    private final HubGames games;
    private final Departures departures;
    /** Players who stand in a gate now, so each walk-in counts once, and the ticks since they came. */
    private final Map<UUID, Integer> inside = new HashMap<>();

    GateListener(Server server, HubSettings settings, HubGames games, Departures departures) {
        this.server = server;
        this.settings = settings;
        this.games = games;
        this.departures = departures;
    }

    /**
     * Looks at every online player; call from the main thread every tick, so that the loading screen comes up as the
     * player touches the portal.
     */
    void tick() {
        Map<String, GateRegion> gates = settings.gates();
        for (Player player : server.getOnlinePlayers()) {
            String gameId = gateAt(gates, player.getLocation());
            if (gameId == null || !settings.login.ready(player)) {
                inside.remove(player.getUniqueId());
            } else if (ClosedGames.closedFor(player, gameId)) {
                // Every time, not once, so nobody gets through by holding the key.
                pushOut(player, gates.get(gameId));
                if (inside.putIfAbsent(player.getUniqueId(), 0) == null) {
                    ClosedGames.refuse(player, gameId);
                }
            } else if (inside.merge(player.getUniqueId(), 1, Integer::sum) == 1) {
                enter(player, gameId);
            } else if (inside.get(player.getUniqueId()) > LEFT_BEHIND) {
                pushOut(player, gates.get(gameId));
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
            departures.go(player, gameId);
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
