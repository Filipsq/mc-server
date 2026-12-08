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

/** The ball shop in the lobby: trails and spike bursts for mcoins; a click buys, wears or takes off. */
final class SmeczShop {

    private static final Sound BUY = Sound.sound(Key.key("entity.player.levelup"), Sound.Source.MASTER, 0.8f, 1.4f);
    private static final Sound NO = Sound.sound(Key.key("block.note_block.bass"), Sound.Source.MASTER, 1f, 0.6f);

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

    void open(Player player) {
        ProfileService profiles = profiles();
        Optional<PlayerProfile> profile = profiles == null ? Optional.empty() : profiles.profile(player.getUniqueId());
        if (profile.isEmpty()) {
            player.sendMessage(Text.text("<red>Sklep jest teraz niedostępny."));
            return;
        }
        Menu menu = new Menu(4, Text.text("<dark_gray>Smecz! • dodatki piłki"));
        menu.set(
                4,
                icon(
                        Material.EMERALD,
                        "<green><b>Twoje mcoiny: " + profile.get().mcoins(),
                        List.of(
                                "<gray>Same efekty wyglądu, bez przewagi.",
                                "<gray>Kliknij efekt: kup, załóż albo zdejmij.")));
        int trail = 9;
        int spike = 18;
        for (BallEffect effect : BallEffect.values()) {
            int slot = effect.kind() == BallEffect.Kind.TRAIL ? trail++ : spike++;
            menu.set(slot, effectIcon(profile.get(), effect), (clicked, click) -> click(clicked, effect));
        }
        menu.set(31, icon(Material.BARRIER, "<red>Zamknij", List.of()), (clicked, click) -> clicked.closeInventory());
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
        open(player);
    }

    private static ItemStack effectIcon(PlayerProfile profile, BallEffect effect) {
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
            default -> "";
        };
        if (!show.isEmpty()) {
            lore.add("<white>Gdy piłka spadnie i zdobędziesz punkt:");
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
        return icon(material(effect), (wearing ? "<green>" : "<gold>") + "<b>" + effect.displayName(), lore);
    }

    private static Material material(BallEffect effect) {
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
