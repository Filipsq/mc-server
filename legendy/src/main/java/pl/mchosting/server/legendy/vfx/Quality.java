package pl.mchosting.server.legendy.vfx;

/**
 * How much of an effect a player sees. Damage never depends on it.
 *
 * <p>Players choose between three levels: {@link #LOW}, {@link #HIGH} (standard) and {@link #ULTRA} (high).
 * {@link #MEDIUM} is not offered any more; it is the level other players' effects are drawn at for a viewer on
 * standard, and a threshold layers of the effect book may name. Saves made when there were four levels still
 * read: the old medium becomes standard.
 */
public enum Quality {
    LOW("NISKIE", 24, 0.3),
    MEDIUM("STANDARDOWE", 40, 0.6),
    HIGH("STANDARDOWE", 64, 1.0),
    ULTRA("WYSOKIE", 100, 1.5);

    /** Name shown to players. */
    public final String label;
    /** Most effect models one player causes at a time. */
    public final int displays;
    /** Multiplier of particle counts. */
    public final double particles;

    Quality(String label, int displays, double particles) {
        this.label = label;
        this.displays = displays;
        this.particles = particles;
    }

    /** The level of a stored setting (0..3, as saved since the first version); unknown values are standard. */
    public static Quality stored(int value) {
        return switch (value) {
            case 0 -> LOW;
            case 3 -> ULTRA;
            default -> HIGH;
        };
    }

    /** The value to save for this level. */
    public int stored() {
        return this == MEDIUM ? HIGH.ordinal() : ordinal();
    }

    /** Position among the three levels players see: 1 low, 2 standard, 3 high. */
    public int tier() {
        return this == LOW ? 1 : this == ULTRA ? 3 : 2;
    }

    /** The next of the three levels, for a button that cycles through them. */
    public Quality next() {
        return this == LOW ? HIGH : this == ULTRA ? LOW : ULTRA;
    }

    /** Effects of other players are shown one step simpler. */
    public Quality forOthers() {
        return simpler();
    }

    /** One step less than this. */
    public Quality simpler() {
        return this == LOW ? LOW : values()[ordinal() - 1];
    }

    public boolean shows(Quality needed) {
        return ordinal() >= needed.ordinal();
    }
}
