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
import org.bukkit.inventory.PlayerInventory;

/** A chest menu where clicking an item runs an action. Items can never be taken out. */
final class Menu implements InventoryHolder {

    /** Hotbar (0–8) and backpack (9–35) of a player. */
    private static final int PLAYER_SLOTS = 36;

    private final Inventory inventory;
    private final Map<Integer, BiConsumer<Player, ClickType>> actions = new HashMap<>();
    /** Items shown in the player's own inventory while the menu is open (see {@link BorrowedInventory}). */
    private final Map<Integer, ItemStack> bottomItems = new HashMap<>();

    private final Map<Integer, BiConsumer<Player, ClickType>> bottomActions = new HashMap<>();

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

    /** Puts an item with an action in the player's own inventory (slot as in {@code PlayerInventory}). */
    void setBottom(int slot, ItemStack item, BiConsumer<Player, ClickType> action) {
        bottomItems.put(slot, item);
        bottomActions.put(slot, action);
    }

    boolean lendsPlayerInventory() {
        return !bottomItems.isEmpty();
    }

    void clickBottom(Player player, int slot, ClickType click) {
        BiConsumer<Player, ClickType> action = bottomActions.get(slot);
        if (action != null) {
            action.accept(player, click);
        }
    }

    void open(Player player) {
        if (bottomItems.isEmpty()) {
            player.openInventory(inventory);
            return;
        }
        // A cancelled InventoryOpenEvent never gets a matching close to restore the hotbar.
        if (player.openInventory(inventory) == null
                || player.getOpenInventory().getTopInventory().getHolder(false) != this) {
            return;
        }
        BorrowedInventory.borrow(player);
        PlayerInventory own = player.getInventory();
        for (int slot = 0; slot < PLAYER_SLOTS; slot++) {
            own.setItem(slot, bottomItems.get(slot));
        }
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
