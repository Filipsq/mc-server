package pl.mchosting.server.lowisko;

/** Everybody beside the captain takes an oar, see {@link Trait#WIOSLARZE}. */
final class Rowers {

    /** Percent of speed that everybody beside the captain adds. */
    static final int EACH = 12;

    private Rowers() {}

    /** Percent on top of the usual speed. */
    static int percent(int crew) {
        return EACH * Math.max(0, crew - 1);
    }

    /** Times the usual speed. */
    static double factor(int crew) {
        return 1 + percent(crew) / 100.0;
    }

    /** How far the oars swing: a captain alone only dips them, a full crew pulls through. */
    static double swing(int crew, int seats) {
        return 0.55 + 0.45 * Math.max(0, crew - 1) / Math.max(1, seats - 1);
    }
}
