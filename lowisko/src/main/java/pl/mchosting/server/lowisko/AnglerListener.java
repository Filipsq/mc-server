package pl.mchosting.server.lowisko;

import java.util.Optional;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;

/** Hands what players do with the rod to their {@link Angler} and keeps everything else in the harbour calm. */
final class AnglerListener implements Listener {

    private final LowiskoPlugin game;

    AnglerListener(LowiskoPlugin game) {
        this.game = game;
    }

    @EventHandler
    void onFish(PlayerFishEvent event) {
        if (event.getState() == PlayerFishEvent.State.FISHING && game.boats().below(event.getPlayer())) {
            event.setCancelled(true);
            game.boats()
                    .tell(
                            event.getPlayer(),
                            "<#8fe9ff>Pod wodą nie łowimy. <white>Naciśnij <yellow>spację<white>, żeby wypłynąć.");
            return;
        }
        if (event.getState() == PlayerFishEvent.State.FISHING && !game.boats().mayFish(event.getPlayer())) {
            event.setCancelled(true);
            game.boats().tell(event.getPlayer(), "<yellow>Kapitan nie pozwala teraz łowić z tej łódki.");
            return;
        }
        if (event.getState() == PlayerFishEvent.State.FISHING && game.thieves().tangled(event.getPlayer())) {
            event.setCancelled(true);
            return;
        }
        // Whoever points at an animal and has its fish wants to feed it, a click at a player is an invitation, and one
        // at
        // a boat beside the pier leads into it.
        if (event.getState() == PlayerFishEvent.State.FISHING
                && (game.strays().feeds(event.getPlayer())
                        || game.barters().asks(event.getPlayer())
                        || game.boats().steps(event.getPlayer(), true))) {
            event.setCancelled(true);
            return;
        }
        game.angler(event.getPlayer()).ifPresent(angler -> {
            switch (event.getState()) {
                case FISHING -> {
                    // The player does not look where their head looks yet.
                    if (angler.hurries()) {
                        event.setCancelled(true);
                    } else {
                        angler.cast(event.getHook());
                    }
                }
                case REEL_IN, IN_GROUND -> {
                    if (angler.pull()) {
                        event.setCancelled(true);
                    }
                }
                // Nobody is pulled about: what a pull brings is up to the game, see Thieves.
                case CAUGHT_ENTITY -> {
                    event.setCancelled(true);
                    if (angler.snags()) {
                        angler.pull();
                    }
                }
                // The game's own fish.
                case CAUGHT_FISH, BITE, LURED -> event.setCancelled(true);
                default -> {}
            }
        });
    }

    @EventHandler
    void onInput(PlayerInputEvent event) {
        game.angler(event.getPlayer()).ifPresent(angler -> angler.listens(event.getInput()));
    }

    @EventHandler
    void onHeld(PlayerItemHeldEvent event) {
        Optional<Angler> angler = game.angler(event.getPlayer());
        if (angler.filter(Angler::busy).isPresent()) {
            event.setCancelled(true);
        } else {
            // Whoever takes something else into the hand has seen enough of the fish: the rod comes back first.
            angler.ifPresent(Angler::hurries);
        }
    }

    /** Shift is a button of the fight and does not end it. */
    @EventHandler
    void onRise(EntityDismountEvent event) {
        if (event.getEntity() instanceof Player player
                && game.angler(player)
                        .filter(angler -> angler.held(event.getDismounted()))
                        .isPresent()) {
            event.setCancelled(true);
        }
    }

    /** The float flies through other players; whom it hooks on to is up to {@link Thieves}. */
    @EventHandler
    void onHit(ProjectileHitEvent event) {
        if (event.getEntity() instanceof FishHook
                && event.getHitEntity() != null
                && game.isHere(event.getEntity().getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!game.isPlaying(player.getUniqueId())) {
            return;
        }
        // Barrels stay shut, but the rod works also when the player looks at a block.
        event.setUseInteractedBlock(Event.Result.DENY);
        if (game.homes().clicked(player)) {
            event.setCancelled(true);
            return;
        }
        int slot = player.getInventory().getHeldItemSlot();
        if (event.getAction().isLeftClick() && slot == Hotbar.ROD) {
            game.angler(player).ifPresent(Angler::hit);
        }
        if (event.getAction() != Action.PHYSICAL && slot != Hotbar.ROD) {
            event.setCancelled(true);
            // A click at a block comes a second time, for the empty other hand.
            if (event.getHand() != EquipmentSlot.OFF_HAND) {
                boolean left = event.getAction().isLeftClick();
                // One tick later: the click is not over yet, and in the hub another item would get it.
                game.getServer().getScheduler().runTask(game, () -> game.click(player, slot, left));
            } else if (event.getAction() == Action.RIGHT_CLICK_AIR
                    && player.getInventory().getItemInMainHand().isEmpty()) {
                // A click with nothing in the hand is one with the map in the other hand.
                game.getServer().getScheduler().runTask(game, () -> game.boats().steps(player, false));
            }
        }
    }

    @EventHandler
    void onDamage(EntityDamageEvent event) {
        if (game.isPlaying(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    void onHunger(FoodLevelChangeEvent event) {
        if (game.isPlaying(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    void onDrop(PlayerDropItemEvent event) {
        if (game.isPlaying(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    void onSwap(PlayerSwapHandItemsEvent event) {
        if (game.isPlaying(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    void onClick(InventoryClickEvent event) {
        if (game.isPlaying(event.getWhoClicked().getUniqueId())
                && event.getWhoClicked().getInventory().equals(event.getClickedInventory())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    void onQuit(PlayerQuitEvent event) {
        game.leave(event.getPlayer().getUniqueId());
    }

    @EventHandler
    void onChangedWorld(PlayerChangedWorldEvent event) {
        if (game.isHere(event.getFrom())) {
            game.leave(event.getPlayer().getUniqueId());
        }
    }
}
