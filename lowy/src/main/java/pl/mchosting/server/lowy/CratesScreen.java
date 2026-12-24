package pl.mchosting.server.lowy;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

/**
 * The window of the crates: a tab for each, all its rewards with their chances, and buttons that open one, five or ten.
 * Keys go first and mcoins pay for the missing ones; only for several crates it asks before that. Without the resource
 * pack the same things are ordinary items.
 */
final class CratesScreen {

    private static final Sound CLICK = Sound.sound(Key.key("ui.button.click"), Sound.Source.MASTER, .5f, 1.2f);
    private static final int WAY_OUT = 45;
    private static final int BALANCE = 53;
    /** The first slot of the rewards. */
    private static final int FIRST = 9;

    private static final int[][] BUTTONS = {{46, 47}, {48, 49, 50}, {51, 52, 53}};
    private static final int[] PLAIN_BUTTONS = {47, 49, 51};
    /** A quick second click is still the first one, not a yes to the question about buying. */
    private static final Duration DOUBLE_CLICK = Duration.ofMillis(400);

    private final McoinShop shop;

    CratesScreen(McoinShop shop) {
        this.shop = shop;
    }

    /**
     * Opens the window at a crate.
     *
     * @param stand the crate on the square that is opened, if the hunter clicked one
     * @param back where the door leads; without it there is only a way out
     */
    void open(
            Player player,
            Hunter hunter,
            Crate crate,
            Optional<CrateStands.Stand> stand,
            Optional<Consumer<Player>> back) {
        new Visit(hunter, stand, back, crate).show(player);
    }

    /** The painted window has three tabs and twelve tiles. */
    private static boolean painted(Player player, List<Crate> crates) {
        return CrateShow.available(player.getServer())
                && crates.stream()
                        .allMatch(crate -> CrateDraw.LOOKS.contains(crate.id())
                                && crate.rewards().size() <= CratesWindow.TILES);
    }

    /** One player at the window: it is opened anew after every click. */
    private final class Visit {

        private final Hunter hunter;
        private final Optional<CrateStands.Stand> stand;
        private final Optional<Consumer<Player>> back;
        private Crate crate;
        /** The button that asks whether to buy the keys, or -1. */
        private int asked = -1;

        private Instant askedAt = Instant.MIN;

        Visit(Hunter hunter, Optional<CrateStands.Stand> stand, Optional<Consumer<Player>> back, Crate crate) {
            this.hunter = hunter;
            this.stand = stand;
            this.back = back;
            this.crate = crate;
        }

        private void show(Player player) {
            List<Crate> crates = shop.config().crates();
            boolean painted = painted(player, crates);
            long mcoins = shop.mcoins(player);
            int keys = hunter.keys(crate.id());
            List<CrateCard> cards = CratesWindow.order(CrateCard.all(crate));
            List<CratesWindow.Offer> offers = new ArrayList<>();
            for (int i = 0; i < CratesWindow.COUNTS.size(); i++) {
                CrateOrder order = CrateOrder.of(CratesWindow.COUNTS.get(i), keys, crate.keyPrice());
                offers.add(new CratesWindow.Offer(
                        order,
                        order.price() > mcoins
                                ? CratesWindow.Button.SHORT
                                : i == asked ? CratesWindow.Button.ASK : CratesWindow.Button.BUY));
            }
            Menu menu = new Menu(
                    WindowGlyphs.ROWS, painted ? title(cards, offers, mcoins) : Text.text("<dark_purple><b>Skrzynie"));
            Fields fields = new Fields(menu, painted);
            for (Crate tab : crates) {
                tab(fields, tab, painted ? CrateDraw.LOOKS.indexOf(tab.id()) : crates.indexOf(tab));
            }
            for (int i = 0; i < Math.min(cards.size(), WAY_OUT - FIRST); i++) {
                card(fields, i, cards.get(i));
            }
            for (int i = 0; i < offers.size(); i++) {
                button(fields, i, offers.get(i), mcoins);
            }
            if (!painted) {
                menu.set(
                        BALANCE,
                        Menus.icon(
                                Material.AMETHYST_SHARD,
                                "<aqua>Masz " + Text.number(mcoins) + " mcoin",
                                shop.mcoinLore()),
                        (clicked, click) -> McoinShop.buyMcoins(clicked));
            }
            wayOut(menu, player, painted);
            menu.open(player);
        }

        private Component title(List<CrateCard> cards, List<CratesWindow.Offer> offers, long mcoins) {
            List<Optional<CratesWindow.Tab>> tabs = CrateDraw.LOOKS.stream()
                    .map(id ->
                            shop.config().crate(id).map(sold -> new CratesWindow.Tab(hunter.keys(id), sold.keyPrice())))
                    .toList();
            return CratesWindow.title(
                    CratesWindow.pieces(CrateDraw.LOOKS.indexOf(crate.id()), tabs, cards, offers, mcoins));
        }

        private void wayOut(Menu menu, Player player, boolean painted) {
            if (back.isPresent()) {
                menu.set(
                        WAY_OUT,
                        Menus.door(player, "<gray>Wróć"),
                        (clicked, click) -> back.get().accept(clicked));
                return;
            }
            ItemStack cross = Menus.close();
            if (painted) {
                cross.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "gui/close")));
            }
            menu.set(WAY_OUT, cross, (clicked, click) -> clicked.closeInventory());
        }

        private void tab(Fields fields, Crate tab, int index) {
            int keys = hunter.keys(tab.id());
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Klucze: <white>" + Text.number(keys));
            lore.add("<gray>Cena klucza: <aqua>" + Text.number(tab.keyPrice()) + " mcoin");
            if (tab.keyDropOdds() > 0) {
                lore.add("<dark_gray>Klucz wypada też z łapania (1 na " + Text.number(tab.keyDropOdds()) + ")");
            }
            boolean open = tab.equals(crate);
            if (!open) {
                lore.add("");
                lore.add("<yellow>Kliknij, aby zobaczyć nagrody");
            }
            fields.put(
                    new int[] {3 * index, 3 * index + 1, 3 * index + 2},
                    index,
                    CrateLook.crateIcon(tab),
                    tab.displayName(),
                    lore,
                    (clicked, click) -> {
                        if (!open) {
                            clicked.playSound(CLICK);
                            crate = tab;
                            asked = -1;
                            show(clicked);
                        }
                    });
        }

        private void card(Fields fields, int index, CrateCard card) {
            int first = FIRST + 9 * (index / CratesWindow.COLUMNS) + 3 * (index % CratesWindow.COLUMNS);
            fields.put(
                    new int[] {first, first + 1, first + 2},
                    FIRST + index,
                    CrateLook.cardIcon(card.kind()),
                    "<white>" + card.title(),
                    List.of(
                            "<gray>" + card.story(),
                            "<gray>Szansa: <white>" + card.percent() + "</white> <dark_gray>("
                                    + card.rank().displayName().toLowerCase(Locale.ROOT) + ")"),
                    (clicked, click) -> {});
        }

        private void button(Fields fields, int index, CratesWindow.Offer offer, long mcoins) {
            CrateOrder order = offer.order();
            List<String> lore = new ArrayList<>();
            if (order.used() > 0) {
                lore.add("<gray>Twoje klucze: <white>" + order.used());
            }
            if (order.missing() > 0) {
                lore.add("<gray>Dokupisz: <white>" + order.missing() + " "
                        + CrateCard.counted(order.missing(), "klucz", "klucze", "kluczy") + "</white> za <aqua>"
                        + Text.number(order.price()) + " mcoin");
            }
            lore.add("");
            lore.add(
                    switch (offer.button()) {
                        case BUY -> "<yellow>Kliknij, aby otworzyć";
                        case ASK -> "<gold>Kliknij jeszcze raz, aby kupić i otworzyć";
                        case SHORT -> "<red>Brakuje Ci " + Text.number(order.price() - mcoins) + " mcoin";
                    });
            fields.put(
                    BUTTONS[index],
                    PLAIN_BUTTONS[index],
                    Material.TRIPWIRE_HOOK,
                    "<b><green>Otwórz ×" + order.count(),
                    lore,
                    (clicked, click) -> press(clicked, index));
        }

        /** Opens crates; before mcoins go away for several of them it asks once. */
        private void press(Player player, int index) {
            // Counted anew: the keys and the mcoins may have changed since the window was shown.
            CrateOrder order = CrateOrder.of(CratesWindow.COUNTS.get(index), hunter.keys(crate.id()), crate.keyPrice());
            if (shop.mcoins(player) < order.price()) {
                asked = -1;
                shop.tooPoor(player, order.price());
                player.sendMessage(McoinShop.shopLink());
                show(player);
                return;
            }
            Instant now = Instant.now();
            if (order.asks() && asked != index) {
                player.playSound(CLICK);
                asked = index;
                askedAt = now;
                show(player);
                return;
            }
            if (order.asks() && Duration.between(askedAt, now).compareTo(DOUBLE_CLICK) < 0) {
                return;
            }
            asked = -1;
            shop.openCrates(player, hunter, crate, order, stand);
        }
    }

    /** The fields of the window: all slots of one tell the same and do the same. */
    private record Fields(Menu menu, boolean painted) {

        /** With the resource pack the things are painted on the window; without it an item stands in {@code plain}. */
        void put(
                int[] slots,
                int plain,
                Material material,
                String name,
                List<String> lore,
                BiConsumer<Player, ClickType> action) {
            if (painted) {
                ItemStack clear = ExtrasScreen.clear(name, lore);
                IntStream.of(slots).forEach(slot -> menu.set(slot, clear, action));
            } else {
                menu.set(plain, Menus.icon(material, name, lore), action);
            }
        }
    }
}
