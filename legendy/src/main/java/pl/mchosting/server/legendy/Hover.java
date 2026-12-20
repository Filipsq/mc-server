package pl.mchosting.server.legendy;

/**
 * Slow idle motion of a floating model, sampled once per second; the client interpolates between samples. Pure, so
 * the shared animation of the lobby is the same everywhere and testable.
 *
 * @param bob how far the model rises above its rest height, in blocks (it never sinks below it)
 * @param spin degrees per second around the vertical axis; 0 means a gentle sway instead
 * @param sway largest angle of the sway, in degrees
 * @param phase offset in seconds, so neighbouring models do not move in step
 */
record Hover(float bob, float spin, float sway, float phase) {
    /** Seconds per bob up and down. */
    static final int PERIOD = 6;

    /** Height above the rest position at {@code second}. */
    float lift(int second) {
        return (float) (bob * (1 + Math.sin(2 * Math.PI * (second + phase) / PERIOD)) / 2);
    }

    /** Turn around the vertical axis at {@code second}, in radians. */
    float turn(int second) {
        if (spin != 0) return (float) Math.toRadians(Math.floorMod((long) (spin * (second + phase)), 360));
        return (float) Math.toRadians(sway * Math.sin(2 * Math.PI * (second + phase) / (PERIOD + 2)));
    }

    /**
     * Turn at {@code second} unwrapped next to {@code previous}, so the client always interpolates the short way (a
     * jump from 359° to 0° would otherwise spin the model backwards).
     */
    float turnAfter(float previous, int second) {
        double next = turn(second), full = 2 * Math.PI;
        next += Math.rint((previous - next) / full) * full;
        return (float) next;
    }
}
