package pl.mchosting.server.legendy.vfx;

/**
 * How a player wants to see the effects of other players. The essential layers of a fight (hit flashes) are
 * always shown; damage numbers and enemy telegraphs are not effects and never depend on this.
 */
public enum Others {
    NORMAL("Pełne"),
    SIMPLE("Uproszczone"),
    HIDDEN("Ukryte");

    public final String label;

    Others(String label) {
        this.label = label;
    }

    /** Reads a stored value; anything unknown is the default. */
    public static Others stored(int value) {
        return value >= 0 && value < values().length ? values()[value] : NORMAL;
    }

    public Others next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** Whether a viewer with these settings gets a layer. {@code mine} is true for the viewer's own effect. */
    public boolean shows(Quality viewer, boolean mine, Layer layer) {
        if (mine) return viewer.shows(layer.lod());
        if (layer.key()) return true;
        return switch (this) {
            case NORMAL -> viewer.forOthers().shows(layer.lod());
            case SIMPLE -> layer.lod() == Quality.LOW;
            case HIDDEN -> false;
        };
    }

    /** Multiplier of particle counts for a viewer. */
    public double particles(Quality viewer, boolean mine) {
        if (mine) return viewer.particles;
        return switch (this) {
            case NORMAL -> viewer.forOthers().particles;
            case SIMPLE -> Quality.LOW.particles / 2;
            case HIDDEN -> 0;
        };
    }
}
