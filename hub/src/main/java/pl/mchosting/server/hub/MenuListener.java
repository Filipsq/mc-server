package pl.mchosting.server.hub;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.plugin.Plugin;

/** Runs menu actions, keeps menu items where they are and gives borrowed inventories back. */
final class MenuListener implements Listener {

    private final Plugin plugin;

    MenuListener(Plugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof Menu menu)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || event.getClickedInventory() == null) {
            return;
        }
        if (event.getClickedInventory() == event.getView().getTopInventory()) {
            menu.click(player, event.getSlot(), event.getClick());
        } else if (menu.lendsPlayerInventory()) {
            menu.clickBottom(player, event.getSlot(), event.getClick());
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof Menu) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onClose(InventoryCloseEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof Menu menu)
                || !menu.lendsPlayerInventory()
                || !(event.getPlayer() instanceof Player player)) {
            return;
        }
        if (event.getReason() != InventoryCloseEvent.Reason.OPEN_NEW) {
            BorrowedInventory.giveBack(player);
            return;
        }
        // Another menu is opening; if it does not borrow the inventory too, give it back then.
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            boolean borrowing = player.getOpenInventory().getTopInventory().getHolder(false) instanceof Menu next
                    && next.lendsPlayerInventory();
            if (player.isOnline() && !borrowing) {
                BorrowedInventory.giveBack(player);
            }
        });
    }
}
