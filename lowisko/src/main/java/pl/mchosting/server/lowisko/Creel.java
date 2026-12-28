package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;

/**
 * The fish on board, to look at: whoever opens the inventory sees their {@link Bag} and everything that is in it. As long as
 * another window is open they are not there: its picture reaches down over the inventory, and they would lie on top of it.
 */
final class Creel implements Part, Listener {

    /** The slots of an inventory above the hotbar. The bag lies in the first one. */
    private static final int FIRST = 9;

    private static final int LAST = 35;

    /** Ticks between two looks at what has changed. */
    private static final int LOOK = 10;

    private final LowiskoPlugin game;

    /** What every player has seen the last time. */
    private final Map<UUID, List<Object>> shown = new HashMap<>();

    Creel(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void tick(Player player, Journal journal) {
        if ((game.getServer().getCurrentTick() + player.getEntityId()) % LOOK != 0) {
            return;
        }
        if (!own(player.getOpenInventory().getType())) {
            // Whatever has changed until then is put in when it closes.
            shown.remove(player.getUniqueId());
            return;
        }
        List<Object> look = new ArrayList<>(journal.net);
        look.add(journal.bag);
        look.add(journal.room());
        look.add(Shop.extra(journal));
        look.add(player.hasResourcePack());
        if (!look.equals(shown.put(player.getUniqueId(), look))) {
            fill(player, journal);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player player
                && game.isPlaying(player.getUniqueId())
                && player.hasResourcePack()
                && !own(event.getInventory().getType())) {
            for (int slot = FIRST; slot <= LAST; slot++) {
                player.getInventory().setItem(slot, null);
            }
        }
    }

    /** The inventory of the player and no window. */
    private static boolean own(InventoryType type) {
        return type == InventoryType.CRAFTING || type == InventoryType.CREATIVE;
    }

    @Override
    public void leave(Player player) {
        shown.remove(player.getUniqueId());
    }

    private static void fill(Player player, Journal journal) {
        boolean pictures = player.hasResourcePack();
        List<Catch> fish = NetWindow.dearest(journal);
        player.getInventory().setItem(FIRST, bag(journal, pictures));
        int places = LAST - FIRST;
        boolean more = fish.size() > places;
        for (int i = 0; i < places; i++) {
            ItemStack item = null;
            if (more && i == places - 1) {
                item = rest(fish.size() - i, pictures);
            } else if (i < fish.size()) {
                item = NetWindow.fish(journal, pictures, fish.get(i));
            }
            player.getInventory().setItem(FIRST + 1 + i, item);
        }
    }

    private static ItemStack bag(Journal journal, boolean pictures) {
        long worth =
                journal.net.stream().mapToLong(fish -> Shop.pays(journal, fish)).sum();
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Ryby: <white>" + journal.net.size() + " z " + journal.room());
        lore.add("<gray>W plecaku <white>" + journal.bag.fish + "<gray>, w łódce <white>" + journal.hold(journal.boat));
        if (worth > 0) {
            lore.add("<gray>Razem warte <#ffc93c>" + Words.shells(worth));
        }
        lore.add(
                journal.full()
                        ? "<#ff8f7a>Pełno! Popłyń na wyspę do rybaka."
                        : "<gray>Ryby sprzedasz rybakowi na wyspie.");
        return Window.icon(
                pictures,
                "lowisko/plecak_" + journal.bag.id(),
                Material.BUNDLE,
                "<#ffd36b><b>" + journal.bag.label,
                lore);
    }

    /** Stands for those that have no slot of their own. */
    private static ItemStack rest(int count, boolean pictures) {
        ItemStack item = Window.icon(
                pictures,
                "lowisko/plecak_" + Bag.WIADRO.id(),
                Material.BUNDLE,
                "<white>I jeszcze " + Words.fish(count),
                List.of());
        item.editMeta(meta -> meta.setMaxStackSize(99));
        item.setAmount(Math.clamp(count, 1, 99));
        return item;
    }
}
