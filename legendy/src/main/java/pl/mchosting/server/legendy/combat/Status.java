package pl.mchosting.server.legendy.combat;

/** Lasting effects a weapon or a hero can leave on an enemy. */
public enum Status {
    /** Fire damage over time. */
    BURN("Podpalenie", 10, 0.12),
    /** Slowed by cold; the third stack turns into {@link #FROZEN}. */
    CHILL("Wychłodzenie", 0, 0),
    /** Cannot move or attack. */
    FROZEN("Zamrożenie", 0, 0),
    /** Charged with electricity: the next hit takes a bonus. */
    SHOCK("Porażenie", 0, 0),
    WET("Przemoczenie", 0, 0),
    /** Cut damage over time. */
    BLEED("Krwawienie", 10, 0.08),
    /** Touched by shadow: takes a little more damage and feeds the abyss reaction. */
    CURSE("Klątwa", 0, 0),
    /** Marked: takes more damage from everything. */
    MARK("Znak", 0, 0),
    SLOW("Spowolnienie", 0, 0),
    STUN("Ogłuszenie", 0, 0),
    /** Lifted by wind; fire turns it into a tornado. */
    GUST("Podmuch", 0, 0);

    public final String label;
    /** Ticks between damage pulses, 0 when the status does no damage by itself. */
    public final int pulse;
    /** Share of the hit that applied it, dealt on every pulse. */
    public final double share;

    Status(String label, int pulse, double share) {
        this.label = label;
        this.pulse = pulse;
        this.share = share;
    }

    /** True when the enemy cannot act. */
    public boolean stops() {
        return this == FROZEN || this == STUN;
    }

    /** How much faster or slower the enemy walks. */
    public double speed() {
        return switch (this) {
            case CHILL -> 0.65;
            case SLOW -> 0.5;
            case WET -> 0.85;
            default -> 1;
        };
    }

    /** Extra damage the enemy takes while it lasts. */
    public double vulnerability() {
        return switch (this) {
            case MARK -> 0.2;
            case CURSE, SHOCK -> 0.1;
            case FROZEN -> 0.15;
            default -> 0;
        };
    }
}
