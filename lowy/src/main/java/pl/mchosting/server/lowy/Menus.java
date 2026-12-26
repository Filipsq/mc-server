package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Material;
import org.bukkit.Server;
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

    static ItemStack animalIcon(Server server, Specimen specimen, List<String> lore) {
        ItemStack item = icon(
                SpeciesLook.egg(specimen.species()),
                Text.paint(specimen.finish().color(), specimen.displayName()),
                lore);
        return BookGlyphs.collectionIcon(server, item, specimen.species().name().toLowerCase(Locale.ROOT));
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
        long one = Math.round(1.0 / chance);
        return one <= 1 ? "prawie zawsze" : "1 na " + Text.number(one);
    }

    /**
     * Closes a shop. The shops open from the villagers and the hotbar, so there is no way back
     * into the old all-in-one menu from them.
     */
    static ItemStack close() {
        return icon(Material.BARRIER, "<red>Zamknij", List.of());
    }

    /** Back to the window this one was opened from. */
    static ItemStack door(Player player, String name) {
        return BookGlyphs.door(player.getServer(), icon(Material.OAK_DOOR, name, List.of()));
    }

    /** A click on a floating crate on the square. */
    void crateStand(Player player, CrateStands.Stand stand) {
        game.hunter(player).ifPresent(hunter -> shop.standClick(player, hunter, stand));
    }

    /** The emerald: the network's mcoin shop if the cosmetics plugin runs, else the crates. */
    void mcoinShop(Player player, Hunter hunter) {
        if (player.getServer().getPluginManager().isPluginEnabled("MchostingKosmetyki")) {
            player.performCommand("kosmetyki");
        } else {
            shop.crates(player, hunter, Optional.empty());
        }
    }

    /** The classes, from the seller in the hood: his window has no door, only a way out. */
    void classes(Player player, Hunter hunter) {
        shop.classes(player, hunter, Optional.empty());
    }

    void main(Player player, Hunter hunter) {
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(player.getServer(), WindowGlyphs.Window.GLOWNE, "<dark_green>Łowcy Okazów"));
        // The shop sells what comes after the best weapon, even while an older one is in the hand.
        Weapon weapon = hunter.bestWeapon();
        List<String> weaponLines = new ArrayList<>();
        weaponLines.add("<gray>Masz: " + weapon.fancyName());
        if (hunter.weapon() != weapon) {
            weaponLines.add("<gray>W ręce: " + hunter.weapon().fancyName());
        }
        weaponLines.add(next(weapon.next().map(hunter::price)));
        weaponLines.add("");
        weaponLines.add("<yellow>Kliknij, aby otworzyć");
        menu.set(
                20,
                glint(icon(WeaponLook.material(weapon), "<gold>Sklep z bronią", weaponLines)),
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
            if (buySlots(clicked, hunter)) {
                clicked.closeInventory();
            } else {
                main(clicked, hunter);
            }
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
                        "<light_purple>Skrzynki i dodatki",
                        List.of(
                                "<gray>Mnożniki i worki monet.",
                                "<gray>Klucze: <white>" + keys,
                                "<gray>Klucze kupisz za mcoiny.",
                                "",
                                "<yellow>Kliknij, aby otworzyć"))),
                (clicked, click) -> shop.crates(clicked, hunter, Optional.of(back -> main(back, hunter))));
        menu.set(49, close(), (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    private static ItemStack glint(ItemStack stack) {
        stack.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        return stack;
    }

    private static String next(Optional<java.math.BigInteger> price) {
        return price.map(value -> "<gray>Następna: " + Text.coins(value)).orElse("<green>Masz najlepszą!");
    }

    /** What the hunter pays, after the crossed out price when their class makes it lower. */
    private static String price(java.math.BigInteger full, java.math.BigInteger paid) {
        return full.equals(paid)
                ? Text.coins(paid)
                : "<dark_gray><st>" + Money.format(full) + "</st></dark_gray> " + Text.coins(paid) + " <gray>("
                        + HunterClass.KUPIEC.fancyName() + ")";
    }

    private static ItemStack bestFirstIcon(Hunter hunter) {
        boolean on = hunter.bestFirst();
        return icon(
                on ? Material.LIME_DYE : Material.GRAY_DYE,
                "<yellow>Wstawiaj najlepsze samo: " + (on ? "<green>włączone" : "<gray>wyłączone"),
                List.of(
                        "<gray>Miejsca w zagrodzie same zajmują zwierzęta,",
                        "<gray>które zarabiają najwięcej.",
                        "<gray>Drużyna zostaje przy Tobie.",
                        "",
                        on ? "<yellow>Kliknij, aby wyłączyć" : "<yellow>Kliknij, aby włączyć"));
    }

    private ItemStack upgradeIcon(Hunter hunter) {
        Optional<PenUpgrade> next = PenUpgrade.after(hunter.slots());
        List<String> lore = new ArrayList<>();
        PenStyle current = hunter.penLevel();
        lore.add("<gold>" + current.label());
        lore.add(bar(current.ordinal() + 1, PenUpgrade.ALL.size() + 1));
        lore.add("<gray>Zajęte miejsca: <white>" + hunter.placedCount() + "/" + hunter.slots());
        if (next.isEmpty()) {
            lore.add("<green>Największa zagroda");
            return icon(current.accent, "<gold>Twoja zagroda", lore);
        }
        PenUpgrade step = next.get();
        PenStyle future = PenStyle.forSlots(step.slots());
        lore.add("");
        lore.add("<aqua>➜ " + future.label());
        lore.add("<gray>Miejsca: <white>" + hunter.slots() + " → " + step.slots());
        if (PenUpgrade.upperFloor(step.slots()) && !PenUpgrade.upperFloor(hunter.slots())) {
            lore.add("<light_purple>Odblokujesz piętro ze schodami!");
        }
        lore.add("<gray>Cena: " + Text.coins(step.price()));
        var missing = step.price().subtract(hunter.money());
        lore.add(missing.signum() > 0 ? "<red>Brakuje " + Text.coins(missing) : "<yellow>Kliknij, aby rozbudować");
        return icon(future.accent, "<green>Rozbuduj zagrodę", lore);
    }

    boolean buySlots(Player player, Hunter hunter) {
        switch (hunter.buySlots()) {
            case BOUGHT -> {
                game.bought(player);
                game.celebratePen(player, hunter);
                game.refreshPen(player, hunter);
                player.sendMessage(Text.text("<gold>" + hunter.penLevel().label()
                        + " <dark_gray>· <green>Miejsca w zagrodzie: <white>" + hunter.slots()));
                return true;
            }
            case TOO_POOR -> {
                game.denied(player);
                PenUpgrade.after(hunter.slots())
                        .ifPresent(next -> player.sendActionBar(Text.text(
                                "<red>Brakuje " + Text.coins(next.price().subtract(hunter.money())))));
            }
            case MAXED -> player.sendActionBar(Text.text("<gray>Zagroda jest już największa."));
        }
        return false;
    }

    /** A click on the sign of the player's own pen: the next level, or the looks when there is none. */
    void penSign(Player player, Hunter hunter) {
        if (PenUpgrade.after(hunter.slots()).isPresent()) {
            buySlots(player, hunter);
        } else {
            penLooks(player, hunter, false);
        }
    }

    private static ItemStack penLookIcon(Hunter hunter) {
        return icon(
                Material.PAINTING,
                "<light_purple>Wygląd zagrody",
                List.of(
                        "<gray>Teraz: " + hunter.penLook().fancyName(),
                        "<gray>Wróć do wyglądu z poprzedniego poziomu.",
                        "<gray>Miejsca i zarobek się nie zmienią.",
                        "",
                        "<yellow>Kliknij, aby wybrać"));
    }

    /**
     * The buildings of all levels: those bought before can stand on the base again, free and with
     * the places of the best one.
     *
     * @param fromPen true if the window of the animals was open before, so the door leads back there
     */
    private void penLooks(Player player, Hunter hunter, boolean fromPen) {
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(
                        player.getServer(), WindowGlyphs.Window.WYGLAD_ZAGRODY, "<dark_green>Wygląd zagrody"));
        for (PenStyle look : PenStyle.values()) {
            boolean owned = hunter.owns(look);
            boolean used = look == hunter.penLook();
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Wygląd z poziomu <white>" + look.level());
            if (owned) {
                lore.add("<gray>Miejsca: <white>" + hunter.slots() + " <dark_gray>(z Twojego najlepszego poziomu)");
            }
            lore.add("");
            lore.add(
                    used
                            ? "<green>✔ Tak wygląda Twoja zagroda"
                            : owned ? "<yellow>Kliknij, aby przebudować" : "<red>Najpierw rozbuduj zagrodę");
            ItemStack icon = icon(owned ? look.accent : Material.GRAY_DYE, "<b>" + look.fancyName(), lore);
            icon.setAmount(look.level());
            // Two rows of five in the middle of the window.
            int slot = 20 + look.ordinal() / 5 * 9 + look.ordinal() % 5;
            menu.set(slot, used ? glint(icon) : icon, (clicked, click) -> {
                if (look == hunter.penLook()) {
                    return;
                }
                if (!hunter.owns(look)) {
                    game.denied(clicked);
                    clicked.sendActionBar(Text.text("<red>Ten wygląd odblokujesz, gdy rozbudujesz zagrodę."));
                } else if (game.changePenLook(clicked, hunter, look)) {
                    game.bought(clicked);
                    clicked.closeInventory();
                    clicked.sendMessage(Text.text("<gray>Nowy wygląd zagrody: " + look.fancyName()
                            + "<gray>. Miejsca zostają: <white>" + hunter.slots()));
                } else {
                    game.denied(clicked);
                    clicked.sendActionBar(Text.text("<gray>Poczekaj, zagroda jeszcze się zmienia."));
                }
            });
        }
        if (fromPen) {
            menu.set(49, door(player, "<yellow>Wróć do zwierząt"), (clicked, click) -> pen(clicked, hunter));
        } else {
            menu.set(49, close(), (clicked, click) -> clicked.closeInventory());
        }
        menu.open(player);
    }

    void buyTarget(Player player, Hunter hunter) {
        switch (hunter.buyNextTarget()) {
            case BOUGHT -> {
                game.bought(player);
                player.sendMessage(Text.text("<green>Nowa tarcza: <aqua>"
                        + hunter.target().displayName() + "</aqua>! Każde trafienie daje <aqua>+"
                        + Text.number(hunter.target().rangePerHit()) + "</aqua> zasięgu."));
                game.refreshBoard(player, hunter);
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
        lore.add(WeaponLook.grade(weapon, weapon.kind() != Weapon.Kind.BOW) + " " + weapon.noun());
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
        lore.add("<gray>Żywioł: <white>"
                + ExtraLook.of(ExtraStyle.ZYWIOL, weapon).displayName());
        Map<Charm, Integer> charms = Charm.of(weapon);
        if (!charms.isEmpty()) {
            lore.add("");
            charms.forEach((charm, level) -> lore.add("<light_purple>✦ " + charm.displayName() + " "
                    + WeaponLook.roman(level) + " <dark_gray>(" + charm.describe(level) + ")"));
        }
        return lore;
    }

    void weapons(Player player, Hunter hunter) {
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(player.getServer(), WindowGlyphs.Window.BRONIE, "<dark_green>Sklep z bronią"));
        Weapon owned = hunter.bestWeapon();
        Weapon used = hunter.weapon();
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
            if (weapon == used) {
                lore.add("<green>✔ Używasz jej");
            } else if (hunter.owns(weapon)) {
                lore.add(weapon == owned ? "<green>Twoja najlepsza broń" : "<dark_green>Kupiona");
                lore.add("<yellow>Kliknij, aby jej używać");
            } else if (isNext) {
                lore.add("<gray>Cena: " + price(weapon.price(), hunter.price(weapon)));
                lore.add(
                        hunter.money().compareTo(hunter.price(weapon)) >= 0
                                ? "<yellow>Kliknij, aby kupić"
                                : "<red>Za mało monet");
            } else {
                lore.add("<gray>Cena: " + price(weapon.price(), hunter.price(weapon)));
                lore.add("<red>Najpierw kup poprzednią");
            }
            ItemStack icon = icon(WeaponLook.material(weapon), "<b>" + weapon.fancyName(), lore);
            WeaponLook.applyModel(icon, weapon, Outfit.PLAIN, player.getServer());
            if (!Charm.of(weapon).isEmpty()) {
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
                                    Text.text(WeaponLook.grade(hunter.weapon(), true) + " <gray>broń kupiona!")));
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
                } else if (weapon != hunter.weapon() && hunter.useWeapon(weapon)) {
                    // Back to a weapon bought before: free, with that weapon's own numbers.
                    game.giveWeapon(clicked, weapon);
                    clicked.sendActionBar(Text.text("<green>Używasz teraz: <white>" + weapon.displayName()));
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
        // Five upgrades in row 3: spyglass, luck, string and the two multipliers.
        int slot = 27;
        for (Upgrade upgrade : Upgrade.values()) {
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
                case MONETY, ZASIEG -> {
                    lore.add("<gray>Teraz: <white>+" + level * Upgrade.MULTIPLIER_PERCENT + "%");
                    lore.add("<dark_gray>Odrodzenie zeruje ten mnożnik.");
                }
            }
            lore.add("");
            if (level >= upgrade.maxLevel()) {
                lore.add("<green>Najwyższy poziom!");
            } else {
                var price = hunter.price(upgrade, level + 1);
                lore.add("<gray>Następny poziom: " + price(upgrade.price(level + 1), price));
                lore.add(hunter.money().compareTo(price) >= 0 ? "<yellow>Kliknij, aby kupić" : "<red>Za mało monet");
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
     * The banker: the rebirth shop, lasting bonuses for rebirth points. Nothing there is sold for
     * mcoins (Fiq, 13.12.2026).
     */
    void bank(Player player, Hunter hunter) {
        Menu menu =
                new Menu(6, WindowGlyphs.title(player.getServer(), WindowGlyphs.Window.BANKIER, "<gold><b>Bankier"));
        menu.set(
                13,
                icon(
                        Material.TOTEM_OF_UNDYING,
                        "<light_purple><b>Sklep odrodzeń",
                        List.of(
                                "<gray>Punkty odrodzenia: <light_purple>" + hunter.rebirthPoints(),
                                "<gray>Dostajesz je za każde odrodzenie:",
                                "<gray>od krainy 6: <white>1</white>, od krainy 11: <white>2</white>, z ostatniej:"
                                        + " <white>3</white>.",
                                "<gray>Kupione bonusy zostają na zawsze.")));
        int[] perkSlots = {27, 29, 31, 33, 35, 40};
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
                lore.add("<gray>Koszt: <light_purple>" + perk.cost(level + 1) + " pkt odrodzenia");
                lore.add(
                        hunter.rebirthPoints() >= perk.cost(level + 1)
                                ? "<yellow>Kliknij, aby kupić"
                                : "<red>Za mało punktów");
            }
            Material material = switch (perk) {
                case MONETY -> Material.GOLD_NUGGET;
                case ZASIEG -> Material.TARGET;
                case SZCZESCIE -> Material.RABBIT_FOOT;
                case KOMPAN -> Material.LEAD;
                case ZLOBEK -> Material.HAY_BLOCK;
                case KOMPAS -> Material.COMPASS;
            };
            ItemStack stack = icon(material, "<light_purple>" + perk.displayName(), lore);
            menu.set(perkSlots[i], level > 0 ? glint(stack) : stack, (clicked, click) -> {
                switch (hunter.buyPerk(perk)) {
                    case BOUGHT -> {
                        game.bought(clicked);
                        game.giveTeleportCompass(clicked, hunter);
                    }
                    case TOO_POOR -> game.denied(clicked);
                    case MAXED -> {}
                }
                bank(clicked, hunter);
            });
        }

        menu.set(49, close(), (clicked, click) -> clicked.closeInventory());
        menu.open(player);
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
                                ? (hunter.money().compareTo(target.price()) >= 0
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
        var price = Travel.jumpPrice(hunter.incomePerSecond());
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
            BookGlyphs.island(player.getServer(), icon, zone, unlocked, false);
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

    /** The teleport compass of the rebirth shop: the shopkeepers, the own base, the leaderboards, the crates. */
    void teleports(Player player) {
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(
                        player.getServer(), WindowGlyphs.Window.KOMPAS, "<dark_aqua><b>Kompas teleportacji"));
        // The five shopkeepers in one row, the other places in the middle under them.
        int[] slots = {18, 20, 22, 24, 26, 38, 40, 42};
        Teleports.Spot[] spots = Teleports.Spot.values();
        for (int i = 0; i < spots.length; i++) {
            Teleports.Spot spot = spots[i];
            Material material = switch (spot) {
                case RUSZNIKARZ -> Material.BOW;
                case OPTYK -> Material.SPYGLASS;
                case PLATNERZ -> Material.TARGET;
                case HODOWCA -> Material.HAY_BLOCK;
                case BANKIER -> Material.GOLD_BLOCK;
                case ZAGRODA -> Material.OAK_FENCE_GATE;
                case TOPKI -> Material.GOLDEN_HELMET;
                case SKRZYNIE -> Material.CHEST;
            };
            ItemStack icon = icon(
                    material,
                    "<aqua><b>" + spot.displayName(),
                    List.of("<gray>" + spot.description(), "", "<yellow>Kliknij, aby się przenieść"));
            menu.set(slots[i], icon, (clicked, click) -> {
                clicked.closeInventory();
                game.teleport(clicked, spot);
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
    static String helperLine(Specimen specimen) {
        return "<gray>Jako pomocnik: <light_purple>+" + Helper.percent(specimen.rarity()) + "% "
                + Helper.of(specimen.species()).genitive();
    }

    void toggleTeam(Player player, Hunter hunter, long id) {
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
        lore.add("<yellow>Drużynę wybierasz w ekwipunku:");
        lore.add("<yellow>naciśnij <white>E</white>.");
        return icon(Material.LEAD, "<light_purple>Drużyna pomocników", lore);
    }

    private Menu album(Player player, int page, String fallback) {
        Component title = BookGlyphs.packActive(player.getServer())
                ? Component.text(BookGlyphs.title(page), NamedTextColor.WHITE).font(BookGlyphs.FONT)
                : Text.text("<dark_aqua>" + fallback);
        Menu menu = new Menu(6, title);
        menu.set(53, close(), (clicked, click) -> clicked.closeInventory());
        return menu;
    }

    /** All islands are one click away, including locked pages. */
    void book(Player player, Hunter hunter) {
        Zone[] zones = Zone.values();
        SpecimenBook book = hunter.book();
        Menu menu = album(player, zones.length, "Księga okazów • wybierz krainę");
        for (Zone zone : zones) {
            int i = zone.ordinal();
            boolean open = zone.ordinal() <= hunter.farthestZone().ordinal();
            int total = Species.in(zone).size();
            ItemStack island = icon(
                    zoneIcon(zone),
                    "<yellow>" + (i + 1) + ". <white>" + zone.displayName(),
                    List.of(
                            "<aqua>Odkryte " + book.caughtIn(zone) + "/" + total + "  <gold>Złote " + book.goldIn(zone)
                                    + "/" + total,
                            open
                                    ? "<green>Kraina dostępna"
                                    : "<gray>Wymagany zasięg " + Text.number(zone.requiredRange()),
                            book.pageDone(zone) ? "<green>✔ Premia za stronę" : "<gray>Uzupełnij podstawowe gatunki",
                            "<yellow>Kliknij, aby obejrzeć okazy"));
            BookGlyphs.island(player.getServer(), island, zone, open, false);
            if (book.goldPageDone(zone)) glint(island);
            int slot = 9 * (i / 4) + 1 + 2 * (i % 4);
            menu.set(slot, island, (clicked, click) -> page(clicked, hunter, zone));
            if (BookGlyphs.packActive(player.getServer())) {
                menu.set(slot - 1, new ItemStack(Material.AIR), (clicked, click) -> page(clicked, hunter, zone));
            }
        }
        menu.set(
                45,
                icon(
                        Material.WRITABLE_BOOK,
                        "<aqua>Postęp księgi",
                        List.of(
                                "<white>Strony " + book.pagesDone() + "/" + zones.length,
                                "<gold>Złote strony " + book.goldPagesDone() + "/" + zones.length,
                                "<gray>Monety z księgi <gold>+" + book.pagesDone() * SpecimenBook.PAGE_COINS_PERCENT
                                        + "%",
                                "<gray>Szczęście z księgi <yellow>+"
                                        + book.goldPagesDone() * SpecimenBook.GOLD_PAGE_LUCK_PERCENT + "%",
                                "<gray>Legendy safari są dodatkowe.")));
        Zone current = hunter.farthestZone();
        menu.set(
                49,
                icon(
                        Material.COMPASS,
                        "<green>" + current.displayName(),
                        List.of("<gray>Otwórz ostatnią dostępną krainę")),
                (clicked, click) -> page(clicked, hunter, current));
        menu.open(player);
    }

    private void page(Player player, Hunter hunter, Zone selected) {
        SpecimenBook book = hunter.book();
        Zone[] zones = Zone.values();
        int index = selected.ordinal();
        Menu menu = album(player, index, (index + 1) + "/" + zones.length + " • " + selected.displayName());
        boolean pack = BookGlyphs.packActive(player.getServer());
        List<Species> species = Species.in(selected);
        for (int i = 0; i < species.size(); i++) {
            Species animal = species.get(i);
            boolean caught = book.caught(animal);
            boolean gold = book.gold(animal);
            List<String> lore = new ArrayList<>();
            lore.add(
                    gold
                            ? "<gold>★ Złoty lub lepszy"
                            : caught ? "<green>✔ Odkryty <gray>• brakuje złotego" : "<gray>Do odkrycia");
            if (animal.safari()) lore.add("<gold>✦ Legenda safari • okaz dodatkowy");
            lore.add("<gray>Występowanie <white>" + selected.displayName());
            lore.add("<gray>Szansa w stadzie <white>około 1 na " + animal.spawnOdds());
            if (caught)
                lore.add("<gray>Pomocnik <light_purple>" + Helper.of(animal).genitive());
            ItemStack stack = icon(
                    caught ? SpeciesLook.egg(animal) : Material.BLACK_DYE,
                    caught ? "<white><b>" + animal.displayName() : "<gray>Nieznany okaz",
                    lore);
            if (pack) stack.editMeta(meta -> meta.setItemModel(BookGlyphs.figure(animal, !caught)));
            if (gold) glint(stack);
            menu.set(18 + 5 - species.size() + 2 * i, stack);
        }
        for (int step : new int[] {-1, 1}) {
            Zone destination = zones[Math.floorMod(index + step, zones.length)];
            ItemStack arrow = icon(
                    Material.ARROW, (step < 0 ? "<yellow>← " : "<yellow>→ ") + destination.displayName(), List.of());
            BookGlyphs.collectionIcon(player.getServer(), arrow, step < 0 ? "wstecz" : "dalej");
            menu.set(step < 0 ? 45 : 51, arrow, (clicked, click) -> page(clicked, hunter, destination));
        }
        menu.set(47, door(player, "<aqua>Wróć do wszystkich krain"), (clicked, click) -> book(clicked, hunter));
        menu.set(
                49,
                icon(
                        Material.WRITABLE_BOOK,
                        "<white>" + selected.displayName(),
                        List.of(
                                "<aqua>Odkryte " + book.caughtIn(selected) + "/" + species.size(),
                                "<gold>Złote " + book.goldIn(selected) + "/" + species.size(),
                                (book.pageDone(selected) ? "<green>✔ " : "<gray>○ ") + "Podstawowe gatunki +"
                                        + SpecimenBook.PAGE_COINS_PERCENT + "% monet",
                                (book.goldPageDone(selected) ? "<gold>✔ " : "<gray>○ ") + "Złote gatunki +"
                                        + SpecimenBook.GOLD_PAGE_LUCK_PERCENT + "% szczęścia",
                                "<gray>Legendy safari są opcjonalne.")));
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
        lore.add("<red>Tracisz: wszystkie zwierzęta, monety, zasięg,");
        lore.add("<red>broń, tarczę, ulepszenia i miejsca w zagrodzie.");
        lore.add("<green>Zostają: księga, klucze, ślady, klasa.");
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
            BookGlyphs.island(player.getServer(), stack, zone, open, milestone);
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
                                    "<gray>Wszystkie zwierzęta (też drużynę), monety,",
                                    "<gray>zasięg, broń, tarczę, ulepszenia",
                                    "<gray>i miejsca w zagrodzie. Grasz od nowa.",
                                    "<green>Zostają: <gray>księga, klucze, ślady, klasa,",
                                    "<gray>sklep odrodzeń i rzeczy za mcoiny.")));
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
        int next = hunter.rebirths() + 1;
        menu.set(
                20,
                icon(
                        Material.BARRIER,
                        "<red><b>Co stracisz",
                        List.of(
                                "<gray>• <white>" + hunter.animals().size() + "</white> zwierząt (też drużynę)",
                                "<gray>• monety: " + Text.coins(hunter.money()),
                                "<gray>• zasięg: <white>" + Text.number(hunter.range()),
                                "<gray>• bronie, najlepsza: <white>"
                                        + hunter.bestWeapon().displayName(),
                                "<gray>• tarczę: <white>" + hunter.target().displayName(),
                                "<gray>• ulepszenia za monety",
                                "<gray>• miejsca w zagrodzie: <white>" + hunter.slots() + " → " + PenUpgrade.BASE_SLOTS,
                                "",
                                "<red>Zaczynasz grę od nowa.")));
        menu.set(22, rebirthIcon(hunter));
        menu.set(
                24,
                icon(
                        Material.NETHER_STAR,
                        "<green><b>Co dostaniesz",
                        List.of(
                                "<gray>• tytuł " + Text.paint(Rebirth.color(next), Rebirth.title(next)),
                                "<gray>• <gold>+" + next * Rebirth.COINS_PERCENT + "% monet <gray>na zawsze",
                                "<gray>• <yellow>+" + next * Rebirth.LUCK_PERCENT + "% szczęścia <gray>na zawsze",
                                "<gray>• <aqua>+" + next * Rebirth.RANGE_PERCENT + "% zasięgu <gray>na zawsze",
                                "<gray>• <light_purple>+" + Rebirth.points(hunter.range())
                                        + " pkt odrodzenia <gray>(Bankier)",
                                "<gray>• drużyna do <white>"
                                        + (Rebirth.teamSize(next)
                                                - Rebirth.teamSize(hunter.rebirths())
                                                + hunter.teamSize())
                                        + "</white> pomocników",
                                "",
                                "<green>Zostają: <gray>księga, klucze, ślady, klasa,",
                                "<gray>sklep odrodzeń i rzeczy za mcoiny.")));
        menu.set(
                38,
                icon(Material.LIME_CONCRETE, "<green><b>Tak, odradzam się", List.of("<gray>Nie da się tego cofnąć.")),
                (clicked, click) -> {
                    clicked.closeInventory();
                    game.rebirth(clicked);
                });
        menu.set(
                42,
                icon(Material.RED_CONCRETE, "<red>Nie, wracam", List.of()),
                (clicked, click) -> rebirthMenu(clicked, hunter));
        menu.open(player);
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
            ItemStack icon = animalIcon(player.getServer(), specimen, lore);
            if (animal.placed() || helper) {
                icon.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
            }
            long id = animal.id();
            menu.set(i, icon, (clicked, click) -> {
                if (click == ClickType.RIGHT) {
                    toggleTeam(clicked, hunter, id);
                } else if (click == ClickType.SHIFT_RIGHT) {
                    var coins = hunter.sell(id);
                    if (coins.signum() >= 0) {
                        game.bought(clicked);
                        clicked.sendMessage(Text.text("<gray>Sprzedano za " + Text.coins(coins) + "<gray>."));
                    }
                } else {
                    boolean best = hunter.bestFirst();
                    Hunter.Toggle result = hunter.toggle(id);
                    if (best && !hunter.bestFirst()) {
                        clicked.sendMessage(Text.text("<gray>Wybierasz zwierzęta ręcznie, więc"
                                + " <white>„Wstawiaj najlepsze samo”</white> jest teraz wyłączone."));
                    }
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
            if (buySlots(clicked, hunter)) {
                clicked.closeInventory();
            } else {
                pen(clicked, hunter);
            }
        });
        menu.set(bottom + 3, bestFirstIcon(hunter), (clicked, click) -> {
            hunter.setBestFirst(!hunter.bestFirst());
            game.bought(clicked);
            game.refreshPen(clicked, hunter);
            pen(clicked, hunter);
        });
        menu.set(bottom + 4, close(), (clicked, click) -> clicked.closeInventory());
        menu.set(bottom + 1, teamIcon(hunter), (clicked, click) -> {
            clicked.closeInventory();
            clicked.sendMessage(Text.text("<light_purple>Drużyna jest w ekwipunku: naciśnij <white>E</white>."
                    + " <gray>Górny rząd to kompani, niżej Twoje zwierzęta."));
        });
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
        var unplacedValue = hunter.animals().stream()
                .filter(animal -> !animal.placed())
                .map(animal -> animal.specimen().sellValue())
                .reduce(java.math.BigInteger.ZERO, java.math.BigInteger::add);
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
                        var coins = hunter.sellUnplaced();
                        game.bought(clicked);
                        clicked.sendMessage(Text.text("<gray>Sprzedano za " + Text.coins(coins) + "<gray>."));
                    }
                    pen(clicked, hunter);
                });
        menu.set(bottom + 7, penLookIcon(hunter), (clicked, click) -> penLooks(clicked, hunter, true));
        menu.set(bottom + 8, icon(Material.PAPER, "<yellow>Jak to działa?", howItWorks()));
        menu.open(player);
    }

    private static List<String> howItWorks() {
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Tylko zwierzęta w zagrodzie zarabiają.");
        lore.add("<gray>Dalszy strzał = większa szansa na rzadkie.");
        lore.add("");
        lore.add("<white>Rozmiar mnoży zarobek:");
        List<String> kinds = new ArrayList<>();
        for (Size size : Size.values()) {
            if (size != Size.ZWYKLY) kinds.add(times(size.adjective(true), "#ffffff", size.multiplier()));
        }
        lore.addAll(threeInALine(kinds));
        lore.add("");
        lore.add("<white>Umaszczenie też:");
        kinds.clear();
        for (Finish finish : Finish.values()) {
            if (finish != Finish.ZWYKLY) kinds.add(times(finish.adjective(true), finish.color(), finish.multiplier()));
        }
        lore.addAll(threeInALine(kinds));
        return lore;
    }

    private static String times(String feminine, String color, long multiplier) {
        return Text.paint(color, Text.plural(feminine)) + " ×" + Text.number(multiplier);
    }

    private static List<String> threeInALine(List<String> parts) {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < parts.size(); i += 3) {
            lines.add("<gray>" + String.join(", ", parts.subList(i, Math.min(parts.size(), i + 3))));
        }
        return lines;
    }
}
