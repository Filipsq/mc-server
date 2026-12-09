package pl.mchosting.server.hub;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Players' own items while a menu draws over their inventory. Kept here and given back when the
 * menu closes (also on quit and on plugin shutdown). Main thread only.
 */
final class BorrowedInventory {

    private static final Map<UUID, ItemStack[]> SAVED = new HashMap<>();

    private BorrowedInventory() {}

    /** Saves the player's items, unless they are already saved (a menu replaced by another). */
    static void borrow(Player player) {
        SAVED.computeIfAbsent(player.getUniqueId(), id -> {
            ItemStack[] contents = player.getInventory().getContents();
            ItemStack[] copy = new ItemStack[contents.length];
            for (int i = 0; i < contents.length; i++) {
                copy[i] = contents[i] == null ? null : contents[i].clone();
            }
            return copy;
        });
    }

    static void giveBack(Player player) {
        ItemStack[] saved = SAVED.remove(player.getUniqueId());
        if (saved != null) {
            player.getInventory().setContents(saved);
            player.updateInventory();
        }
    }

    static void giveBackAll(Server server) {
        for (UUID id : Map.copyOf(SAVED).keySet()) {
            Player player = server.getPlayer(id);
            if (player != null) {
                giveBack(player);
            }
        }
        SAVED.clear();
    }
}
