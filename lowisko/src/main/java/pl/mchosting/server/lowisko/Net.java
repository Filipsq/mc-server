package pl.mchosting.server.lowisko;

import java.util.random.RandomGenerator;

/**
 * The net behind a trawler, see {@link Trait#SIEC}: while the boat sails, a small fish of these waters gets into it now and then.
 * It is a friendly extra and no way to earn: a tenth of what a rod brings at the most.
 */
final class Net {

    /** It hangs open only when the boat is faster than this part of its speed. */
    static final double PACE = 1.0 / 3;

    /** Ticks of sailing from one fish to the next, at least and at most. */
    static final int LEAST = 20 * 15;

    static final int MOST = 20 * 35;

    private final RandomGenerator random;
    private int left;

    Net(RandomGenerator random) {
        this.random = random;
        this.left = next();
    }

    private int next() {
        return random.nextInt(LEAST, MOST + 1);
    }

    /**
     * For every tick.
     *
     * @param fast how fast the boat goes, as a part of its full speed
     * @param room whether there is room for one more fish
     * @return true when a fish is in the net
     */
    boolean tick(double fast, boolean room) {
        if (fast <= PACE || !room || --left > 0) {
            return false;
        }
        left = next();
        return true;
    }
}
