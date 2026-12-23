package pl.mchosting.server.legendy.combat;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;

/**
 * What a weapon learns on its way to the highest level (Fiq 2026-12-23). A new weapon has its combo and the dodge;
 * every other move opens at a level of its own, for each weapon anew.
 */
public enum Perk {
    HEAVY(2, Slot.HEAVY, "Shift+LPM"),
    SKILL1(4, Slot.SKILL1, "PPM"),
    SKILL2(8, Slot.SKILL2, "Shift+PPM"),
    ULTIMATE(12, Slot.ULTIMATE, "F"),
    /** Both skills are ready again sooner. */
    SWIFT(16, null, ""),
    /** The weapon shines; it only looks better. */
    GLOW(20, null, "");

    /** Share of the skill cooldowns that {@link #SWIFT} takes away. */
    static final double SWIFTER = 0.15;

    /** The level of the weapon that opens it. */
    public final int level;
    /** The move it opens, or null when it is no move. */
    public final Slot slot;
    /** The button of that move. */
    public final String key;

    Perk(int level, Slot slot, String key) {
        this.level = level;
        this.slot = slot;
        this.key = key;
    }

    /** What the player reads: the name of the move, or what the weapon gets instead of one. */
    public String title(WeaponSpec weapon) {
        return switch (this) {
            case SWIFT -> "Mistrzostwo";
            case GLOW -> "Poświata mistrza";
            default -> weapon.move(slot, 0).name();
        };
    }

    /** The same with the button before it, or with what it does. */
    public String line(WeaponSpec weapon) {
        return switch (this) {
            case SWIFT -> title(weapon) + " • umiejętności wracają o 15% szybciej";
            case GLOW -> title(weapon) + " • Twoja broń świeci";
            default -> key + " • " + title(weapon);
        };
    }

    public boolean open(int weaponLevel) {
        return weaponLevel >= level;
    }

    /** The perk that opens this move; empty for the combo, which every weapon has from the start. */
    public static Optional<Perk> of(Slot slot) {
        return Arrays.stream(values()).filter(perk -> perk.slot == slot).findFirst();
    }

    /** Whether a weapon of this level has this move. */
    public static boolean open(Slot slot, int weaponLevel) {
        return of(slot).map(perk -> perk.open(weaponLevel)).orElse(true);
    }

    /** What the weapon gets next, or empty when it has everything. */
    public static Optional<Perk> next(int weaponLevel) {
        return Arrays.stream(values()).filter(perk -> !perk.open(weaponLevel)).findFirst();
    }

    /** What opens when a weapon goes from one level to another. */
    public static List<Perk> between(int before, int after) {
        return Arrays.stream(values())
                .filter(perk -> !perk.open(before) && perk.open(after))
                .toList();
    }

    /**
     * Share of the skill cooldowns taken away by the armour and by the weapon together. The weapon makes what the
     * armour left shorter, so both are always worth having.
     */
    public static double haste(double armour, int weaponLevel) {
        return SWIFT.open(weaponLevel) ? 1 - (1 - armour) * (1 - SWIFTER) : armour;
    }
}
