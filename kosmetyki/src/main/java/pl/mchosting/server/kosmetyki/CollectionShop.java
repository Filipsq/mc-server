package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.api.CosmeticPurchase;
import pl.mchosting.server.api.Cosmetics;
import pl.mchosting.server.api.ProfileService;

/**
 * The collections in the mcoin shop: the list of them, and for each one a window with a figure that wears all of it,
 * where the whole outfit is tried on, bought and put on at once. Main thread only.
 */
final class CollectionShop {

    /** Where a player is in the list of collections. */
    private record Page(int page, boolean onlyMine) {}

    /** The things of a collection a player looks through one by one. */
    private record Parts(Collection collection, int page) {}

    private final Server server;
    private final ProfileService profiles;
    private final TryOns tryOns;
    private final ShopMenu shop;

    private final Confirmations<Collection> confirming = new Confirmations<>();
    private final Map<UUID, Page> pages = new HashMap<>();

    /** The product whose window led to the collection; nobody here came from the list. */
    private final Map<UUID, Cosmetic> cameFrom = new HashMap<>();

    /** Players whose products were opened from the things of a collection: there the door of a product leads back to. */
    private final Map<UUID, Parts> parts = new HashMap<>();

    /** When the window of a collection opened: see {@link ShopMenu#tooSoon}. */
    private final Map<UUID, Long> opened = new HashMap<>();

    CollectionShop(Server server, ProfileService profiles, TryOns tryOns, ShopMenu shop) {
        this.server = server;
        this.profiles = profiles;
        this.tryOns = tryOns;
        this.shop = shop;
    }

    /** All collections, four on a page, where the player last left them. */
    void list(Player player) {
        list(player, pages.getOrDefault(player.getUniqueId(), new Page(0, false)));
    }

    private void list(Player player, Page wanted) {
        Cosmetics cosmetics = shop.cosmetics(player);
        List<Collection> all = Arrays.stream(Collection.values())
                .filter(collection -> !wanted.onlyMine()
                        || collection.missing(owns(cosmetics)).isEmpty())
                .toList();
        int count = Math.max(1, (all.size() + ShopMenu.CARDS - 1) / ShopMenu.CARDS);
        Page here = new Page(Math.clamp(wanted.page(), 0, count - 1), wanted.onlyMine());
        pages.put(player.getUniqueId(), here);
        List<Collection> shown = all.stream()
                .skip((long) here.page() * ShopMenu.CARDS)
                .limit(ShopMenu.CARDS)
                .toList();
        List<ShopFont.Card> cards = shown.stream()
                .map(collection -> new ShopFont.Card(
                        collection.ordinal(), collection.priceOfTheRest(owns(cosmetics)), state(cosmetics, collection)))
                .toList();
        boolean pack = Pack.active(server);
        Menu menu = shop.window(
                player,
                ShopFont.collections(cards, here.page() + 1, count, here.onlyMine(), shop.mcoins(player)),
                "Kolekcje " + (here.page() + 1) + "/" + count);
        for (int i = 0; i < shown.size(); i++) {
            Collection collection = shown.get(i);
            ShopMenu.fill(
                    menu,
                    pack,
                    ShopMenu.cardSlots(i),
                    icon(cosmetics, collection, "Kliknij, aby zobaczyć"),
                    (who, how) -> {
                        cameFrom.remove(who.getUniqueId());
                        who.playSound(ShopMenu.CLICK);
                        open(who, collection);
                    });
        }
        ShopMenu.pages(menu, pack, here.page(), count, (who, page) -> list(who, new Page(page, here.onlyMine())));
        ShopMenu.fill(
                menu,
                pack,
                new int[] {48},
                ShopMenu.icon(
                        Material.LIME_DYE,
                        here.onlyMine() ? "<green><b>Tylko kupione: włączone" : "<green>Tylko kupione",
                        List.of("<gray>Pokazuje kolekcje, które masz całe.", "", "<yellow>Kliknij, aby przełączyć")),
                (who, how) -> {
                    who.playSound(ShopMenu.CLICK);
                    list(who, new Page(0, !here.onlyMine()));
                });
        ShopMenu.door(menu, pack, "Wróć do sklepu", shop::open);
        menu.open(player);
    }

    /** The collection of a product, from its window; the door leads back to the product. */
    void open(Player player, Collection collection, Cosmetic from) {
        Parts inside = parts.get(player.getUniqueId());
        if (inside == null || inside.collection() != collection) {
            cameFrom.put(player.getUniqueId(), from);
        }
        open(player, collection);
    }

    /** A collection's own window: a figure in all of it, what it costs, and everything done at once. */
    private void open(Player player, Collection collection) {
        UUID id = player.getUniqueId();
        confirming.forget(id);
        opened.put(id, System.currentTimeMillis());
        Cosmetics cosmetics = shop.cosmetics(player);
        ShopFont.State state = state(cosmetics, collection);
        long rest = collection.priceOfTheRest(owns(cosmetics));
        boolean pack = Pack.active(server);
        Menu menu = shop.window(
                player,
                ShopFont.collection(collection.ordinal(), rest, state, shop.mcoins(player)),
                collection.title());
        ItemStack about = icon(cosmetics, collection, null);
        ShopMenu.fill(menu, pack, ShopMenu.PICTURE_SLOTS, about, (who, how) -> {});
        ShopMenu.fill(menu, pack, ShopMenu.PRICE_SLOTS, about, (who, how) -> {});
        ShopMenu.fill(
                menu,
                pack,
                ShopMenu.FIRST_BUTTON,
                ShopMenu.icon(
                        Material.ARMOR_STAND,
                        "<aqua><b>Przymierz całość",
                        List.of(
                                "<gray>Zakłada cały strój na chwilę, bez kupowania:",
                                "<gray>najpierw z peleryną, potem ze skrzydłami.",
                                "<gray>Naciśnij F5, żeby zobaczyć siebie.")),
                (who, how) -> tryOn(who, collection));
        ItemStack action = switch (state) {
            case SALE ->
                ShopMenu.icon(
                        Material.GOLD_INGOT,
                        "<gold><b>Kup "
                                + (collection.owned(owns(cosmetics)) == 0 ? "całą kolekcję" : "brakujące rzeczy")
                                + " za " + Text.number(rest) + " mcoin",
                        List.of("<gray>Zapytamy jeszcze raz przed zakupem."));
            case OWNED -> ShopMenu.icon(Material.LIME_DYE, "<green><b>Załóż całość", List.of());
            case WORN -> ShopMenu.icon(Material.BUCKET, "<white><b>Zdejmij całość", List.of());
        };
        ShopMenu.fill(menu, pack, ShopMenu.SECOND_BUTTON, action, (who, how) -> {
            if (!ShopMenu.tooSoon(opened.get(who.getUniqueId()))) {
                act(who, collection);
            }
        });
        ShopMenu.fill(
                menu,
                pack,
                ShopMenu.THIRD_BUTTON,
                ShopMenu.icon(
                        Material.CHEST,
                        "<aqua><b>Co jest w kolekcji",
                        List.of("<gray>Każdą rzecz kupisz też osobno.", "", "<yellow>Kliknij, aby zobaczyć")),
                (who, how) -> {
                    who.playSound(ShopMenu.CLICK);
                    parts(who, collection, 0);
                });
        ShopMenu.door(menu, pack, "Wróć", who -> {
            parts.remove(who.getUniqueId());
            Cosmetic from = cameFrom.get(who.getUniqueId());
            if (from == null) {
                list(who);
            } else {
                shop.product(who, from);
            }
        });
        menu.open(player);
    }

    /** The things of a collection one by one; a click opens the product. */
    private void parts(Player player, Collection collection, int page) {
        parts.put(player.getUniqueId(), new Parts(collection, page));
        Cosmetics cosmetics = shop.cosmetics(player);
        List<Cosmetic> all = collection.parts();
        int count = (all.size() + ShopMenu.CARDS - 1) / ShopMenu.CARDS;
        List<Cosmetic> shown = all.subList(page * ShopMenu.CARDS, Math.min(all.size(), (page + 1) * ShopMenu.CARDS));
        boolean pack = Pack.active(server);
        Menu menu = shop.window(
                player,
                ShopFont.collectionParts(
                        collection.ordinal(),
                        shown.stream()
                                .map(part -> ShopMenu.card(cosmetics, part))
                                .toList(),
                        page + 1,
                        count,
                        shop.mcoins(player)),
                collection.title() + " " + (page + 1) + "/" + count);
        for (int i = 0; i < shown.size(); i++) {
            shop.productCard(menu, pack, i, cosmetics, shown.get(i));
        }
        ShopMenu.pages(menu, pack, page, count, (who, to) -> parts(who, collection, Math.clamp(to, 0, count - 1)));
        ShopMenu.door(menu, pack, "Wróć", who -> open(who, collection));
        menu.open(player);
    }

    /** Back from a product to the things of its collection, if it was opened from there. */
    boolean back(Player player) {
        Parts inside = parts.get(player.getUniqueId());
        if (inside == null) {
            return false;
        }
        parts(player, inside.collection(), inside.page());
        return true;
    }

    /** The player now looks through another list of products. */
    void left(UUID player) {
        parts.remove(player);
    }

    void forget(UUID player) {
        confirming.forget(player);
        pages.remove(player);
        cameFrom.remove(player);
        parts.remove(player);
        opened.remove(player);
    }

    private void tryOn(Player player, Collection collection) {
        long millis = tryOns.start(player.getUniqueId(), collection.parts(), System.currentTimeMillis());
        player.closeInventory();
        player.playSound(ShopMenu.CLICK);
        player.sendMessage(Text.text("<aqua>Przymierzasz: <gold>" + collection.title() + "</gold> przez "
                + millis / 1000 + " s, najpierw z peleryną, potem ze skrzydłami. "
                + "<gray>Naciśnij F5, żeby zobaczyć siebie."));
    }

    /** The middle button: put all of it on or off, or go and ask before buying what is missing. */
    private void act(Player player, Collection collection) {
        Cosmetics cosmetics = shop.cosmetics(player);
        switch (state(cosmetics, collection)) {
            case SALE -> {
                long rest = collection.priceOfTheRest(owns(cosmetics));
                if (shop.mcoins(player) < rest) {
                    shop.tooFew(player, rest);
                    return;
                }
                player.playSound(ShopMenu.CLICK);
                confirm(player, collection);
            }
            case OWNED -> {
                putOn(player, collection);
                player.playSound(ShopMenu.CLICK);
                open(player, collection);
            }
            case WORN -> {
                for (Cosmetic part : collection.outfit(worn(cosmetics))) {
                    profiles.wearCosmetic(player.getUniqueId(), part.slot().id(), Optional.empty());
                }
                player.playSound(ShopMenu.CLICK);
                open(player, collection);
            }
        }
    }

    private void putOn(Player player, Collection collection) {
        for (Cosmetic part : collection.outfit(worn(shop.cosmetics(player)))) {
            profiles.wearCosmetic(player.getUniqueId(), part.slot().id(), Optional.of(part.id()));
        }
    }

    /** "Do you really buy it?": what is missing, the price, the mcoins left afterwards, yes and no. */
    private void confirm(Player player, Collection collection) {
        Cosmetics cosmetics = shop.cosmetics(player);
        long rest = collection.priceOfTheRest(owns(cosmetics));
        long left = shop.mcoins(player) - rest;
        List<String> lines = new ArrayList<>();
        for (Cosmetic part : collection.missing(owns(cosmetics))) {
            lines.add("<white>+ " + part.displayName());
        }
        lines.add("<gray>Cena: <gold>" + Text.number(rest) + " mcoin");
        lines.add("<gray>Po zakupie zostanie Ci: <gold>" + Text.number(left) + " mcoin");
        boolean pack = Pack.active(server);
        Menu menu = shop.window(
                player,
                ShopFont.confirmCollection(collection.ordinal(), rest, shop.mcoins(player)),
                "Kupić: " + collection.title());
        ItemStack about = ShopMenu.icon(Material.CHEST, "<gold><b>" + collection.title(), lines);
        ShopMenu.fill(menu, pack, ShopMenu.PICTURE_SLOTS, about, (who, how) -> {});
        ShopMenu.fill(menu, pack, ShopMenu.PRICE_SLOTS, about, (who, how) -> {});
        ShopMenu.fill(menu, pack, ShopMenu.FIRST_BUTTON, about, (who, how) -> {});
        ShopMenu.fill(
                menu,
                pack,
                ShopMenu.SECOND_BUTTON,
                ShopMenu.icon(Material.LIME_DYE, "<green><b>Kupuję za " + Text.number(rest) + " mcoin", lines),
                (who, how) -> buy(who, collection));
        ShopMenu.fill(
                menu,
                pack,
                ShopMenu.THIRD_BUTTON,
                ShopMenu.icon(Material.RED_DYE, "<red><b>Anuluj", List.of()),
                (who, how) -> {
                    who.playSound(ShopMenu.CLICK);
                    open(who, collection);
                });
        ShopMenu.door(menu, pack, "Wróć", who -> open(who, collection));
        menu.open(player);
        confirming.ask(player.getUniqueId(), collection, System.currentTimeMillis());
    }

    /** Buys the missing things after "yes" and puts the whole outfit on; like a product, one window buys once. */
    private void buy(Player player, Collection collection) {
        UUID id = player.getUniqueId();
        if (!confirming.confirm(id, collection, System.currentTimeMillis())) {
            return;
        }
        Cosmetics cosmetics = shop.cosmetics(player);
        List<Cosmetic> missing = collection.missing(owns(cosmetics));
        List<Long> shares = collection.shares(owns(cosmetics));
        long rest = shares.stream().mapToLong(Long::longValue).sum();
        if (shop.mcoins(player) < rest) {
            shop.tooFew(player, rest);
            open(player, collection);
            return;
        }
        for (int i = 0; i < missing.size(); i++) {
            if (profiles.buyCosmetic(id, missing.get(i).id(), shares.get(i)) == CosmeticPurchase.TOO_FEW_MCOINS) {
                break; // cannot happen after the check above; never take more than was shown
            }
        }
        if (tryOns.only(id, collection.parts())) {
            tryOns.stop(id);
        }
        if (collection.missing(owns(shop.cosmetics(player))).isEmpty()) {
            putOn(player, collection);
        }
        player.playSound(ShopMenu.BUY);
        player.sendMessage(Text.text("<green>Kupiono: <gold>" + collection.title()
                + "</gold>! Masz ją już na sobie, a w garderobie " + "wybierzesz, czy nosić pelerynę, czy skrzydła."));
        open(player, collection);
    }

    private static Predicate<Cosmetic> owns(Cosmetics cosmetics) {
        return part -> cosmetics.owns(part.id());
    }

    private static Predicate<Cosmetic> worn(Cosmetics cosmetics) {
        return part -> ShopMenu.worn(cosmetics, part);
    }

    private static ShopFont.State state(Cosmetics cosmetics, Collection collection) {
        if (!collection.missing(owns(cosmetics)).isEmpty()) {
            return ShopFont.State.SALE;
        }
        return collection.worn(worn(cosmetics)) ? ShopFont.State.WORN : ShopFont.State.OWNED;
    }

    /** The collection as an item: its things, which of them the player has, and what the rest costs. */
    static ItemStack icon(Cosmetics cosmetics, Collection collection, String click) {
        List<String> lore = new ArrayList<>(progress(cosmetics, collection));
        lore.add("");
        lore.addAll(price(cosmetics, collection));
        if (click != null) {
            lore.add("");
            lore.add("<yellow>" + click);
        }
        return ShopMenu.icon(CosmeticLook.icon(collection.parts().getFirst()), "<gold><b>" + collection.title(), lore);
    }

    /** A line for every thing of the collection and how many of them the player has. */
    static List<String> progress(Cosmetics cosmetics, Collection collection) {
        List<String> lines = new ArrayList<>();
        for (Cosmetic part : collection.parts()) {
            lines.add((cosmetics.owns(part.id()) ? "<green>✔ " : "<gray>✘ ") + part.displayName());
        }
        lines.add("<gray>Postęp kolekcji: <white>" + collection.owned(owns(cosmetics)) + "/"
                + collection.parts().size());
        return lines;
    }

    private static List<String> price(Cosmetics cosmetics, Collection collection) {
        if (collection.missing(owns(cosmetics)).isEmpty()) {
            return List.of(collection.worn(worn(cosmetics)) ? "<aqua>Masz ją całą na sobie" : "<green>Masz ją całą");
        }
        long rest = collection.priceOfTheRest(owns(cosmetics));
        long apart = collection.missing(owns(cosmetics)).stream()
                .mapToLong(Cosmetic::price)
                .sum();
        String what = collection.owned(owns(cosmetics)) == 0 ? "Cała kolekcja: " : "Brakujące rzeczy razem: ";
        return List.of("<gray>" + what + "<gold>" + Text.number(rest) + " mcoin"
                + (rest < apart ? "<gray> zamiast <gold>" + Text.number(apart) : ""));
    }
}
