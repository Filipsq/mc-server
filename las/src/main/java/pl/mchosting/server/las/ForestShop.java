package pl.mchosting.server.las;

import java.util.*;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import pl.mchosting.server.api.*;

final class ForestShop implements ShopSection, Listener {
    enum Offer {
        HERBS(Material.RED_MUSHROOM, "Zielarz", 100, "Podwójne zbiory grzybów"),
        RANGER(Material.SPRUCE_SAPLING, "Leśniczy", 250, "Klasa • 3 drewna z drzewa"),
        PACK(Material.CHEST, "Kieszenie", 120, "+6 miejsc w plecaku"),
        SPEED(Material.SUGAR, "Szybkie zbiory", 160, "+1 drewna z każdego drzewa"),
        SOUL(Material.SOUL_LANTERN, "Błękitny płomień", 60, "Efekt latarki"),
        BLOOM(Material.CHERRY_SAPLING, "Kwiat wiśni", 90, "Efekt latarki");

        final Material icon;
        final String name, description;
        final int price;

        Offer(Material icon, String name, int price, String description) {
            this.icon = icon;
            this.name = name;
            this.price = price;
            this.description = description;
        }

        String id() {
            return "las." + name().toLowerCase(Locale.ROOT);
        }

        String cost() {
            return price + (this == HERBS ? " leśnych monet" : " mcoinów");
        }

        boolean premiumBonus() {
            return this == RANGER || this == PACK || this == SPEED;
        }
    }

    private record View(Inventory inventory, Offer confirm) {}

    private final Map<UUID, View> views = new HashMap<>();
    private final LasPlugin game;
    private final ProfileService profiles;

    ForestShop(LasPlugin game, ProfileService profiles) {
        this.game = game;
        this.profiles = profiles;
    }

    void dismiss(UUID id) {
        View view = views.remove(id);
        Player p = Bukkit.getPlayer(id);
        if (view != null && p != null && p.getOpenInventory().getTopInventory() == view.inventory()) p.closeInventory();
    }

    public String key() {
        return "LAS";
    }

    public String title() {
        return "Przeklęty Las";
    }

    public List<String> description() {
        return List.of("Klasy, dodatki i efekty latarki", "Stałe odblokowania na konto");
    }

    public boolean available(UUID id) {
        return game.isPlaying(id);
    }

    public void open(UUID id) {
        show(id, null);
    }

    private ItemStack icon(Material type, String name, String... lines) {
        ItemStack item = new ItemStack(type);
        item.editMeta(meta -> {
            meta.displayName(Component.text(name));
            meta.lore(Arrays.stream(lines).map(Component::text).toList());
        });
        return item;
    }

    private void show(UUID id, Offer confirm) {
        Player player = Bukkit.getPlayer(id);
        PlayerProfile profile = profiles.profile(id).orElse(null);
        if (player == null || profile == null || !available(id)) return;
        Journal journal = new Journal(player);
        Inventory menu =
                Bukkit.createInventory(null, 27, Component.text(confirm == null ? "Leśny sklep" : "Potwierdź zakup"));
        menu.setItem(
                4,
                icon(
                        Material.BOOK,
                        "Leśne monety: " + journal.coins() + " • Mcoiny: " + profile.mcoins(),
                        journal.goals(),
                        journal.badges(),
                        "Każde zadanie daje 25 leśnych monet"));
        if (confirm == null) {
            for (Offer offer : Offer.values()) {
                boolean owned = offer == Offer.HERBS
                        ? journal.herbalist()
                        : profile.cosmetics().owns(offer.id());
                menu.setItem(
                        10 + offer.ordinal(),
                        icon(
                                offer.icon,
                                offer.name,
                                offer.description,
                                owned ? "Posiadasz • kliknij, aby użyć" : offer.cost() + " • na stałe",
                                offer.premiumBonus()
                                        ? "Aktywacja przenosi drużynę do rankingu Plus"
                                        : "Przeklęty Las"));
            }
            menu.setItem(22, icon(Material.MILK_BUCKET, "Wyłącz dodatki i efekt, wróć do Drwala"));
        } else {
            menu.setItem(
                    20,
                    icon(
                            Material.LIME_CONCRETE,
                            "Kup: " + confirm.name,
                            confirm.description,
                            "Zapłacisz " + confirm.cost(),
                            "Jednorazowy zakup na konto"));
            ItemStack back = icon(Material.OAK_DOOR, "Wróć bez zakupu");
            // The open door means "back" on the whole server.
            if (Bukkit.getServer().isResourcePackRequired())
                back.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "gui/back")));
            menu.setItem(24, back);
        }
        player.openInventory(menu);
        if (player.getOpenInventory().getTopInventory() == menu) views.put(id, new View(menu, confirm));
    }

    @EventHandler
    public void close(InventoryCloseEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        View view = views.get(id);
        if (view != null && view.inventory() == event.getInventory()) views.remove(id);
    }

    @EventHandler
    public void drag(InventoryDragEvent event) {
        if (views.containsKey(event.getWhoClicked().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler
    public void click(InventoryClickEvent event) {
        UUID id = event.getWhoClicked().getUniqueId();
        View view = views.get(id);
        if (view == null || view.inventory() != event.getView().getTopInventory()) return;
        event.setCancelled(true);
        if (event.getClick() != ClickType.LEFT) return;
        int slot = event.getRawSlot();
        Bukkit.getScheduler().runTask(game, () -> {
            Player player = Bukkit.getPlayer(id);
            if (player == null || views.get(id) != view || !available(id)) return;
            PlayerProfile profile = profiles.profile(id).orElse(null);
            if (profile == null) return;
            Journal journal = new Journal(player);
            Offer offer = view.confirm();
            if (offer != null) {
                if (slot == 24) open(id);
                if (slot != 20) return;
                if (offer == Offer.HERBS)
                    player.sendMessage(journal.unlock() ? "Odblokowano Zielarza." : "Brakuje leśnych monet.");
                else
                    player.sendMessage(
                            switch (profiles.buyCosmetic(id, offer.id(), offer.price)) {
                                case BOUGHT -> "Kupiono: " + offer.name + ". Kliknij przedmiot, by go aktywować.";
                                case ALREADY_OWNED -> "Już posiadasz ten dodatek.";
                                case TOO_FEW_MCOINS -> "Brakuje mcoinów. " + Mcoins.SHOP_URL;
                            });
                open(id);
                return;
            }
            if (slot == 22) {
                game.activate(player, null);
                player.closeInventory();
            } else if (slot >= 10 && slot < 10 + Offer.values().length) {
                Offer selected = Offer.values()[slot - 10];
                if (selected == Offer.HERBS
                        ? journal.herbalist()
                        : profile.cosmetics().owns(selected.id())) {
                    game.activate(player, selected);
                    player.closeInventory();
                } else show(id, selected);
            }
        });
    }
}
