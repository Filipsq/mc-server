package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.item;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.vfx.Quality;

/** The armoury: every weapon of the game, which ones the player owns, and the effect settings. */
final class ArmoryMenu {
    private static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33};
    private static final int QUALITY = 38, VOLUME = 40, HELP = 42;
    private static final int[] VOLUMES = {100, 75, 50, 25, 0};

    private ArmoryMenu() {}

    static void fill(Member m, Inventory inv) {
        List<WeaponSpec> weapons = CombatData.armory().all();
        for (int i = 0; i < Math.min(SLOTS.length, weapons.size()); i++) inv.setItem(SLOTS[i], icon(m, weapons.get(i)));
        Quality quality = VfxStage.quality(m);
        inv.setItem(
                QUALITY,
                item(
                        Material.ENDER_EYE,
                        "<aqua>Jakość efektów • " + quality.label,
                        "Kliknij, aby zmienić: Niska, Średnia, Wysoka, Ultra.",
                        "Niższa jakość to mniej ozdobnych warstw i cząsteczek.",
                        "Obrażenia i zasięg są zawsze takie same."));
        inv.setItem(
                VOLUME,
                item(
                        Material.NOTE_BLOCK,
                        "<aqua>Głośność efektów broni • " + m.loadout.volume + "%",
                        "Kliknij, aby zmienić."));
        inv.setItem(
                HELP,
                item(
                        Material.TARGET,
                        "<yellow>Sterowanie i trening",
                        "LPM • combo   Shift+LPM • mocny atak",
                        "PPM i Shift+PPM • umiejętności (zużywają energię)",
                        "F • ultimate, gdy pasek ma 100%",
                        "Q albo dwa szybkie A / S / D • unik",
                        "Slot 8 • zamiana na drugą broń",
                        "Manekin obok liczy obrażenia przez 10 s."));
    }

    private static ItemStack icon(Member m, WeaponSpec weapon) {
        Loadout.Owned state = m.loadout.state(weapon.id());
        if (state == null)
            return item(
                    Material.GRAY_DYE,
                    "<dark_gray>??? <gray>• " + weapon.kind().label,
                    weapon.rarity().styled(),
                    "Wypada z bossów na końcu lochu.",
                    "Im dalszy loch, tym większa szansa na rzadką broń.");
        boolean held = weapon.id().equals(m.loadout.equipped());
        boolean spare = weapon.id().equals(m.loadout.spare());
        List<String> lines = new ArrayList<>();
        lines.add(weapon.title() + " • " + weapon.kind().label + " • " + weapon.element().label);
        lines.add(weapon.rarity().styled() + " <gray>• poziom " + state.level() + "/" + WeaponSpec.MAX_LEVEL
                + (state.level() < WeaponSpec.MAX_LEVEL
                        ? " (" + state.xp + "/" + Loadout.needed(state.level() + 1) + ")"
                        : ""));
        lines.add("Obrażenia " + weapon.damage() + " • kryt. " + Math.round(weapon.crit() * 100) + "%");
        lines.add("");
        lines.add("<white>Mocny atak <gray>• " + weapon.heavy().name());
        lines.add("<white>PPM <gray>• " + describe(weapon.skill1()));
        lines.add("<white>Shift+PPM <gray>• " + describe(weapon.skill2()));
        lines.add("<white>F <gray>• <light_purple>" + weapon.ultimate().name());
        lines.add("");
        lines.add(held ? "<green>✓ W ręce" : "<yellow>LPM • weź do ręki");
        lines.add(spare ? "<green>✓ Druga broń (slot 8)" : "<yellow>PPM • ustaw jako drugą broń");
        lines.add("<yellow>Shift+klik • ścieżka: " + (state.path == 0 ? "Siła" : "Skupienie"));
        ItemStack stack = item(
                Material.IRON_SWORD,
                (held ? "<green>✓ " : "") + "<" + weapon.rarity().tag + ">" + weapon.name(),
                lines.toArray(String[]::new));
        stack.editMeta(meta -> meta.setItemModel(new org.bukkit.NamespacedKey("mchosting", weapon.model())));
        return stack;
    }

    private static String describe(Move move) {
        return move.name() + " (" + move.cooldown() / 20 + " s, " + move.cost() + " energii)";
    }

    /** Handles a click; returns true when the menu should be drawn again. */
    static boolean click(Member m, Expedition room, int slot, boolean right, boolean shift) {
        if (slot == QUALITY) {
            m.loadout.quality = (m.loadout.quality + 1) % Quality.values().length;
            m.save();
            return true;
        }
        if (slot == VOLUME) {
            int at = 0;
            for (int i = 0; i < VOLUMES.length; i++) if (VOLUMES[i] == m.loadout.volume) at = i;
            m.loadout.volume = VOLUMES[(at + 1) % VOLUMES.length];
            m.save();
            return true;
        }
        List<WeaponSpec> weapons = CombatData.armory().all();
        for (int i = 0; i < Math.min(SLOTS.length, weapons.size()); i++) {
            if (slot != SLOTS[i]) continue;
            WeaponSpec weapon = weapons.get(i);
            Loadout.Owned state = m.loadout.state(weapon.id());
            if (state == null) {
                m.tell("<yellow>Tej broni jeszcze nie masz. Wypada z bossów.");
                return true;
            }
            if (shift) {
                state.path = 1 - state.path;
                if (weapon.id().equals(m.loadout.equipped())) room.fray.equip(m, false);
            } else if (right) {
                m.loadout.spare(weapon.id().equals(m.loadout.spare()) ? null : weapon.id());
                m.equip();
            } else if (m.loadout.equip(weapon.id())) {
                m.practice = 0;
                m.player.getInventory().setHeldItemSlot(0);
                room.fray.equip(m, true);
                m.tell("<green>Wyposażono • " + weapon.name());
            }
            m.save();
            return true;
        }
        return true;
    }
}
