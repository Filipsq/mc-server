package pl.mchosting.server.smecz;

/**
 * The "perfect hit" clock, without Bukkit. When a player jumps with the ball in reach, a clock
 * appears around the ball and its hand goes round once every {@link #TURN} ticks. The dial is red
 * with one green part: an attack clicked while the hand is on green is a perfect hit and flies
 * faster. The clock starts for every jump at the ball, so it works on any touch, also when the
 * second touch is an attack.
 */
final class PerfectClock {

    /** Ticks for one turn of the hand. */
    static final int TURN = 14;
    /** Where the green part of the dial starts, as a share of a turn (the top is 0). */
    static final double GREEN_FROM = 0.55;
    /** How much of the dial is green. */
    static final double GREEN_WIDTH = 0.15;
    /** A perfect attack is this much faster. */
    static final double SPEED = 1.3;

    private PerfectClock() {}

    /** Where the hand points {@code age} ticks after the clock started, as a share of a turn. */
    static double hand(int age) {
        return Math.floorMod(age, TURN) / (double) TURN;
    }

    /** Is this point of the dial ({@code share} of a turn) green? */
    static boolean green(double share) {
        double s = share - Math.floor(share);
        return s >= GREEN_FROM && s < GREEN_FROM + GREEN_WIDTH;
    }

    /** Is a click {@code age} ticks after the clock started a perfect hit? */
    static boolean perfect(int age) {
        return age >= 0 && green(hand(age));
    }
}
