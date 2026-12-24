package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.item;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.SwingAnimation;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.Perk;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/** Builds the items that show weapons: in the hand, in menus and in the reveal. */
final class WeaponItems {
    /** Ends the name of the model of a weapon that is away from the hand: drawn in the hotbar, but not in the hand. */
    static final String AWAY = "_cios";
    /** What others see the arm do when the weapon comes down. */
    static final SwingAnimation STRIKE = SwingAnimation.swingAnimation()
            .type(SwingAnimation.Animation.WHACK)
            .duration(7)
            .build();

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
        for (Perk perk : Perk.values()) {
            if (perk.slot == null) continue;
            if (!perk.open(state.level())) {
                lines.add(shut(weapon, perk));
                continue;
            }
            Move move = weapon.move(perk.slot, 0);
            String color = perk == Perk.ULTIMATE ? "<light_purple>" : "";
            lines.add("<white>" + perk.key + " <gray>• " + color + move.name()
                    + (move.cooldown() > 0 ? " " + cooldown(move) : ""));
        }
        lines.add("<white>Q <gray>lub 2× A/S/D • unik");
        ItemStack stack = item(
                Material.IRON_SWORD, "<" + weapon.rarity().tag + ">" + weapon.name(), lines.toArray(String[]::new));
        stack.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", weapon.model())));
        if (Hands.swings(weapon)) still(stack);
        return stack;
    }

    /** A move the weapon has not learned yet: the padlock, the move and the level that opens it. */
    private static String shut(WeaponSpec weapon, Perk perk) {
        return LegendStyle.LOCKED + "🔒 " + perk.line(weapon) + " " + LegendStyle.WARNING + "od poziomu " + perk.level;
    }

    /** The name in the colour of its rarity. */
    static String name(WeaponSpec weapon) {
        return "<" + weapon.rarity().tag + ">" + weapon.name();
    }

    /** A weapon the player has, for a window. The caller adds the picture and what a click does. */
    static LegendStyle.Builder owned(Loadout loadout, WeaponSpec weapon) {
        int level = loadout.state(weapon.id()).level(),
                held = loadout.state(loadout.equipped()).level();
        var about = LegendStyle.item(Material.IRON_SWORD)
                .name(name(weapon))
                .line(weapon.title() + " • " + weapon.kind().label + " • " + weapon.element().label)
                .line(weapon.rarity().styled() + LegendStyle.MUTED + " • poziom " + level + " z "
                        + WeaponSpec.MAX_LEVEL)
                .line(LegendStyle.TEXT + "Siła " + LegendStyle.GOLD + weapon.strength(level));
        if (weapon.id().equals(loadout.equipped())) about.line(LegendStyle.SUCCESS + "✓ W ręce");
        // Fair to a weapon that has had no upgrades yet.
        else if (level < held)
            about.line("Na poziomie " + held + " miałaby siłę " + LegendStyle.TEXT + weapon.strength(held)
                    + LegendStyle.MUTED + ".");
        return about.glow(Perk.GLOW.open(level));
    }

    /** A weapon the player has not found yet. */
    static LegendStyle.Builder unknown(WeaponSpec weapon) {
        return LegendStyle.item(Material.GRAY_DYE)
                .name(LegendStyle.MUTED + "??? • " + weapon.kind().label)
                .line(weapon.rarity().styled())
                .line("Wypada z bossów na końcu lochu.")
                .line("Im dalszy loch, tym większa szansa na rzadką broń.");
    }

    /** The weapon itself strikes (see {@link Hands}), so on a click the game must neither wave nor lower the item. */
    private static void still(ItemStack stack) {
        stack.editMeta(meta -> {
            // After an attack an item stays low until it is ready again; this one always is.
            meta.addAttributeModifier(
                    Attribute.ATTACK_SPEED,
                    new AttributeModifier(
                            new NamespacedKey("mchosting", "legendy_zamach"),
                            1000,
                            AttributeModifier.Operation.ADD_NUMBER,
                            EquipmentSlotGroup.MAINHAND));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        });
        stack.setData(
                DataComponentTypes.ATTACK_ANIMATION,
                SwingAnimation.swingAnimation()
                        .type(SwingAnimation.Animation.NONE)
                        .duration(1));
    }

    /** The same weapon while it is away from the hand (see {@link Hands}). */
    static ItemStack away(WeaponSpec weapon, ItemStack held) {
        ItemStack stack = held.clone();
        stack.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", weapon.model() + AWAY)));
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
        return dyed("legendy/fx/" + model, color);
    }

    /** Any model of the pack whose picture takes a colour. */
    static ItemStack dyed(String model, int color) {
        ItemStack stack = new ItemStack(Material.LEATHER_HORSE_ARMOR);
        stack.editMeta(LeatherArmorMeta.class, meta -> {
            meta.setColor(Color.fromRGB(color));
            meta.setItemModel(new NamespacedKey("mchosting", model));
        });
        return stack;
    }
}
