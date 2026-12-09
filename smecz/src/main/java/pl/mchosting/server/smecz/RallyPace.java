package pl.mchosting.server.smecz;

/**
 * How a rally feels, without Bukkit: the ball gets a little faster with every crossing of the
 * net, and the ring on the floor shrinks while the ball comes down, so players can see how much
 * time is left.
 */
final class RallyPace {

    /** Each crossing of the net makes attacks this much faster. */
    static final double STEP = 0.035;
    /** The ball stops getting faster after this many crossings. */
    static final int MAX_CROSSINGS = 10;
    /** The fastest a shot can get, in ticks of flight. */
    static final int MIN_TICKS = 6;

    /** The landing ring is never smaller than this. */
    static final double MIN_RING = 0.7;
    /** The landing ring is never bigger than this. */
    static final double MAX_RING = 2.2;
    /** The ring grows this much per tick of flight still left. */
    private static final double RING_PER_TICK = 0.04;

    /** A long rally gets a cheer from this many crossings. */
    static final int CHEER_FROM = 3;

    private RallyPace() {}

    /** Speed of attacks after {@code crossings} crossings of the net: 1 at the start, up to 1.35. */
    static double speed(int crossings) {
        return 1 + Math.clamp(crossings, 0, MAX_CROSSINGS) * STEP;
    }

    /** A shot that would fly {@code ticks} flies this many ticks at {@code speed}. */
    static int faster(int ticks, double speed) {
        if (speed <= 1) {
            return ticks;
        }
        return Math.max(MIN_TICKS, (int) Math.round(ticks / speed));
    }

    /** Radius of the landing ring when the ball lands in {@code ticksLeft} ticks. */
    static double ringRadius(int ticksLeft) {
        return Math.clamp(MIN_RING + Math.max(ticksLeft, 0) * RING_PER_TICK, MIN_RING, MAX_RING);
    }

    /** Pitch of the cheer sound for a rally of {@code crossings}: higher and higher, at most 2. */
    static float cheerPitch(int crossings) {
        return (float) Math.min(2.0, 0.7 + crossings * 0.1);
    }
}
