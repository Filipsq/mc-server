package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import org.bukkit.Sound;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/**
 * What a player can do with their weapons: take another one into the hand, and upgrade one. Every change is saved, the
 * player hears it and the weapon in hand shows it. The windows of the weapons ({@link WeaponScreen}) only call this.
 */
final class Smith {
    private final Menus menus;

    Smith(Menus menus) {
        this.menus = menus;
    }

    /** Takes a weapon the player has into the hand. */
    void take(Member m, WeaponSpec weapon) {
        if (!m.loadout.equip(weapon.id())) return;
        m.practice = 0;
        m.player.getInventory().setHeldItemSlot(0);
        menus.room(m).fray.equip(m, true);
        m.save();
        m.tell(SUCCESS + "Wyposażono • " + weapon.name());
    }

    /** What the next level costs; the one of the tutorial nothing. */
    static int price(Member m, WeaponSpec weapon) {
        return Tutorial.free(m)
                ? 0
                : Loadout.forgePrice(m.loadout.state(weapon.id()).level());
    }

    /** Makes a weapon one level higher; false when that is not possible, and the player knows why. */
    boolean forge(Member m, WeaponSpec weapon) {
        int before = m.loadout.state(weapon.id()).level(), price = price(m, weapon);
        if (before >= WeaponSpec.MAX_LEVEL) return deny(m, "Ta broń ma już najwyższy poziom.");
        if (m.roster.gems < price) return deny(m, "Brakuje " + (price - m.roster.gems) + " ◆ do ulepszenia.");
        m.loadout.forge(weapon.id());
        m.roster.gems -= price;
        Expedition room = menus.room(m);
        room.fray.equip(m, false);
        room.fray.grown(m, weapon, before);
        m.save();
        m.player.playSound(m.player.getLocation(), Sound.BLOCK_ANVIL_USE, .8f, 1.1f);
        int level = before + 1;
        m.tell(SUCCESS + "Ulepszono • " + weapon.name() + " • poziom " + level + " • siła " + weapon.strength(level));
        return true;
    }

    private static boolean deny(Member m, String words) {
        m.player.playSound(m.player, Sound.ENTITY_VILLAGER_NO, .6f, 1);
        m.tell(WARNING + words);
        return false;
    }
}
