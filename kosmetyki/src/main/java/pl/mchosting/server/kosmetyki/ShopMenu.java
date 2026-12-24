package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.api.CosmeticPurchase;
import pl.mchosting.server.api.Cosmetics;
import pl.mchosting.server.api.Mcoins;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.ShopSection;

/**
 * The mcoin shop ({@code /kosmetyki}): big section pictures like the game menu in the hub, a
 * section per cosmetic slot and the sections game modes add (crates of Łowcy Okazów). Buying asks
 * for a second click, so a misclick never spends mcoins. Main thread only.
 */
final class ShopMenu {

    private static final int SIZE = 6;
    private static final int CLOSE_SLOT = 53;
    private static final int LOOKS_SLOT = 44;
    private static final int FAVOURITES_SLOT = 35;
    private static final int WARDROBE_SLOT = 26;

    /** The right part of the header: the player's mcoins and "buy more". */
    private static final int[] BALANCE_SLOTS = {5, 6, 7, 8, 14, 15, 16, 17};

    /** The left part of the header opens the shops of the game the player is in. */
    private static final int[] GAMES_SLOTS = {0, 1, 2, 3, 4, 9, 10, 11, 12, 13};

    /** The order of the section pictures in the shop: what is seen on the player first. */
    private static final List<Slot> SHOP_ORDER = List.of(
            Slot.PELERYNA, Slot.GLOWA, Slot.REKAWICE, Slot.BUTY, Slot.AURA, Slot.NAKRYCIE, Slot.PET, Slot.LATAJACY);

    private static final int[] LOOK_SLOTS = {29, 31, 33};

    /** The most cosmetics one section can show. */
    static final int SECTION_MAX = 28;

    private static final Sound CLICK = sound("ui.button.click", 1.0f);
    private static final Sound BUY = sound("entity.player.levelup", 1.2f);
    private static final Sound DENY = sound("entity.villager.no", 1.0f);

    /** A section of the main menu: one of ours or one from a game mode. */
    private record Entry(String key, String title, List<String> description, Material icon, Consumer<Player> open) {}

    /**
     * Where a player is in a category: the shelf, the page (from 0) and the filters. Without a slot it is
     * the list of favourites.
     */
    private record View(Slot slot, int tab, int page, boolean onlyMine, boolean onlyFavourites) {

        /** The list of everything the player starred, from all categories. */
        static final View FAVOURITES = new View(null, 0, 0, false, false);
    }

    /** Product cards on a page. */
    private static final int CARDS = 4;

    /** The mcoins in the header of a category. */
    private static final int[] SUB_BALANCE_SLOTS = {5, 6, 7, 8};

    private final Server server;
    private final ProfileService profiles;
    /** Who has the "do you really buy it?" window open, and for what: one purchase per window. */
    private final Confirmations<Cosmetic> confirming = new Confirmations<>();

    /** Players looking at "do you really buy the whole collection?". */
    private final Confirmations<Collection> confirmingCollection = new Confirmations<>();

    /**
     * When each player's product window opened. Right after a purchase it opens with "Zdejmij" where
     * "Kupuję" was, so the second click of a quick double click must not take the new thing off.
     */
    private final Map<UUID, Long> productOpened = new HashMap<>();

    private final Map<UUID, View> views = new HashMap<>();

    private final TryOns tryOns;
    private final LookStore looks;
    private final FavouriteStore favourites;
    private final EffectSettings effects;
    private final java.util.function.Consumer<Player> saveEffects;

    ShopMenu(
            Server server,
            ProfileService profiles,
            TryOns tryOns,
            LookStore looks,
            FavouriteStore favourites,
            EffectSettings effects,
            java.util.function.Consumer<Player> saveEffects) {
        this.server = server;
        this.effects = effects;
        this.saveEffects = saveEffects;
        this.profiles = profiles;
        this.tryOns = tryOns;
        this.looks = looks;
        this.favourites = favourites;
    }

    void open(Player player) {
        List<Entry> entries = entries();
        boolean pack = Pack.active(server);
        Component title = pack
                ? Component.text(ShopFont.title(ShopFont.MAIN, mcoins(player)), NamedTextColor.WHITE)
                        .font(ShopFont.KEY)
                : Text.text("<dark_aqua>Sklep mcoin");
        Menu menu = new Menu(SIZE, title);
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            List<String> lore = new ArrayList<>(entry.description());
            lore.add("");
            lore.add("<yellow>Kliknij, aby otworzyć");
            ItemStack icon = icon(entry.icon(), "<aqua><b>" + entry.title(), lore);
            fill(menu, pack, ShopGlyphs.slots(i), icon, (clicked, click) -> {
                clicked.playSound(CLICK);
                entry.open().accept(clicked);
            });
        }
        fill(menu, pack, BALANCE_SLOTS, mcoinIcon(player), (clicked, click) -> buyMcoins(clicked));
        List<ShopSection> games = gameShops(player);
        if (!games.isEmpty()) {
            List<String> lore = new ArrayList<>();
            games.forEach(section -> lore.add("<gray>• " + section.title()));
            lore.add("");
            lore.add("<yellow>Kliknij, aby otworzyć");
            fill(menu, pack, GAMES_SLOTS, icon(Material.CHEST, "<aqua><b>Sklepy gier", lore), (clicked, click) -> {
                clicked.playSound(CLICK);
                gameShops(clicked, gameShops(clicked));
            });
        }
        fill(
                menu,
                pack,
                new int[] {WARDROBE_SLOT},
                icon(
                        Material.LEATHER_CHESTPLATE,
                        "<aqua><b>Garderoba",
                        List.of(
                                "<gray>Wszystko, co masz na sobie, w jednym miejscu.",
                                "",
                                "<yellow>Kliknij, aby otworzyć")),
                (clicked, click) -> {
                    clicked.playSound(CLICK);
                    wardrobe(clicked);
                });
        fill(
                menu,
                pack,
                new int[] {FAVOURITES_SLOT},
                icon(
                        Material.NETHER_STAR,
                        "<gold><b>Ulubione",
                        List.of("<gray>Rzeczy, które oznaczysz gwiazdką.", "", "<yellow>Kliknij, aby otworzyć")),
                (clicked, click) -> {
                    clicked.playSound(CLICK);
                    show(clicked, View.FAVOURITES);
                });
        fill(
                menu,
                pack,
                new int[] {LOOKS_SLOT},
                icon(
                        Material.ARMOR_STAND,
                        "<aqua><b>Moje zestawy",
                        List.of(
                                "<gray>Zapisz, co masz na sobie,",
                                "<gray>i zmieniaj wygląd jednym klikiem.",
                                "",
                                "<yellow>Kliknij, aby otworzyć")),
                (clicked, click) -> {
                    clicked.playSound(CLICK);
                    looks(clicked);
                });
        fill(
                menu,
                pack,
                new int[] {CLOSE_SLOT},
                icon(Material.BARRIER, "<red>Zamknij", List.of()),
                (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    /** The door back to the shop, for the windows that have no picture of it. */
    private ItemStack backToShop() {
        ItemStack door = icon(Material.OAK_DOOR, "<aqua>Wróć do sklepu", List.of());
        return Pack.active(server) ? Pack.withModel(door, "gui/back") : door;
    }

    /**
     * Puts the same button in every one of these slots. With the resource pack the window's picture already
     * shows it, so the item itself is clear and only brings the name and the click.
     */
    private static void fill(Menu menu, boolean pack, int[] slots, ItemStack icon, Menu.Action action) {
        ItemStack shown = pack ? Pack.withModel(icon, "gui/blank") : icon;
        for (int slot : slots) {
            menu.set(slot, shown, action);
        }
    }

    private long mcoins(Player player) {
        return profiles.profile(player.getUniqueId()).map(PlayerProfile::mcoins).orElse(0L);
    }

    private List<Entry> entries() {
        List<Entry> entries = new ArrayList<>();
        Map<Slot, String> keys = Map.of(
                Slot.AURA, "AURY",
                Slot.PELERYNA, "SKRZYDLA",
                Slot.NAKRYCIE, "NAKRYCIA",
                Slot.PET, "PETY",
                Slot.LATAJACY, "PETY_LATAJACE",
                Slot.GLOWA, "GLOWA",
                Slot.REKAWICE, "REKAWICE",
                Slot.BUTY, "BUTY");
        Map<Slot, Material> icons = Map.of(
                Slot.AURA, Material.BLAZE_POWDER,
                Slot.PELERYNA, Material.RED_BANNER,
                Slot.NAKRYCIE, Material.NETHER_STAR,
                Slot.PET, Material.LEAD,
                Slot.LATAJACY, Material.FEATHER,
                Slot.GLOWA, Material.LEATHER_HELMET,
                Slot.REKAWICE, Material.LEATHER_CHESTPLATE,
                Slot.BUTY, Material.LEATHER_BOOTS);
        for (Slot slot : SHOP_ORDER) {
            entries.add(new Entry(
                    keys.get(slot),
                    slot.categoryTitle(),
                    List.of("<gray>" + slot.categoryDescription(), "<gray>Tylko wygląd, za mcoiny."),
                    icons.get(slot),
                    clicked -> section(clicked, slot)));
        }
        return entries;
    }

    /** The shops game modes add (crates of Łowcy Okazów, Smecz!), for the game the player is in. */
    private List<ShopSection> gameShops(Player player) {
        return server.getServicesManager().getRegistrations(ShopSection.class).stream()
                .map(registration -> registration.getProvider())
                .filter(section -> section.available(player.getUniqueId()))
                .limit(10)
                .toList();
    }

    /** The page with the game shops: the cosmetics fill the first page, so these have their own. */
    private void gameShops(Player player, List<ShopSection> games) {
        Menu menu = new Menu(SIZE, Pack.title(server, Pack.GAME_SHOPS_WINDOW, Text.text("<dark_purple>Sklepy gier")));
        int[] slots = spaced(games.size());
        for (int i = 0; i < slots.length; i++) {
            ShopSection section = games.get(i);
            List<String> lore = new ArrayList<>(
                    section.description().stream().map(line -> "<gray>" + line).toList());
            lore.add("");
            lore.add("<yellow>Kliknij, aby otworzyć");
            menu.set(slots[i], icon(Material.CHEST, "<light_purple><b>" + section.title(), lore), (clicked, click) -> {
                clicked.playSound(CLICK);
                section.open(clicked.getUniqueId());
            });
        }
        menu.set(45, backToShop(), (clicked, click) -> open(clicked));
        menu.open(player);
    }

    /** Opens a category where the player last left it (its first shelf and page the first time). */
    void section(Player player, Slot slot) {
        View view = views.get(player.getUniqueId());
        show(player, view != null && view.slot() == slot ? view : new View(slot, 0, 0, false, false));
    }

    /** Back to the list the player came from. */
    private void back(Player player, Cosmetic from) {
        View view = views.get(player.getUniqueId());
        show(player, view != null ? view : new View(from.slot().category(), 0, 0, false, false));
    }

    /**
     * A category (or the favourites): its shelves as tabs, four product cards a page and the bar with pages
     * and filters. A click on a card opens the product.
     */
    private void show(Player player, View wanted) {
        Cosmetics cosmetics = cosmetics(player);
        UUID id = player.getUniqueId();
        Slot slot = wanted.slot();
        List<Shelf> shelves = slot == null ? List.of() : Shelf.filled(slot);
        int tab = shelves.isEmpty() ? 0 : Math.clamp(wanted.tab(), 0, shelves.size() - 1);
        List<Cosmetic> items = (slot == null ? List.of(Cosmetic.values()) : Cosmetic.inCategory(slot))
                .stream()
                        .filter(cosmetic -> slot == null || Shelf.of(cosmetic) == shelves.get(tab))
                        .filter(cosmetic -> !wanted.onlyMine() || cosmetics.owns(cosmetic.id()))
                        .filter(cosmetic -> !(slot == null || wanted.onlyFavourites()) || favourites.has(id, cosmetic))
                        .toList();
        int pages = Math.max(1, (items.size() + CARDS - 1) / CARDS);
        int page = Math.clamp(wanted.page(), 0, pages - 1);
        View view = new View(slot, tab, page, wanted.onlyMine(), wanted.onlyFavourites());
        views.put(id, view);
        List<Cosmetic> shown = items.subList(page * CARDS, Math.min(items.size(), (page + 1) * CARDS));
        boolean pack = Pack.active(server);
        int tabSlots = slot != null && Shelf.in(slot).size() == 4 ? 2 : 3;
        String plain = slot == null
                ? "Ulubione"
                : slot.categoryTitle() + " • " + shelves.get(tab).title();
        Component title = pack
                ? Component.text(
                                ShopFont.category(
                                        slot == null ? ShopFont.FAVOURITES : Shelf.CATEGORIES.indexOf(slot),
                                        tabSlots * 18,
                                        shelves.stream().map(Shelf::number).toList(),
                                        tab,
                                        shown.stream()
                                                .map(cosmetic -> card(cosmetics, cosmetic))
                                                .toList(),
                                        page + 1,
                                        pages,
                                        view.onlyMine(),
                                        view.onlyFavourites(),
                                        mcoins(player)),
                                NamedTextColor.WHITE)
                        .font(ShopFont.KEY)
                : Text.text("<dark_aqua>" + plain + " " + (page + 1) + "/" + pages);
        Menu menu = new Menu(SIZE, title);
        fill(menu, pack, SUB_BALANCE_SLOTS, mcoinIcon(player), (clicked, click) -> buyMcoins(clicked));
        for (int i = 0; i < shelves.size(); i++) {
            int index = i;
            int[] slots = new int[tabSlots];
            for (int k = 0; k < tabSlots; k++) {
                slots[k] = 9 + tabSlots * i + k;
            }
            ItemStack icon = icon(
                    i == tab ? Material.LIME_DYE : Material.GRAY_DYE,
                    (i == tab ? "<aqua><b>" : "<gray>") + shelves.get(i).title(),
                    i == tab ? List.of() : List.of("<yellow>Kliknij, aby zobaczyć"));
            fill(menu, pack, slots, icon, (clicked, click) -> {
                clicked.playSound(CLICK);
                show(clicked, new View(slot, index, 0, view.onlyMine(), view.onlyFavourites()));
            });
        }
        for (int i = 0; i < shown.size(); i++) {
            Cosmetic cosmetic = shown.get(i);
            ItemStack icon = icon(CosmeticLook.icon(cosmetic), cosmetic.fancyName(), state(cosmetics, cosmetic));
            int first = 18 + 2 * i;
            fill(
                    menu,
                    pack,
                    new int[] {first, first + 1, first + 9, first + 10, first + 18, first + 19},
                    icon,
                    (clicked, click) -> {
                        clicked.playSound(CLICK);
                        product(clicked, cosmetic);
                    });
        }
        fill(
                menu,
                pack,
                new int[] {45},
                icon(Material.OAK_DOOR, "<aqua>Wróć do sklepu", List.of()),
                (clicked, click) -> {
                    clicked.playSound(CLICK);
                    open(clicked);
                });
        fill(
                menu,
                pack,
                new int[] {46},
                icon(Material.ARROW, "<aqua>Poprzednia strona", List.of()),
                (clicked, click) -> {
                    clicked.playSound(page > 0 ? CLICK : DENY);
                    show(clicked, new View(slot, tab, page - 1, view.onlyMine(), view.onlyFavourites()));
                });
        fill(
                menu,
                pack,
                new int[] {48},
                icon(
                        Material.LIME_DYE,
                        view.onlyMine() ? "<green><b>Tylko kupione: włączone" : "<green>Tylko kupione",
                        List.of("<gray>Pokazuje same rzeczy, które już masz.", "", "<yellow>Kliknij, aby przełączyć")),
                (clicked, click) -> {
                    clicked.playSound(CLICK);
                    show(clicked, new View(slot, tab, 0, !view.onlyMine(), view.onlyFavourites()));
                });
        fill(
                menu,
                pack,
                new int[] {49},
                icon(Material.PAPER, "<white>Strona " + (page + 1) + " z " + pages, List.of()),
                (clicked, click) -> {});
        if (slot != null) {
            fill(
                    menu,
                    pack,
                    new int[] {50},
                    icon(
                            Material.NETHER_STAR,
                            view.onlyFavourites() ? "<gold><b>Tylko ulubione: włączone" : "<gold>Tylko ulubione",
                            List.of(
                                    "<gray>Pokazuje same rzeczy z Twoją gwiazdką.",
                                    "",
                                    "<yellow>Kliknij, aby przełączyć")),
                    (clicked, click) -> {
                        clicked.playSound(CLICK);
                        show(clicked, new View(slot, tab, 0, view.onlyMine(), !view.onlyFavourites()));
                    });
        }
        fill(menu, pack, new int[] {52}, icon(Material.ARROW, "<aqua>Następna strona", List.of()), (clicked, click) -> {
            clicked.playSound(page < pages - 1 ? CLICK : DENY);
            show(clicked, new View(slot, tab, page + 1, view.onlyMine(), view.onlyFavourites()));
        });
        fill(
                menu,
                pack,
                new int[] {CLOSE_SLOT},
                icon(Material.BARRIER, "<red>Zamknij", List.of()),
                (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    /**
     * The wardrobe: a tile for every category with what is worn in it. A click opens that category showing
     * only the player's own things, a right-click takes the thing off.
     */
    void wardrobe(Player player) {
        Cosmetics cosmetics = cosmetics(player);
        boolean pack = Pack.active(server);
        List<List<Cosmetic>> worn = Shelf.CATEGORIES.stream()
                .map(category -> wornIn(cosmetics, category))
                .toList();
        int[] pictures = worn.stream()
                .mapToInt(here -> here.isEmpty() ? -1 : here.getFirst().ordinal())
                .toArray();
        Menu menu = new Menu(
                SIZE,
                pack
                        ? Component.text(
                                        ShopFont.wardrobe(
                                                pictures, effects.hidesOthers(player.getUniqueId()), mcoins(player)),
                                        NamedTextColor.WHITE)
                                .font(ShopFont.KEY)
                        : Text.text("<dark_aqua>Garderoba"));
        fill(menu, pack, SUB_BALANCE_SLOTS, mcoinIcon(player), (clicked, click) -> buyMcoins(clicked));
        fill(
                menu,
                pack,
                new int[] {9, 10, 11},
                icon(Material.LIME_DYE, "<aqua><b>Moje", List.of()),
                (clicked, click) -> {});
        fill(
                menu,
                pack,
                new int[] {12, 13, 14},
                icon(Material.GRAY_DYE, "<gray>Sklep", List.of("<yellow>Kliknij, aby otworzyć")),
                (clicked, click) -> {
                    clicked.playSound(CLICK);
                    open(clicked);
                });
        fill(
                menu,
                pack,
                new int[] {15, 16, 17},
                icon(Material.GRAY_DYE, "<gray>Zestawy", List.of("<yellow>Kliknij, aby otworzyć")),
                (clicked, click) -> {
                    clicked.playSound(CLICK);
                    looks(clicked);
                });
        for (int i = 0; i < pictures.length; i++) {
            Slot slot = Shelf.CATEGORIES.get(i);
            List<Cosmetic> here = worn.get(i);
            List<String> lore = new ArrayList<>();
            if (here.isEmpty()) {
                lore.add("<gray>Nic tu nie nosisz.");
            }
            here.forEach(cosmetic -> lore.add("<gray>Masz na sobie: " + cosmetic.fancyName()));
            lore.add("");
            lore.add("<yellow>Kliknij, aby wybrać");
            if (!here.isEmpty()) {
                lore.add("<yellow>Prawy klik: zdejmij");
            }
            ItemStack icon = icon(
                    here.isEmpty() ? Material.GRAY_STAINED_GLASS_PANE : CosmeticLook.icon(here.getFirst()),
                    "<aqua><b>" + slot.categoryTitle(),
                    lore);
            int at = ShopFont.WARDROBE_TILES[i][1] * 9 + ShopFont.WARDROBE_TILES[i][0];
            fill(menu, pack, new int[] {at}, icon, (clicked, click) -> {
                clicked.playSound(CLICK);
                if (click.isRightClick()) {
                    for (Cosmetic cosmetic : here) {
                        profiles.wearCosmetic(
                                clicked.getUniqueId(), cosmetic.slot().id(), Optional.empty());
                    }
                    wardrobe(clicked);
                } else {
                    show(clicked, new View(slot, 0, 0, true, false));
                }
            });
        }
        fill(
                menu,
                pack,
                new int[] {36, 37},
                icon(Material.BUCKET, "<red><b>Zdejmij wszystko", List.of("<gray>Rzeczy zostają Twoje.")),
                (clicked, click) -> {
                    for (Slot slot : Slot.values()) {
                        profiles.wearCosmetic(clicked.getUniqueId(), slot.id(), Optional.empty());
                    }
                    clicked.playSound(CLICK);
                    wardrobe(clicked);
                });
        boolean hidden = effects.hidesOthers(player.getUniqueId());
        fill(
                menu,
                pack,
                EFFECTS_BUTTON,
                icon(
                        hidden ? Material.GRAY_DYE : Material.GLOWSTONE_DUST,
                        hidden ? "<gray><b>Efekty innych graczy: ukryte" : "<aqua><b>Efekty innych graczy: widoczne",
                        List.of(
                                "<gray>Aury, ślady, iskry i inne efekty kosmetyków",
                                "<gray>innych graczy. Swoje widzisz zawsze.",
                                "",
                                "<yellow>Kliknij, aby " + (hidden ? "pokazać" : "ukryć"))),
                (clicked, click) -> {
                    toggleEffects(clicked);
                    wardrobe(clicked);
                });
        fill(
                menu,
                pack,
                new int[] {43, 44},
                icon(Material.NETHER_STAR, "<gold><b>Ulubione", List.of("<yellow>Kliknij, aby otworzyć")),
                (clicked, click) -> {
                    clicked.playSound(CLICK);
                    show(clicked, View.FAVOURITES);
                });
        fill(
                menu,
                pack,
                new int[] {45},
                icon(Material.OAK_DOOR, "<aqua>Wróć do sklepu", List.of()),
                (clicked, click) -> {
                    clicked.playSound(CLICK);
                    open(clicked);
                });
        fill(
                menu,
                pack,
                new int[] {CLOSE_SLOT},
                icon(Material.BARRIER, "<red>Zamknij", List.of()),
                (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    /** Everything the player wears out of a category: a cape and armour, or an aura and a trail. */
    private static List<Cosmetic> wornIn(Cosmetics cosmetics, Slot category) {
        return Slot.in(category).stream()
                .flatMap(slot -> Wearers.wearing(cosmetics, slot).stream())
                .toList();
    }

    private static final int[] EFFECTS_BUTTON = {48, 49, 50};

    /** Hides or shows other players' cosmetic effects for this player and says which it is now. */
    void toggleEffects(Player player) {
        boolean hidden = effects.toggle(player.getUniqueId());
        saveEffects.accept(player);
        player.playSound(CLICK);
        player.sendMessage(Text.text(
                hidden
                        ? "<gray>Efekty kosmetyków innych graczy są teraz <white>ukryte</white>. Swoje widzisz dalej."
                        : "<aqua>Efekty kosmetyków innych graczy są znowu widoczne."));
    }

    /** What the tooltip says about the player and this cosmetic. */
    private static List<String> state(Cosmetics cosmetics, Cosmetic cosmetic) {
        List<String> lore = new ArrayList<>();
        lore.add("<gray>" + cosmetic.slot().description());
        lore.add("");
        if (worn(cosmetics, cosmetic)) {
            lore.add("<aqua>Masz na sobie");
        } else if (cosmetics.owns(cosmetic.id())) {
            lore.add("<green>Kupione");
        } else {
            lore.add("<gray>Cena: <gold>" + Text.number(cosmetic.price()) + " mcoin");
        }
        Collection.of(cosmetic).ifPresent(collection -> {
            lore.add("");
            lore.add("<gold>" + collection.title());
            for (Cosmetic part : collection.parts()) {
                lore.add((cosmetics.owns(part.id()) ? "<green>✔ " : "<gray>✘ ") + part.displayName());
            }
            lore.add("<gray>Postęp kolekcji: <white>"
                    + collection.owned(part -> cosmetics.owns(part.id())) + "/"
                    + collection.parts().size());
        });
        return lore;
    }

    private static boolean worn(Cosmetics cosmetics, Cosmetic cosmetic) {
        return cosmetics
                .worn(cosmetic.slot().id())
                .filter(cosmetic.id()::equals)
                .isPresent();
    }

    private static ShopFont.State stateOf(Cosmetics cosmetics, Cosmetic cosmetic) {
        return worn(cosmetics, cosmetic)
                ? ShopFont.State.WORN
                : cosmetics.owns(cosmetic.id()) ? ShopFont.State.OWNED : ShopFont.State.SALE;
    }

    /** Slots of the product windows: the picture, the price line and the three buttons. */
    private static final int[] PICTURE_SLOTS = {
        9, 10, 11, 12, 13, 18, 19, 20, 21, 22, 27, 28, 29, 30, 31, 36, 37, 38, 39, 40
    };

    private static final int[] PRICE_SLOTS = {14, 15, 16, 17};
    private static final int[] FIRST_BUTTON = {23, 24, 25, 26};
    private static final int[] SECOND_BUTTON = {32, 33, 34, 35};
    private static final int[] THIRD_BUTTON = {41, 42, 43, 44};

    /** A product's own window: try it on, buy it (asks once more), put it on or off, star it. */
    private void product(Player player, Cosmetic cosmetic) {
        Cosmetics cosmetics = cosmetics(player);
        UUID id = player.getUniqueId();
        confirming.forget(id);
        confirmingCollection.forget(id);
        productOpened.put(id, System.currentTimeMillis());
        boolean pack = Pack.active(server);
        ShopFont.State state = stateOf(cosmetics, cosmetic);
        boolean starred = favourites.has(id, cosmetic);
        Menu menu = new Menu(SIZE, productTitle(player, cosmetic, pack, false));
        fill(menu, pack, SUB_BALANCE_SLOTS, mcoinIcon(player), (clicked, click) -> buyMcoins(clicked));
        ItemStack about = icon(CosmeticLook.icon(cosmetic), cosmetic.fancyName(), state(cosmetics, cosmetic));
        fill(menu, pack, PICTURE_SLOTS, about, (clicked, click) -> {});
        fill(menu, pack, PRICE_SLOTS, about, (clicked, click) -> {});
        fill(
                menu,
                pack,
                FIRST_BUTTON,
                icon(
                        Material.ARMOR_STAND,
                        "<aqua><b>Przymierz",
                        List.of(
                                "<gray>Zakłada tę rzecz na " + TryOns.MILLIS / 1000 + " s, bez kupowania.",
                                "<gray>Naciśnij F5, żeby zobaczyć siebie.")),
                (clicked, click) -> tryOn(clicked, cosmetic));
        ItemStack action = switch (state) {
            case SALE ->
                icon(
                        Material.GOLD_INGOT,
                        "<gold><b>Kup za " + Text.number(cosmetic.price()) + " mcoin",
                        List.of("<gray>Zapytamy jeszcze raz przed zakupem."));
            case OWNED -> icon(Material.LIME_DYE, "<green><b>Załóż", List.of());
            case WORN -> icon(Material.BUCKET, "<white><b>Zdejmij", List.of());
        };
        fill(menu, pack, SECOND_BUTTON, action, (clicked, click) -> {
            long opened = productOpened.getOrDefault(clicked.getUniqueId(), 0L);
            if (System.currentTimeMillis() - opened < Confirmations.MIN_MILLIS) {
                return; // the leftover second click of the one that opened this window
            }
            act(clicked, cosmetic);
        });
        fill(
                menu,
                pack,
                THIRD_BUTTON,
                icon(
                        Material.NETHER_STAR,
                        starred ? "<gold><b>W ulubionych" : "<white><b>Dodaj do ulubionych",
                        List.of(
                                starred
                                        ? "<gray>Kliknij, aby zdjąć gwiazdkę."
                                        : "<gray>Znajdziesz ją potem pod gwiazdką.")),
                (clicked, click) -> {
                    favourites.toggle(clicked.getUniqueId(), cosmetic);
                    clicked.playSound(CLICK);
                    product(clicked, cosmetic);
                });
        fill(menu, pack, new int[] {45}, icon(Material.OAK_DOOR, "<aqua>Wróć", List.of()), (clicked, click) -> {
            clicked.playSound(CLICK);
            back(clicked, cosmetic);
        });
        unfinished(cosmetics, cosmetic).ifPresent(collection -> {
            List<String> lines = new ArrayList<>();
            for (Cosmetic part : collection.parts()) {
                lines.add((cosmetics.owns(part.id()) ? "<green>✔ " : "<gray>✘ ") + part.displayName());
            }
            long rest = collection.priceOfTheRest(part -> cosmetics.owns(part.id()));
            lines.add("<gray>Brakujące rzeczy razem: <gold>" + Text.number(rest) + " mcoin");
            lines.add("<gray>Cała kolekcja kosztuje <gold>" + Text.number(Collection.PRICE) + "<gray> zamiast <gold>"
                    + Text.number(collection.parts().stream()
                            .mapToLong(Cosmetic::price)
                            .sum()));
            fill(
                    menu,
                    pack,
                    COLLECTION_BUTTON,
                    icon(Material.CHEST, "<gold><b>Kup całą: " + collection.title(), lines),
                    (clicked, click) -> askForCollection(clicked, collection, cosmetic));
        });
        fill(
                menu,
                pack,
                new int[] {CLOSE_SLOT},
                icon(Material.BARRIER, "<red>Zamknij", List.of()),
                (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    private static final int[] COLLECTION_BUTTON = {48, 49, 50};

    /** The collection of the cosmetic, while the player does not have all of it. */
    private static Optional<Collection> unfinished(Cosmetics cosmetics, Cosmetic cosmetic) {
        return Collection.of(cosmetic)
                .filter(collection -> collection.owned(part -> cosmetics.owns(part.id()))
                        < collection.parts().size());
    }

    private void askForCollection(Player player, Collection collection, Cosmetic from) {
        Cosmetics cosmetics = cosmetics(player);
        long rest = collection.priceOfTheRest(part -> cosmetics.owns(part.id()));
        if (mcoins(player) < rest) {
            player.playSound(DENY);
            player.sendMessage(Text.text("<red>Masz za mało mcoinów (potrzeba <gold>" + Text.number(rest)
                    + "</gold>). <gray>Kliknij saldo u góry, żeby dokupić."));
            return;
        }
        player.playSound(CLICK);
        boolean pack = Pack.active(server);
        Component title = pack
                ? Component.text(
                                ShopFont.confirm(
                                        Shelf.CATEGORIES.indexOf(from.slot().category()),
                                        from.ordinal(),
                                        rest,
                                        mcoins(player)),
                                NamedTextColor.WHITE)
                        .font(ShopFont.KEY)
                : Text.text("<dark_aqua>Kupić: " + collection.title());
        Menu menu = new Menu(SIZE, title);
        long left = mcoins(player) - rest;
        List<String> lines = new ArrayList<>();
        for (Cosmetic part : collection.missing(part -> cosmetics.owns(part.id()))) {
            lines.add("<white>+ " + part.displayName());
        }
        lines.add("<gray>Cena: <gold>" + Text.number(rest) + " mcoin");
        lines.add("<gray>Po zakupie zostanie Ci: <gold>" + Text.number(left) + " mcoin");
        ItemStack about = icon(Material.CHEST, "<gold><b>" + collection.title(), lines);
        fill(menu, pack, PICTURE_SLOTS, about, (clicked, click) -> {});
        fill(menu, pack, PRICE_SLOTS, about, (clicked, click) -> {});
        fill(menu, pack, FIRST_BUTTON, about, (clicked, click) -> {});
        fill(
                menu,
                pack,
                SECOND_BUTTON,
                icon(Material.LIME_DYE, "<green><b>Kupuję kolekcję za " + Text.number(rest) + " mcoin", lines),
                (clicked, click) -> buyCollection(clicked, collection, from));
        Menu.Action cancel = (clicked, click) -> {
            clicked.playSound(CLICK);
            product(clicked, from);
        };
        fill(menu, pack, THIRD_BUTTON, icon(Material.RED_DYE, "<red><b>Anuluj", List.of()), cancel);
        fill(menu, pack, new int[] {45}, icon(Material.OAK_DOOR, "<aqua>Wróć", List.of()), cancel);
        fill(
                menu,
                pack,
                new int[] {CLOSE_SLOT},
                icon(Material.BARRIER, "<red>Zamknij", List.of()),
                (clicked, click) -> clicked.closeInventory());
        menu.open(player);
        confirmingCollection.ask(player.getUniqueId(), collection, System.currentTimeMillis());
    }

    /** Buys the missing parts of a collection after "yes"; like {@link #buy}, one window buys once. */
    private void buyCollection(Player player, Collection collection, Cosmetic from) {
        UUID id = player.getUniqueId();
        if (!confirmingCollection.confirm(id, collection, System.currentTimeMillis())) {
            return;
        }
        Cosmetics cosmetics = cosmetics(player);
        List<Cosmetic> missing = collection.missing(part -> cosmetics.owns(part.id()));
        List<Long> shares = collection.shares(part -> cosmetics.owns(part.id()));
        if (mcoins(player) < shares.stream().mapToLong(Long::longValue).sum()) {
            player.playSound(DENY);
            product(player, from);
            return;
        }
        for (int i = 0; i < missing.size(); i++) {
            if (profiles.buyCosmetic(id, missing.get(i).id(), shares.get(i)) == CosmeticPurchase.TOO_FEW_MCOINS) {
                break; // cannot happen after the check above; never take more than was shown
            }
        }
        endTryOn(player, collection.parts());
        player.playSound(BUY);
        player.sendMessage(
                Text.text("<green>Kupiono: <gold>" + collection.title() + "<green>! Znajdziesz ją w garderobie."));
        product(player, from);
    }

    private Component productTitle(Player player, Cosmetic cosmetic, boolean pack, boolean confirm) {
        if (!pack) {
            return Text.text("<dark_aqua>" + (confirm ? "Kupić: " : "") + cosmetic.displayName());
        }
        int category = Shelf.CATEGORIES.indexOf(cosmetic.slot().category());
        long mcoins = mcoins(player);
        String title = confirm
                ? ShopFont.confirm(category, cosmetic.ordinal(), cosmetic.price(), mcoins)
                : ShopFont.product(
                        category,
                        cosmetic.ordinal(),
                        cosmetic.price(),
                        stateOf(cosmetics(player), cosmetic),
                        favourites.has(player.getUniqueId(), cosmetic),
                        unfinished(cosmetics(player), cosmetic).isPresent(),
                        mcoins);
        return Component.text(title, NamedTextColor.WHITE).font(ShopFont.KEY);
    }

    /** The middle button: put an owned thing on or off, or go and ask before buying. */
    private void act(Player player, Cosmetic cosmetic) {
        Cosmetics cosmetics = cosmetics(player);
        Slot slot = cosmetic.slot();
        if (cosmetics.owns(cosmetic.id())) {
            profiles.wearCosmetic(
                    player.getUniqueId(),
                    slot.id(),
                    worn(cosmetics, cosmetic) ? Optional.empty() : Optional.of(cosmetic.id()));
            player.playSound(CLICK);
            product(player, cosmetic);
            return;
        }
        if (mcoins(player) < cosmetic.price()) {
            player.playSound(DENY);
            player.sendMessage(Text.text("<red>Masz za mało mcoinów (potrzeba <gold>" + Text.number(cosmetic.price())
                    + "</gold>). <gray>Kliknij saldo u góry, żeby dokupić."));
            return;
        }
        player.playSound(CLICK);
        confirm(player, cosmetic);
    }

    /** "Do you really buy it?": the price, the mcoins left afterwards, yes and no. */
    private void confirm(Player player, Cosmetic cosmetic) {
        boolean pack = Pack.active(server);
        Menu menu = new Menu(SIZE, productTitle(player, cosmetic, pack, true));
        long left = mcoins(player) - cosmetic.price();
        ItemStack about = icon(
                CosmeticLook.icon(cosmetic),
                cosmetic.fancyName(),
                List.of(
                        "<gray>Cena: <gold>" + Text.number(cosmetic.price()) + " mcoin",
                        "<gray>Po zakupie zostanie Ci: <gold>" + Text.number(left) + " mcoin"));
        fill(menu, pack, PICTURE_SLOTS, about, (clicked, click) -> {});
        fill(menu, pack, PRICE_SLOTS, about, (clicked, click) -> {});
        fill(menu, pack, FIRST_BUTTON, about, (clicked, click) -> {});
        fill(
                menu,
                pack,
                SECOND_BUTTON,
                icon(
                        Material.LIME_DYE,
                        "<green><b>Kupuję za " + Text.number(cosmetic.price()) + " mcoin",
                        List.of("<gray>Zostanie Ci " + Text.number(left) + " mcoin.")),
                (clicked, click) -> buy(clicked, cosmetic));
        Menu.Action cancel = (clicked, click) -> {
            clicked.playSound(CLICK);
            product(clicked, cosmetic);
        };
        fill(menu, pack, THIRD_BUTTON, icon(Material.RED_DYE, "<red><b>Anuluj", List.of()), cancel);
        fill(menu, pack, new int[] {45}, icon(Material.OAK_DOOR, "<aqua>Wróć", List.of()), cancel);
        fill(
                menu,
                pack,
                new int[] {CLOSE_SLOT},
                icon(Material.BARRIER, "<red>Zamknij", List.of()),
                (clicked, click) -> clicked.closeInventory());
        menu.open(player);
        confirming.ask(player.getUniqueId(), cosmetic, System.currentTimeMillis());
    }

    /**
     * Buys after "yes". One window buys once: the first click takes the window's permission away, so a
     * second click on the same button does nothing, and a thing already owned is never paid for again.
     * "Yes" sits where "buy" was, so a click in the first moment (a double click on "buy") is ignored.
     */
    private void buy(Player player, Cosmetic cosmetic) {
        if (!confirming.confirm(player.getUniqueId(), cosmetic, System.currentTimeMillis())) {
            return;
        }
        CosmeticPurchase result = profiles.buyCosmetic(player.getUniqueId(), cosmetic.id(), cosmetic.price());
        switch (result) {
            case BOUGHT -> {
                endTryOn(player, List.of(cosmetic));
                profiles.wearCosmetic(player.getUniqueId(), cosmetic.slot().id(), Optional.of(cosmetic.id()));
                player.playSound(BUY);
                player.sendMessage(
                        Text.text("<green>Kupiono: " + cosmetic.fancyName() + "<green>! Masz to już na sobie."));
            }
            case ALREADY_OWNED -> player.playSound(CLICK);
            case TOO_FEW_MCOINS -> {
                player.playSound(DENY);
                player.sendMessage(Text.text("<red>Masz za mało mcoinów (potrzeba <gold>"
                        + Text.number(cosmetic.price()) + "</gold>). <gray>Kliknij saldo u góry, żeby dokupić."));
            }
        }
        product(player, cosmetic);
    }

    /** A bought thing is no longer tried on, so no "end of the fitting, buy it" comes after buying it. */
    private void endTryOn(Player player, List<Cosmetic> bought) {
        UUID id = player.getUniqueId();
        tryOns.current(id, System.currentTimeMillis()).filter(bought::contains).ifPresent(tried -> tryOns.stop(id));
    }

    private static ShopFont.Card card(Cosmetics cosmetics, Cosmetic cosmetic) {
        return new ShopFont.Card(cosmetic.ordinal(), cosmetic.price(), stateOf(cosmetics, cosmetic));
    }

    /** Puts the cosmetic on for a short while, without buying it, and closes the menu to look. */
    private void tryOn(Player player, Cosmetic cosmetic) {
        tryOns.start(player.getUniqueId(), cosmetic, System.currentTimeMillis());
        player.closeInventory();
        player.playSound(CLICK);
        if (cosmetic.slot() == Slot.TELEPORT) { // shown at once, then again every few seconds
            CosmeticLook.teleport(
                    cosmetic,
                    Viewers.of(player.getUniqueId(), player.getLocation(), effects.hidingOthers()),
                    player.getLocation());
        }
        player.sendMessage(Text.text("<aqua>Przymierzasz: " + cosmetic.fancyName() + "<aqua> przez "
                + TryOns.MILLIS / 1000 + " s. <gray>Naciśnij F5, żeby zobaczyć siebie."));
    }

    /** Saved looks: click to put one on, right-click to save what is worn now. */
    void looks(Player player) {
        LookSets sets = looks.get(player.getUniqueId());
        Menu menu = new Menu(SIZE, Pack.title(server, Pack.SETS_WINDOW, Text.text("<dark_purple>Moje zestawy")));
        for (int i = 0; i < LookSets.COUNT; i++) {
            int index = i;
            Map<String, String> set = sets.set(i);
            List<String> lore = new ArrayList<>();
            if (set.isEmpty()) {
                lore.add("<gray>Pusty.");
            } else {
                for (Slot slot : Slot.values()) {
                    Optional<Cosmetic> worn =
                            Optional.ofNullable(set.get(slot.id())).flatMap(Cosmetic::byId);
                    worn.ifPresent(c -> lore.add("<gray>" + slot.title() + ": " + c.fancyName()));
                }
            }
            lore.add("");
            if (!set.isEmpty()) {
                lore.add("<yellow>Kliknij, aby założyć");
            }
            lore.add("<aqua>Prawy klik: zapisz to, co masz na sobie");
            ItemStack icon =
                    icon(set.isEmpty() ? Material.GRAY_DYE : Material.ARMOR_STAND, "<gold><b>Zestaw " + (i + 1), lore);
            menu.set(LOOK_SLOTS[i], icon, (clicked, click) -> {
                if (click.isRightClick()) {
                    looks.save(
                            clicked.getUniqueId(),
                            looks.get(clicked.getUniqueId()).withSaved(index, cosmetics(clicked)));
                    clicked.playSound(BUY);
                    clicked.sendMessage(Text.text("<green>Zapisano zestaw " + (index + 1) + "."));
                } else if (!looks.get(clicked.getUniqueId()).set(index).isEmpty()) {
                    LookSets current = looks.get(clicked.getUniqueId());
                    Cosmetics mine = cosmetics(clicked);
                    for (Slot slot : Slot.values()) {
                        profiles.wearCosmetic(clicked.getUniqueId(), slot.id(), current.wornIn(index, slot.id(), mine));
                    }
                    clicked.playSound(BUY);
                    clicked.sendMessage(Text.text("<green>Założono zestaw " + (index + 1) + "."));
                }
                looks(clicked);
            });
        }
        menu.set(45, backToShop(), (clicked, click) -> open(clicked));
        menu.set(53, icon(Material.BUCKET, "<gray>Zdejmij wszystko", List.of()), (clicked, click) -> {
            for (Slot slot : Slot.values()) {
                profiles.wearCosmetic(clicked.getUniqueId(), slot.id(), Optional.empty());
            }
            clicked.playSound(CLICK);
            looks(clicked);
        });
        menu.open(player);
    }

    /**
     * Slots for {@code count} items under the window's header, one empty slot between them: one row
     * (row 2) for up to five, else two rows (2 and 3) for up to ten. More than ten stand side by
     * side, seven in a row (rows 1 to 4), at most {@link #SECTION_MAX}.
     */
    static int[] spaced(int count) {
        if (count > 10) {
            int[] dense = new int[Math.min(count, SECTION_MAX)];
            for (int i = 0; i < dense.length; i++) {
                dense[i] = (1 + i / 7) * 9 + 1 + i % 7;
            }
            return dense;
        }
        int[] slots = new int[count];
        int firstRow = Math.min(slots.length, slots.length <= 5 ? 5 : (slots.length + 1) / 2);
        for (int i = 0; i < slots.length; i++) {
            int row = i < firstRow ? 2 : 3;
            int inRow = row == 2 ? firstRow : slots.length - firstRow;
            int index = row == 2 ? i : i - firstRow;
            int start = (9 - (2 * inRow - 1)) / 2;
            slots[i] = row * 9 + start + 2 * index;
        }
        return slots;
    }

    void forget(UUID playerId) {
        views.remove(playerId);
        productOpened.remove(playerId);
        confirming.forget(playerId);
        confirmingCollection.forget(playerId);
        tryOns.stop(playerId);
    }

    private Cosmetics cosmetics(Player player) {
        return profiles.profile(player.getUniqueId())
                .map(PlayerProfile::cosmetics)
                .orElse(Cosmetics.NONE);
    }

    private ItemStack mcoinIcon(Player player) {
        long mcoins = mcoins(player);
        return icon(
                Material.AMETHYST_SHARD,
                "<aqua>Masz " + Text.number(mcoins) + " mcoin",
                List.of("<gray>Mcoiny są wspólne dla całego serwera.", "", "<yellow>Kliknij, aby kupić mcoiny"));
    }

    /** Closes the menu and sends a link to where mcoins are bought. */
    static void buyMcoins(Player player) {
        player.closeInventory();
        player.sendMessage(Text.text("<aqua>Mcoiny kupisz na <white><u>mchosting.pl</u></white> <gray>(kliknij)")
                .clickEvent(ClickEvent.openUrl(Mcoins.SHOP_URL))
                .hoverEvent(HoverEvent.showText(Text.text("<gray>Otwórz " + Mcoins.SHOP_URL))));
    }

    static ItemStack icon(Material material, String name, List<String> lore) {
        ItemStack stack = ItemStack.of(material);
        stack.editMeta(meta -> {
            meta.customName(Text.item(name));
            meta.lore(lore.stream().map(Text::item).toList());
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        });
        return stack;
    }

    private static Sound sound(String key, float pitch) {
        return Sound.sound(Key.key(key), Sound.Source.MASTER, 0.8f, pitch);
    }
}
