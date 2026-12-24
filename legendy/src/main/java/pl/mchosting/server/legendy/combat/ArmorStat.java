package pl.mchosting.server.legendy.combat;

/** What armour makes better. Shares are fractions (0.15 is +15%), health is counted in points. */
public enum ArmorStat {
    /** Every hit of the weapon. */
    DAMAGE,
    /** Hits of both skills and of the ultimate, on top of {@link #DAMAGE}. */
    POWER,
    /** Share of the skills' cooldowns taken away. */
    HASTE,
    /** Points added to the health of the party. */
    HEALTH,
    /** Points of health the party gets back after every room it wins. */
    MEND,
    /** Walking speed. */
    SPEED,
    /** Share of the time between two dodges taken away. */
    DODGE,
    /** Added to the chance of a critical hit. */
    CRIT,
    /** Added to the number a critical hit is multiplied by. */
    CRIT_DAMAGE;

    /** The bonus in words of the player's language, for example "+15% obrażeń". */
    public String describe(double value) {
        return switch (this) {
            case DAMAGE -> "+" + percent(value) + " obrażeń";
            case POWER -> "+" + percent(value) + " mocy umiejętności i ULT";
            case HASTE -> "umiejętności wracają " + percent(value) + " szybciej";
            case HEALTH -> "+" + Math.round(value) + " HP";
            case MEND -> "+" + Math.round(value) + " HP po każdej wygranej sali";
            case SPEED -> "+" + percent(value) + " szybkości";
            case DODGE -> "unik wraca " + percent(value) + " szybciej";
            case CRIT -> "+" + percent(value) + " szansy na krytyk";
            case CRIT_DAMAGE -> "krytyk bije ×" + critical(value) + " zamiast ×" + critical(0);
        };
    }

    /** The bonus as a number over its {@link #word}, for example "+15%". */
    public String number(double value) {
        return switch (this) {
            case HEALTH, MEND -> "+" + Math.round(value);
            case HASTE, DODGE -> percent(value);
            case CRIT_DAMAGE -> "×" + critical(value);
            default -> "+" + percent(value);
        };
    }

    /** What the {@link #number} is about, for example "obrażenia". */
    public String word() {
        return switch (this) {
            case DAMAGE -> "obrażenia";
            case POWER -> "umiejętności";
            case HASTE -> "krótsze przerwy";
            case HEALTH -> "HP";
            case MEND -> "HP po sali";
            case SPEED -> "szybkość";
            case DODGE -> "szybszy unik";
            case CRIT -> "krytyki";
            case CRIT_DAMAGE -> "siła krytyka";
        };
    }

    /** What a critical hit is multiplied by; every weapon but one starts from 1.6. */
    private static String critical(double value) {
        long tenths = Math.round((1.6 + value) * 10);
        return tenths / 10 + (tenths % 10 == 0 ? "" : "," + tenths % 10);
    }

    /** A share as percent with at most one digit after the comma: 0.025 is "2,5%". */
    public static String percent(double share) {
        long tenths = Math.round(share * 1000);
        return tenths / 10 + (tenths % 10 == 0 ? "" : "," + tenths % 10) + "%";
    }
}
