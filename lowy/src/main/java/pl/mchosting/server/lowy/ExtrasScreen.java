package pl.mchosting.server.lowy;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

/**
 * The shop of the {@link ShotExtra}s. Each is bought once and switched on and off here, the pattern of all of them is
 * free to change, and before paying everybody can try them for one shot. Like the extras it needs the resource pack.
 */
final class ExtrasScreen {

    private static final Sound CLICK = Sound.sound(Key.key("ui.button.click"), Sound.Source.MASTER, .5f, 1.2f);

    private static final int[] BALANCE = {6, 7, 8};
    /** The first pattern begins here; each has two slots. */
    private static final int PATTERNS = 37;

    private static final int DOOR = 45;
    private static final int TRAIL = 46;
    private static final int[] TRIAL = {47, 48, 49, 50, 51};
    /** A quick second click is still the first one, not a yes to the question about buying. */
    private static final Duration DOUBLE_CLICK = Duration.ofMillis(400);

    private final HuntGame game;
    private final McoinShop shop;

    ExtrasScreen(HuntGame game, McoinShop shop) {
        this.game = game;
        this.shop = shop;
    }

    /** Opens the window; its door leads to {@code back}. */
    void open(Player player, Hunter hunter, Consumer<Player> back) {
        if (!CrateShow.available(player.getServer())) {
            shop.deny(player, "<red>Dodatki do strzału widać tylko z paczką zasobów serwera.");
            return;
        }
        new Visit(hunter, back).show(player);
    }

    /** One player at the window: it is opened anew after every click. */
    private final class Visit {

        private final Hunter hunter;
        private final Consumer<Player> back;
        /** The extra whose button asks whether to buy it. */
        private ShotExtra asked;

        private Instant askedAt = Instant.MIN;

        Visit(Hunter hunter, Consumer<Player> back) {
            this.hunter = hunter;
            this.back = back;
        }

        private ShotWardrobe extras() {
            return hunter.extras();
        }

        private void show(Player player) {
            Instant now = Instant.now();
            long mcoins = shop.mcoins(player);
            List<ExtrasWindow.Card> cards = new ArrayList<>();
            for (ShotExtra extra : ShotExtra.values()) {
                cards.add(new ExtrasWindow.Card(button(extra, mcoins), price(extra)));
            }
            Menu menu = new Menu(
                    WindowGlyphs.ROWS,
                    ExtrasWindow.title(
                            hunter.weapon(),
                            extras().style(),
                            cards,
                            extras().trial(now),
                            !hunter.trails().isEmpty(),
                            mcoins));
            field(
                    menu,
                    BALANCE,
                    "<aqua>Masz " + Text.number(mcoins) + " mcoin",
                    shop.mcoinLore(),
                    (clicked, click) -> McoinShop.buyMcoins(clicked));
            for (ShotExtra extra : ShotExtra.values()) {
                card(menu, extra, cards.get(extra.ordinal()).button(), mcoins);
            }
            for (ExtraStyle style : ExtraStyle.values()) {
                pattern(menu, style);
            }
            trial(menu, now);
            trail(menu);
            menu.set(DOOR, Menus.door(player, "<gray>Wróć"), (clicked, click) -> back.accept(clicked));
            menu.open(player);
        }

        private long price(ShotExtra extra) {
            return shop.config().extraPrices().get(extra);
        }

        private ExtrasWindow.Button button(ShotExtra extra, long mcoins) {
            if (extras().owns(extra)) {
                return extras().wears(extra) ? ExtrasWindow.Button.ON : ExtrasWindow.Button.OFF;
            }
            if (mcoins < price(extra)) {
                return ExtrasWindow.Button.SHORT;
            }
            return extra == asked ? ExtrasWindow.Button.ASK : ExtrasWindow.Button.BUY;
        }

        private void card(Menu menu, ShotExtra extra, ExtrasWindow.Button button, long mcoins) {
            List<String> lore = new ArrayList<>();
            extra.description().forEach(line -> lore.add("<gray>" + line));
            lore.add("");
            switch (button) {
                case ON -> {
                    lore.add("<green>Włączone");
                    lore.add("<yellow>Kliknij, aby wyłączyć");
                }
                case OFF -> {
                    lore.add("<gray>Wyłączone");
                    lore.add("<yellow>Kliknij, aby włączyć");
                }
                default -> {
                    lore.add("<gray>Kupujesz raz, działa z każdą bronią.");
                    lore.add("<gray>Cena: <aqua>" + Text.number(price(extra)) + " mcoin");
                    lore.add(
                            switch (button) {
                                case SHORT -> "<red>Brakuje Ci " + Text.number(price(extra) - mcoins) + " mcoin";
                                case ASK -> "<gold>Kliknij jeszcze raz, aby kupić";
                                default -> "<yellow>Kliknij, aby kupić";
                            });
                }
            }
            int column = 3 * extra.ordinal();
            int[] slots = IntStream.range(0, 9)
                    .map(i -> 9 * (1 + i / 3) + column + i % 3)
                    .toArray();
            field(menu, slots, "<white><b>" + extra.displayName(), lore, (clicked, click) -> {
                if (extras().toggle(extra)) {
                    clicked.playSound(CLICK);
                    asked = null;
                    game.updateWeapon(clicked);
                } else {
                    buy(clicked, extra);
                }
                show(clicked);
            });
        }

        /** The first click asks, the second one pays. */
        private void buy(Player player, ShotExtra extra) {
            Instant now = Instant.now();
            if (extra != asked) {
                if (shop.mcoins(player) < price(extra)) {
                    shop.tooPoor(player, price(extra));
                    return;
                }
                player.playSound(CLICK);
                asked = extra;
                askedAt = now;
                return;
            }
            if (Duration.between(askedAt, now).compareTo(DOUBLE_CLICK) < 0) {
                return;
            }
            asked = null;
            if (!shop.pay(player, price(extra))) {
                return;
            }
            extras().add(extra);
            game.updateWeapon(player);
            player.playSound(McoinShop.BUY_SOUND);
            player.sendMessage(Text.text("<green>Kupiono: <white>" + extra.displayName()
                    + "</white>. <gray>Działa od razu, z każdą Twoją bronią."));
        }

        private void pattern(Menu menu, ExtraStyle style) {
            List<String> lore = new ArrayList<>();
            ExtraLook look = ExtraLook.of(style, hunter.weapon());
            if (style == ExtraStyle.ZYWIOL) {
                lore.add("<gray>Taki, jak broń w Twojej ręce.");
                lore.add("<gray>Teraz: <white>" + look.displayName());
            } else {
                lore.add("<gray>To <white>" + look.displayName() + "</white>.");
            }
            lore.add("");
            lore.add("<gray>Jeden wzór dla wszystkich dodatków,");
            lore.add("<gray>zmieniasz go za darmo.");
            lore.add(style == extras().style() ? "<green>Wybrany" : "<yellow>Kliknij, aby wybrać");
            int first = PATTERNS + 2 * style.ordinal();
            field(menu, new int[] {first, first + 1}, style.fancyName(), lore, (clicked, click) -> {
                clicked.playSound(CLICK);
                asked = null;
                extras().choose(style);
                game.updateWeapon(clicked);
                show(clicked);
            });
        }

        private void trial(Menu menu, Instant now) {
            switch (extras().trial(now)) {
                case READY ->
                    field(
                            menu,
                            TRIAL,
                            "<green>Strzał na próbę",
                            List.of(
                                    "<gray>Iskierki, Wstęga i Finał za darmo,",
                                    "<gray>aż trafisz jedno zwierzę.",
                                    "",
                                    "<yellow>Kliknij i idź strzelać"),
                            (clicked, click) -> startTrial(clicked));
                case RUNNING ->
                    field(
                            menu,
                            TRIAL,
                            "<aqua>Próba trwa",
                            List.of(
                                    "<gray>Masz teraz wszystkie trzy dodatki.",
                                    "<gray>Traf zwierzę, a zobaczysz finał."),
                            (clicked, click) -> clicked.closeInventory());
                case LATER ->
                    field(
                            menu,
                            TRIAL,
                            "<gray>Ten wzór już wypróbowany",
                            List.of(
                                    "<gray>Możesz znowu za <white>"
                                            + Math.max(1, extras().trialIn(now).toMinutes()) + " min</white>.",
                                    "<gray>Inny wzór możesz wypróbować od razu."),
                            (clicked, click) -> {});
                case COMPLETE ->
                    field(
                            menu,
                            TRIAL,
                            "<gold>Masz komplet",
                            List.of("<gray>Wzór zmieniasz za darmo, kiedy chcesz."),
                            (clicked, click) -> {});
            }
        }

        private void startTrial(Player player) {
            if (!extras().startTrial(Instant.now())) {
                show(player);
                return;
            }
            player.closeInventory();
            game.updateWeapon(player);
            player.playSound(McoinShop.BUY_SOUND);
            player.sendMessage(Text.text("<light_purple>✦ Masz na próbę Iskierki, Wstęgę i Finał, wzór "
                    + extras().style().fancyName() + ". <white>Traf zwierzę, a zobaczysz wszystko."));
        }

        /** Whoever bought one of the old trails can still let it fly with their shots. */
        private void trail(Menu menu) {
            List<Trail> owned = hunter.trails().stream().sorted().toList();
            if (owned.isEmpty()) {
                return;
            }
            Optional<Trail> flying = hunter.trail();
            ItemStack icon = Menus.icon(
                    flying.map(TrailLook::icon).orElse(Material.GRAY_DYE),
                    "<gray>Twój ślad: " + flying.map(Trail::fancyName).orElse("<white>wyłączony"),
                    List.of(
                            "<gray>Kupiony, zanim pojawiła się Wstęga.",
                            "<gray>Leci razem z nią.",
                            "",
                            "<yellow>Kliknij, aby zmienić"));
            menu.set(TRAIL, icon, (clicked, click) -> {
                clicked.playSound(CLICK);
                int next = flying.map(owned::indexOf).orElse(-1) + 1;
                hunter.chooseTrail(next < owned.size() ? Optional.of(owned.get(next)) : Optional.empty());
                show(clicked);
            });
        }
    }

    /** A painted field of the window: all its slots tell the same and do the same. */
    private static void field(
            Menu menu, int[] slots, String name, List<String> lore, BiConsumer<Player, ClickType> action) {
        ItemStack icon = clear(name, lore);
        for (int slot : slots) {
            menu.set(slot, icon, action);
        }
    }

    /** An item that is not seen, over a painted field: it only tells what the field is. */
    static ItemStack clear(String name, List<String> lore) {
        ItemStack icon = Menus.icon(Material.PAPER, name, lore);
        icon.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "gui/blank")));
        return icon;
    }
}
