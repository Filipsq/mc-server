package pl.mchosting.server.hub;

import java.time.Clock;
import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * "Hide players" toggle. With 1000 players in the hub this keeps weaker computers and phones
 * smooth. Only in the hub, because in a game a player has to see those they play with, and only for this visit;
 * everyone starts visible.
 */
final class PlayerVisibility {

    private static final Duration TOGGLE_COOLDOWN = Duration.ofSeconds(3);

    private final Plugin plugin;
    private final HubSettings settings;
    private final HubItems items;
    private final Set<UUID> hiding = ConcurrentHashMap.newKeySet();
    private final Cooldown cooldown = new Cooldown(TOGGLE_COOLDOWN, Clock.systemUTC());

    PlayerVisibility(Plugin plugin, HubSettings settings, HubItems items) {
        this.plugin = plugin;
        this.settings = settings;
        this.items = items;
    }

    boolean isHiding(Player player) {
        return hiding.contains(player.getUniqueId());
    }

    void toggle(Player player) {
        UUID id = player.getUniqueId();
        if (!cooldown.tryUse(id)) {
            long seconds = Math.max(1, cooldown.remaining(id).toSeconds());
            player.sendActionBar(HubText.text("<red>Poczekaj " + seconds + " s"));
            return;
        }
        boolean hide = !hiding.remove(id);
        if (hide) {
            hiding.add(id);
        }
        apply(player, hide);
        items.refreshHideItem(player, hide);
        player.sendActionBar(HubText.text(hide ? "<gray>Gracze ukryci" : "<green>Gracze widoczni"));
    }

    private void apply(Player player, boolean hide) {
        for (Player other : plugin.getServer().getOnlinePlayers()) {
            if (other.equals(player)) {
                continue;
            }
            if (hide) {
                player.hidePlayer(plugin, other);
            } else {
                player.showPlayer(plugin, other);
            }
        }
    }

    /** A player who hides others goes to a game, where they see everyone, or comes back to the hub. */
    void onChangedWorld(Player player) {
        if (isHiding(player)) {
            apply(player, settings.isHubWorld(player.getWorld()));
        }
    }

    /** Hides a new player from everyone in the hub who is hiding players. */
    void onJoin(Player joined) {
        for (UUID hiderId : hiding) {
            Player hider = plugin.getServer().getPlayer(hiderId);
            if (hider == null || hider.equals(joined)) {
                continue;
            }
            if (settings.isHubWorld(hider.getWorld())) {
                hider.hidePlayer(plugin, joined);
            } else {
                // They may have been hidden before they left, and stayed so while the hider went to a game.
                hider.showPlayer(plugin, joined);
            }
        }
    }

    void onQuit(UUID playerId) {
        hiding.remove(playerId);
        cooldown.forget(playerId);
    }
}
