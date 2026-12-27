package pl.mchosting.server.lowisko;

/**
 * The turbo of a motorboat, see {@link Trait#TURBO}: whoever keeps a straight course at full speed fills the gauge, and then the
 * boat goes faster than it can, until it turns hard, touches something or is let go.
 */
final class Turbo {

    /** Times the usual speed. */
    static final double FAST = 1.35;

    /** Ticks of a straight course until it starts. */
    static final int FULL = 60;

    /** Full speed is this part of it: the last bit takes a boat very long. */
    private static final double NEARLY = 0.85;

    /** Degrees a tick that still count as straight, so that a look around does not matter. */
    static final double STRAIGHT = 1;

    /** Degrees a tick that end it. */
    static final double HARD = 2.4;

    /** Blocks a tick of a bump that end it. */
    private static final double BUMP = 0.08;

    /** The captain hears every quarter of the gauge fill. */
    private static final int QUARTER = FULL / 4;

    /** Ticks until the whole push is there, so that nobody is thrown back in the seat. */
    private static final double RISE = 30;

    private int gauge;
    private boolean on;
    private boolean quarter;
    private double push;

    /**
     * For every tick.
     *
     * @param ahead the captain wants to go ahead
     * @param fast how fast the boat goes, as a part of its usual full speed
     * @param spin degrees it turned in this tick
     * @param bump how hard it ran into something, in blocks a tick
     * @return true when the turbo starts now
     */
    boolean tick(boolean ahead, double fast, double spin, double bump) {
        quarter = false;
        boolean ends = !ahead || bump > BUMP || Math.abs(spin) > HARD;
        push = Math.clamp(push + (on && !ends ? 1 : -2) / RISE, 0, 1);
        if (ends) {
            gauge = 0;
            on = false;
            return false;
        }
        if (on) {
            return false;
        }
        boolean fills = fast >= NEARLY && Math.abs(spin) <= STRAIGHT;
        gauge = Math.clamp(gauge + (fills ? 1 : -1), 0, FULL);
        on = gauge == FULL;
        quarter = fills && !on && gauge % QUARTER == 0;
        return on;
    }

    boolean on() {
        return on;
    }

    /** Whether one more quarter of the gauge has filled in this tick. */
    boolean quarter() {
        return quarter;
    }

    /** How full the gauge is, from 0 to 1. */
    double gauge() {
        return (double) gauge / FULL;
    }

    /** Times the usual speed, right now. */
    double factor() {
        return 1 + (FAST - 1) * push;
    }
}
