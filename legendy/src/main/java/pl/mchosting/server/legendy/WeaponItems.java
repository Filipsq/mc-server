package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.item;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/** Builds the items that show weapons: in the hand, in menus and in the reveal. */
final class WeaponItems {
    private WeaponItems() {}

    /** The bare model of a weapon, for displays. */
    static ItemStack model(WeaponSpec weapon) {
        ItemStack stack = new ItemStack(Material.IRON_SWORD);
        stack.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", weapon.model())));
        return stack;
    }

    /** True for an item that shows one of the weapons. */
    static boolean isWeapon(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return false;
        NamespacedKey model = stack.getItemMeta().getItemModel();
        return model != null && model.getKey().startsWith("legendy/bron/");
    }

    /** The weapon as the player holds it: name in the rarity's colour, the moves and their buttons. */
    static ItemStack held(WeaponSpec weapon, Loadout.Owned state) {
        List<String> lines = new ArrayList<>();
        lines.add(weapon.title() + " • " + weapon.kind().label + " • " + weapon.element().label);
        lines.add(weapon.rarity().styled() + " <gray>• poziom " + state.level() + "/" + WeaponSpec.MAX_LEVEL);
        lines.add("");
        lines.add("<white>LPM <gray>• combo: " + combo(weapon));
        lines.add("<white>Shift+LPM <gray>• " + weapon.heavy().name());
        lines.add("<white>PPM <gray>• " + weapon.skill1().name() + " " + cooldown(weapon.skill1()));
        lines.add("<white>Shift+PPM <gray>• " + weapon.skill2().name() + " " + cooldown(weapon.skill2()));
        lines.add("<white>F <gray>• <light_purple>" + weapon.ultimate().name());
        lines.add("<white>Q <gray>lub 2× A/S/D • unik");
        lines.add("");
        lines.add("Ścieżka • " + (state.path == 0 ? "Siła (+15% obrażeń)" : "Skupienie (−20% odnowień)"));
        ItemStack stack = item(
                Material.IRON_SWORD, "<" + weapon.rarity().tag + ">" + weapon.name(), lines.toArray(String[]::new));
        stack.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", weapon.model())));
        return stack;
    }

    private static String combo(WeaponSpec weapon) {
        return weapon.combo().size() + " ciosy";
    }

    private static String cooldown(Move move) {
        return "(" + move.cooldown() / 20 + " s)";
    }

    /** An effect shape in one colour, for the few effects drawn outside the effect book. */
    static ItemStack shape(String model, int color) {
        ItemStack stack = new ItemStack(Material.LEATHER_HORSE_ARMOR);
        stack.editMeta(LeatherArmorMeta.class, meta -> {
            meta.setColor(Color.fromRGB(color));
            meta.setItemModel(new NamespacedKey("mchosting", "legendy/fx/" + model));
        });
        return stack;
    }
}
