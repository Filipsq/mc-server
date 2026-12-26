package pl.mchosting.server.lowisko;

/** The slope of the water in the {@link Occasion#WIR}. resourcepack/lowisko_events.py lays its foam on the same slope. */
final class Funnel {

    /** From the middle to where the water is flat, in blocks. */
    static final double RIM = 8;

    /** How far the middle is under the still water, in blocks. */
    static final double DEEP = 6.5;

    private static final double POWER = 1.9;

    /** The height of water that fills its block, in the ninths the game counts in. */
    private static final int FULL = 8;

    private Funnel() {}

    /** How far the water has gone down at a place, in blocks. */
    static double down(double away, double strength) {
        return DEEP * strength * Math.pow(Math.max(0, 1 - away / RIM), POWER);
    }

    /**
     * The water of one column of blocks.
     *
     * @param empty how many blocks from the top are air
     * @param ninths how high the water stands in the next one, from 1 to 8
     */
    record Water(int empty, int ninths) {

        boolean still() {
            return empty == 0 && ninths == FULL;
        }

        /** The level of the block for the game: 0 is a full one, 7 the last bit. */
        int level() {
            return FULL - ninths;
        }
    }

    static Water water(double away, double strength) {
        int ninths = FULL - (int) Math.round(down(away, strength) * 9);
        int empty = 0;
        while (ninths < 1) {
            // The water that is left never stands higher in a block than still water does.
            ninths += 9;
            empty++;
        }
        return new Water(empty, Math.min(FULL, ninths));
    }

    /**
     * The current, in blocks a tick: around the funnel, a little inwards from outside, and out again where the water
     * is steep, so that nobody hangs over the hole and nobody is held.
     *
     * @return to the outside, and around
     */
    static double[] current(double away, double strength) {
        double near = Math.clamp((RIM + 11 - away) / 8, 0, 1) * strength;
        double around = 0.09 * near;
        double out = away < RIM + 1.5 ? 0.11 * Math.clamp((RIM + 1.5 - away) / 3, 0, 1) * strength : -0.025 * near;
        return new double[] {out, around};
    }
}
