package pl.mchosting.server.smecz;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.api.CosmeticPurchase;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ProfileService;

/**
 * The shop in the lobby: ball trails, point effects and gloves for mcoins; a click buys, wears or
 * takes off. With the resource pack the window has a volleyball header and every item its picture.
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
                .map(BallEffect::handModel)
                .orElse(PLAIN_GLOVES);
        return ShopWindow.withModel(server, SmeczItems.gloves(), model);
    }

    /** Puts a pair of gloves in the first slot and the off hand. */
    void giveGloves(Player player) {
        ItemStack gloves = gloves(player.getUniqueId());
        player.getInventory().setItem(0, gloves);
        player.getInventory().setItemInOffHand(gloves.clone());
    }

    void open(Player player) {
        ProfileService profiles = profiles();
        Optional<PlayerProfile> profile = profiles == null ? Optional.empty() : profiles.profile(player.getUniqueId());
        if (profile.isEmpty()) {
            player.sendMessage(Text.text("<red>Sklep jest teraz niedostępny."));
            return;
        }
        Menu menu = new Menu(6, ShopWindow.title(server, "<dark_gray>Smecz! • sklep"));
        // Row 1: trails, row 2: point effects, row 3: gloves; the first slot names the row.
        menu.set(9, section(Material.FEATHER, "kat_slady", "<gold><b>Ślady piłki", "Lecą za piłką, którą uderzysz."));
        menu.set(18, section(Material.NETHER_STAR, "kat_punkt", "<red><b>Efekty punktu", "Gdy zdobędziesz punkt."));
        menu.set(
                27, section(Material.LEATHER, "kat_rekawice", "<light_purple><b>Rękawice", "W Twoich rękach w meczu."));
        int[] next = {10, 19, 28};
        for (BallEffect effect : BallEffect.values()) {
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
        menu.set(53, icon(Material.BARRIER, "<red>Zamknij", List.of()), (clicked, click) -> clicked.closeInventory());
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
                && SmeczItems.is(player.getInventory().getItem(0), "gloves")) {
            // In the lobby the player holds the gloves: show the new ones right away.
            giveGloves(player);
        }
        open(player);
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
