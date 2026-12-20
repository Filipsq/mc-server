package pl.mchosting.server.legendy.vfx;

/** How much of an effect a player sees. Damage never depends on it. */
public enum Quality {
    LOW("Niska", 20, 0.25),
    MEDIUM("Średnia", 45, 0.5),
    HIGH("Wysoka", 80, 1.0),
    ULTRA("Ultra", 130, 1.5);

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

    /** Effects of other players are shown one step simpler. */
    public Quality forOthers() {
        return this == LOW ? LOW : values()[ordinal() - 1];
    }

    public boolean shows(Quality needed) {
        return ordinal() >= needed.ordinal();
    }
}
