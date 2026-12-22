package pl.mchosting.server.legendy.rig;

import java.util.Locale;

/** The separately moving pieces of an enemy model. The right side is the one at +x of the model. */
public enum Limb {
    BODY,
    HEAD,
    ARM_R,
    ARM_L,
    LEG_R,
    LEG_L,
    /** Forearms and shins: only creatures with elbows and knees have them, and they follow the limb above. */
    FORE_R,
    FORE_L,
    SHIN_R,
    SHIN_L;

    /** Name of the limb in model file names and in the joint table. */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** +1 for the right side, -1 for the left, 0 for the body and the head. */
    public int side() {
        return switch (this) {
            case ARM_R, LEG_R, FORE_R, SHIN_R -> 1;
            case ARM_L, LEG_L, FORE_L, SHIN_L -> -1;
            default -> 0;
        };
    }

    /** The limb this one hangs from, or null when it hangs from the body. */
    public Limb above() {
        return switch (this) {
            case FORE_R -> ARM_R;
            case FORE_L -> ARM_L;
            case SHIN_R -> LEG_R;
            case SHIN_L -> LEG_L;
            default -> null;
        };
    }
}
