package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

/** The chest menus: main menu, weapon shop, upgrades, training targets and the player's animals. */
final class Menus {

    private static final int PEN_ROWS = 6;
    /** Distance used for the luck examples in the shop. */
    private static final double EXAMPLE_DISTANCE = 90;

    private final HuntGame game;
    private final McoinShop shop;

    Menus(HuntGame game, McoinShop shop) {
        this.game = game;
        this.shop = shop;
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

    /**
     * Closes a shop. The shops open from the villagers and the hotbar, so there is no way back
     * into the old all-in-one menu from them.
     */
    private static ItemStack close() {
        return icon(Material.BARRIER, "<red>Zamknij", List.of());
    }

    /** The emerald: the network's mcoin shop if the cosmetics plugin runs, else the crates. */
    void mcoinShop(Player player, Hunter hunter) {
        if (player.getServer().getPluginManager().isPluginEnabled("MchostingKosmetyki")) {
            player.performCommand("kosmetyki");
        } else {
            shop.crates(player, hunter);
        }
    }

    void main(Player player, Hunter hunter) {
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(player.getServer(), WindowGlyphs.Window.GLOWNE, "<dark_green>Łowcy Okazów"));
        Weapon weapon = hunter.weapon();
        menu.set(
                20,
                glint(icon(
                        WeaponLook.material(weapon),
                        "<gold>Sklep z bronią",
                        List.of(
                                "<gray>Masz: " + weapon.fancyName(),
                                next(weapon.next().map(Weapon::price)),
                                "",
                                "<yellow>Kliknij, aby otworzyć"))),
                (clicked, click) -> weapons(clicked, hunter));
        menu.set(
                22,
                icon(
                        Material.SPYGLASS,
                        "<aqua>Ulepszenia",
                        List.of(
                                "<gray>Luneta: <white>" + hunter.level(Upgrade.LUNETA) + "/"
                                        + Upgrade.LUNETA.maxLevel(),
                                "<gray>Szczęście: <white>" + hunter.level(Upgrade.SZCZESCIE) + "/"
                                        + Upgrade.SZCZESCIE.maxLevel(),
                                "<gray>Cięciwa: <white>" + hunter.level(Upgrade.CIECIWA) + "/"
                                        + Upgrade.CIECIWA.maxLevel(),
                                "",
                                "<yellow>Kliknij, aby otworzyć")),
                (clicked, click) -> upgrades(clicked, hunter));
        menu.set(
                24,
                icon(
                        Material.TARGET,
                        "<aqua>Tarcze treningowe",
                        List.of(
                                "<gray>Masz: <white>" + hunter.target().displayName(),
                                "<gray>Za trafienie: <aqua>+" + Text.number(hunter.rangePerHit()) + " zasięgu",
                                next(hunter.target().next().map(TargetTier::price)),
                                "<dark_gray>Kupisz też na tabliczce przy zagrodzie.",
                                "",
                                "<yellow>Kliknij, aby otworzyć")),
                (clicked, click) -> targets(clicked, hunter));
        menu.set(
                29,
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
        menu.set(31, upgradeIcon(hunter), (clicked, click) -> {
            buySlots(clicked, hunter);
            main(clicked, hunter);
        });
        menu.set(
                33,
                icon(
                        Material.WRITABLE_BOOK,
                        "<aqua>Księga okazów",
                        List.of(
                                "<gray>Strony: <white>" + hunter.book().pagesDone() + "/" + Zone.values().length,
                                "<gray>Złapane gatunki w każdej krainie.",
                                "",
                                "<yellow>Kliknij, aby otworzyć")),
                (clicked, click) -> book(clicked, hunter));
        Zone zone = hunter.farthestZone();
        List<String> progress = new ArrayList<>();
        progress.add("<gray>Monety: " + Text.coins(hunter.money()));
        progress.add("<gray>Zasięg: <aqua>" + Text.number(hunter.range()));
        progress.add("<gray>Najdalsza strefa: <" + zone.color() + ">" + zone.displayName());
        zone.next()
                .ifPresent(next -> progress.add("<gray>Następna: <" + next.color() + ">" + next.displayName() + "</"
                        + next.color() + "> <gray>od <aqua>" + Text.number(next.requiredRange())));
        progress.add("<gray>Złapane zwierzęta: <white>" + Text.number(hunter.caught()));
        progress.add("<gray>Szczęście: <white>×" + decimal(hunter.luck()) + " <dark_gray>(+ za odległość)");
        menu.set(41, icon(Material.BOOK, "<yellow>Twoje postępy", progress));
        int keys = hunter.keys().values().stream().mapToInt(Integer::intValue).sum();
        menu.set(
                39,
                glint(icon(
                        Material.ENDER_CHEST,
                        "<light_purple>Skrzynki i ślady",
                        List.of(
                                "<gray>Koło losujące: mnożniki i pieniądze.",
                                "<gray>Klucze: <white>" + keys,
                                "<gray>Klucze kupisz za mcoiny.",
                                "",
                                "<yellow>Kliknij, aby otworzyć"))),
                (clicked, click) -> shop.crates(clicked, hunter));
        menu.set(49, close(), (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    private static ItemStack glint(ItemStack stack) {
        stack.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        return stack;
    }

    private static String next(Optional<Long> price) {
        return price.map(value -> "<gray>Następna: " + Text.coins(value)).orElse("<green>Masz najlepszą!");
    }

    private ItemStack upgradeIcon(Hunter hunter) {
        Optional<PenUpgrade> next = PenUpgrade.after(hunter.slots());
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Miejsca w zagrodzie: <white>" + PenUpgrade.describe(hunter.slots()));
        if (next.isPresent()) {
            lore.add("<gray>Po rozbudowie: <white>"
                    + PenUpgrade.describe(next.get().slots()));
            if (PenUpgrade.upperFloor(next.get().slots()) && !PenUpgrade.upperFloor(hunter.slots())) {
                lore.add("<aqua>Nowe piętro ze schodami: zwierzęta,");
                lore.add("<aqua>które nie mieszczą się na dole, idą na górę.");
            }
            lore.add("<gray>Cena: " + Text.coins(next.get().price()));
            lore.add("");
            lore.add(hunter.money() >= next.get().price() ? "<yellow>Kliknij, aby kupić" : "<red>Za mało monet");
        } else {
            lore.add("<green>Zagroda jest największa.");
        }
        return icon(Material.OAK_FENCE, "<green>Rozbuduj zagrodę", lore);
    }

    void buySlots(Player player, Hunter hunter) {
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
                player.sendActionBar(Text.text("<red>Za mało monet na rozbudowę zagrody."));
            }
            case MAXED -> player.sendActionBar(Text.text("<gray>Zagroda jest już największa."));
        }
    }

    void buyTarget(Player player, Hunter hunter) {
        switch (hunter.buyNextTarget()) {
            case BOUGHT -> {
                game.bought(player);
                player.sendMessage(Text.text("<green>Nowa tarcza: <aqua>"
                        + hunter.target().displayName() + "</aqua>! Każde trafienie daje <aqua>+"
                        + Text.number(hunter.target().rangePerHit()) + "</aqua> zasięgu."));
                game.refreshDummy(player, hunter);
            }
            case TOO_POOR -> {
                game.denied(player);
                player.sendActionBar(Text.text("<red>Za mało monet na lepszą tarczę."));
            }
            case MAXED -> player.sendActionBar(Text.text("<gray>Masz już najlepszą tarczę."));
        }
    }

    /** Lore of a weapon: grade, stats, trail and enchantments. Used in the shop and on the item. */
    static List<String> weaponLore(Weapon weapon) {
        List<String> lore = new ArrayList<>();
        lore.add(WeaponLook.grade(weapon) + " " + weapon.noun());
        if (weapon.gun()) {
            lore.add("<gray>Klik: strzał od razu, bez strzał w ekwipunku");
            lore.add("<gray>Wbudowana luneta: widzisz dalej");
        }
        if (weapon.thrown()) {
            lore.add("<gray>Przytrzymaj i puść: rzut, broń od razu wraca do ręki");
            lore.add("<gray>Bez strzał w ekwipunku");
        }
        lore.add("");
        lore.add("<gray>Szczęście: <yellow>×" + decimal(weapon.luck()));
        lore.add("<gray>Szybkość strzał: <aqua>×" + decimal(weapon.speed()));
        lore.add("<gray>Smuga: <white>" + WeaponLook.trailName(weapon));
        Map<Enchantment, Integer> enchantments = WeaponLook.enchantments(weapon);
        if (!enchantments.isEmpty()) {
            lore.add("");
            enchantments.forEach((enchantment, level) -> lore.add(
                    "<light_purple>✦ " + WeaponLook.enchantmentName(enchantment) + " " + WeaponLook.roman(level)));
        }
        return lore;
    }

    void weapons(Player player, Hunter hunter) {
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(player.getServer(), WindowGlyphs.Window.BRONIE, "<dark_green>Sklep z bronią"));
        Weapon owned = hunter.weapon();
        // Seven in a row, from the second row down, with an empty border.
        int[] slots = new int[Weapon.values().length];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = 10 + (i / 7) * 9 + i % 7;
        }
        for (Weapon weapon : Weapon.values()) {
            List<String> lore = new ArrayList<>(weaponLore(weapon));
            double luck = CatchRoll.luck(weapon, hunter.level(Upgrade.SZCZESCIE), EXAMPLE_DISTANCE);
            lore.add("");
            lore.add("<dark_gray>Strzał z " + Math.round(EXAMPLE_DISTANCE) + " m:");
            lore.add("<dark_gray> Wielkie " + odds(luck, Size.WIELKI.odds()) + ", Olbrzymie "
                    + odds(luck, Size.OLBRZYMI.odds()));
            lore.add("<dark_gray> Złote " + odds(luck, Finish.ZLOTY.odds()) + ", Diamentowe "
                    + odds(luck, Finish.DIAMENTOWY.odds()));
            lore.add("");
            boolean isNext = owned.next().filter(next -> next == weapon).isPresent();
            if (weapon.compareTo(owned) <= 0) {
                lore.add(weapon == owned ? "<green>✔ Używasz jej" : "<dark_green>Masz już lepszą");
            } else if (isNext) {
                lore.add("<gray>Cena: " + Text.coins(weapon.price()));
                lore.add(hunter.money() >= weapon.price() ? "<yellow>Kliknij, aby kupić" : "<red>Za mało monet");
            } else {
                lore.add("<gray>Cena: " + Text.coins(weapon.price()));
                lore.add("<red>Najpierw kup poprzednią");
            }
            ItemStack icon = icon(WeaponLook.material(weapon), "<b>" + weapon.fancyName(), lore);
            WeaponLook.applyModel(icon, weapon, player.getServer());
            if (!WeaponLook.enchantments(weapon).isEmpty()) {
                glint(icon);
            }
            menu.set(slots[weapon.ordinal()], icon, (clicked, click) -> {
                if (isNext) {
                    switch (hunter.buyNextWeapon()) {
                        case BOUGHT -> {
                            game.bought(clicked);
                            game.giveWeapon(clicked, hunter.weapon());
                            clicked.showTitle(Title.title(
                                    Text.text("<b>" + hunter.weapon().fancyName()),
                                    Text.text(WeaponLook.grade(hunter.weapon()) + " <gray>broń kupiona!")));
                            clicked.getWorld()
                                    .spawnParticle(
                                            WeaponLook.trail(hunter.weapon()),
                                            clicked.getLocation().add(0, 1, 0),
                                            60,
                                            0.5,
                                            0.8,
                                            0.5,
                                            0.05);
                        }
                        case TOO_POOR -> game.denied(clicked);
                        case MAXED -> {}
                    }
                }
                weapons(clicked, hunter);
            });
        }
        menu.set(49, close(), (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    void upgrades(Player player, Hunter hunter) {
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(player.getServer(), WindowGlyphs.Window.ULEPSZENIA, "<dark_green>Ulepszenia"));
        int slot = 29;
        for (Upgrade upgrade : Upgrade.values()) {
            if (upgrade.atBanker()) {
                continue;
            }
            int level = hunter.level(upgrade);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + upgrade.description());
            lore.add("<gray>Poziom: " + bar(level, upgrade.maxLevel()) + " <white>" + level + "/" + upgrade.maxLevel());
            lore.add("");
            switch (upgrade) {
                case LUNETA -> {
                    lore.add("<gray>Bez lunety widzisz zwierzęta do <white>" + Upgrade.BASE_SIGHT + " m</white>.");
                    lore.add("<gray>Z lunetą teraz: <white>" + Upgrade.sight(level, true) + " m");
                    lore.add("<gray>Przytrzymaj PPM: zoom, puść: strzał snajperski.");
                }
                case SZCZESCIE -> lore.add("<gray>Szczęście teraz: <yellow>×" + decimal(hunter.luck()));
                case CIECIWA -> lore.add("<gray>Szybkość strzał teraz: <aqua>×" + decimal(hunter.arrowSpeed()));
                case MONETY, ZASIEG -> {}
            }
            lore.add("");
            if (level >= upgrade.maxLevel()) {
                lore.add("<green>Najwyższy poziom!");
            } else {
                long price = upgrade.price(level + 1);
                lore.add("<gray>Następny poziom: " + Text.coins(price));
                lore.add(hunter.money() >= price ? "<yellow>Kliknij, aby kupić" : "<red>Za mało monet");
            }
            Material material = switch (upgrade) {
                case LUNETA -> Material.SPYGLASS;
                case SZCZESCIE -> Material.RABBIT_FOOT;
                case CIECIWA -> Material.STRING;
                case MONETY -> Material.SUNFLOWER;
                case ZASIEG -> Material.SPECTRAL_ARROW;
            };
            ItemStack icon = icon(material, "<aqua>" + upgrade.displayName(), lore);
            if (level > 0) {
                glint(icon);
            }
            menu.set(slot, icon, (clicked, click) -> {
                switch (hunter.buyUpgrade(upgrade)) {
                    case BOUGHT -> {
                        game.bought(clicked);
                        clicked.sendMessage(Text.text("<green>" + upgrade.displayName() + ": poziom <white>"
                                + hunter.level(upgrade) + "</white>!"));
                        if (upgrade == Upgrade.LUNETA) {
                            game.giveSpyglass(clicked, hunter);
                        }
                    }
                    case TOO_POOR -> game.denied(clicked);
                    case MAXED -> {}
                }
                upgrades(clicked, hunter);
            });
            slot += 2;
        }
        menu.set(49, close(), (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    /**
     * The banker: multipliers for hunter coins (lost on a rebirth), the wheel of upgrades, the
     * rebirth shop (rebirth points, for good) and the lasting bonuses for mcoins.
     */
    void bank(Player player, Hunter hunter) {
        Menu menu = new Menu(6, Text.text("<gold><b>Bankier"));
        menu.set(
                4,
                icon(
                        Material.GOLD_INGOT,
                        "<gold><b>Bankier",
                        List.of(
                                "<gray>Masz: " + Text.coins(hunter.money()),
                                "<gray>Zagroda: " + Text.coins(hunter.incomePerSecond()) + "<gray>/s")));
        bankUpgrade(menu, 10, hunter, Upgrade.MONETY, Material.SUNFLOWER);
        bankUpgrade(menu, 16, hunter, Upgrade.ZASIEG, Material.SPECTRAL_ARROW);
        long spin = UpgradeWheel.price(hunter.incomePerSecond());
        menu.set(
                13,
                glint(icon(
                        Material.CLOCK,
                        "<gold><b>Koło ulepszeń",
                        List.of(
                                "<gray>Losuj mnożnik ×2 lub ×3 na kilka minut,",
                                "<gray>a z odrobiną szczęścia <light_purple>+1 poziom mnożnika monet<gray>.",
                                "",
                                "<gray>Obrót: " + Text.coins(spin) + " <dark_gray>(5 minut zagrody)",
                                hunter.money() >= spin ? "<yellow>Kliknij, aby zakręcić" : "<red>Za mało monet"))),
                (clicked, click) -> shop.spinUpgradeWheel(clicked, hunter));

        menu.set(
                22,
                icon(
                        Material.TOTEM_OF_UNDYING,
                        "<light_purple><b>Sklep odrodzeń",
                        List.of(
                                "<gray>Punkty odrodzenia: <light_purple>" + hunter.rebirthPoints(),
                                "<gray>Dostajesz je za każde odrodzenie:",
                                "<gray>od krainy 6: <white>1</white>, od krainy 11: <white>2</white>, z ostatniej:"
                                        + " <white>3</white>.",
                                "<gray>Kupione bonusy zostają na zawsze.")));
        int[] perkSlots = {28, 30, 32, 34};
        RebirthPerk[] perks = RebirthPerk.values();
        for (int i = 0; i < perks.length && i < perkSlots.length; i++) {
            RebirthPerk perk = perks[i];
            int level = hunter.level(perk);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + perk.description());
            lore.add("<gray>Poziom: <white>" + level + "/" + perk.maxLevel());
            lore.add("");
            if (level >= perk.maxLevel()) {
                lore.add("<green>Najwyższy poziom!");
            } else {
                lore.add("<gray>Koszt: <light_purple>" + perk.cost() + " pkt odrodzenia");
                lore.add(hunter.rebirthPoints() >= perk.cost() ? "<yellow>Kliknij, aby kupić" : "<red>Za mało punktów");
            }
            Material material = switch (perk) {
                case MONETY -> Material.GOLD_NUGGET;
                case ZASIEG -> Material.TARGET;
                case SZCZESCIE -> Material.RABBIT_FOOT;
                case KOMPAN -> Material.LEAD;
            };
            ItemStack stack = icon(material, "<light_purple>" + perk.displayName(), lore);
            menu.set(perkSlots[i], level > 0 ? glint(stack) : stack, (clicked, click) -> {
                switch (hunter.buyPerk(perk)) {
                    case BOUGHT -> game.bought(clicked);
                    case TOO_POOR -> game.denied(clicked);
                    case MAXED -> {}
                }
                bank(clicked, hunter);
            });
        }

        menu.set(
                40,
                icon(
                        Material.EMERALD,
                        "<aqua><b>Bonusy za mcoiny",
                        List.of("<gray>Na zawsze, zostają po odrodzeniu.")));
        int[] bonusSlots = {47, 49, 51};
        McoinBonus[] bonuses = McoinBonus.values();
        for (int i = 0; i < bonuses.length && i < bonusSlots.length; i++) {
            McoinBonus bonus = bonuses[i];
            boolean owned = hunter.has(bonus);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + bonus.description());
            lore.add("");
            lore.add(owned ? "<green>Masz go!" : "<gray>Cena: <aqua>" + Text.number(shop.price(bonus)) + " mcoin");
            if (!owned) {
                lore.add("<yellow>Kliknij, aby kupić");
            }
            Material material = switch (bonus) {
                case MONETY_X2 -> Material.GOLD_BLOCK;
                case ZASIEG_X2 -> Material.DIAMOND_BLOCK;
                case SZCZESCIE_X15 -> Material.EMERALD_BLOCK;
            };
            ItemStack stack = icon(material, bonus.displayName(), lore);
            menu.set(bonusSlots[i], owned ? glint(stack) : stack, (clicked, click) -> {
                if (!hunter.has(bonus) && shop.buy(clicked, hunter, bonus)) {
                    game.saveNow(clicked);
                }
                bank(clicked, hunter);
            });
        }
        menu.set(53, close(), (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    private void bankUpgrade(Menu menu, int slot, Hunter hunter, Upgrade upgrade, Material material) {
        int level = hunter.level(upgrade);
        List<String> lore = new ArrayList<>();
        lore.add("<gray>" + upgrade.description());
        lore.add("<gray>Poziom: " + bar(level, upgrade.maxLevel()) + " <white>" + level + "/" + upgrade.maxLevel());
        lore.add("<gray>Teraz: <white>+" + level * Upgrade.MULTIPLIER_PERCENT + "%");
        lore.add("<dark_gray>Odrodzenie zeruje ten mnożnik.");
        lore.add("");
        if (level >= upgrade.maxLevel()) {
            lore.add("<green>Najwyższy poziom!");
        } else {
            long price = upgrade.price(level + 1);
            lore.add("<gray>Następny poziom: " + Text.coins(price));
            lore.add(hunter.money() >= price ? "<yellow>Kliknij, aby kupić" : "<red>Za mało monet");
        }
        ItemStack stack = icon(material, "<gold>" + upgrade.displayName(), lore);
        menu.set(slot, level > 0 ? glint(stack) : stack, (clicked, click) -> {
            switch (hunter.buyUpgrade(upgrade)) {
                case BOUGHT -> {
                    game.bought(clicked);
                    clicked.sendMessage(Text.text("<green>" + upgrade.displayName() + ": poziom <white>"
                            + hunter.level(upgrade) + "</white>!"));
                }
                case TOO_POOR -> game.denied(clicked);
                case MAXED -> {}
            }
            bank(clicked, hunter);
        });
    }

    private static String bar(int level, int max) {
        return "<aqua>" + "■".repeat(level) + "<dark_gray>" + "■".repeat(max - level);
    }

    void targets(Player player, Hunter hunter) {
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(player.getServer(), WindowGlyphs.Window.TARCZE, "<dark_green>Tarcze treningowe"));
        TargetTier owned = hunter.target();
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 29, 30, 32, 33};
        for (TargetTier target : TargetTier.values()) {
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Za trafienie: <aqua>+" + Text.number(target.rangePerHit()) + " zasięgu");
            lore.add("");
            boolean isNext = owned.next().filter(next -> next == target).isPresent();
            if (target.compareTo(owned) <= 0) {
                lore.add(target == owned ? "<green>✔ Używasz jej" : "<dark_green>Masz już lepszą");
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
            menu.set(slots[target.ordinal()], icon, (clicked, click) -> {
                if (isNext) {
                    buyTarget(clicked, hunter);
                }
                targets(clicked, hunter);
            });
        }
        menu.set(49, close(), (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    private static Material targetIcon(TargetTier target) {
        return switch (target) {
            case SLOMA -> Material.HAY_BLOCK;
            case DREWNO -> Material.OAK_LOG;
            case KAMIEN -> Material.STONE;
            case MIEDZ -> Material.COPPER_BLOCK;
            case ZELAZO -> Material.IRON_BLOCK;
            case ZLOTO -> Material.GOLD_BLOCK;
            case LAPIS -> Material.LAPIS_BLOCK;
            case SZMARAGD -> Material.EMERALD_BLOCK;
            case DIAMENT -> Material.DIAMOND_BLOCK;
            case AMETYST -> Material.AMETHYST_BLOCK;
            case NETHERYT -> Material.NETHERITE_BLOCK;
            case OBSYDIAN -> Material.CRYING_OBSIDIAN;
            case PURPUR -> Material.PURPUR_BLOCK;
            case GWIEZDNA -> Material.BEACON;
            case KRYSZTAL -> Material.PRISMARINE_BRICKS;
            case ZORZA -> Material.PEARLESCENT_FROGLIGHT;
            case PUSTKA -> Material.BLACK_CONCRETE;
            case KOSMICZNA -> Material.END_STONE_BRICKS;
        };
    }

    /** The compass: travel to a zone, for free one zone before it or right into it for coins. */
    void travel(Player player, Hunter hunter) {
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(player.getServer(), WindowGlyphs.Window.PODROZ, "<dark_purple>Podróż do krain"));
        long price = Travel.jumpPrice(hunter.incomePerSecond());
        Zone[] zones = Zone.values();
        for (int i = 0; i < zones.length; i++) {
            Zone zone = zones[i];
            boolean unlocked = zone.isUnlocked(hunter.range());
            List<String> lore = new ArrayList<>();
            if (unlocked) {
                Optional<Zone> before = Travel.freeLanding(zone);
                lore.add("<yellow>Lewy klik</yellow> <gray>za darmo: "
                        + before.map(found -> "do krainy przed nią (<white>" + found.displayName() + "</white>)")
                                .orElse("na podest"));
                lore.add("<yellow>Prawy klik</yellow> <gray>szybki skok od razu tutaj: " + Text.coins(price));
            } else {
                lore.add("<red>Wymaga zasięgu " + Text.number(zone.requiredRange()));
            }
            ItemStack icon = icon(
                    unlocked ? zoneIcon(zone) : Material.GRAY_STAINED_GLASS_PANE,
                    "<" + zone.color() + "><b>" + zone.displayName(),
                    lore);
            int slot = 10 + (i / 7) * 9 + i % 7;
            menu.set(slot, icon, (clicked, click) -> {
                if (!unlocked) {
                    game.denied(clicked);
                    return;
                }
                clicked.closeInventory();
                game.travel(clicked, zone, click.isRightClick());
            });
        }
        menu.set(49, close(), (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    private static Material zoneIcon(Zone zone) {
        return switch (zone) {
            case LAKA -> Material.GRASS_BLOCK;
            case LAS -> Material.OAK_SAPLING;
            case SAWANNA -> Material.ACACIA_SAPLING;
            case PUSTYNIA -> Material.SAND;
            case DZUNGLA -> Material.JUNGLE_SAPLING;
            case BAGNO -> Material.LILY_PAD;
            case GRZYBY -> Material.RED_MUSHROOM;
            case TAJGA -> Material.SPRUCE_SAPLING;
            case SZCZYTY -> Material.STONE;
            case TUNDRA -> Material.SNOW_BLOCK;
            case JASKINIE -> Material.POINTED_DRIPSTONE;
            case GLEBINY -> Material.PRISMARINE;
            case KARMAZYNOWY -> Material.CRIMSON_FUNGUS;
            case WYPACZONY -> Material.WARPED_FUNGUS;
            case DOLINA_DUSZ -> Material.SOUL_SAND;
            case END -> Material.END_STONE;
        };
    }

    // ---- the book, the helper team and rebirths ----

    /** "Pomocnik: +12% szczęścia" for an animal's lore. */
    private static String helperLine(Specimen specimen) {
        return "<gray>Jako pomocnik: <light_purple>+" + Helper.percent(specimen.rarity()) + "% "
                + Helper.of(specimen.species()).genitive();
    }

    private void toggleTeam(Player player, Hunter hunter, long id) {
        switch (hunter.toggleTeam(id)) {
            case JOINED -> game.bought(player);
            case LEFT -> {}
            case FULL -> {
                game.denied(player);
                player.sendMessage(Text.text("<red>Drużyna jest pełna (" + hunter.teamSize()
                        + "). Zabierz kogoś z drużyny albo odródź się, żeby mieć więcej miejsc."));
            }
            case MISSING -> game.denied(player);
        }
        game.refreshPen(player, hunter);
    }

    private static ItemStack teamIcon(Hunter hunter) {
        List<String> lore = new ArrayList<>();
        lore.add("<gray>W drużynie: <white>" + hunter.team().size() + "/" + hunter.teamSize());
        for (Helper role : Helper.values()) {
            int percent = hunter.helperPercent(role);
            if (percent > 0) {
                lore.add("<light_purple>+" + percent + "% " + role.genitive());
            }
        }
        lore.add("<gray>Pomocnicy chodzą za Tobą i dają bonusy.");
        lore.add("<gray>Rzadsze zwierzę = większy bonus.");
        lore.add("");
        lore.add("<yellow>Kliknij, aby wybrać");
        return icon(Material.LEAD, "<light_purple>Drużyna pomocników", lore);
    }

    /** Zones shown at once in the list on the left of the book. */
    private static final int BOOK_LIST = 5;

    /** The book, opened at the farthest zone the hunter has reached. */
    void book(Player player, Hunter hunter) {
        Zone zone = hunter.farthestZone();
        book(player, hunter, zone, Math.clamp(zone.ordinal() - BOOK_LIST / 2, 0, Zone.values().length - BOOK_LIST));
    }

    /**
     * The book like a catalogue: on the left a list of zones (scrolled with the arrows), on the
     * right the page of the chosen zone with its animals; ones not caught yet are shadows of their shape.
     * At the bottom the page's progress and the lasting bonuses. No links to other menus: each
     * hotbar item opens its own.
     */
    private void book(Player player, Hunter hunter, Zone selected, int scroll) {
        SpecimenBook book = hunter.book();
        boolean pack = BookGlyphs.packActive(player.getServer());
        Component title = pack
                ? Component.text(BookGlyphs.title(selected), NamedTextColor.WHITE)
                        .font(BookGlyphs.FONT)
                : Text.text("<dark_aqua>Księga: <" + selected.color() + ">" + selected.displayName());
        Menu menu = new Menu(6, title);
        Zone[] zones = Zone.values();
        for (int row = 0; row < BOOK_LIST && scroll + row < zones.length; row++) {
            Zone zone = zones[scroll + row];
            int total = Species.in(zone).size();
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Gatunki: <white>" + book.caughtIn(zone) + "/" + total
                    + (book.pageDone(zone) ? " <green>✔" : ""));
            lore.add("<gray>Złote: <white>" + book.goldIn(zone) + "/" + total
                    + (book.goldPageDone(zone) ? " <gold>✔" : ""));
            if (zone != selected) {
                lore.add("");
                lore.add("<yellow>Kliknij, aby otworzyć");
            }
            ItemStack stack = icon(
                    zoneIcon(zone),
                    (zone == selected ? "<white>▶ " : "") + "<" + zone.color() + "><b>" + zone.displayName(),
                    lore);
            if (zone == selected) {
                glint(stack);
            }
            menu.set(row * 9, stack, (clicked, click) -> book(clicked, hunter, zone, scroll));
        }
        if (scroll > 0) {
            menu.set(
                    1,
                    icon(Material.ARROW, "<yellow>▲ Wyżej", List.of()),
                    (clicked, click) -> book(clicked, hunter, selected, scroll - 1));
        }
        if (scroll + BOOK_LIST < zones.length) {
            menu.set(
                    (BOOK_LIST - 1) * 9 + 1,
                    icon(Material.ARROW, "<yellow>▼ Niżej", List.of()),
                    (clicked, click) -> book(clicked, hunter, selected, scroll + 1));
        }
        List<Species> species = Species.in(selected);
        int[] slots = pageSlots(species.size());
        for (int i = 0; i < species.size() && i < slots.length; i++) {
            Species animal = species.get(i);
            ItemStack stack;
            if (book.caught(animal)) {
                List<String> lore = new ArrayList<>();
                lore.add("<green>✔ Złapany");
                lore.add(book.gold(animal) ? "<gold>✔ Złapany w złocie lub lepiej" : "<gray>✘ Jeszcze nie w złocie");
                lore.add("<gray>Jako pomocnik: <light_purple>"
                        + Helper.of(animal).genitive());
                stack = icon(SpeciesLook.egg(animal), "<white><b>" + animal.displayName(), lore);
                if (pack) {
                    stack.editMeta(meta -> meta.setItemModel(BookGlyphs.figure(animal, false)));
                }
                if (book.gold(animal)) {
                    glint(stack);
                }
            } else {
                stack = icon(
                        Material.BLACK_DYE,
                        "<dark_gray><b>???",
                        List.of(
                                "<gray>Jeszcze nie złapany.",
                                "<gray>Szukaj w krainie " + selected.displayName() + "."));
                if (pack) {
                    stack.editMeta(meta -> meta.setItemModel(BookGlyphs.figure(animal, true)));
                }
            }
            menu.set(slots[i], stack);
        }
        int total = species.size();
        menu.set(
                45,
                icon(
                        Material.WRITABLE_BOOK,
                        "<" + selected.color() + "><b>" + selected.displayName(),
                        List.of(
                                "<gray>Gatunki: <white>" + book.caughtIn(selected) + "/" + total
                                        + (book.pageDone(selected) ? " <green>✔" : ""),
                                "<gray>Złote lub lepsze: <white>" + book.goldIn(selected) + "/" + total
                                        + (book.goldPageDone(selected) ? " <gold>✔" : ""),
                                "",
                                "<dark_gray>Komplet gatunków: +" + SpecimenBook.PAGE_COINS_PERCENT
                                        + "% monet na zawsze",
                                "<dark_gray>Komplet złotych: +" + SpecimenBook.GOLD_PAGE_LUCK_PERCENT
                                        + "% szczęścia na zawsze")));
        menu.set(49, close(), (clicked, click) -> clicked.closeInventory());
        menu.set(
                53,
                icon(
                        Material.PAPER,
                        "<yellow>Bonusy na zawsze",
                        List.of(
                                "<gray>Strony: <white>" + book.pagesDone() + "/" + zones.length
                                        + " <gray>• złote: <white>" + book.goldPagesDone(),
                                "<gray>Monety z zagrody: <gold>+" + hunter.coinsPercent() + "%",
                                "<gray>Szczęście: <yellow>+" + hunter.luckPercent() + "%",
                                "<gray>Zasięg z treningu: <aqua>+" + hunter.rangePercent() + "%",
                                "<dark_gray>Z księgi, odrodzeń i drużyny.")));
        menu.open(player);
    }

    /**
     * Slots of a page's animals: on the coloured page (columns 3 to 9, rows 2 to 5), in one
     * centred row when they fit with a gap between them, else in two rows.
     */
    static int[] pageSlots(int count) {
        int[] slots = new int[count];
        int perRow = count <= 4 ? count : (count + 1) / 2;
        int[] rows = count <= 4 ? new int[] {2} : new int[] {1, 3};
        int placed = 0;
        for (int row : rows) {
            int inRow = Math.min(perRow, count - placed);
            int width = 2 * inRow - 1;
            int first = 2 + (7 - width) / 2;
            for (int i = 0; i < inRow; i++) {
                slots[placed++] = row * 9 + first + 2 * i;
            }
        }
        return slots;
    }

    /** All animals: a click puts one into the team or takes it out. */
    void team(Player player, Hunter hunter) {
        Menu menu = new Menu(
                6,
                WindowGlyphs.title(
                        player.getServer(),
                        WindowGlyphs.Window.DRUZYNA,
                        "<dark_purple>Drużyna",
                        hunter.team().size() + "/" + hunter.teamSize()));
        List<OwnedAnimal> animals = hunter.animals();
        for (int i = 0; i < animals.size() && i < Hunter.MAX_ANIMALS; i++) {
            OwnedAnimal animal = animals.get(i);
            Specimen specimen = animal.specimen();
            boolean helper = hunter.inTeam(animal.id());
            List<String> lore = new ArrayList<>();
            lore.add(Text.paint(specimen.rarity().color(), specimen.rarity().displayName()));
            lore.add(helperLine(specimen));
            lore.add(
                    helper
                            ? "<light_purple>W drużynie"
                            : animal.placed() ? "<green>W zagrodzie (zarabia)" : "<gray>Poza zagrodą");
            lore.add("");
            lore.add(helper ? "<yellow>Kliknij: zabierz z drużyny" : "<yellow>Kliknij: weź do drużyny");
            if (!helper && animal.placed()) {
                lore.add("<dark_gray>Zejdzie z zagrody i przestanie zarabiać.");
            }
            ItemStack stack = icon(
                    SpeciesLook.egg(specimen.species()),
                    Text.paint(specimen.finish().color(), specimen.displayName()),
                    lore);
            if (helper) {
                glint(stack);
            }
            long id = animal.id();
            menu.set(i, stack, (clicked, click) -> {
                toggleTeam(clicked, hunter, id);
                team(clicked, hunter);
            });
        }
        menu.set(47, teamIcon(hunter));
        menu.set(49, close(), (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    private static ItemStack rebirthIcon(Hunter hunter) {
        int next = hunter.rebirths() + 1;
        List<String> lore = new ArrayList<>();
        if (hunter.rebirths() > 0) {
            lore.add("<gray>Teraz: " + Text.paint(Rebirth.color(hunter.rebirths()), Rebirth.title(hunter.rebirths())));
        }
        if (hunter.rebirths() >= Rebirth.MAX) {
            lore.add("<green>Najwyższe odrodzenie!");
            return glint(icon(Material.TOTEM_OF_UNDYING, "<light_purple>Odrodzenie", lore));
        }
        lore.add("<gray>Zaczynasz od nowa, ale silniejszy:");
        lore.add("<gold>+" + Rebirth.COINS_PERCENT + "% monet<gray>, <yellow>+" + Rebirth.LUCK_PERCENT
                + "% szczęścia<gray>, <aqua>+" + Rebirth.RANGE_PERCENT + "% zasięgu");
        lore.add("<gray>za każde odrodzenie, na zawsze.");
        int points = Rebirth.points(hunter.range());
        lore.add("<light_purple>+" + Math.max(1, points) + " pkt odrodzenia <gray>(sklep u Bankiera)");
        lore.add("<dark_gray>Dalej w tunelu = więcej punktów (do 3).");
        if (Rebirth.teamSize(next) > Rebirth.teamSize(hunter.rebirths())) {
            lore.add("<light_purple>Drużyna: +1 pomocnik");
        }
        lore.add("<gray>Tytuł: " + Text.paint(Rebirth.color(next), Rebirth.title(next)));
        lore.add("");
        lore.add("<red>Tracisz: monety, zasięg, broń, tarczę, ulepszenia.");
        lore.add("<green>Zostają: zwierzęta, zagroda, księga, klucze, ślady.");
        lore.add("");
        Zone first = Rebirth.FIRST_ZONE;
        lore.add(
                hunter.canRebirth()
                        ? "<yellow>Kliknij, aby się odrodzić <gray>(kiedy chcesz)"
                        : "<red>Najpierw odblokuj krainę " + first.displayName() + " <gray>(zasięg "
                                + Text.number(first.requiredRange()) + ")");
        ItemStack stack = icon(Material.TOTEM_OF_UNDYING, "<light_purple>Odrodzenie", lore);
        return hunter.canRebirth() ? glint(stack) : stack;
    }

    /** Slots of the zones' path in the rebirth menu: a snake over rows 2 and 3, left to right and back. */
    private static final int[] PATH_SLOTS = {9, 10, 11, 12, 13, 14, 15, 16, 17, 26, 25, 24, 23, 22, 21, 20};

    /**
     * The rebirth menu (the star in the hotbar): the path through all zones up to the last one,
     * where a rebirth opens, a bar of the progress, what the next rebirth gives and its button.
     */
    void rebirthMenu(Player player, Hunter hunter) {
        int rebirths = hunter.rebirths();
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(
                        player.getServer(),
                        WindowGlyphs.Window.ODRODZENIE,
                        "<dark_purple>Odrodzenie"
                                + (rebirths > 0
                                        ? " <gray>• " + Text.paint(Rebirth.color(rebirths), Rebirth.title(rebirths))
                                        : "")));
        Zone[] zones = Zone.values();
        Zone farthest = hunter.farthestZone();
        for (int i = 0; i < zones.length && i < PATH_SLOTS.length; i++) {
            Zone zone = zones[i];
            boolean open = zone.isUnlocked(hunter.range());
            boolean last = i == zones.length - 1;
            List<String> lore = new ArrayList<>();
            lore.add(open ? "<green>✔ Odblokowana" : "<gray>Zasięg: <aqua>" + Text.number(zone.requiredRange()));
            if (zone == farthest && !last) {
                lore.add("<yellow>Tu jesteś");
            }
            int points = Rebirth.points(zone.requiredRange());
            boolean milestone = zone == Rebirth.FIRST_ZONE || i == Zone.THIRD_STAGE || last;
            if (milestone) {
                lore.add("<light_purple>Odrodzenie stąd: " + points + " pkt odrodzenia");
            }
            Material material = open
                    ? (zone == farthest ? zoneIcon(zone) : Material.LIME_STAINED_GLASS_PANE)
                    : milestone ? Material.PURPLE_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE;
            ItemStack stack = icon(material, "<" + zone.color() + "><b>" + (i + 1) + ". " + zone.displayName(), lore);
            if (zone == farthest || (milestone && open)) {
                glint(stack);
            }
            menu.set(PATH_SLOTS[i], stack);
        }
        int open = farthest.ordinal() + 1;
        Zone end = zones[zones.length - 1];
        List<String> progress = new ArrayList<>();
        progress.add(progressBar((double) open / zones.length, 20));
        progress.add("<gray>Krainy: <white>" + open + "/" + zones.length);
        progress.add(
                "<gray>Zasięg: <aqua>" + Text.number(hunter.range()) + " <gray>/ " + Text.number(end.requiredRange()));
        farthest.next().ifPresent(next -> {
            double part = (double) (hunter.range() - farthest.requiredRange())
                    / Math.max(1, next.requiredRange() - farthest.requiredRange());
            progress.add("");
            progress.add("<gray>Do krainy <" + next.color() + ">" + next.displayName() + "</" + next.color() + ">:");
            progress.add(progressBar(part, 20) + " <white>" + Math.round(Math.clamp(part, 0, 1) * 100) + "%");
        });
        menu.set(31, icon(Material.FILLED_MAP, "<yellow><b>Droga do odrodzenia", progress));
        if (rebirths >= Rebirth.MAX) {
            menu.set(
                    40,
                    glint(icon(
                            Material.TOTEM_OF_UNDYING,
                            "<light_purple><b>Najwyższe odrodzenie!",
                            List.of("<gray>Masz wszystkie " + Rebirth.MAX + " odrodzeń."))));
        } else {
            int next = rebirths + 1;
            menu.set(
                    37,
                    icon(
                            Material.GOLD_INGOT,
                            "<gold><b>+" + Rebirth.COINS_PERCENT + "% monet",
                            List.of(
                                    "<gray>Z zagrody, na zawsze.",
                                    "<gray>Po odrodzeniu razem: <gold>+" + next * Rebirth.COINS_PERCENT + "%")));
            menu.set(
                    38,
                    icon(
                            Material.RABBIT_FOOT,
                            "<yellow><b>+" + Rebirth.LUCK_PERCENT + "% szczęścia",
                            List.of("<gray>Razem: <yellow>+" + next * Rebirth.LUCK_PERCENT + "%")));
            menu.set(
                    39,
                    icon(
                            Material.TARGET,
                            "<aqua><b>+" + Rebirth.RANGE_PERCENT + "% zasięgu",
                            List.of("<gray>Z treningu. Razem: <aqua>+" + next * Rebirth.RANGE_PERCENT + "%")));
            boolean bigger = Rebirth.teamSize(next) > Rebirth.teamSize(rebirths);
            menu.set(
                    41,
                    icon(
                            Material.LEAD,
                            bigger
                                    ? "<light_purple><b>Drużyna: " + hunter.teamSize() + " → " + (hunter.teamSize() + 1)
                                    : "<gray>Drużyna: " + hunter.teamSize(),
                            List.of(
                                    bigger
                                            ? "<gray>Jedno miejsce więcej na pomocnika."
                                            : "<gray>Więcej miejsc po 1. i 3. odrodzeniu i u Bankiera.")));
            menu.set(
                    42,
                    icon(
                            Material.NAME_TAG,
                            "<white><b>Tytuł: " + Text.paint(Rebirth.color(next), Rebirth.title(next)),
                            List.of("<gray>Nad Twoją zagrodą i w tablicy z boku.")));
            menu.set(
                    43,
                    icon(
                            Material.BARRIER,
                            "<red><b>Co tracisz",
                            List.of(
                                    "<gray>Monety, zasięg, broń, tarczę, ulepszenia.",
                                    "<green>Zostają: <gray>zwierzęta, zagroda, księga,",
                                    "<gray>drużyna, klucze, ślady, sklep odrodzeń",
                                    "<gray>i bonusy za mcoiny.")));
            menu.set(
                    40,
                    hunter.canRebirth()
                            ? glint(icon(
                                    Material.TOTEM_OF_UNDYING,
                                    "<light_purple><b>Odródź się!",
                                    List.of(
                                            "<gray>Zostaniesz: " + Text.paint(Rebirth.color(next), Rebirth.title(next)),
                                            "<light_purple>+" + Rebirth.points(hunter.range()) + " pkt odrodzenia",
                                            "<gray>Nie musisz: możesz grać dalej i wrócić później.",
                                            "",
                                            "<yellow>Kliknij")))
                            : icon(
                                    Material.GRAY_DYE,
                                    "<gray><b>Odrodzenie zablokowane",
                                    List.of(
                                            "<gray>Odblokuj krainę <" + Rebirth.FIRST_ZONE.color() + ">"
                                                    + Rebirth.FIRST_ZONE.displayName(),
                                            "<gray>(zasięg " + Text.number(Rebirth.FIRST_ZONE.requiredRange()) + ").")),
                    (clicked, click) -> rebirth(clicked, hunter));
        }
        menu.set(49, close(), (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    /** "■■■■□□" in green and dark gray for a part between 0 and 1. */
    private static String progressBar(double part, int width) {
        int filled = (int) Math.floor(Math.clamp(part, 0.0, 1.0) * width);
        return "<green>" + "■".repeat(filled) + "<dark_gray>" + "■".repeat(width - filled);
    }

    /** Asks once more before the hunter starts over. */
    private void rebirth(Player player, Hunter hunter) {
        if (!hunter.canRebirth()) {
            game.denied(player);
            return;
        }
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(
                        player.getServer(),
                        WindowGlyphs.Window.ODRODZENIE_PYTANIE,
                        "<dark_purple>Na pewno się odrodzić?"));
        menu.set(31, rebirthIcon(hunter));
        menu.set(
                29,
                icon(Material.LIME_CONCRETE, "<green><b>Tak, odradzam się", List.of("<gray>Nie da się tego cofnąć.")),
                (clicked, click) -> {
                    clicked.closeInventory();
                    game.rebirth(clicked);
                });
        menu.set(
                33,
                icon(Material.RED_CONCRETE, "<red>Nie, wracam", List.of()),
                (clicked, click) -> rebirthMenu(clicked, hunter));
        menu.open(player);
    }

    /** Things for the look of the pen; bought once each. */
    void decor(Player player, Hunter hunter) {
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(player.getServer(), WindowGlyphs.Window.WYGLAD, "<dark_green>Wygląd zagrody"));
        int[] slots = {19, 21, 23, 25, 29, 31, 33};
        List<PenDecor> all =
                Arrays.stream(PenDecor.values()).filter(PenDecor::forSale).toList();
        for (int i = 0; i < all.size() && i < slots.length; i++) {
            PenDecor item = all.get(i);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + item.description());
            lore.add("<dark_gray>Nie zmienia zarobków.");
            lore.add("");
            if (hunter.has(item)) {
                lore.add("<green>✔ Masz to");
            } else {
                lore.add("<gray>Cena: " + Text.coins(item.price()));
                lore.add(hunter.money() >= item.price() ? "<yellow>Kliknij, aby kupić" : "<red>Za mało monet");
            }
            ItemStack stack =
                    icon(decorIcon(item), (hunter.has(item) ? "<green>" : "<aqua>") + item.displayName(), lore);
            menu.set(slots[i], stack, (clicked, click) -> {
                switch (hunter.buyDecor(item)) {
                    case BOUGHT -> {
                        game.bought(clicked);
                        game.refreshPen(clicked, hunter);
                    }
                    case TOO_POOR -> game.denied(clicked);
                    case MAXED -> {}
                }
                decor(clicked, hunter);
            });
        }
        menu.set(49, icon(Material.ARROW, "<gray>Wróć", List.of()), (clicked, click) -> pen(clicked, hunter));
        menu.open(player);
    }

    private static Material decorIcon(PenDecor item) {
        return switch (item) {
            case KWIATY -> Material.POPPY;
            case LATARNIE -> Material.LANTERN;
            case MUR -> Material.OAK_LEAVES;
            case PRZEGRODY -> Material.OAK_FENCE_GATE;
            case DACH -> Material.DARK_OAK_SLAB;
            case SCIANY -> Material.SPRUCE_PLANKS;
            case ZLOTA_POSADZKA -> Material.GOLD_BLOCK;
        };
    }

    void pen(Player player, Hunter hunter) {
        Menu menu = new Menu(
                PEN_ROWS,
                WindowGlyphs.title(
                        player.getServer(),
                        WindowGlyphs.Window.ZAGRODA,
                        "<dark_green>Twoje zwierzęta",
                        hunter.placedCount() + "/" + hunter.slots()));
        List<OwnedAnimal> animals = hunter.animals();
        for (int i = 0; i < animals.size() && i < Hunter.MAX_ANIMALS; i++) {
            OwnedAnimal animal = animals.get(i);
            Specimen specimen = animal.specimen();
            List<String> lore = new ArrayList<>();
            Rarity rarity = specimen.rarity();
            lore.add(Text.paint(rarity.color(), rarity.displayName())
                    + (specimen.odds() > 1 ? " <dark_gray>• 1 na " + Text.number(specimen.odds()) : ""));
            lore.add("<gold>+" + Money.format(specimen.income()) + " ⛁/s");
            boolean helper = hunter.inTeam(animal.id());
            lore.add(
                    animal.placed()
                            ? "<green>W zagrodzie"
                            : helper ? "<light_purple>W drużynie (chodzi za Tobą)" : "<gray>Poza zagrodą");
            lore.add(helperLine(specimen));
            lore.add("");
            lore.add("<yellow>Lewy klik: " + (animal.placed() ? "zdejmij z zagrody" : "wstaw do zagrody"));
            lore.add("<yellow>Prawy klik: " + (helper ? "zabierz z drużyny" : "weź do drużyny"));
            lore.add("<yellow>Shift + prawy: sprzedaj za " + Money.format(specimen.sellValue()) + " ⛁");
            ItemStack icon = icon(
                    SpeciesLook.egg(specimen.species()),
                    Text.paint(specimen.finish().color(), specimen.displayName()),
                    lore);
            if (animal.placed() || helper) {
                icon.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
            }
            long id = animal.id();
            menu.set(i, icon, (clicked, click) -> {
                if (click == ClickType.RIGHT) {
                    toggleTeam(clicked, hunter, id);
                } else if (click == ClickType.SHIFT_RIGHT) {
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
        menu.set(
                bottom + 3,
                icon(
                        Material.DARK_OAK_SLAB,
                        "<aqua>Wygląd zagrody",
                        List.of("<gray>Żywopłot, ściany, latarnie, kwiaty...", "", "<yellow>Kliknij")),
                (clicked, click) -> decor(clicked, hunter));
        menu.set(bottom + 4, close(), (clicked, click) -> clicked.closeInventory());
        menu.set(bottom + 1, teamIcon(hunter), (clicked, click) -> team(clicked, hunter));
        menu.set(
                bottom + 5,
                icon(
                        Material.LEAD,
                        "<light_purple>Handel zwierzętami",
                        List.of(
                                "<gray>Wpisz <white>/handel [nick]</white>, a drugi gracz",
                                "<gray>wpisuje <white>/handel akceptuj</white>.",
                                "<gray>Każdy wybiera swoje zwierzęta i klika",
                                "<gray><green>Gotowe</green>. Wymiana rusza, gdy obaj są gotowi.")));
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
                                "<gray>Rozmiar: Duże ×2, Wielkie ×4, Ogromne ×10,",
                                "<gray>Olbrzymie ×30, Kolosalne ×100.",
                                "<gray>Umaszczenie: Srebrne ×2, Złote ×5,",
                                "<gray>Szmaragdowe ×15, Diamentowe ×50,",
                                "<gray>Netherytowe ×200, Tęczowe ×1000.",
                                "<gray>Dalszy strzał = większa szansa na rzadkie.")));
        menu.open(player);
    }
}
