package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;

/**
 * What a player sees in their own inventory: everything of the {@link Locker}, and beside the bag the dearest fish in it. A click opens
 * the window about a thing, also about those in the {@link Hotbar}. As long as a window is open nothing of the locker is there: its
 * picture reaches down over the inventory, and they would lie on top of it.
 */
final class Creel implements Part, Listener {

    /** Ticks between two looks at what has changed. */
    private static final int LOOK = 20;

    /** The plugin with the shop and the wardrobe of the whole network. */
    private static final String SHOP = "MchostingKosmetyki";

    /** Said once to everybody, in the middle of the screen. */
    static final String NEWS = "Twój ekwipunek!";

    /** What lies in the slots of a player, to build only anew what looks different. */
    private static final class Shown {
        private final boolean pictures;
        private final Map<Locker, Tag> tags = new EnumMap<>(Locker.class);
        private final ItemStack[] things = new ItemStack[Locker.LAST + 1];
        private List<Object> fish = List.of();

        private Shown(boolean pictures) {
            this.pictures = pictures;
        }
    }

    private final LowiskoPlugin game;
    private final Map<UUID, Shown> shown = new HashMap<>();

    Creel(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void join(Player player, Journal journal) {
        put(player, journal, true);
    }

    @Override
    public void tick(Player player, Journal journal) {
        // Whatever changes while a window is open is put in when it closes.
        if ((game.getServer().getCurrentTick() + player.getEntityId()) % LOOK == 0
                && own(player.getOpenInventory().getType())) {
            put(player, journal, false);
            if (journal.schooling.course().over()
                    && !game.lessons().guides(player)
                    && journal.told.add(Hint.EKWIPUNEK)) {
                game.cheers()
                        .say(
                                player,
                                "<#ffd36b><b>" + NEWS,
                                "<white>Album, drzewko i sprzęt: klawisz <yellow><key:key.inventory>",
                                100,
                                Cheers.Size.BIG);
            }
        }
    }

    @Override
    public void leave(Player player) {
        shown.remove(player.getUniqueId());
    }

    /** The inventory of the player and no window. */
    private static boolean own(InventoryType type) {
        return type == InventoryType.CRAFTING || type == InventoryType.CREATIVE;
    }

    // ---------------------------------------------------------------- what lies there

    /** @param all also what looks as before: something else was in the slots */
    private void put(Player player, Journal journal, boolean all) {
        boolean pictures = player.hasResourcePack();
        Shown now = shown.get(player.getUniqueId());
        if (now == null || now.pictures != pictures) {
            now = new Shown(pictures);
            shown.put(player.getUniqueId(), now);
        }
        ItemStack[] before = now.things.clone();
        for (Locker place : Locker.values()) {
            Tag tag = there(place) ? Tag.of(journal, place).orElse(null) : null;
            if (!Objects.equals(tag, now.tags.put(place, tag))) {
                now.things[place.slot] = tag == null ? null : item(tag, plain(place), pictures);
            }
        }
        fish(journal, now);
        for (int slot = Locker.FIRST; slot <= Locker.LAST; slot++) {
            if (all || before[slot] != now.things[slot]) {
                player.getInventory().setItem(slot, now.things[slot]);
            }
        }
    }

    /** Whether there is somebody who opens what is behind it. */
    private boolean there(Locker place) {
        return place != Locker.SHOP && place != Locker.CLOTHES
                || game.getServer().getPluginManager().isPluginEnabled(SHOP);
    }

    private static void fish(Journal journal, Shown now) {
        List<Catch> fish = NetWindow.dearest(journal);
        // The last place stands for all that have none of their own.
        int places = fish.size() > Locker.FISH ? Locker.FISH - 1 : fish.size();
        List<Object> look = new ArrayList<>(fish.subList(0, places));
        look.add(fish.size());
        look.add(Shop.extra(journal));
        if (look.equals(now.fish)) {
            return;
        }
        now.fish = look;
        for (int i = 0; i < Locker.FISH; i++) {
            now.things[Locker.slot(i)] = i < places
                    ? NetWindow.fish(journal, now.pictures, fish.get(i), Tag.click("wszystkie Twoje ryby"))
                    : i < fish.size() ? item(Tag.rest(fish.size() - i), Material.BUNDLE, now.pictures) : null;
        }
    }

    private static ItemStack item(Tag tag, Material plain, boolean pictures) {
        ItemStack item = Window.icon(
                pictures && !tag.model().isEmpty(), "lowisko/" + tag.model(), plain, tag.name(), tag.lore());
        if (!tag.tints().isEmpty()) {
            Vessel.colour(item, tag.tints());
        }
        if (tag.shines()) {
            item.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        }
        if (tag.count() > 1) {
            item.editMeta(meta -> meta.setMaxStackSize(99));
            item.setAmount(Math.min(tag.count(), 99));
        }
        return item;
    }

    /** What stands for a thing without the pack. */
    private static Material plain(Locker place) {
        return switch (place) {
            case BAG -> Material.BUNDLE;
            case NEXT_ROD -> Material.FISHING_ROD;
            case NEXT_BOAT -> Material.OAK_BOAT;
            case ALBUM -> Material.BOOK;
            case TREE -> Material.TUBE_CORAL;
            case CLOTHES -> Material.LEATHER_CHESTPLATE;
            // The same as in the hub and in all other games.
            case SHOP -> Material.EMERALD;
            case LURE -> Material.BREAD;
            case TROPHY -> Material.BONE;
            case ANIMAL -> Material.CAT_SPAWN_EGG;
            case STATS -> Material.PAPER;
        };
    }

    // ---------------------------------------------------------------- windows over it

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void onOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player player
                && game.isPlaying(player.getUniqueId())
                && player.hasResourcePack()
                && !own(event.getInventory().getType())
                // These rows belong to our own windows, which fill them themselves.
                && !(event.getInventory().getHolder(false) instanceof Window)) {
            for (int slot = Locker.FIRST; slot <= Locker.LAST; slot++) {
                player.getInventory().setItem(slot, null);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onClose(InventoryCloseEvent event) {
        // What a window has put there has to go before the player sees the inventory again.
        if (event.getReason() != InventoryCloseEvent.Reason.OPEN_NEW
                && event.getPlayer() instanceof Player player
                && game.isPlaying(player.getUniqueId())
                && !own(event.getInventory().getType())) {
            game.journal(player).ifPresent(journal -> put(player, journal, true));
        }
    }

    // ---------------------------------------------------------------- a click

    /** Whether it is a player of ours who looks into their inventory. */
    private boolean looks(InventoryView view) {
        return view.getType() == InventoryType.CRAFTING
                && game.isPlaying(view.getPlayer().getUniqueId());
    }

    @EventHandler
    void onClick(InventoryClickEvent event) {
        if (!looks(event.getView()) || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        // Nothing leaves its place here, not even into the four slots to craft something.
        event.setCancelled(true);
        if (!player.getInventory().equals(event.getClickedInventory())
                || !event.getClick().isLeftClick() && !event.getClick().isRightClick()) {
            return;
        }
        ItemStack thing = event.getCurrentItem();
        int slot = event.getSlot();
        if (Hotbar.opens(slot) && thing != null && !thing.isEmpty()) {
            game.getServer()
                    .getScheduler()
                    .runTask(game, () -> reader(player).ifPresent(journal -> change(player, journal, slot)));
            return;
        }
        Optional<Locker> place = Locker.fish(slot) >= 0 ? Optional.of(Locker.BAG) : Locker.at(slot);
        if (place.isPresent() && thing != null && !thing.isEmpty()) {
            // The click has to be over first.
            game.getServer()
                    .getScheduler()
                    .runTask(game, () -> reader(player).ifPresent(journal -> open(player, journal, place.get())));
        }
    }

    @EventHandler
    void onDrag(InventoryDragEvent event) {
        if (looks(event.getView())) {
            event.setCancelled(true);
        }
    }

    /** The journal of a player who has time for a window now. */
    private Optional<Journal> reader(Player player) {
        Optional<Journal> journal = game.journal(player);
        // With a fish on the line there is no time to read.
        if (journal.isPresent() && game.angler(player).filter(Angler::busy).isPresent()) {
            player.closeInventory();
            game.boats().tell(player, "<yellow>Najpierw wyciągnij rybę.");
            return Optional.empty();
        }
        journal.ifPresent(one -> one.told.add(Hint.EKWIPUNEK));
        return journal;
    }

    /** What a click on a thing in the hotbar opens: there the player takes another one of the kind. */
    private void change(Player player, Journal journal, int slot) {
        switch (slot) {
            case Hotbar.ROD -> new RodWindow(game, player, journal, Counter.BAG, null, false).open();
            case Hotbar.BAIT -> new GroundbaitWindow(game, player, journal, Counter.BAG, null, null).open();
            case Hotbar.BOAT ->
                BoatWindow.boats(game, player, journal, Counter.BAG, journal.boat)
                        .open();
            case Hotbar.BELL -> TravelWindow.of(game, player, journal).open();
            default -> {}
        }
    }

    private void open(Player player, Journal journal, Locker place) {
        switch (place) {
            case CLOTHES -> player.performCommand("kosmetyki garderoba");
            case SHOP -> player.performCommand("kosmetyki");
            case BAG -> new NetWindow(game, player, journal, Counter.BAG, 0).open();
            case NEXT_ROD ->
                new RodWindow(
                                game,
                                player,
                                journal,
                                Counter.BAG,
                                Goals.rod(journal)
                                        .or(() -> Goals.given(journal))
                                        .orElse(null),
                                false)
                        .open();
            case NEXT_BOAT ->
                BoatWindow.boats(
                                game,
                                player,
                                journal,
                                Counter.BAG,
                                Goals.boat(journal)
                                        .or(() -> Goals.deed(journal).map(deed -> deed.boat))
                                        .orElse(journal.boat))
                        .open();
            case ALBUM -> AlbumWindow.here(game, player, journal).open();
            case TREE -> new SkillWindow(game, player, journal, null, null).open();
            case LURE -> new LureWindow(game, player, journal, Counter.BAG, null).open();
            case TROPHY -> game.trophies().show(player, TabWindow.Tab.TROFEA);
            case ANIMAL -> game.trophies().show(player, TabWindow.Tab.ZWIERZAKI);
            case STATS -> game.trophies().show(player, TabWindow.Tab.STATYSTYKI);
        }
    }
}
