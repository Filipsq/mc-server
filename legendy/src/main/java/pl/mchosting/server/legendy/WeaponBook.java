package pl.mchosting.server.legendy;

import java.util.Comparator;
import java.util.List;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/** The weapons of a player without Bukkit: their order, how strong they are and how far it is to the next level. */
final class WeaponBook {
    /** Weapons on one page of the rack (four rows of three). */
    static final int PAGE = 12;

    private WeaponBook() {}

    /** How strong a weapon the player has is at its level. */
    static int strength(Loadout loadout, WeaponSpec weapon) {
        return weapon.strength(loadout.state(weapon.id()).level());
    }

    /** All weapons: those the player has, the strongest first, then those still to be found, the commonest first. */
    static List<WeaponSpec> order(Loadout loadout, List<WeaponSpec> all) {
        return all.stream()
                .sorted(Comparator.comparing((WeaponSpec weapon) -> !loadout.has(weapon.id()))
                        .thenComparingInt(weapon -> loadout.has(weapon.id())
                                ? -strength(loadout, weapon)
                                : weapon.rarity().ordinal()))
                .toList();
    }

    /** Hits to the next level; 0 at the highest. */
    static int hits(int xp) {
        int level = Loadout.levelOf(xp);
        return level >= WeaponSpec.MAX_LEVEL ? 0 : Loadout.needed(level + 1) - xp;
    }
}
