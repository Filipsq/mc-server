package pl.mchosting.server.hub;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/** A chest menu where clicking an item runs an action. Items can never be taken out. */
final class Menu implements InventoryHolder {

    private final Inventory inventory;
    private final Map<Integer, BiConsumer<Player, ClickType>> actions = new HashMap<>();

    Menu(int size, Component title) {
        this.inventory = Bukkit.createInventory(this, size, title);
    }

    void set(int slot, ItemStack item, Consumer<Player> action) {
        set(slot, item, (player, click) -> action.accept(player));
    }

    /** Like {@link #set(int, ItemStack, Consumer)}, for actions that depend on how the item was clicked. */
    void set(int slot, ItemStack item, BiConsumer<Player, ClickType> action) {
        inventory.setItem(slot, item);
        actions.put(slot, action);
    }

    void set(int slot, ItemStack item) {
        inventory.setItem(slot, item);
        actions.remove(slot);
    }

    void click(Player player, int slot, ClickType click) {
        BiConsumer<Player, ClickType> action = actions.get(slot);
        if (action != null) {
            action.accept(player, click);
        }
    }

    void open(Player player) {
        player.openInventory(inventory);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
