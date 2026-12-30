package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;

/**
 * The fish on board, to look at: whoever opens the inventory sees their {@link Bag} and everything that is in it, and below the bag
 * the ways to the trophies and to the statistics. As long as another window is open nothing of it is there: its picture reaches
 * down over the inventory, and they would lie on top of it.
 */
final class Creel implements Part, Listener {

    /** The slots of an inventory above the hotbar. The bag lies in the first one. */
    private static final int FIRST = 9;

    private static final int LAST = 35;

    /** Below the bag. */
    private static final int TROPHIES = FIRST + 9;

    private static final int STATS = TROPHIES + 9;

    /** All other slots, for the fish. */
    private static final int[] FISH = IntStream.rangeClosed(FIRST, LAST)
            .filter(slot -> slot != FIRST && slot != TROPHIES && slot != STATS)
            .toArray();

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
                && !own(event.getInventory().getType())
                // These rows belong to our own windows, which fill them themselves.
                && !(event.getInventory().getHolder(false) instanceof Window)) {
            for (int slot = FIRST; slot <= LAST; slot++) {
                player.getInventory().setItem(slot, null);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onClose(InventoryCloseEvent event) {
        // What a window has put there has to go before the player sees the inventory again.
        if (event.getReason() != InventoryCloseEvent.Reason.OPEN_NEW
                && event.getPlayer() instanceof Player player
                && !own(event.getInventory().getType())) {
            game.journal(player).ifPresent(journal -> fill(player, journal));
        }
    }

    @EventHandler
    void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)
                || event.getView().getType() != InventoryType.CRAFTING
                || !player.getInventory().equals(event.getClickedInventory())) {
            return;
        }
        TabWindow.Tab tab = switch (event.getSlot()) {
            case TROPHIES -> TabWindow.Tab.TROFEA;
            case STATS -> TabWindow.Tab.STATYSTYKI;
            default -> null;
        };
        if (tab != null && game.isPlaying(player.getUniqueId())) {
            // The click has to be over first.
            game.getServer().getScheduler().runTask(game, () -> game.trophies().show(player, tab));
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
        player.getInventory()
                .setItem(
                        TROPHIES,
                        Window.icon(
                                pictures,
                                "lowisko/mala_trofeum_" + Trophy.CZASZKA_PIRATA.id(),
                                Material.BONE,
                                "<#ffd36b><b>Trofea i zwierzaki",
                                List.of("<gray>Zobacz, co wisi na Twojej łódce", "<gray>i kto z Tobą pływa.")));
        player.getInventory()
                .setItem(
                        STATS,
                        Window.icon(
                                pictures,
                                "lowisko/statystyki",
                                Material.PAPER,
                                "<#ffd36b><b>Statystyki",
                                List.of("<gray>Zobacz, ile masz szczęścia,", "<gray>prędkości i reszty.")));
        boolean more = fish.size() > FISH.length;
        for (int i = 0; i < FISH.length; i++) {
            ItemStack item = null;
            if (more && i == FISH.length - 1) {
                item = rest(fish.size() - i, pictures);
            } else if (i < fish.size()) {
                item = NetWindow.fish(journal, pictures, fish.get(i));
            }
            player.getInventory().setItem(FISH[i], item);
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
