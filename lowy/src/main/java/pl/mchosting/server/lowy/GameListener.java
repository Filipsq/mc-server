package pl.mchosting.server.lowy;

import com.destroystokyo.paper.event.player.PlayerAdvancementCriterionGrantEvent;
import io.papermc.paper.event.player.PlayerStopUsingItemEvent;
import java.io.IOException;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Location;
import org.bukkit.entity.Enderman;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.EntityBlockFormEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDropItemEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.EntityTeleportEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/** Bukkit events of the game world: joining and leaving, shots and hits, and its world rules. */
final class GameListener implements Listener {

    private final Plugin plugin;
    private final HuntGame game;
    private final Menus menus;
    private final TeamPanel panel;
    private final MachineMenus machines;
    private final CrateBoards boards;
    private final Logger logger;

    GameListener(
            Plugin plugin, HuntGame game, Menus menus, TeamPanel panel, MachineMenus machines, CrateBoards boards) {
        this.plugin = plugin;
        this.game = game;
        this.menus = menus;
        this.panel = panel;
        this.machines = machines;
        this.boards = boards;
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
            game.store().load(event.getUniqueId(), event.getName());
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
        game.cancelWaiting(player);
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
        if (event.getEntity() instanceof Player player && game.playing(player) && !game.isTraining(player)) {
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

    @EventHandler(priority = EventPriority.HIGH)
    void onLaunch(ProjectileLaunchEvent event) {
        // Only players shoot here: no fireballs, wind charges or potions from the animals.
        if (!inGameWorld(event.getEntity())) {
            return;
        }
        if (!(event.getEntity().getShooter() instanceof Player player)) {
            event.setCancelled(true);
        } else if (event.getEntity() instanceof Trident trident) {
            // A trident is thrown, not shot from a bow, so it comes here instead of onShoot.
            if (game.playing(player) && !game.isTraining(player)) {
                game.thrown(player, trident);
            } else {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onStopUsing(PlayerStopUsingItemEvent event) {
        game.sniperShot(event.getPlayer(), event.getItem(), event.getTicksHeldFor());
    }

    // ---- moving ----

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    void onMove(PlayerMoveEvent event) {
        if (!event.hasChangedPosition()) {
            return;
        }
        Location keep = game.move(event.getPlayer(), event.getFrom(), event.getTo());
        if (keep != null) {
            event.setTo(keep);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    void onSpectate(PlayerTeleportEvent event) {
        // The spectator camera of a shot must not jump to other players (through walls or maps).
        if (event.getCause() == PlayerTeleportEvent.TeleportCause.SPECTATE && game.playing(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    void lockReveal(com.destroystokyo.paper.event.player.PlayerStopSpectatingEntityEvent event) {
        if (game.watchingRoll(event.getPlayer(), event.getSpectatorTarget())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking() || game.watching(event.getPlayer())) {
            return;
        }
        if (game.isFollowing(event.getPlayer())) {
            game.skipRoll(event.getPlayer());
            return;
        }
        if (game.isTraining(event.getPlayer())) {
            game.stopTraining(event.getPlayer(), true);
        } else if (game.isAiming(event.getPlayer())) {
            game.stopAiming(event.getPlayer(), true);
        }
    }

    // ---- items ----

    @EventHandler(priority = EventPriority.HIGH)
    void onInteract(PlayerInteractEvent event) {
        if (event.getAction() == Action.PHYSICAL || !game.playing(event.getPlayer())) {
            return;
        }
        // The board over a crate says "click": from everywhere where one sees it, whatever is in the hand.
        Optional<CrateStands.Stand> crate = boards.seen(event.getPlayer());
        if (crate.isPresent()) {
            event.setCancelled(true);
            menus.crateStand(event.getPlayer(), crate.get());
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
            Optional<CrateStands.Stand> crate = game.crateStand(event.getRightClicked());
            if (crate.isPresent()) {
                // The off hand clicks too: one opening per click.
                if (event.getHand() == EquipmentSlot.HAND) {
                    menus.crateStand(event.getPlayer(), crate.get());
                }
                return;
            }
            Optional<Machine.Place> machine = game.machine(event.getRightClicked());
            if (machine.isPresent()) {
                if (event.getHand() == EquipmentSlot.HAND) {
                    machines.open(event.getPlayer(), machine.get());
                }
                return;
            }
            if (!game.clickShopkeeper(event.getPlayer(), event.getRightClicked(), menus)) {
                game.clickSign(event.getPlayer(), event.getRightClicked(), menus);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onDrop(PlayerDropItemEvent event) {
        // Nobody drops items in the game world, also admins and players not in the game yet.
        Player player = event.getPlayer();
        if (game.playing(player)
                || inGameWorld(player)
                || isOurs(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
            resync(player);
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
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        boolean ownMenu = event.getView().getTopInventory().getHolder(false) instanceof Menu;
        // The hotbar items stay put also for admins in creative, who could throw them out or delete them.
        if ((game.playing(player) && !ownMenu) || touchesGameItem(event)) {
            event.setCancelled(true);
            resync(player);
        }
        // The team panel works in the player's own inventory (key E), not under other menus.
        if (game.playing(player)
                && event.getView().getType() == InventoryType.CRAFTING
                && event.getClickedInventory() == player.getInventory()) {
            panel.click(player, event.getSlot());
        }
    }

    private boolean touchesGameItem(InventoryClickEvent event) {
        if (isOurs(event.getCurrentItem()) || isOurs(event.getCursor())) {
            return true;
        }
        int button = event.getHotbarButton();
        return button >= 0 && isOurs(event.getWhoClicked().getInventory().getItem(button));
    }

    private boolean isOurs(ItemStack stack) {
        return game.isGameItem(stack) || panel.isPanelItem(stack);
    }

    /** A creative client already shows the item gone; send it the real inventory again. */
    private void resync(Player player) {
        plugin.getServer().getScheduler().runTask(plugin, player::updateInventory);
    }

    // ---- world rules ----

    @EventHandler(priority = EventPriority.HIGH)
    void onPunch(EntityDamageByEntityEvent event) {
        // A left click on a yard sign buys too.
        if (event.getEntity() instanceof Interaction && event.getDamager() instanceof Player player) {
            event.setCancelled(true);
            Optional<CrateStands.Stand> crate = game.crateStand(event.getEntity());
            if (crate.isPresent()) {
                menus.crateStand(player, crate.get());
                return;
            }
            Optional<Machine.Place> machine = game.machine(event.getEntity());
            if (machine.isPresent()) {
                machines.open(player, machine.get());
                return;
            }
            game.clickSign(player, event.getEntity(), menus);
        }
    }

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

    /** A crossbow in the hand or a long shot would put Minecraft's own achievements on the screen and in the chat. */
    @EventHandler(priority = EventPriority.HIGH)
    void onAchievement(PlayerAdvancementCriterionGrantEvent event) {
        if (inGameWorld(event.getPlayer())) {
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
    void onTarget(EntityTargetEvent event) {
        // Animals do not chase each other (wolves, foxes) or the players (monsters).
        if (inGameWorld(event.getEntity()) && event.getTarget() != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onCombust(EntityCombustEvent event) {
        // Zombies and skeletons in the sun.
        if (inGameWorld(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onExplode(ExplosionPrimeEvent event) {
        if (inGameWorld(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onTeleport(EntityTeleportEvent event) {
        // Vanilla teleports can still happen independently of AI.
        Entity entity = event.getEntity();
        if (inGameWorld(entity)
                && !OwnMoves.moves(entity)
                && (game.isWild(entity)
                        || (entity instanceof Enderman
                                && entity.getScoreboardTags().contains(Pens.TAG)))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onPotion(EntityPotionEffectEvent event) {
        // The warden's darkness and similar.
        if (inGameWorld(event.getEntity())
                && event.getAction() == EntityPotionEffectEvent.Action.ADDED
                && event.getCause() != EntityPotionEffectEvent.Cause.PLUGIN) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onEntitiesLoad(EntitiesLoadEvent event) {
        // Leftovers of an old run that were saved with a chunk.
        if (!game.gameWorld().contains(event.getWorld())) {
            return;
        }
        for (Entity entity : event.getEntities()) {
            if ((HuntGame.isGameEntity(entity) && !game.isTracked(entity)) || HuntGame.isLeftoverRider(entity)) {
                entity.remove();
            }
        }
    }

    /** The coral of the pens would die on dry land, and the grass under their buildings turn to dirt. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    void onFade(BlockFadeEvent event) {
        if (game.gameWorld().contains(event.getBlock().getWorld())) {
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
