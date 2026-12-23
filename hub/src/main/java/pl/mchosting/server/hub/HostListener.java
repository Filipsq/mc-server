package pl.mchosting.server.hub;

import java.time.Clock;
import java.time.Duration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

/** A click on somebody in the hub, with either button, does what they are there for. */
final class HostListener implements Listener {

    private static final Duration CLICK_GAP = Duration.ofMillis(500);

    private final SceneStage stage;
    private final HubSettings settings;
    private final GateListener gates;
    private final ModeMenu menu;
    private final Cooldown clicks = new Cooldown(CLICK_GAP, Clock.systemUTC());

    HostListener(SceneStage stage, HubSettings settings, GateListener gates, ModeMenu menu) {
        this.stage = stage;
        this.settings = settings;
        this.gates = gates;
        this.menu = menu;
    }

    /** Before the protection of the hub, which forbids touching anything else. */
    @EventHandler(priority = EventPriority.LOWEST)
    void onUse(PlayerInteractEntityEvent event) {
        if (stage.host(event.getRightClicked()).isEmpty()) {
            return;
        }
        event.setCancelled(true);
        if (event.getHand() == EquipmentSlot.HAND) {
            clicked(event.getPlayer(), event.getRightClicked());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    void onPunch(EntityDamageByEntityEvent event) {
        if (stage.host(event.getEntity()).isPresent()) {
            event.setCancelled(true);
            if (event.getDamager() instanceof Player player) {
                clicked(player, event.getEntity());
            }
        }
    }

    @EventHandler
    void onQuit(PlayerQuitEvent event) {
        clicks.forget(event.getPlayer().getUniqueId());
    }

    private void clicked(Player player, Entity entity) {
        if (!settings.login.ready(player) || !clicks.tryUse(player.getUniqueId())) {
            return;
        }
        stage.host(entity).ifPresent(host -> {
            switch (host.errand()) {
                case JOIN_GAME -> gates.enter(player, host.gameId());
                case GAME_MENU -> menu.open(player);
                case SHOP -> player.performCommand("kosmetyki");
                case COURSES -> player.performCommand("parkour");
            }
        });
    }
}
