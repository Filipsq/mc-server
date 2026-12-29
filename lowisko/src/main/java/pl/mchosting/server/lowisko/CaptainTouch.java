package pl.mchosting.server.lowisko;

import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.Location;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;

/** Something one player can click on, with whatever they hold and with both buttons: the bucket, or the captain himself. */
final class CaptainTouch implements Listener {

    private final Player player;
    private final Interaction box;
    private final Runnable clicked;

    CaptainTouch(LowiskoPlugin game, Player player, Location at, float wide, float high, Runnable clicked) {
        this.player = player;
        this.clicked = clicked;
        this.box = at.getWorld().spawn(at, Interaction.class, made -> {
            made.setPersistent(false);
            made.setVisibleByDefault(false);
            made.setInteractionWidth(wide);
            made.setInteractionHeight(high);
            made.setResponsive(true);
        });
        player.showEntity(game, box);
        game.getServer().getPluginManager().registerEvents(this, game);
    }

    @EventHandler(priority = EventPriority.LOW)
    void onUse(PlayerInteractEntityEvent event) {
        if (event.getRightClicked().equals(box) && event.getPlayer().equals(player)) {
            event.setCancelled(true);
            if (event.getHand() == EquipmentSlot.HAND) {
                clicked.run();
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    void onHit(PrePlayerAttackEntityEvent event) {
        if (event.getAttacked().equals(box) && event.getPlayer().equals(player)) {
            event.setCancelled(true);
            clicked.run();
        }
    }

    void remove() {
        HandlerList.unregisterAll(this);
        box.remove();
    }
}
