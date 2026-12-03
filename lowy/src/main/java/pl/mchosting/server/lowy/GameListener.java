package pl.mchosting.server.lowy;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.EntityBlockFormEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDropItemEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.plugin.Plugin;

/** Bukkit events of the game world: joining and leaving, shots and hits, and its world rules. */
final class GameListener implements Listener {

    private final Plugin plugin;
    private final HuntGame game;
    private final Menus menus;
    private final Logger logger;

    GameListener(Plugin plugin, HuntGame game, Menus menus) {
        this.plugin = plugin;
        this.game = game;
        this.menus = menus;
        this.logger = plugin.getLogger();
    }

    private boolean inGameWorld(Entity entity) {
        return game.gameWorld().contains(entity.getWorld());
    }

    // ---- saves ----

    @EventHandler(priority = EventPriority.MONITOR)
    void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        try {
            game.store().load(event.getUniqueId());
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Could not load the game save of " + event.getUniqueId(), e);
            event.disallow(
                    AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    Text.text("<red>Nie udało się wczytać Twojej gry Łowcy Okazów. Spróbuj za chwilę."));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // Logged out in the game world: the hub may move them on join, so look one tick later.
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (player.isOnline() && inGameWorld(player) && !game.playing(player)) {
                game.enter(player, true);
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onQuit(PlayerQuitEvent event) {
        game.quit(event.getPlayer());
        game.store().unload(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        if (game.gameWorld().contains(event.getFrom())) {
            game.leftWorld(player);
        }
        if (inGameWorld(player) && !game.playing(player)) {
            game.enter(player, false);
        }
    }

    // ---- shooting ----

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    void onShoot(EntityShootBowEvent event) {
        if (!inGameWorld(event.getEntity())) {
            return;
        }
        if (event.getEntity() instanceof Player player && game.playing(player)) {
            game.shoot(player, event.getProjectile());
        } else {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onHit(ProjectileHitEvent event) {
        if (!inGameWorld(event.getEntity())) {
            return;
        }
        if (event.getHitEntity() != null) {
            event.setCancelled(true);
            game.hitEntity(event.getEntity(), event.getHitEntity());
        } else if (event.getHitBlock() != null) {
            game.hitBlock(event.getEntity(), event.getHitBlock());
        }
    }

    // ---- items ----

    @EventHandler(priority = EventPriority.HIGH)
    void onInteract(PlayerInteractEvent event) {
        if (event.getAction() == Action.PHYSICAL || !game.playing(event.getPlayer())) {
            return;
        }
        if (game.useItem(event.getPlayer(), event.getItem(), menus)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onInteractEntity(PlayerInteractEntityEvent event) {
        // No riding the horses and camels, no shearing, no leads.
        if (inGameWorld(event.getRightClicked())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onDrop(PlayerDropItemEvent event) {
        if (game.playing(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onSwap(PlayerSwapHandItemsEvent event) {
        if (game.playing(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onInventoryClick(InventoryClickEvent event) {
        // Our own menus handle their clicks; the player's items stay where they are.
        if (event.getWhoClicked() instanceof Player player
                && game.playing(player)
                && !(event.getView().getTopInventory().getHolder(false) instanceof Menu)) {
            event.setCancelled(true);
        }
    }

    // ---- world rules ----

    @EventHandler(priority = EventPriority.HIGH)
    void onDamage(EntityDamageEvent event) {
        if (inGameWorld(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onHunger(FoodLevelChangeEvent event) {
        if (inGameWorld(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onSpawn(CreatureSpawnEvent event) {
        if (inGameWorld(event.getEntity()) && event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.CUSTOM) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onDropItem(EntityDropItemEvent event) {
        // Chickens lay eggs, sniffers dig up seeds.
        if (inGameWorld(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onChangeBlock(EntityChangeBlockEvent event) {
        // Sheep eat grass, rabbits and others trample.
        if (inGameWorld(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onFormBlock(EntityBlockFormEvent event) {
        // Snow golems leave snow behind them.
        if (inGameWorld(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onWeather(WeatherChangeEvent event) {
        if (game.gameWorld().contains(event.getWorld()) && event.toWeatherState()) {
            event.setCancelled(true);
        }
    }
}
