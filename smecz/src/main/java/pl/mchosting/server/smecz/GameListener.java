package pl.mchosting.server.smecz;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;

/** Clicks become hits, shift becomes a dive, and nothing else happens on the courts. */
final class GameListener implements Listener {

    private final SmeczGame game;
    private final LeaveConfirm leaveConfirm = new LeaveConfirm();

    GameListener(SmeczGame game) {
        this.game = game;
    }

    /** In a match or the lobby. */
    private boolean playing(Player player) {
        return game.inGame(player.getUniqueId());
    }

    private boolean inMatch(Player player) {
        return game.inMatch(player.getUniqueId());
    }

    private boolean onCourts(Entity entity) {
        return game.arenas().contains(entity.getWorld());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (event instanceof PlayerTeleportEvent || !game.lobby().contains(player.getUniqueId())) return;
        game.queued(player.getUniqueId()).ifPresent(mode -> {
            if (!LobbyPlan.inSector(mode, Arenas.lobbyLocal(event.getTo()))) event.setCancelled(true);
        });
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (event.getAction() == Action.PHYSICAL || !playing(player)) {
            return;
        }
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) {
            // Block and entity clicks already arrive from the main hand.
            if (event.getAction() == Action.RIGHT_CLICK_AIR
                    && inMatch(player)
                    && SmeczItems.is(event.getItem(), SmeczItems.GLOVES)
                    && player.getInventory().getItemInMainHand().getType().isAir()) {
                game.swing(player, false);
            }
            return;
        }
        boolean left = event.getAction() == Action.LEFT_CLICK_AIR || event.getAction() == Action.LEFT_CLICK_BLOCK;
        if (!inMatch(player)) {
            if (left) {
                return;
            }
            if (SmeczItems.is(event.getItem(), "leave_queue")) {
                game.leaveQueue(player);
            } else if (SmeczItems.is(event.getItem(), "shop")) {
                game.shop().open(player);
            } else if (SmeczItems.is(event.getItem(), "again")) {
                game.playAgain(player);
            } else if (SmeczItems.is(event.getItem(), "modes")) {
                game.openMenu(player);
            } else if (SmeczItems.is(event.getItem(), "hub")) {
                game.leave(player);
            }
            return;
        }
        if (!left && SmeczItems.isLeave(event.getItem())) {
            if (leaveConfirm.click(player.getUniqueId(), System.currentTimeMillis())) {
                game.leave(player);
            } else {
                player.sendActionBar(
                        Text.text("<red><b>Wyjść z meczu?</b> <gray>Kliknij PPM jeszcze raz w ciągu 3 sekund."));
            }
            return;
        }
        game.swing(player, left);
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onPunch(EntityDamageByEntityEvent event) {
        // A left click on another player or the bot still plays the ball.
        if (event.getDamager() instanceof Player player && playing(player)) {
            event.setCancelled(true);
            if (game.lobby().isShopkeeper(event.getEntity())) {
                game.shop().open(player);
            } else {
                game.swing(player, true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onInteractEntity(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        if (!playing(player)) {
            return;
        }
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (game.lobby().isShopkeeper(event.getRightClicked())) {
            game.shop().open(player);
        } else {
            game.swing(player, false);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onArmorStand(PlayerArmorStandManipulateEvent event) {
        if (onCourts(event.getRightClicked())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onSneak(PlayerToggleSneakEvent event) {
        if (event.isSneaking() && inMatch(event.getPlayer())) {
            game.dive(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    void onSpectate(PlayerTeleportEvent event) {
        // During a replay players watch through a camera: no jumping to other players.
        if (event.getCause() == PlayerTeleportEvent.TeleportCause.SPECTATE && inMatch(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onToggleFlight(PlayerToggleFlightEvent event) {
        // Flight is only allowed to catch the second press of space: a double jump.
        if (event.isFlying() && inMatch(event.getPlayer())) {
            event.setCancelled(true);
            game.doubleJump(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onDamage(EntityDamageEvent event) {
        if (onCourts(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onHunger(FoodLevelChangeEvent event) {
        if (onCourts(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onSpawn(CreatureSpawnEvent event) {
        if (onCourts(event.getEntity()) && event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.CUSTOM) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onBreak(BlockBreakEvent event) {
        if (playing(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onPlace(BlockPlaceEvent event) {
        if (playing(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onDrop(PlayerDropItemEvent event) {
        if (playing(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onSwap(PlayerSwapHandItemsEvent event) {
        if (playing(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player
                && playing(player)
                && !(event.getView().getTopInventory().getHolder(false) instanceof Menu)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onQuit(PlayerQuitEvent event) {
        game.gone(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onChangedWorld(PlayerChangedWorldEvent event) {
        // Left the courts some other way (/hub, a friend's teleport): out of the match.
        if (game.arenas().contains(event.getFrom()) && playing(event.getPlayer())) {
            game.gone(event.getPlayer());
        }
    }
}
