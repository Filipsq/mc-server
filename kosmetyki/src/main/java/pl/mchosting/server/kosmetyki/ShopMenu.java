package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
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
    private static final int MCOIN_SLOT = 8;
    private static final int CLOSE_SLOT = 53;
    private static final long CONFIRM_MILLIS = 5_000;
    private static final Key SHOP_FONT = Key.key(Pack.NAMESPACE, "sklep");

    private static final Sound CLICK = sound("ui.button.click", 1.0f);
    private static final Sound BUY = sound("entity.player.levelup", 1.2f);
    private static final Sound DENY = sound("entity.villager.no", 1.0f);

    /** A section of the main menu: one of ours or one from a game mode. */
    private record Entry(String key, String title, List<String> description, Material icon, Consumer<Player> open) {}

    private record Pending(Cosmetic cosmetic, long untilMillis) {}

    private final Server server;
    private final ProfileService profiles;
    private final Map<UUID, Pending> pending = new HashMap<>();

    ShopMenu(Server server, ProfileService profiles) {
        this.server = server;
        this.profiles = profiles;
    }

    void open(Player player) {
        List<Entry> entries = entries(player);
        boolean pack = Pack.active(server);
        Component title = pack
                ? Component.text(
                                ShopGlyphs.title(
                                        entries.stream().map(Entry::key).toList()),
                                NamedTextColor.WHITE)
                        .font(SHOP_FONT)
                : Text.text("<dark_purple>Sklep mcoin");
        Menu menu = new Menu(SIZE, title);
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            List<String> lore = new ArrayList<>(entry.description());
            lore.add("");
            lore.add("<yellow>Kliknij, aby otworzyć");
            ItemStack icon = icon(entry.icon(), "<light_purple><b>" + entry.title(), lore);
            if (pack && ShopGlyphs.TILE_KEYS.contains(entry.key())) {
                Pack.withModel(icon, "gui/blank");
            }
            for (int slot : ShopGlyphs.slots(i)) {
                menu.set(slot, icon, (clicked, click) -> {
                    clicked.playSound(CLICK);
                    entry.open().accept(clicked);
                });
            }
        }
        menu.set(MCOIN_SLOT, mcoinIcon(player), (clicked, click) -> buyMcoins(clicked));
        ItemStack close = icon(Material.BARRIER, "<red>Zamknij", List.of());
        menu.set(
                CLOSE_SLOT,
                pack ? Pack.withModel(close, "gui/close") : close,
                (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    private List<Entry> entries(Player player) {
        List<Entry> entries = new ArrayList<>();
        Map<Slot, String> keys = Map.of(
                Slot.AURA, "AURY",
                Slot.PELERYNA, "SKRZYDLA",
                Slot.NAKRYCIE, "NAKRYCIA",
                Slot.PET, "PETY",
                Slot.LATAJACY, "PETY_LATAJACE");
        Map<Slot, Material> icons = Map.of(
                Slot.AURA, Material.BLAZE_POWDER,
                Slot.PELERYNA, Material.RED_BANNER,
                Slot.NAKRYCIE, Material.NETHER_STAR,
                Slot.PET, Material.LEAD,
                Slot.LATAJACY, Material.FEATHER);
        for (Slot slot : Slot.values()) {
            entries.add(new Entry(
                    keys.get(slot),
                    slot.title(),
                    List.of("<gray>" + slot.description(), "<gray>Tylko wygląd, za mcoiny."),
                    icons.get(slot),
                    clicked -> section(clicked, slot)));
        }
        for (ShopSection section : server.getServicesManager().getRegistrations(ShopSection.class).stream()
                .map(registration -> registration.getProvider())
                .toList()) {
            if (entries.size() >= ShopGlyphs.MAX_TILES || !section.available(player.getUniqueId())) {
                continue;
            }
            entries.add(new Entry(
                    section.key(),
                    section.title(),
                    section.description().stream().map(line -> "<gray>" + line).toList(),
                    Material.CHEST,
                    clicked -> section.open(clicked.getUniqueId())));
        }
        return entries;
    }

    /** The cosmetics of one slot: click to buy (twice to confirm), click an owned one to wear it. */
    void section(Player player, Slot slot) {
        Cosmetics cosmetics = cosmetics(player);
        Menu menu = new Menu(3, Text.text("<dark_purple>" + slot.title()));
        List<Cosmetic> all = Cosmetic.in(slot);
        int first = 9 + (9 - all.size()) / 2;
        boolean pack = Pack.active(server);
        Pending waiting = pending.get(player.getUniqueId());
        for (int i = 0; i < all.size() && i < 9; i++) {
            Cosmetic cosmetic = all.get(i);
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
            }
            ItemStack icon = icon(CosmeticLook.icon(cosmetic), cosmetic.fancyName(), lore);
            if (pack && CosmeticLook.hasModel(cosmetic)) {
                Pack.withModel(icon, cosmetic.model());
            }
            if (worn || confirming) {
                icon.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
            }
            menu.set(first + i, icon, (clicked, click) -> choose(clicked, cosmetic));
        }
        menu.set(18, icon(Material.ARROW, "<gray>← Sklep", List.of()), (clicked, click) -> open(clicked));
        menu.set(22, mcoinIcon(player), (clicked, click) -> buyMcoins(clicked));
        menu.set(26, icon(Material.BUCKET, "<gray>Zdejmij", List.of("<gray>Nic w tym miejscu.")), (clicked, click) -> {
            profiles.wearCosmetic(clicked.getUniqueId(), slot.id(), Optional.empty());
            clicked.playSound(CLICK);
            section(clicked, slot);
        });
        menu.open(player);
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

    void forget(UUID playerId) {
        pending.remove(playerId);
    }

    private Cosmetics cosmetics(Player player) {
        return profiles.profile(player.getUniqueId())
                .map(PlayerProfile::cosmetics)
                .orElse(Cosmetics.NONE);
    }

    private ItemStack mcoinIcon(Player player) {
        long mcoins = profiles.profile(player.getUniqueId())
                .map(PlayerProfile::mcoins)
                .orElse(0L);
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
