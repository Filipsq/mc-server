package pl.mchosting.server.lowisko;

/** The short sprint of a boat, see {@link Skill#ZRYW}: the captain taps the space bar, and after a rest once more. */
final class Sprint {

    /** Times the usual speed. */
    static final double FAST = 1.6;

    /** Ticks from one start to the next. */
    static final int REST = 20 * 20;

    private int left;
    private int rest;
    private boolean held;

    /**
     * For every tick.
     *
     * @param seconds how long a sprint of this captain is, 0 if they have not learned it
     * @param key whether the space bar is down; holding it does nothing more
     * @param clear nothing is on the line
     * @return true when a sprint begins now
     */
    boolean tick(int seconds, boolean key, boolean clear) {
        left = clear ? Math.max(0, left - 1) : 0;
        rest = Math.max(0, rest - 1);
        boolean pressed = key && !held;
        held = key;
        if (seconds == 0 || !pressed || rest > 0 || !clear) {
            return false;
        }
        left = seconds * 20;
        rest = REST;
        return true;
    }

    boolean on() {
        return left > 0;
    }

    /** Seconds until the next one. */
    int rest() {
        return Math.ceilDiv(rest, 20);
    }
}
