package pl.mchosting.server.legendy;

import java.text.Normalizer;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import pl.mchosting.server.legendy.combat.ArmorPart;
import pl.mchosting.server.legendy.combat.ArmorSet;
import pl.mchosting.server.legendy.combat.Armory;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.Wardrobe;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/**
 * What the admin test commands change in a player's save. Kept free of Bukkit, so every change can be tested; the
 * commands only pick the player and save afterwards.
 */
final class AdminTools {
    /** Number of dungeons; {@link Roster#unlocked} counts the finished ones, at most one less than this. */
    static final int DUNGEONS = 50;

    private AdminTools() {}

    /** Adds (or with a negative amount takes) crystals; the balance never drops below zero or overflows. */
    static int addGems(Roster roster, long amount) {
        roster.gems = Math.clamp(roster.gems + amount, 0, Integer.MAX_VALUE);
        return roster.gems;
    }

    /** Adds (or takes) rainbow shells; never below zero. */
    static int addShells(Roster roster, long amount) {
        roster.shells = Math.clamp(roster.shells + amount, 0, 1_000_000);
        return roster.shells;
    }

    /** Makes the next rainbow egg the thirtieth, which holds an ultimate companion, with shells to open it. */
    static void sureEgg(Roster roster) {
        roster.rainbow = UltimateEgg.PITY - 1;
        roster.shells = Math.max(roster.shells, UltimateEgg.SHELLS);
    }

    /** Opens every dungeon up to and including this one (1..50), as if the bosses before it were beaten. */
    static int unlockUpTo(Roster roster, int dungeon) {
        roster.unlocked = Math.clamp(dungeon - 1, 0, DUNGEONS - 1);
        return roster.unlocked + 1;
    }

    /**
     * Unlocks every companion and gives each this many extra copies, so merging and trading can be tried at once.
     * The team stays as it was. Returns how many companions were new.
     */
    static int allCompanions(Roster roster, int copies) {
        int fresh = 0;
        for (int id = 0; id < Roster.NAMES.length; id++) {
            if (roster.xp[id] == 0) {
                roster.discover(id);
                fresh++;
            }
            roster.copies[id] = (int) Math.min(Integer.MAX_VALUE, (long) roster.copies[id] + Math.max(0, copies));
        }
        return fresh;
    }

    /** Puts every weapon of the catalogue into the collection, without the reveal show. Returns how many were new. */
    static int allWeapons(Loadout loadout, Armory armory) {
        int fresh = 0;
        for (WeaponSpec weapon : armory.all())
            if (!loadout.has(weapon.id())) {
                loadout.grant(weapon);
                fresh++;
            }
        return fresh;
    }

    /** Every weapon at the highest level, so with all of its moves. */
    static void masterWeapons(Loadout loadout, Armory armory) {
        allWeapons(loadout, armory);
        for (String weapon : loadout.owned().keySet()) setLevel(loadout, weapon, WeaponSpec.MAX_LEVEL);
    }

    /** Gives a whole set of armour and puts it on. Returns how many of its parts were new. */
    static int armor(Wardrobe wardrobe, ArmorSet set) {
        int fresh = 0;
        for (ArmorPart part : ArmorPart.values()) if (!wardrobe.has(set, part)) fresh++;
        wardrobe.give(set);
        wardrobe.wearAll(set);
        return fresh;
    }

    /** Gives every set of armour; what is worn stays on, and hidden if it was. Returns how many parts were new. */
    static int allArmor(Wardrobe wardrobe) {
        boolean hidden = wardrobe.hidden();
        Map<ArmorPart, ArmorSet> worn = new EnumMap<>(ArmorPart.class);
        for (ArmorPart part : ArmorPart.values()) if (wardrobe.worn(part) != null) worn.put(part, wardrobe.worn(part));
        int fresh = 0;
        for (ArmorSet set : ArmorSet.values()) fresh += armor(wardrobe, set);
        worn.forEach((part, set) -> wardrobe.wear(set, part));
        wardrobe.hide(hidden);
        return fresh;
    }

    /** Sets an owned weapon to the start of this level (1..max). Returns the level set, or 0 for a weapon not owned. */
    static int setLevel(Loadout loadout, String weapon, int level) {
        Loadout.Owned state = loadout.state(weapon);
        if (state == null) return 0;
        int target = Math.clamp(level, 1, WeaponSpec.MAX_LEVEL);
        state.xp = Loadout.needed(target);
        return state.level();
    }

    /** Command words for the enemy kinds of {@link Pack#NAMES}, without Polish letters, so they are easy to type. */
    static String key(String name) {
        String plain = Normalizer.normalize(name.replace('ł', 'l').replace('Ł', 'L'), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return plain.toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    /** The enemy kind (0..9) a typed word names, or -1. Accepts the name with or without Polish letters. */
    static int role(String typed) {
        String wanted = key(typed);
        for (int role = 0; role < Pack.NAMES.length; role++)
            if (key(Pack.NAMES[role]).equals(wanted)) return role;
        return -1;
    }
}
