package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

/** The chest menus: main menu, weapon shop, training targets and the player's animals. */
final class Menus {

    private static final int PEN_ROWS = 6;
    /** Distance used for the luck examples in the shop. */
    private static final double EXAMPLE_DISTANCE = 30;

    private final HuntGame game;

    Menus(HuntGame game) {
        this.game = game;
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

    /** "1,5" for 1.5, "2" for 2.0. */
    static String decimal(double value) {
        String text =
                String.format(Locale.ROOT, "%.2f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
        return text.replace('.', ',');
    }

    /** "1 na 25", or "pewne" when it always happens. */
    static String odds(double luck, long odds) {
        double chance = CatchRoll.chance(luck, odds);
        if (chance >= 1.0) {
            return "zawsze";
        }
        return "1 na " + Text.number(Math.max(1, Math.round(1.0 / chance)));
    }

    void main(Player player, Hunter hunter) {
        Menu menu = new Menu(3, Text.text("<dark_green>Łowcy Okazów"));
        Weapon weapon = hunter.weapon();
        menu.set(
                10,
                icon(
                        weapon.crossbow() ? Material.CROSSBOW : Material.BOW,
                        "<gold>Sklep z bronią",
                        List.of(
                                "<gray>Masz: <white>" + weapon.displayName(),
                                next(weapon.next().map(Weapon::price)),
                                "",
                                "<yellow>Kliknij, aby otworzyć")),
                (clicked, click) -> weapons(clicked, hunter));
        menu.set(
                12,
                icon(
                        Material.TARGET,
                        "<aqua>Tarcze treningowe",
                        List.of(
                                "<gray>Masz: <white>" + hunter.target().displayName(),
                                "<gray>Za trafienie: <aqua>+"
                                        + Text.number(hunter.target().rangePerHit()) + " zasięgu",
                                next(hunter.target().next().map(TargetTier::price)),
                                "",
                                "<yellow>Kliknij, aby otworzyć")),
                (clicked, click) -> targets(clicked, hunter));
        menu.set(
                14,
                icon(
                        Material.HAY_BLOCK,
                        "<green>Twoje zwierzęta",
                        List.of(
                                "<gray>W zagrodzie: <white>" + hunter.placedCount() + "/" + hunter.slots(),
                                "<gray>Wszystkich: <white>" + hunter.animals().size() + "/" + Hunter.MAX_ANIMALS,
                                "<gray>Zarabiają: <gold>" + Money.format(hunter.incomePerSecond()) + " ⛁/s",
                                "",
                                "<yellow>Kliknij, aby otworzyć")),
                (clicked, click) -> pen(clicked, hunter));
        menu.set(16, upgradeIcon(hunter), (clicked, click) -> {
            buySlots(clicked, hunter);
            main(clicked, hunter);
        });
        Zone zone = hunter.farthestZone();
        List<String> progress = new ArrayList<>();
        progress.add("<gray>Monety: " + Text.coins(hunter.money()));
        progress.add("<gray>Zasięg: <aqua>" + Text.number(hunter.range()));
        progress.add("<gray>Najdalsza strefa: <" + zone.color() + ">" + zone.displayName());
        zone.next()
                .ifPresent(next -> progress.add("<gray>Następna: <" + next.color() + ">" + next.displayName() + "</"
                        + next.color() + "> <gray>od <aqua>" + Text.number(next.requiredRange())));
        progress.add("<gray>Złapane zwierzęta: <white>" + Text.number(hunter.caught()));
        menu.set(22, icon(Material.BOOK, "<yellow>Twoje postępy", progress));
        menu.open(player);
    }

    private static String next(Optional<Long> price) {
        return price.map(value -> "<gray>Następna: " + Text.coins(value)).orElse("<green>Masz najlepszą!");
    }

    private ItemStack upgradeIcon(Hunter hunter) {
        Optional<PenUpgrade> next = PenUpgrade.after(hunter.slots());
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Miejsca w zagrodzie: <white>" + hunter.slots());
        if (next.isPresent()) {
            lore.add("<gray>Po rozbudowie: <white>" + next.get().slots());
            lore.add("<gray>Cena: " + Text.coins(next.get().price()));
            lore.add("");
            lore.add(hunter.money() >= next.get().price() ? "<yellow>Kliknij, aby kupić" : "<red>Za mało monet");
        } else {
            lore.add("<green>Zagroda jest największa.");
        }
        return icon(Material.OAK_FENCE, "<green>Rozbuduj zagrodę", lore);
    }

    private void buySlots(Player player, Hunter hunter) {
        switch (hunter.buySlots()) {
            case BOUGHT -> {
                game.bought(player);
                player.sendMessage(Text.text(
                        "<green>Zagroda rozbudowana! Teraz mieści <white>" + hunter.slots() + "</white> zwierząt."));
                hunter.placeBest();
                game.refreshPen(player, hunter);
            }
            case TOO_POOR -> {
                game.denied(player);
                player.sendMessage(Text.text("<red>Za mało monet na rozbudowę."));
            }
            case MAXED -> player.sendMessage(Text.text("<gray>Zagroda jest już największa."));
        }
    }

    void weapons(Player player, Hunter hunter) {
        Menu menu = new Menu(3, Text.text("<dark_green>Sklep z bronią"));
        Weapon owned = hunter.weapon();
        for (Weapon weapon : Weapon.values()) {
            List<String> lore = new ArrayList<>();
            double luck = CatchRoll.luck(weapon, EXAMPLE_DISTANCE);
            lore.add("<gray>Szczęście: <white>×" + decimal(weapon.luck()));
            lore.add("<gray>Szybkość strzał: <white>×" + decimal(weapon.speed()));
            lore.add("<dark_gray>Strzał z " + Math.round(EXAMPLE_DISTANCE) + " m:");
            lore.add("<dark_gray> Duże " + odds(luck, Size.DUZY.odds()) + ", Wielkie " + odds(luck, Size.WIELKI.odds())
                    + ", Olbrzymie " + odds(luck, Size.OLBRZYMI.odds()));
            lore.add("<dark_gray> Złote " + odds(luck, Finish.ZLOTY.odds()) + ", Szmaragdowe "
                    + odds(luck, Finish.SZMARAGDOWY.odds()) + ", Netherytowe "
                    + odds(luck, Finish.NETHERYTOWY.odds()));
            lore.add("");
            boolean isNext = owned.next().filter(next -> next == weapon).isPresent();
            if (weapon.compareTo(owned) <= 0) {
                lore.add(weapon == owned ? "<green>Używasz jej" : "<dark_green>Masz już lepszą");
            } else if (isNext) {
                lore.add("<gray>Cena: " + Text.coins(weapon.price()));
                lore.add(hunter.money() >= weapon.price() ? "<yellow>Kliknij, aby kupić" : "<red>Za mało monet");
            } else {
                lore.add("<gray>Cena: " + Text.coins(weapon.price()));
                lore.add("<red>Najpierw kup poprzednią");
            }
            ItemStack icon = icon(
                    weapon.crossbow() ? Material.CROSSBOW : Material.BOW,
                    (weapon.compareTo(owned) <= 0 ? "<green>" : "<gold>") + weapon.displayName(),
                    lore);
            menu.set(9 + weapon.ordinal(), icon, (clicked, click) -> {
                if (isNext) {
                    switch (hunter.buyNextWeapon()) {
                        case BOUGHT -> {
                            game.bought(clicked);
                            game.giveWeapon(clicked, hunter.weapon());
                            clicked.sendMessage(Text.text(
                                    "<green>Kupiono: <gold>" + hunter.weapon().displayName() + "</gold>!"));
                        }
                        case TOO_POOR -> game.denied(clicked);
                        case MAXED -> {}
                    }
                }
                weapons(clicked, hunter);
            });
        }
        menu.set(22, icon(Material.ARROW, "<gray>Wróć", List.of()), (clicked, click) -> main(clicked, hunter));
        menu.open(player);
    }

    void targets(Player player, Hunter hunter) {
        Menu menu = new Menu(3, Text.text("<dark_green>Tarcze treningowe"));
        TargetTier owned = hunter.target();
        for (TargetTier target : TargetTier.values()) {
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Za trafienie: <aqua>+" + Text.number(target.rangePerHit()) + " zasięgu");
            lore.add("");
            boolean isNext = owned.next().filter(next -> next == target).isPresent();
            if (target.compareTo(owned) <= 0) {
                lore.add(target == owned ? "<green>Używasz jej" : "<dark_green>Masz już lepszą");
            } else {
                lore.add("<gray>Cena: " + Text.coins(target.price()));
                lore.add(
                        isNext
                                ? (hunter.money() >= target.price()
                                        ? "<yellow>Kliknij, aby kupić"
                                        : "<red>Za mało monet")
                                : "<red>Najpierw kup poprzednią");
            }
            ItemStack icon = icon(
                    targetIcon(target),
                    (target.compareTo(owned) <= 0 ? "<green>" : "<aqua>") + target.displayName(),
                    lore);
            menu.set(9 + target.ordinal(), icon, (clicked, click) -> {
                if (isNext) {
                    switch (hunter.buyNextTarget()) {
                        case BOUGHT -> {
                            game.bought(clicked);
                            clicked.sendMessage(Text.text(
                                    "<green>Kupiono: <aqua>" + hunter.target().displayName() + "</aqua>!"));
                        }
                        case TOO_POOR -> game.denied(clicked);
                        case MAXED -> {}
                    }
                }
                targets(clicked, hunter);
            });
        }
        menu.set(22, icon(Material.ARROW, "<gray>Wróć", List.of()), (clicked, click) -> main(clicked, hunter));
        menu.open(player);
    }

    private static Material targetIcon(TargetTier target) {
        return switch (target) {
            case SLOMA -> Material.HAY_BLOCK;
            case DREWNO -> Material.OAK_LOG;
            case KAMIEN -> Material.STONE;
            case ZELAZO -> Material.IRON_BLOCK;
            case ZLOTO -> Material.GOLD_BLOCK;
            case DIAMENT -> Material.DIAMOND_BLOCK;
            case SZMARAGD -> Material.EMERALD_BLOCK;
            case NETHERYT -> Material.NETHERITE_BLOCK;
        };
    }

    void pen(Player player, Hunter hunter) {
        Menu menu = new Menu(
                PEN_ROWS,
                Text.text("<dark_green>Twoje zwierzęta <gray>(" + hunter.placedCount() + "/" + hunter.slots() + ")"));
        List<OwnedAnimal> animals = hunter.animals();
        for (int i = 0; i < animals.size() && i < Hunter.MAX_ANIMALS; i++) {
            OwnedAnimal animal = animals.get(i);
            Specimen specimen = animal.specimen();
            List<String> lore = new ArrayList<>();
            lore.add("<gold>+" + Money.format(specimen.income()) + " ⛁/s");
            lore.add(animal.placed() ? "<green>W zagrodzie" : "<gray>Poza zagrodą");
            lore.add("");
            lore.add("<yellow>Kliknij: " + (animal.placed() ? "zdejmij z zagrody" : "wstaw do zagrody"));
            lore.add("<yellow>Shift + prawy: sprzedaj za " + Money.format(specimen.sellValue()) + " ⛁");
            ItemStack icon = icon(
                    SpeciesLook.egg(specimen.species()),
                    "<" + specimen.finish().color() + ">" + specimen.displayName(),
                    lore);
            if (animal.placed()) {
                icon.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
            }
            long id = animal.id();
            menu.set(i, icon, (clicked, click) -> {
                if (click == ClickType.SHIFT_RIGHT) {
                    long coins = hunter.sell(id);
                    if (coins >= 0) {
                        game.bought(clicked);
                        clicked.sendMessage(Text.text("<gray>Sprzedano za " + Text.coins(coins) + "<gray>."));
                    }
                } else {
                    Hunter.Toggle result = hunter.toggle(id);
                    if (result == Hunter.Toggle.NO_SLOT) {
                        game.denied(clicked);
                        clicked.sendMessage(
                                Text.text("<red>Zagroda jest pełna. Zdejmij inne zwierzę albo rozbuduj zagrodę."));
                    }
                }
                game.refreshPen(clicked, hunter);
                pen(clicked, hunter);
            });
        }
        int bottom = (PEN_ROWS - 1) * 9;
        menu.set(
                bottom,
                icon(
                        Material.NETHER_STAR,
                        "<yellow>Wstaw najlepsze",
                        List.of("<gray>Do zagrody trafią zwierzęta, które zarabiają najwięcej.")),
                (clicked, click) -> {
                    hunter.placeBest();
                    game.bought(clicked);
                    game.refreshPen(clicked, hunter);
                    pen(clicked, hunter);
                });
        menu.set(bottom + 2, upgradeIcon(hunter), (clicked, click) -> {
            buySlots(clicked, hunter);
            pen(clicked, hunter);
        });
        menu.set(bottom + 4, icon(Material.ARROW, "<gray>Wróć", List.of()), (clicked, click) -> main(clicked, hunter));
        long unplacedValue = hunter.animals().stream()
                .filter(animal -> !animal.placed())
                .mapToLong(animal -> animal.specimen().sellValue())
                .reduce(0, Money::add);
        menu.set(
                bottom + 6,
                icon(
                        Material.GOLD_INGOT,
                        "<gold>Sprzedaj wszystkie poza zagrodą",
                        List.of(
                                "<gray>Razem: " + Text.coins(unplacedValue),
                                "<gray>Zwierzęta w zagrodzie zostają.",
                                "",
                                "<yellow>Shift + klik, aby sprzedać")),
                (clicked, click) -> {
                    if (click.isShiftClick()) {
                        long coins = hunter.sellUnplaced();
                        game.bought(clicked);
                        clicked.sendMessage(Text.text("<gray>Sprzedano za " + Text.coins(coins) + "<gray>."));
                    }
                    pen(clicked, hunter);
                });
        menu.set(
                bottom + 8,
                icon(
                        Material.PAPER,
                        "<yellow>Jak to działa?",
                        List.of(
                                "<gray>Tylko zwierzęta w zagrodzie zarabiają.",
                                "<gray>Rzadsze odmiany zarabiają dużo więcej:",
                                "<gray>Duże ×2, Wielkie ×5, Olbrzymie ×15,",
                                "<gray>Złote ×3, Szmaragdowe ×10, Netherytowe ×50.",
                                "<gray>Dalszy strzał = większa szansa na rzadkie.")));
        menu.open(player);
    }
}
