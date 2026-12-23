package pl.mchosting.server.smecz;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.api.CosmeticPurchase;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ProfileService;

/**
 * The shop in the lobby: everything around the ball (trails, point effects, entry, victory and exit
 * shows) for mcoins; a click buys, wears or takes off. The outfits (gloves and the personal jersey) are
 * sold in the general mcoin shop ({@link #outfits}, a section of {@code /kosmetyki}). With the resource
 * pack the window has a volleyball header and every item its picture.
 */
final class SmeczShop {

    private static final Sound BUY = Sound.sound(Key.key("entity.player.levelup"), Sound.Source.MASTER, 0.8f, 1.4f);
    private static final Sound NO = Sound.sound(Key.key("block.note_block.bass"), Sound.Source.MASTER, 1f, 0.6f);

    static final String PLAIN_GLOVES = "smecz/rekawice/zwykle";

    private final Server server;

    SmeczShop(Server server) {
        this.server = server;
    }

    private ProfileService profiles() {
        return server.getServicesManager().load(ProfileService.class);
    }

    /** The effect a player wears in a slot, if any. */
    Optional<BallEffect> worn(UUID playerId, BallEffect.Kind kind) {
        ProfileService profiles = profiles();
        if (profiles == null) {
            return Optional.empty();
        }
        return profiles.profile(playerId)
                .flatMap(profile -> profile.cosmetics().worn(kind.slot()))
                .flatMap(BallEffect::byId);
    }

    /** The gloves item with the model of the gloves the player wears (plain ones without any). */
    ItemStack gloves(UUID playerId) {
        String model = worn(playerId, BallEffect.Kind.GLOVES)
                .map(BallEffect::auraModel)
                .orElse(PLAIN_GLOVES);
        return ShopWindow.withModel(server, SmeczItems.gloves(), model);
    }

    /** Puts a pair of gloves only in the off hand. */
    void giveGloves(Player player) {
        ItemStack gloves = gloves(player.getUniqueId());
        player.getInventory().setItemInOffHand(gloves);
    }

    void open(Player player) {
        ProfileService profiles = profiles();
        Optional<PlayerProfile> profile = profiles == null ? Optional.empty() : profiles.profile(player.getUniqueId());
        if (profile.isEmpty()) {
            player.sendMessage(Text.text("<red>Sklep jest teraz niedostępny."));
            return;
        }
        Menu menu = new Menu(6, ShopWindow.title(server, "<dark_gray>Smecz! • sklep"));
        // Row 1: trails, row 2: point effects; the first slot names the row.
        menu.set(9, section(Material.FEATHER, "kat_slady", "<gold><b>Ślady piłki", "Lecą za piłką, którą uderzysz."));
        menu.set(18, section(Material.NETHER_STAR, "kat_punkt", "<red><b>Efekty punktu", "Gdy zdobędziesz punkt."));
        int[] next = {10, 19};
        for (BallEffect effect : BallEffect.values()) {
            if (effect.kind() == BallEffect.Kind.GLOVES) {
                continue;
            }
            int row = effect.kind().ordinal();
            menu.set(next[row]++, effectIcon(profile.get(), effect), (clicked, click) -> click(clicked, effect));
        }
        menu.set(
                45,
                icon(
                        Material.EMERALD,
                        "<green><b>Twoje mcoiny: " + profile.get().mcoins(),
                        List.of(
                                "<gray>Same efekty wyglądu, bez przewagi.",
                                "<gray>Kliknij rzecz: kup, załóż albo zdejmij.")));
        menu.set(
                38,
                icon(
                        Material.ENDER_PEARL,
                        "<aqua>Animacje wejścia",
                        List.of("<gray>10 pokazów • PPM na animacji wyświetla podgląd")),
                (p, c) -> shows(p, CourtShow.Stage.ENTRY));
        menu.set(
                40,
                icon(
                        Material.LEATHER_CHESTPLATE,
                        "<gold>Koszulki i rękawice",
                        List.of(
                                "<gray>Są teraz w ogólnym sklepie mcoin:",
                                "<gray>Sklepy gier • Smecz! koszulki i rękawice.",
                                "<gray>Twoje zakupy zostały na koncie.",
                                "",
                                "<yellow>Kliknij, aby otworzyć")),
                (p, c) -> outfits(p));
        menu.set(
                42,
                icon(
                        Material.GOLDEN_HELMET,
                        "<yellow>Animacje zwycięstwa",
                        List.of("<gray>10 pokazów na koniec meczu")),
                (p, c) -> shows(p, CourtShow.Stage.VICTORY));
        menu.set(
                44,
                icon(
                        Material.ENDER_EYE,
                        "<light_purple>Animacje wyjścia",
                        List.of("<gray>10 pokazów, gdy schodzisz z boiska")),
                (p, c) -> shows(p, CourtShow.Stage.EXIT));
        menu.set(53, icon(Material.BARRIER, "<red>Zamknij", List.of()), (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    private record Preview(CourtShow show, int tick) {}

    private final java.util.Map<UUID, Preview> previews = new java.util.HashMap<>();

    void tick(SmeczGame game) {
        previews.entrySet().removeIf(entry -> {
            Player player = server.getPlayer(entry.getKey());
            if (player == null || !game.inLobby(entry.getKey())) return true;
            Preview preview = entry.getValue();
            Location at = player.getLocation();
            var direction = at.getDirection().setY(0);
            if (direction.lengthSquared() > 0.001) at.add(direction.normalize().multiply(4));
            preview.show().frame(at, List.of(player), preview.tick());
            entry.setValue(new Preview(preview.show(), preview.tick() + 1));
            return preview.tick() + 1 >= preview.show().duration();
        });
    }

    private Optional<PlayerProfile> account(Player player) {
        ProfileService service = profiles();
        return service == null ? Optional.empty() : service.profile(player.getUniqueId());
    }

    Optional<CourtShow> show(Player player, CourtShow.Stage stage) {
        return account(player)
                .flatMap(p -> p.cosmetics().worn(CourtShow.slot(stage)))
                .flatMap(id -> java.util.Arrays.stream(CourtShow.values())
                        .filter(show -> show.id().equals(id))
                        .findFirst());
    }

    Optional<ItemStack> shirt(Player player) {
        return account(player)
                .flatMap(p -> p.cosmetics().worn(Jersey.SLOT))
                .filter(Jersey.ID::equals)
                .map(id -> Jersey.read(player).item(ShopWindow.packActive(server)));
    }

    /**
     * The outfits for matches, sold in the general mcoin shop: gloves (in the off hand during a match)
     * and the personal jersey. Their ids and slots are the old ones, so what players bought stays theirs.
     */
    void outfits(Player player) {
        Optional<PlayerProfile> profile = account(player);
        if (profile.isEmpty()) {
            player.sendMessage(Text.text("<red>Sklep jest teraz niedostępny."));
            return;
        }
        Menu menu = new Menu(6, Text.text("<dark_gray>Smecz! • koszulki i rękawice"));
        menu.set(
                18, section(Material.LEATHER, "kat_rekawice", "<light_purple><b>Rękawice", "W Twoich rękach w meczu."));
        int next = 19;
        for (BallEffect effect : BallEffect.values()) {
            if (effect.kind() == BallEffect.Kind.GLOVES) {
                menu.set(next++, effectIcon(profile.get(), effect), (clicked, click) -> click(clicked, effect));
            }
        }
        menu.set(
                31,
                icon(
                        Material.LEATHER_CHESTPLATE,
                        "<gold>Personalizowana koszulka",
                        List.of("<gray>12 kolorów • numery 00–99", "", "<yellow>Kliknij, aby zaprojektować")),
                (p, c) -> wardrobe(p, Jersey.read(p)));
        menu.set(
                49,
                icon(
                        Material.EMERALD,
                        "<green><b>Twoje mcoiny: " + profile.get().mcoins(),
                        List.of()));
        menu.set(45, door("<yellow>Wróć do sklepu mcoin"), (p, c) -> p.performCommand("kosmetyki"));
        menu.set(53, icon(Material.BARRIER, "<red>Zamknij", List.of()), (p, c) -> p.closeInventory());
        menu.open(player);
    }

    private ItemStack door(String name) {
        return ShopWindow.door(server, icon(Material.OAK_DOOR, name, List.of()));
    }

    private void back(Menu menu) {
        menu.set(45, door("<yellow>Wróć do sklepu"), (p, c) -> open(p));
        menu.set(53, icon(Material.BARRIER, "<red>Zamknij", List.of()), (p, c) -> p.closeInventory());
    }

    private void shows(Player player, CourtShow.Stage stage) {
        var profile = account(player);
        if (profile.isEmpty()) return;
        String slot = CourtShow.slot(stage);
        Menu menu = new Menu(6, Text.text("<dark_gray>" + stage.title));
        int i = 0;
        for (CourtShow show : CourtShow.values()) {
            if (show.stage != stage) continue;
            boolean owned = profile.get().cosmetics().owns(show.id());
            boolean active = profile.get()
                    .cosmetics()
                    .worn(slot)
                    .filter(show.id()::equals)
                    .isPresent();
            int pos = 11 + i % 5 + 18 * (i / 5);
            i++;
            menu.set(
                    pos,
                    icon(
                            show.icon,
                            (active ? "<green>✔ " : "<gold>") + show.name,
                            List.of(
                                    owned ? "<green>Posiadasz" : "<yellow>" + show.price + " Mcoinów",
                                    "<aqua>PPM • prywatny podgląd",
                                    active
                                            ? "<white>LPM • wyłącz"
                                            : owned ? "<white>LPM • włącz" : "<white>LPM • przejdź do zakupu")),
                    (p, c) -> {
                        if (c.isRightClick()) {
                            p.closeInventory();
                            previews.put(p.getUniqueId(), new Preview(show, 0));
                        } else if (c.isLeftClick()) {
                            if (owned) {
                                var service = profiles();
                                if (service == null) return;
                                service.wearCosmetic(
                                        p.getUniqueId(), slot, active ? Optional.empty() : Optional.of(show.id()));
                                shows(p, stage);
                            } else
                                confirm(
                                        p,
                                        show.icon,
                                        show.name,
                                        show.price,
                                        show.id(),
                                        slot,
                                        () -> {},
                                        () -> shows(p, stage));
                        }
                    });
        }
        back(menu);
        menu.set(49, icon(Material.EMERALD, "<green>Saldo • " + profile.get().mcoins() + " Mcoinów", List.of()));
        menu.open(player);
    }

    private void confirm(
            Player player,
            Material material,
            String title,
            int price,
            String id,
            String slot,
            Runnable purchased,
            Runnable back) {
        var profile = account(player);
        if (profile.isEmpty()) return;
        Menu menu = new Menu(3, Text.text("<dark_gray>Potwierdź zakup"));
        menu.set(
                13,
                icon(
                        material,
                        "<gold>" + title,
                        List.of(
                                "<white>Cena • " + price + " Mcoinów",
                                "<gray>Saldo • " + profile.get().mcoins())));
        menu.set(15, icon(Material.RED_CONCRETE, "<red>Anuluj", List.of()), (p, c) -> back.run());
        menu.set(11, icon(Material.LIME_CONCRETE, "<green>Kup za " + price + " Mcoinów i załóż", List.of()), (p, c) -> {
            if (!c.isLeftClick()) return;
            ProfileService service = profiles();
            if (service == null || service.profile(p.getUniqueId()).isEmpty()) return;
            CosmeticPurchase result = service.buyCosmetic(p.getUniqueId(), id, price);
            if (result == CosmeticPurchase.TOO_FEW_MCOINS) {
                p.playSound(NO);
                p.sendMessage(Text.text("<red>Za mało Mcoinów."));
                return;
            }
            service.wearCosmetic(p.getUniqueId(), slot, Optional.of(id));
            purchased.run();
            p.playSound(BUY);
            p.sendMessage(Text.text("<green>Założono • " + title));
            back.run();
        });
        menu.open(player);
    }

    private void wardrobe(Player player, Jersey design) {
        var profile = account(player);
        if (profile.isEmpty()) return;
        boolean owned = profile.get().cosmetics().owns(Jersey.ID);
        boolean active = profile.get()
                .cosmetics()
                .worn(Jersey.SLOT)
                .filter(Jersey.ID::equals)
                .isPresent();
        Menu menu = new Menu(6, Text.text("<dark_gray>Koszulka • " + design.label()));
        for (int i = 0; i < Jersey.Shade.values().length; i++) {
            Jersey option = new Jersey(i, design.number());
            menu.set(10 + i % 6 + 9 * (i / 6), option.item(false), (p, c) -> wardrobe(p, option));
        }
        int[] steps = {-10, -1, 1, 10};
        int[] slots = {29, 30, 32, 33};
        for (int i = 0; i < steps.length; i++) {
            int step = steps[i];
            menu.set(
                    slots[i],
                    icon(
                            step < 0 ? Material.RED_DYE : Material.LIME_DYE,
                            "<yellow>Numer " + (step > 0 ? "+" : "") + step,
                            List.of("<gray>Wybierz od 00 do 99")),
                    (p, c) -> wardrobe(p, new Jersey(design.color(), design.number() + step)));
        }
        menu.set(31, design.item(false));
        menu.set(
                49,
                icon(
                        Material.EMERALD,
                        owned ? "<green>Zapisz i załóż" : "<gold>Kup za " + Jersey.PRICE + " Mcoinów",
                        List.of(
                                "<white>" + design.label(),
                                "<gray>Jednorazowy zakup • zmiany bez opłat",
                                "<gray>Numer na plecach i z przodu z paczką serwera")),
                (p, c) -> {
                    if (!c.isLeftClick()) return;
                    if (!owned) {
                        confirm(
                                p,
                                Material.LEATHER_CHESTPLATE,
                                design.label(),
                                Jersey.PRICE,
                                Jersey.ID,
                                Jersey.SLOT,
                                () -> design.save(p),
                                () -> wardrobe(p, design));
                        return;
                    }
                    var service = profiles();
                    if (service == null) return;
                    service.wearCosmetic(p.getUniqueId(), Jersey.SLOT, Optional.of(Jersey.ID));
                    design.save(p);
                    wardrobe(p, design);
                });
        if (active)
            menu.set(
                    51,
                    icon(
                            Material.SHEARS,
                            "<red>Zdejmij • " + Jersey.read(player).label(),
                            List.of()),
                    (p, c) -> {
                        var service = profiles();
                        if (service == null) return;
                        service.wearCosmetic(p.getUniqueId(), Jersey.SLOT, Optional.empty());
                        wardrobe(p, design);
                    });
        menu.set(45, door("<yellow>Wróć"), (p, c) -> outfits(p));
        menu.set(53, icon(Material.BARRIER, "<red>Zamknij", List.of()), (p, c) -> p.closeInventory());
        menu.open(player);
    }

    private void click(Player player, BallEffect effect) {
        ProfileService profiles = profiles();
        if (profiles == null) {
            return;
        }
        Optional<PlayerProfile> profile = profiles.profile(player.getUniqueId());
        if (profile.isEmpty()) {
            return;
        }
        String slot = effect.kind().slot();
        if (profile.get().cosmetics().owns(effect.id())) {
            boolean wearing = profile.get()
                    .cosmetics()
                    .worn(slot)
                    .filter(effect.id()::equals)
                    .isPresent();
            profiles.wearCosmetic(player.getUniqueId(), slot, wearing ? Optional.empty() : Optional.of(effect.id()));
            player.sendMessage(Text.text(
                    wearing
                            ? "<gray>Zdjęto: <white>" + effect.displayName()
                            : "<green>Założono: <white>" + effect.displayName()));
        } else {
            CosmeticPurchase result = profiles.buyCosmetic(player.getUniqueId(), effect.id(), effect.price());
            if (result == CosmeticPurchase.TOO_FEW_MCOINS) {
                player.playSound(NO);
                player.sendMessage(Text.text(
                        "<red>Za mało mcoinów. <gray>" + effect.displayName() + " kosztuje " + effect.price() + "."));
                return;
            }
            profiles.wearCosmetic(player.getUniqueId(), slot, Optional.of(effect.id()));
            player.playSound(BUY);
            player.sendMessage(Text.text("<green>Kupiono i założono: <white>" + effect.displayName()));
        }
        if (effect.kind() == BallEffect.Kind.GLOVES
                && SmeczItems.is(player.getInventory().getItemInOffHand(), "gloves")) {
            giveGloves(player);
        }
        if (effect.kind() == BallEffect.Kind.GLOVES) {
            outfits(player);
        } else {
            open(player);
        }
    }

    private ItemStack section(Material material, String picture, String name, String line) {
        return ShopWindow.withModel(server, icon(material, name, List.of("<gray>" + line)), "smecz/sklep/" + picture);
    }

    private ItemStack effectIcon(PlayerProfile profile, BallEffect effect) {
        boolean owned = profile.cosmetics().owns(effect.id());
        boolean wearing = profile.cosmetics()
                .worn(effect.kind().slot())
                .filter(effect.id()::equals)
                .isPresent();
        List<String> lore = new ArrayList<>();
        lore.add("<gray>" + effect.kind().displayName());
        String show = switch (effect) {
            case SPIKE_BLAST -> "Wybuch i fala, która podnosi boisko.";
            case SPIKE_LIGHTNING -> "Ciemne chmury i uderzenie pioruna.";
            case SPIKE_FIREWORK -> "Trzy salwy fajerwerków nad piłką.";
            case SPIKE_CONFETTI -> "Fontanna konfetti wokół piłki.";
            case GLOVES_FIRE -> "Płomyki przy dłoniach, iskry przy odbiciu.";
            case GLOVES_SHADOW -> "Fioletowy cień wokół dłoni.";
            case GLOVES_ICE -> "Śnieżynki i szron przy każdym odbiciu.";
            case GLOVES_STORM -> "Elektryczne iskry skaczą po dłoniach.";
            case GLOVES_FLOWER -> "Płatki kwiatów sypią się z rąk.";
            case GLOVES_SPACE -> "Gwiazdy wciągane do dłoni jak do portalu.";
            case GLOVES_GOLD -> "Złoty blask i błysk przy odbiciu.";
            default -> "";
        };
        if (effect.kind() == BallEffect.Kind.SPIKE) {
            lore.add("<white>Gdy piłka spadnie i zdobędziesz punkt:");
            lore.add("<white>" + show);
        } else if (!show.isEmpty()) {
            lore.add("<white>" + show);
        }
        lore.add("");
        if (wearing) {
            lore.add("<green>Założone <gray>• kliknij, aby zdjąć");
        } else if (owned) {
            lore.add("<yellow>Kupione <gray>• kliknij, aby założyć");
        } else {
            lore.add("<gray>Cena: <green>" + effect.price() + " mcoinów");
            lore.add("<yellow>Kliknij, aby kupić");
        }
        ItemStack item = icon(material(effect), (wearing ? "<green>" : "<gold>") + "<b>" + effect.displayName(), lore);
        return ShopWindow.withModel(server, item, effect.icon());
    }

    static Material material(BallEffect effect) {
        return switch (effect) {
            case TRAIL_FLAME -> Material.BLAZE_POWDER;
            case TRAIL_HEARTS -> Material.PINK_DYE;
            case TRAIL_SPARKS -> Material.GLOWSTONE_DUST;
            case TRAIL_SNOW -> Material.SNOWBALL;
            case TRAIL_NOTES -> Material.NOTE_BLOCK;
            case SPIKE_FIREWORK -> Material.FIREWORK_ROCKET;
            case SPIKE_LIGHTNING -> Material.LIGHTNING_ROD;
            case SPIKE_CONFETTI -> Material.TOTEM_OF_UNDYING;
            case SPIKE_BLAST -> Material.TNT;
            case GLOVES_FIRE -> Material.ORANGE_DYE;
            case GLOVES_SHADOW -> Material.PURPLE_DYE;
            case GLOVES_ICE -> Material.LIGHT_BLUE_DYE;
            case GLOVES_STORM -> Material.YELLOW_DYE;
            case GLOVES_FLOWER -> Material.PINK_DYE;
            case GLOVES_SPACE -> Material.MAGENTA_DYE;
            case GLOVES_GOLD -> Material.GOLD_INGOT;
        };
    }

    private static ItemStack icon(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        item.editMeta(meta -> {
            meta.customName(Text.item(name));
            meta.lore(lore.stream().map(Text::item).toList());
        });
        return item;
    }
}
