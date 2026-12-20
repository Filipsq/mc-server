package pl.mchosting.server.legendy.rig;

import java.util.Locale;

/** The separately moving pieces of an enemy model. The right side is the one at +x of the model. */
public enum Limb {
    BODY,
    HEAD,
    ARM_R,
    ARM_L,
    LEG_R,
    LEG_L;

    /** Name of the limb in model file names and in the joint table. */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** +1 for the right side, -1 for the left, 0 for the body and the head. */
    public int side() {
        return this == ARM_R || this == LEG_R ? 1 : this == ARM_L || this == LEG_L ? -1 : 0;
    }
}
