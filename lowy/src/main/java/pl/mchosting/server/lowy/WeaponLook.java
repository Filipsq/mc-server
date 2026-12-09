package pl.mchosting.server.lowy;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Server;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;

/** How each {@link Weapon} looks and sounds: enchantments, the trail behind its arrows, its shot. */
final class WeaponLook {

    private WeaponLook() {}

    /** Enchantments shown on the weapon. Multishot really shoots three arrows. */
    static Map<Enchantment, Integer> enchantments(Weapon weapon) {
        Map<Enchantment, Integer> map = new LinkedHashMap<>();
        switch (weapon) {
            case LUK_MYSLIWEGO -> {}
            case LUK_CISOWY -> map.put(Enchantment.POWER, 1);
            case KUSZA_TRAPERSKA -> map.put(Enchantment.QUICK_CHARGE, 1);
            case LUK_ELFI -> {
                map.put(Enchantment.POWER, 2);
                map.put(Enchantment.PUNCH, 1);
            }
            case KUSZA_STRAZNIKA -> {
                map.put(Enchantment.QUICK_CHARGE, 2);
                map.put(Enchantment.PIERCING, 1);
            }
            case LUK_PLOMIENI -> {
                map.put(Enchantment.POWER, 3);
                map.put(Enchantment.FLAME, 1);
            }
            case KUSZA_BURZY -> {
                map.put(Enchantment.QUICK_CHARGE, 3);
                map.put(Enchantment.MULTISHOT, 1);
            }
            case LUK_MROZU -> {
                map.put(Enchantment.POWER, 4);
                map.put(Enchantment.PUNCH, 2);
            }
            case LUK_DUSZ -> {
                map.put(Enchantment.POWER, 5);
                map.put(Enchantment.FLAME, 1);
                map.put(Enchantment.UNBREAKING, 3);
            }
            case KUSZA_ENDU -> {
                map.put(Enchantment.QUICK_CHARGE, 3);
                map.put(Enchantment.MULTISHOT, 1);
                map.put(Enchantment.PIERCING, 4);
            }
            case LUK_SMOKA -> {
                map.put(Enchantment.POWER, 5);
                map.put(Enchantment.FLAME, 1);
                map.put(Enchantment.PUNCH, 2);
                map.put(Enchantment.MENDING, 1);
            }
            case LUK_GWIAZD -> {
                map.put(Enchantment.POWER, 5);
                map.put(Enchantment.FLAME, 1);
                map.put(Enchantment.PUNCH, 2);
                map.put(Enchantment.INFINITY, 1);
                map.put(Enchantment.UNBREAKING, 3);
                map.put(Enchantment.MENDING, 1);
            }
            case LUK_FENIKSA -> {
                map.put(Enchantment.POWER, 5);
                map.put(Enchantment.FLAME, 1);
                map.put(Enchantment.PUNCH, 2);
                map.put(Enchantment.INFINITY, 1);
                map.put(Enchantment.UNBREAKING, 3);
                map.put(Enchantment.MENDING, 1);
            }
            case KUSZA_OTCHLANI -> {
                map.put(Enchantment.QUICK_CHARGE, 3);
                map.put(Enchantment.MULTISHOT, 1);
                map.put(Enchantment.PIERCING, 4);
                map.put(Enchantment.UNBREAKING, 3);
                map.put(Enchantment.MENDING, 1);
            }
            case PISTOLET, REWOLWER, KARABIN, SNAJPERKA, STRZELBA_BURZY, DZIALO_GWIEZDNE -> {
                map.put(Enchantment.UNBREAKING, 3);
                map.put(Enchantment.MENDING, 1);
            }
            // No loyalty: the thrown trident is removed and a new one given at once.
            case TROJZAB_GLEBIN -> {
                map.put(Enchantment.IMPALING, 5);
                map.put(Enchantment.UNBREAKING, 3);
                map.put(Enchantment.MENDING, 1);
            }
            case TROJZAB_SZTORMU -> {
                map.put(Enchantment.IMPALING, 5);
                map.put(Enchantment.CHANNELING, 1);
                map.put(Enchantment.UNBREAKING, 3);
                map.put(Enchantment.MENDING, 1);
            }
        }
        return map;
    }

    /** Polish names of the enchantments for the shop. */
    static String enchantmentName(Enchantment enchantment) {
        if (enchantment.equals(Enchantment.POWER)) {
            return "Moc";
        } else if (enchantment.equals(Enchantment.PUNCH)) {
            return "Odrzut";
        } else if (enchantment.equals(Enchantment.FLAME)) {
            return "Płomień";
        } else if (enchantment.equals(Enchantment.INFINITY)) {
            return "Nieskończoność";
        } else if (enchantment.equals(Enchantment.QUICK_CHARGE)) {
            return "Szybkie ładowanie";
        } else if (enchantment.equals(Enchantment.MULTISHOT)) {
            return "Wielostrzał";
        } else if (enchantment.equals(Enchantment.PIERCING)) {
            return "Przebicie";
        } else if (enchantment.equals(Enchantment.UNBREAKING)) {
            return "Niezniszczalność";
        } else if (enchantment.equals(Enchantment.MENDING)) {
            return "Naprawa";
        } else if (enchantment.equals(Enchantment.IMPALING)) {
            return "Przeszycie";
        } else if (enchantment.equals(Enchantment.CHANNELING)) {
            return "Przywołanie burzy";
        }
        return "?";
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

    /** Shop grade of the weapon, as MiniMessage: Pospolita, Rzadka, Epicka, Legendarna, Mityczna. */
    static String grade(Weapon weapon) {
        return switch (weapon) {
            case LUK_MYSLIWEGO, LUK_CISOWY -> "<#aaaaaa>Pospolita";
            case KUSZA_TRAPERSKA, LUK_ELFI, KUSZA_STRAZNIKA -> "<#55aaff>Rzadka";
            case LUK_PLOMIENI, KUSZA_BURZY, LUK_MROZU -> "<#c070ff>Epicka";
            case LUK_DUSZ, KUSZA_ENDU -> "<#ffaa00>Legendarna";
            case LUK_SMOKA -> "<#ff4040>Mityczna";
            case LUK_GWIAZD, PISTOLET, REWOLWER -> "<rainbow>Boska</rainbow>";
            case KARABIN, SNAJPERKA -> "<gradient:#ff7af5:#7afcff:#ff7af5>Kosmiczna</gradient>";
            case STRZELBA_BURZY, LUK_FENIKSA, KUSZA_OTCHLANI, DZIALO_GWIEZDNE, TROJZAB_GLEBIN, TROJZAB_SZTORMU ->
                "<gradient:#fff7a8:#ff3d00:#7a5cff>Pradawna</gradient>";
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
     * would see a missing texture.
     */
    static void applyModel(ItemStack stack, Weapon weapon, Server server) {
        String url = server.getResourcePack();
        if (url == null || url.isBlank() || !server.isResourcePackRequired()) {
            return;
        }
        String path = "lowy/" + weapon.name().toLowerCase(Locale.ROOT);
        stack.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", path)));
    }

    /** Ticks between two shots of a gun. */
    static int gunCooldown(Weapon weapon) {
        return switch (weapon) {
            case PISTOLET -> 12;
            case REWOLWER -> 14;
            case KARABIN -> 18;
            case STRZELBA_BURZY -> 20;
            case DZIALO_GWIEZDNE -> 30;
            default -> 24;
        };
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

    /** Polish name of the trail for the shop. */
    static String trailName(Weapon weapon) {
        return switch (weapon) {
            case LUK_MYSLIWEGO, LUK_CISOWY -> "iskry";
            case KUSZA_TRAPERSKA -> "magiczne iskry";
            case LUK_ELFI -> "liście";
            case KUSZA_STRAZNIKA -> "błyski";
            case LUK_PLOMIENI -> "ogień";
            case KUSZA_BURZY -> "pioruny";
            case LUK_MROZU -> "płatki śniegu";
            case LUK_DUSZ -> "ogień dusz";
            case KUSZA_ENDU -> "portal Endu";
            case LUK_SMOKA -> "smocza magia";
            case LUK_GWIAZD -> "gwiazdy";
            case PISTOLET -> "dym";
            case REWOLWER -> "iskry fajerwerków";
            case KARABIN -> "błękitne iskry";
            case SNAJPERKA -> "poświata";
            case STRZELBA_BURZY -> "błyskawice";
            case LUK_FENIKSA -> "żar feniksa";
            case KUSZA_OTCHLANI -> "dusze otchłani";
            case DZIALO_GWIEZDNE -> "gwiezdny pył";
            case TROJZAB_GLEBIN -> "magia głębin";
            case TROJZAB_SZTORMU -> "iskry sztormu";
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
