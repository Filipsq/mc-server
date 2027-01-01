package pl.mchosting.server.lowy;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.SwingAnimation;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Server;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

/** How each {@link Weapon} looks and sounds: enchantments, the trail behind its arrows, its shot. */
final class WeaponLook {

    private WeaponLook() {}

    /** The Minecraft enchantments shown on the weapon, one for each {@link Charm}. */
    static Map<Enchantment, Integer> enchantments(Weapon weapon) {
        Map<Enchantment, Integer> map = new LinkedHashMap<>();
        Charm.of(weapon).forEach((charm, level) -> map.put(enchantment(charm), level));
        return map;
    }

    private static Enchantment enchantment(Charm charm) {
        return switch (charm) {
            case MOC -> Enchantment.POWER;
            case ODRZUT -> Enchantment.PUNCH;
            case PLOMIEN -> Enchantment.FLAME;
            case PRZEBICIE -> Enchantment.PIERCING;
            case NIESKONCZONOSC -> Enchantment.INFINITY;
            case PRZESZYCIE -> Enchantment.IMPALING;
            case PRZYWOLANIE_BURZY -> Enchantment.CHANNELING;
            case NIEZNISZCZALNOSC -> Enchantment.UNBREAKING;
            case NAPRAWA -> Enchantment.MENDING;
            case SZYBKIE_LADOWANIE -> Enchantment.QUICK_CHARGE;
            case WIELOSTRZAL -> Enchantment.MULTISHOT;
        };
    }

    static String roman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> Integer.toString(level);
        };
    }

    /**
     * Shop grade of the weapon, as MiniMessage, before a feminine noun ("Rzadka kusza") or a masculine one ("Rzadki
     * łuk").
     */
    static String grade(Weapon weapon, boolean feminineNoun) {
        String hard = feminineNoun ? "a" : "y";
        String soft = feminineNoun ? "a" : "i";
        return switch (weapon) {
            case LUK_MYSLIWEGO, LUK_CISOWY -> "<#aaaaaa>Pospolit" + hard;
            case KUSZA_TRAPERSKA, LUK_ELFI, KUSZA_STRAZNIKA -> "<#55aaff>Rzadk" + soft;
            case LUK_PLOMIENI, KUSZA_BURZY, LUK_MROZU -> "<#c070ff>Epick" + soft;
            case LUK_DUSZ, KUSZA_ENDU -> "<#ffaa00>Legendarn" + hard;
            case LUK_SMOKA -> "<#ff4040>Mityczn" + hard;
            case LUK_GWIAZD, PISTOLET, REWOLWER -> "<rainbow>Bosk" + soft + "</rainbow>";
            case KARABIN, SNAJPERKA -> "<gradient:#ff7af5:#7afcff:#ff7af5>Kosmiczn" + hard + "</gradient>";
            case STRZELBA_BURZY, LUK_FENIKSA, KUSZA_OTCHLANI, DZIALO_GWIEZDNE, TROJZAB_GLEBIN, TROJZAB_SZTORMU ->
                "<gradient:#fff7a8:#ff3d00:#7a5cff>Pradawn" + hard + "</gradient>";
        };
    }

    /**
     * The item a weapon looks like. Minecraft has no gun model without a resource pack, so guns
     * use a hoe, which is held like one.
     */
    static Material material(Weapon weapon) {
        return switch (weapon.kind()) {
            case BOW -> Material.BOW;
            case CROSSBOW -> Material.CROSSBOW;
            case THROWN -> Material.TRIDENT;
            case GUN ->
                switch (weapon) {
                    case PISTOLET -> Material.IRON_HOE;
                    case REWOLWER -> Material.GOLDEN_HOE;
                    case KARABIN -> Material.DIAMOND_HOE;
                    default -> Material.NETHERITE_HOE;
                };
        };
    }

    /**
     * Gives the weapon its own look from the server resource pack ({@code mchosting:lowy/<name>},
     * see {@code resourcepack/}), only when every player must have the pack; without it players
     * would see a missing texture. With {@link ShotExtra#ISKIERKI} the model has the sparks of its look around it
     * while the weapon is in a hand.
     */
    static void applyModel(ItemStack stack, Weapon weapon, Outfit outfit, Server server) {
        if (!CrateShow.available(server)) {
            return;
        }
        stack.editMeta(meta -> {
            meta.setItemModel(model("lowy/", weapon));
            if (outfit.wears(ShotExtra.ISKIERKI)) {
                var data = meta.getCustomModelDataComponent();
                data.setStrings(List.of(ExtraLook.of(outfit.style(), weapon).id()));
                meta.setCustomModelDataComponent(data);
            }
        });
    }

    /**
     * The item the weapon of the shooting range is made of. Not the weapon's own: on a right click the player's game
     * draws a bow, loads a crossbow and raises a trident by itself, over the pose, before the server can say no. A
     * plain item does nothing on a click, and the look comes from the model. Players of the Bedrock edition see none
     * of our models, so they keep the weapon's own item.
     */
    static Material poseMaterial(Weapon weapon, boolean bedrock) {
        return bedrock ? material(weapon) : Material.ARROW;
    }

    /**
     * The weapon in a pose of the shooting range, from the pack ({@code resourcepack/lowy_trening.py}). The weapon
     * shoots by itself there, so a click of the hunter must not move it: the player's game would wave it and lower
     * it, and the pose would be gone for a moment (Fiq 30.12).
     */
    static void applyPose(ItemStack stack, Weapon weapon, TrainingPose pose) {
        stack.editMeta(meta -> {
            meta.setItemModel(model("lowy/cwiczenie/", weapon));
            var data = meta.getCustomModelDataComponent();
            data.setFloats(List.of((float) pose.ordinal()));
            meta.setCustomModelDataComponent(data);
            // After a click in the air an item stays low until it is ready to strike again; this one always is,
            // and the game shows no bar under the crosshair either.
            meta.addAttributeModifier(
                    Attribute.ATTACK_SPEED,
                    new AttributeModifier(
                            new NamespacedKey("mchosting", "lowy_cwiczenie"),
                            1000,
                            AttributeModifier.Operation.ADD_NUMBER,
                            EquipmentSlotGroup.MAINHAND));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        });
        // No wave of the arm on a left click, nor on a right click at a sign. The time must be 0 as well: a
        // crossbow waves whatever the kind, and the others see the body turn.
        var still = SwingAnimation.swingAnimation()
                .type(SwingAnimation.Animation.NONE)
                .duration(0)
                .build();
        stack.setData(DataComponentTypes.ATTACK_ANIMATION, still);
        stack.setData(DataComponentTypes.INTERACT_ANIMATION, still);
    }

    private static NamespacedKey model(String folder, Weapon weapon) {
        return new NamespacedKey("mchosting", folder + weapon.name().toLowerCase(Locale.ROOT));
    }

    /**
     * Ticks between two shots of a gun. Every gun shoots as fast as the Pistol (12 ticks = 0.6 s, also the
     * most training counts), so a dearer weapon is never slower than a cheaper one (Fiq 20.12).
     */
    static int gunCooldown(Weapon weapon) {
        return 12;
    }

    /** Particles left behind the weapon's arrows. */
    static Particle trail(Weapon weapon) {
        return switch (weapon) {
            case LUK_MYSLIWEGO, LUK_CISOWY -> Particle.CRIT;
            case KUSZA_TRAPERSKA -> Particle.ENCHANTED_HIT;
            case LUK_ELFI -> Particle.HAPPY_VILLAGER;
            case KUSZA_STRAZNIKA -> Particle.WAX_OFF;
            case LUK_PLOMIENI -> Particle.FLAME;
            case KUSZA_BURZY -> Particle.ELECTRIC_SPARK;
            case LUK_MROZU -> Particle.SNOWFLAKE;
            case LUK_DUSZ -> Particle.SOUL_FIRE_FLAME;
            case KUSZA_ENDU -> Particle.REVERSE_PORTAL;
            case LUK_SMOKA -> Particle.WITCH;
            case LUK_GWIAZD -> Particle.END_ROD;
            case PISTOLET -> Particle.SMOKE;
            case REWOLWER -> Particle.FIREWORK;
            case KARABIN -> Particle.SCRAPE;
            case SNAJPERKA -> Particle.GLOW;
            case STRZELBA_BURZY -> Particle.ELECTRIC_SPARK;
            case LUK_FENIKSA -> Particle.LAVA;
            case KUSZA_OTCHLANI -> Particle.SCULK_SOUL;
            case DZIALO_GWIEZDNE -> Particle.FIREWORK;
            case TROJZAB_GLEBIN -> Particle.NAUTILUS;
            case TROJZAB_SZTORMU -> Particle.ELECTRIC_SPARK;
        };
    }

    static Sound shotSound(Weapon weapon) {
        String key = switch (weapon) {
            case LUK_MYSLIWEGO, LUK_CISOWY -> "entity.arrow.shoot";
            case KUSZA_TRAPERSKA, KUSZA_STRAZNIKA -> "item.crossbow.shoot";
            case LUK_ELFI -> "entity.evoker.cast_spell";
            case LUK_PLOMIENI -> "entity.blaze.shoot";
            case KUSZA_BURZY -> "item.trident.thunder";
            case LUK_MROZU -> "entity.player.hurt_freeze";
            case LUK_DUSZ -> "entity.wither.shoot";
            case KUSZA_ENDU -> "entity.enderman.teleport";
            case LUK_SMOKA -> "entity.ender_dragon.growl";
            case LUK_GWIAZD -> "block.beacon.power_select";
            case PISTOLET -> "entity.firework_rocket.blast";
            case REWOLWER -> "entity.firework_rocket.large_blast";
            case KARABIN -> "entity.generic.explode";
            case SNAJPERKA -> "entity.warden.sonic_boom";
            case STRZELBA_BURZY -> "item.trident.thunder";
            case LUK_FENIKSA -> "entity.blaze.shoot";
            case KUSZA_OTCHLANI -> "entity.warden.attack_impact";
            case DZIALO_GWIEZDNE -> "entity.generic.explode";
            case TROJZAB_GLEBIN -> "item.trident.throw";
            case TROJZAB_SZTORMU -> "item.trident.thunder";
        };
        float volume = switch (weapon) {
            case LUK_SMOKA, KUSZA_BURZY, KARABIN, SNAJPERKA, STRZELBA_BURZY, DZIALO_GWIEZDNE, TROJZAB_SZTORMU -> 0.3f;
            default -> 0.8f;
        };
        return Sound.sound(Key.key(key), Sound.Source.PLAYER, volume, 1.2f);
    }
}
