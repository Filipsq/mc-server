package pl.mchosting.server.smecz;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/** A chest menu where clicking an item runs an action; the action learns how it was clicked. */
final class Menu implements InventoryHolder {

    private final Inventory inventory;
    private final Map<Integer, BiConsumer<Player, ClickType>> actions = new HashMap<>();
    private Consumer<Player> onClose = player -> {};

    Menu(int rows, Component title) {
        this.inventory = Bukkit.createInventory(this, rows * 9, title);
    }

    void set(int slot, ItemStack item, BiConsumer<Player, ClickType> action) {
        inventory.setItem(slot, item);
        actions.put(slot, action);
    }

    void set(int slot, ItemStack item) {
        inventory.setItem(slot, item);
    }

    /** Empties the menu while it stays open, to fill it again. */
    void clear() {
        inventory.clear();
        actions.clear();
    }

    /** Runs when the player closes this menu (also by leaving the server). */
    void onClose(Consumer<Player> action) {
        this.onClose = action;
    }

    void open(Player player) {
        player.openInventory(inventory);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    /** Keeps items in the menus and runs the clicked action. */
    static final class Clicks implements Listener {

        @EventHandler(priority = EventPriority.HIGH)
        void onClick(InventoryClickEvent event) {
            if (!(event.getView().getTopInventory().getHolder(false) instanceof Menu menu)) {
                return;
            }
            event.setCancelled(true);
            if (event.getWhoClicked() instanceof Player player
                    && event.getClickedInventory() == event.getView().getTopInventory()) {
                BiConsumer<Player, ClickType> action = menu.actions.get(event.getSlot());
                if (action != null) {
                    action.accept(player, event.getClick());
                }
            }
        }

        @EventHandler(priority = EventPriority.MONITOR)
        void onClose(InventoryCloseEvent event) {
            if (event.getInventory().getHolder(false) instanceof Menu menu
                    && event.getPlayer() instanceof Player player) {
                menu.onClose.accept(player);
            }
        }

        @EventHandler(priority = EventPriority.HIGH)
        void onDrag(InventoryDragEvent event) {
            if (event.getView().getTopInventory().getHolder(false) instanceof Menu) {
                event.setCancelled(true);
            }
        }
    }
}
