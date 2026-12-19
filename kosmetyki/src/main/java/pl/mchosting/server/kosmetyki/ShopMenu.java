package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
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
import org.bukkit.event.inventory.ClickType;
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
    private static final long CONFIRM_MILLIS = 5_000;

    /** The most cosmetics one section can show. */
    static final int SECTION_MAX = 28;

    private static final Sound CLICK = sound("ui.button.click", 1.0f);
    private static final Sound BUY = sound("entity.player.levelup", 1.2f);
    private static final Sound DENY = sound("entity.villager.no", 1.0f);

    /** A section of the main menu: one of ours or one from a game mode. */
    private record Entry(String key, String title, List<String> description, Material icon, Consumer<Player> open) {}

    private record Pending(Cosmetic cosmetic, long untilMillis) {}

    /** Where a player is in a category: the shelf, the page (from 0) and the "only mine" filter. */
    private record View(Slot slot, int tab, int page, boolean onlyMine) {}

    /** Product cards on a page. */
    private static final int CARDS = 4;

    /** The mcoins in the header of a category. */
    private static final int[] SUB_BALANCE_SLOTS = {5, 6, 7, 8};

    private final Server server;
    private final ProfileService profiles;
    private final Map<UUID, Pending> pending = new HashMap<>();
    private final Map<UUID, View> views = new HashMap<>();

    private final TryOns tryOns;
    private final LookStore looks;

    ShopMenu(Server server, ProfileService profiles, TryOns tryOns, LookStore looks) {
        this.server = server;
        this.profiles = profiles;
        this.tryOns = tryOns;
        this.looks = looks;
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
                        List.of("<gray>Wszystko, co masz, w jednym miejscu.", "", "<dark_gray>W przygotowaniu")),
                (clicked, click) -> clicked.playSound(DENY));
        fill(
                menu,
                pack,
                new int[] {FAVOURITES_SLOT},
                icon(
                        Material.NETHER_STAR,
                        "<gold><b>Ulubione",
                        List.of("<gray>Rzeczy, które oznaczysz gwiazdką.", "", "<dark_gray>W przygotowaniu")),
                (clicked, click) -> clicked.playSound(DENY));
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

    /**
     * Puts the same button in every one of these slots. With the resource pack the window's picture already
     * shows it, so the item itself is clear and only brings the name and the click.
     */
    private static void fill(
            Menu menu, boolean pack, int[] slots, ItemStack icon, BiConsumer<Player, ClickType> action) {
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
                    slot.title(),
                    List.of("<gray>" + slot.description(), "<gray>Tylko wygląd, za mcoiny."),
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
        menu.set(45, icon(Material.ARROW, "<gray>← Sklep", List.of()), (clicked, click) -> open(clicked));
        menu.open(player);
    }

    /** Opens a category where the player last left it (its first shelf and page the first time). */
    void section(Player player, Slot slot) {
        View view = views.get(player.getUniqueId());
        show(player, view != null && view.slot() == slot ? view : new View(slot, 0, 0, false));
    }

    /**
     * A category: its shelves as tabs, four product cards a page and the bar with pages and filters. Click a
     * card to buy (twice to confirm) or to put an owned thing on or off; right-click to try it on.
     */
    private void show(Player player, View wanted) {
        Cosmetics cosmetics = cosmetics(player);
        Slot slot = wanted.slot();
        List<Shelf> shelves = Shelf.filled(slot);
        int tab = Math.clamp(wanted.tab(), 0, shelves.size() - 1);
        Shelf shelf = shelves.get(tab);
        List<Cosmetic> items = Cosmetic.in(slot).stream()
                .filter(cosmetic -> Shelf.of(cosmetic) == shelf)
                .filter(cosmetic -> !wanted.onlyMine() || cosmetics.owns(cosmetic.id()))
                .toList();
        int pages = Math.max(1, (items.size() + CARDS - 1) / CARDS);
        int page = Math.clamp(wanted.page(), 0, pages - 1);
        View view = new View(slot, tab, page, wanted.onlyMine());
        views.put(player.getUniqueId(), view);
        List<Cosmetic> shown = items.subList(page * CARDS, Math.min(items.size(), (page + 1) * CARDS));
        boolean pack = Pack.active(server);
        int tabSlots = Shelf.in(slot).size() == 4 ? 2 : 3;
        Component title = pack
                ? Component.text(
                                ShopFont.category(
                                        Shelf.CATEGORIES.indexOf(slot),
                                        tabSlots * 18,
                                        shelves.stream().map(Shelf::number).toList(),
                                        tab,
                                        shown.stream()
                                                .map(cosmetic -> card(cosmetics, cosmetic))
                                                .toList(),
                                        page + 1,
                                        pages,
                                        view.onlyMine(),
                                        mcoins(player)),
                                NamedTextColor.WHITE)
                        .font(ShopFont.KEY)
                : Text.text("<dark_aqua>" + slot.title() + " • " + shelf.title() + " " + (page + 1) + "/" + pages);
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
                show(clicked, new View(slot, index, 0, view.onlyMine()));
            });
        }
        Pending waiting = pending.get(player.getUniqueId());
        for (int i = 0; i < shown.size(); i++) {
            Cosmetic cosmetic = shown.get(i);
            boolean owned = cosmetics.owns(cosmetic.id());
            boolean worn =
                    cosmetics.worn(slot.id()).filter(cosmetic.id()::equals).isPresent();
            boolean confirming = waiting != null
                    && waiting.cosmetic() == cosmetic
                    && waiting.untilMillis() > System.currentTimeMillis();
            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + slot.description());
            lore.add("");
            if (worn) {
                lore.add("<green>Masz na sobie");
                lore.add("<yellow>Kliknij, aby zdjąć");
            } else if (owned) {
                lore.add("<green>Kupione");
                lore.add("<yellow>Kliknij, aby założyć");
            } else {
                lore.add("<gray>Cena: <aqua>" + Text.number(cosmetic.price()) + " mcoin");
                lore.add(confirming ? "<gold><b>Kliknij jeszcze raz, aby kupić" : "<yellow>Kliknij, aby kupić");
                lore.add("<aqua>Prawy klik: przymierz na " + TryOns.MILLIS / 1000 + " s");
            }
            ItemStack icon = icon(CosmeticLook.icon(cosmetic), cosmetic.fancyName(), lore);
            if (!pack && (worn || confirming)) {
                icon.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
            }
            int first = 18 + 2 * i;
            fill(
                    menu,
                    pack,
                    new int[] {first, first + 1, first + 9, first + 10, first + 18, first + 19},
                    icon,
                    (clicked, click) -> {
                        if (click.isRightClick() && !cosmetics(clicked).owns(cosmetic.id())) {
                            tryOn(clicked, cosmetic);
                        } else {
                            choose(clicked, cosmetic);
                        }
                    });
        }
        fill(menu, pack, new int[] {45}, icon(Material.ARROW, "<aqua>Wróć do sklepu", List.of()), (clicked, click) -> {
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
                    show(clicked, new View(slot, tab, page - 1, view.onlyMine()));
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
                    show(clicked, new View(slot, tab, 0, !view.onlyMine()));
                });
        fill(
                menu,
                pack,
                new int[] {49},
                icon(Material.PAPER, "<white>Strona " + (page + 1) + " z " + pages, List.of()),
                (clicked, click) -> {});
        fill(
                menu,
                pack,
                new int[] {50},
                icon(
                        Material.NETHER_STAR,
                        "<gold>Tylko ulubione",
                        List.of("<gray>Rzeczy, które oznaczysz gwiazdką.", "", "<dark_gray>W przygotowaniu")),
                (clicked, click) -> clicked.playSound(DENY));
        fill(menu, pack, new int[] {52}, icon(Material.ARROW, "<aqua>Następna strona", List.of()), (clicked, click) -> {
            clicked.playSound(page < pages - 1 ? CLICK : DENY);
            show(clicked, new View(slot, tab, page + 1, view.onlyMine()));
        });
        fill(
                menu,
                pack,
                new int[] {CLOSE_SLOT},
                icon(Material.BARRIER, "<red>Zamknij", List.of()),
                (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    private static ShopFont.Card card(Cosmetics cosmetics, Cosmetic cosmetic) {
        boolean worn = cosmetics
                .worn(cosmetic.slot().id())
                .filter(cosmetic.id()::equals)
                .isPresent();
        ShopFont.State state =
                worn ? ShopFont.State.WORN : cosmetics.owns(cosmetic.id()) ? ShopFont.State.OWNED : ShopFont.State.SALE;
        return new ShopFont.Card(cosmetic.ordinal(), cosmetic.price(), state);
    }

    private void choose(Player player, Cosmetic cosmetic) {
        Cosmetics cosmetics = cosmetics(player);
        Slot slot = cosmetic.slot();
        if (cosmetics.owns(cosmetic.id())) {
            boolean worn =
                    cosmetics.worn(slot.id()).filter(cosmetic.id()::equals).isPresent();
            profiles.wearCosmetic(
                    player.getUniqueId(), slot.id(), worn ? Optional.empty() : Optional.of(cosmetic.id()));
            player.playSound(CLICK);
            section(player, slot);
            return;
        }
        Pending waiting = pending.get(player.getUniqueId());
        if (waiting == null || waiting.cosmetic() != cosmetic || waiting.untilMillis() < System.currentTimeMillis()) {
            pending.put(player.getUniqueId(), new Pending(cosmetic, System.currentTimeMillis() + CONFIRM_MILLIS));
            player.playSound(CLICK);
            section(player, slot);
            return;
        }
        pending.remove(player.getUniqueId());
        CosmeticPurchase result = profiles.buyCosmetic(player.getUniqueId(), cosmetic.id(), cosmetic.price());
        switch (result) {
            case BOUGHT -> {
                profiles.wearCosmetic(player.getUniqueId(), slot.id(), Optional.of(cosmetic.id()));
                player.playSound(BUY);
                player.sendMessage(
                        Text.text("<green>Kupiono: " + cosmetic.fancyName() + "<green>! Masz to już na sobie."));
            }
            case ALREADY_OWNED -> player.playSound(CLICK);
            case TOO_FEW_MCOINS -> {
                player.playSound(DENY);
                player.sendMessage(Text.text("<red>Masz za mało mcoinów (potrzeba <aqua>"
                        + Text.number(cosmetic.price()) + "</aqua>). <gray>Kliknij odłamek, żeby dokupić."));
            }
        }
        section(player, slot);
    }

    /** Puts the cosmetic on for a short while, without buying it, and closes the menu to look. */
    private void tryOn(Player player, Cosmetic cosmetic) {
        tryOns.start(player.getUniqueId(), cosmetic, System.currentTimeMillis());
        player.closeInventory();
        player.playSound(CLICK);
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
        menu.set(45, icon(Material.ARROW, "<gray>← Sklep", List.of()), (clicked, click) -> open(clicked));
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
        pending.remove(playerId);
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
