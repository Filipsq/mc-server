package pl.mchosting.server.legendy.combat;

import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;

/** Turns a weapon, a move and the situation into a damage number. */
public final class Damage {
    private Damage() {}

    /** Each hit of a streak adds this much damage, up to {@link #STREAK_CAP} hits. */
    public static final double STREAK_BONUS = 0.01;

    public static final int STREAK_CAP = 30;
    /** The last attack of a combo crits this much more often. */
    public static final double FINISHER_CRIT = 0.2;

    public record Hit(int amount, boolean critical) {}

    /**
     * @param level weapon level, 1..{@link WeaponSpec#MAX_LEVEL}
     * @param streak hits landed in a row so far
     * @param vulnerability extra damage the enemy takes from its statuses (0.2 = +20%)
     * @param bonus every other multiplier (dungeon tier, hero buffs)
     * @param armor what the player's armour gives
     * @param roll a random number in [0, 1) deciding the critical hit
     */
    public static Hit roll(
            WeaponSpec weapon,
            Move move,
            Slot slot,
            int step,
            int level,
            int streak,
            double vulnerability,
            double bonus,
            ArmorBonus armor,
            double roll) {
        double chance = weapon.crit() + armor.get(ArmorStat.CRIT);
        if (slot == Slot.BASIC && step == weapon.combo().size() - 1) chance += FINISHER_CRIT;
        boolean critical = slot != Slot.ULTIMATE && roll < chance;
        boolean cast = slot == Slot.SKILL1 || slot == Slot.SKILL2 || slot == Slot.ULTIMATE;
        double amount = weapon.damage()
                * move.mult()
                * weapon.rarity().power
                * WeaponSpec.levelPower(level)
                * (1 + STREAK_BONUS * Math.min(STREAK_CAP, streak))
                * (1 + vulnerability)
                * bonus
                * (1 + armor.get(ArmorStat.DAMAGE))
                * (cast ? 1 + armor.get(ArmorStat.POWER) : 1)
                * (critical ? weapon.critMult() + armor.get(ArmorStat.CRIT_DAMAGE) : 1);
        return new Hit(Math.max(1, (int) Math.round(amount)), critical);
    }

    /** Ultimate charge (0..100) gained by landing one hit of a move on {@code enemies} enemies. */
    public static int charge(Slot slot, int enemies) {
        if (enemies <= 0) return 0;
        int base = switch (slot) {
            case BASIC -> 3;
            case HEAVY -> 5;
            case SKILL1, SKILL2 -> 2;
            case ULTIMATE -> 0;
        };
        return base + Math.min(3, enemies - 1);
    }
}
