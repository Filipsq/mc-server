package pl.mchosting.server.lowy;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

/**
 * The shop of the {@link HunterClass}es, sold for mcoins by the seller in the hood. The left half of a card, with the
 * portrait, puts the class on; the right half sells its next level, after a second click.
 */
final class ClassesScreen {

    private static final Sound CLICK = Sound.sound(Key.key("ui.button.click"), Sound.Source.MASTER, .5f, 1.2f);
    private static final Sound WEAR = Sound.sound(Key.key("item.armor.equip_leather"), Sound.Source.MASTER, 1f, .9f);

    private static final int[] BALANCE = {6, 7, 8};
    private static final int WAY_OUT = 45;
    private static final int[] NOTE = {46, 47, 48, 49, 50, 51, 52, 53};
    /** A quick second click is still the first one, not a yes to the question about buying. */
    private static final Duration DOUBLE_CLICK = Duration.ofMillis(400);

    private final HuntGame game;
    private final McoinShop shop;

    ClassesScreen(HuntGame game, McoinShop shop) {
        this.game = game;
        this.shop = shop;
    }

    /** Opens the window; its door leads {@code back}, and without that there is only a way out. */
    void open(Player player, Hunter hunter, Optional<Consumer<Player>> back) {
        new Visit(hunter, back).show(player);
    }

    /** Days turn at midnight Polish time. */
    static LocalDate today() {
        return LocalDate.now(RaceScore.ZONE);
    }

    /** The slots of one half of a card: two columns in two rows. */
    static int[] half(HunterClass kind, boolean right) {
        int first = 9 * (1 + 2 * (kind.ordinal() / 2)) + 5 * (kind.ordinal() % 2) + (right ? 2 : 0);
        return new int[] {first, first + 1, first + 9, first + 10};
    }

    /** One player at the window: it is opened anew after every click. */
    private final class Visit {

        private final Hunter hunter;
        private final Optional<Consumer<Player>> back;
        /** The class whose button asks whether to buy its next level. */
        private HunterClass asked;

        private Instant askedAt = Instant.MIN;

        Visit(Hunter hunter, Optional<Consumer<Player>> back) {
            this.hunter = hunter;
            this.back = back;
        }

        private HunterClasses classes() {
            return hunter.classes();
        }

        private void show(Player player) {
            boolean painted = CrateShow.available(player.getServer());
            long mcoins = shop.mcoins(player);
            List<ClassesWindow.Card> cards = new ArrayList<>();
            for (HunterClass kind : HunterClass.values()) {
                cards.add(
                        new ClassesWindow.Card(classes().level(kind), button(kind, mcoins), price(kind), state(kind)));
            }
            Component title =
                    painted ? ClassesWindow.title(cards, note(), mcoins) : Text.text("<dark_purple><b>Klasy łowców");
            Menu menu = new Menu(WindowGlyphs.ROWS, title);
            Fields fields = new Fields(menu, painted);
            fields.put(
                    BALANCE,
                    Material.AMETHYST_SHARD,
                    "<aqua>Masz " + Text.number(mcoins) + " mcoin",
                    shop.mcoinLore(),
                    (clicked, click) -> McoinShop.buyMcoins(clicked));
            for (HunterClass kind : HunterClass.values()) {
                ClassesWindow.Card card = cards.get(kind.ordinal());
                portrait(fields, kind, card);
                level(fields, kind, card, mcoins);
            }
            List<String> rules = List.of(
                    "<gray>Działa tylko klasa, którą nosisz.",
                    "<gray>Zmieniasz ją za darmo, raz dziennie.",
                    "<gray>Klasy zostają po odrodzeniu.");
            fields.put(
                    NOTE,
                    Material.CLOCK,
                    switch (note()) {
                        case CHOOSE -> "<yellow>Nie masz jeszcze klasy";
                        case FREE -> "<aqua>Dziś możesz zmienić klasę";
                        case CHANGED -> "<light_purple>Klasę zmienisz znowu jutro";
                    },
                    rules,
                    (clicked, click) -> {});
            if (back.isPresent()) {
                menu.set(
                        WAY_OUT,
                        Menus.door(player, "<gray>Wróć"),
                        (clicked, click) -> back.get().accept(clicked));
            } else {
                ItemStack cross = Menus.close();
                if (painted) {
                    cross.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "gui/close")));
                }
                menu.set(WAY_OUT, cross, (clicked, click) -> clicked.closeInventory());
            }
            menu.open(player);
        }

        /** Mcoins for the next level, 0 when there is none. */
        private long price(HunterClass kind) {
            int level = classes().level(kind);
            return level == HunterClass.MAX_LEVEL
                    ? 0
                    : shop.config().classPrices().get(level);
        }

        private ClassesWindow.Button button(HunterClass kind, long mcoins) {
            if (classes().level(kind) == HunterClass.MAX_LEVEL) {
                return ClassesWindow.Button.FULL;
            }
            if (mcoins < price(kind)) {
                return ClassesWindow.Button.SHORT;
            }
            return kind == asked ? ClassesWindow.Button.ASK : ClassesWindow.Button.BUY;
        }

        private Optional<ClassesWindow.State> state(HunterClass kind) {
            if (classes().level(kind) == 0) {
                return Optional.empty();
            }
            if (classes().worn().filter(kind::equals).isPresent()) {
                return Optional.of(ClassesWindow.State.WORN);
            }
            return Optional.of(classes().canChange(today()) ? ClassesWindow.State.READY : ClassesWindow.State.TOMORROW);
        }

        private ClassesWindow.Note note() {
            if (classes().worn().isEmpty()) {
                return ClassesWindow.Note.CHOOSE;
            }
            return classes().canChange(today()) ? ClassesWindow.Note.FREE : ClassesWindow.Note.CHANGED;
        }

        /** The left half: put the class on, or buy it when the hunter does not have it yet. */
        private void portrait(Fields fields, HunterClass kind, ClassesWindow.Card card) {
            List<String> lore = lore(kind);
            lore.add(card.state()
                    .map(state -> switch (state) {
                        case WORN -> "<green>✔ Nosisz ją";
                        case READY -> "<yellow>Kliknij, aby założyć";
                        case TOMORROW -> "<red>Klasę zmienisz znowu jutro";
                    })
                    .orElse("<gray>Nie masz jeszcze tej klasy"));
            fields.put(half(kind, false), Material.LEATHER_HELMET, "<b>" + kind.fancyName(), lore, (clicked, click) -> {
                if (card.state().isEmpty()) {
                    buy(clicked, kind);
                } else {
                    wear(clicked, kind);
                }
                show(clicked);
            });
        }

        /** The right half: the next level. */
        private void level(Fields fields, HunterClass kind, ClassesWindow.Card card, long mcoins) {
            List<String> lore = lore(kind);
            if (card.button() == ClassesWindow.Button.FULL) {
                lore.add("<gold>Masz najwyższy poziom");
            } else {
                lore.add("<gray>" + (card.level() == 0 ? "Cena klasy: " : "Następny poziom: ") + "<aqua>"
                        + Text.number(card.price()) + " mcoin");
                lore.add(
                        switch (card.button()) {
                            case SHORT -> "<red>Brakuje Ci " + Text.number(card.price() - mcoins) + " mcoin";
                            case ASK -> "<gold>Kliknij jeszcze raz, aby kupić";
                            default -> "<yellow>Kliknij, aby kupić";
                        });
            }
            fields.put(half(kind, true), Material.EMERALD, "<b>" + kind.fancyName(), lore, (clicked, click) -> {
                if (card.button() != ClassesWindow.Button.FULL) {
                    buy(clicked, kind);
                    show(clicked);
                }
            });
        }

        /** What the class gives on each level; the hunter's own is marked. */
        private List<String> lore(HunterClass kind) {
            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + kind.description());
            lore.add("");
            for (int level = 1; level <= HunterClass.MAX_LEVEL; level++) {
                boolean has = level == classes().level(kind);
                lore.add((has ? "<white>" : "<dark_gray>") + "Poziom " + level + ": " + kind.bonus(level)
                        + (has ? " <green>(masz)" : ""));
            }
            lore.add("");
            return lore;
        }

        private void wear(Player player, HunterClass kind) {
            asked = null;
            switch (classes().wear(kind, today())) {
                case DONE -> {
                    player.playSound(WEAR);
                    player.sendMessage(Text.text("<gray>Nosisz teraz klasę " + kind.fancyName() + ": <white>"
                            + kind.bonus(classes().level(kind)) + "</white>. Zmienisz ją znowu jutro."));
                    game.refreshBoard(player, hunter);
                }
                case TOMORROW -> shop.deny(player, "<red>Klasę można zmienić raz dziennie. Wróć jutro.");
                case WORN -> player.playSound(CLICK);
                case MISSING -> {}
            }
        }

        /** The first click asks, the second one pays. */
        private void buy(Player player, HunterClass kind) {
            Instant now = Instant.now();
            long price = price(kind);
            if (kind != asked) {
                if (shop.mcoins(player) < price) {
                    shop.tooPoor(player, price);
                    return;
                }
                player.playSound(CLICK);
                asked = kind;
                askedAt = now;
                return;
            }
            if (Duration.between(askedAt, now).compareTo(DOUBLE_CLICK) < 0) {
                return;
            }
            asked = null;
            if (!shop.pay(player, price)) {
                return;
            }
            classes().raise(kind);
            // Paid with real money: written down at once.
            game.store().save(player.getUniqueId());
            player.playSound(McoinShop.BUY_SOUND);
            int level = classes().level(kind);
            boolean worn = classes().worn().filter(kind::equals).isPresent();
            player.sendMessage(Text.text("<green>Kupiono: " + kind.fancyName() + ", poziom " + level + ". <white>"
                    + kind.bonus(level) + "</white>"
                    + (worn
                            ? " <gray>działa od teraz."
                            : ". <gray>Zadziała, gdy założysz tę klasę: kliknij portret.")));
            game.refreshBoard(player, hunter);
        }
    }

    /** The fields of the window: all slots of one tell the same and do the same. */
    private record Fields(Menu menu, boolean painted) {

        /** Without the resource pack nothing is painted, so the first slot shows an ordinary item. */
        void put(int[] slots, Material plain, String name, List<String> lore, BiConsumer<Player, ClickType> action) {
            for (int i = 0; i < slots.length; i++) {
                if (painted) {
                    menu.set(slots[i], ExtrasScreen.clear(name, lore), action);
                } else if (i == 0) {
                    menu.set(slots[i], Menus.icon(plain, name, lore), action);
                }
            }
        }
    }
}
