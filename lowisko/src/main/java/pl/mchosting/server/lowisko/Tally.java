package pl.mchosting.server.lowisko;

/** A sum that is counted up in front of a player: fast at first, slower at the end, and never longer than a moment. */
final class Tally {

    /** Ticks between two numbers, and the fewest and the most numbers. */
    static final int BEAT = 2;

    private static final int FEWEST = 6;
    private static final int MOST = 16;

    private Tally() {}

    /** The more fish were sold, the more numbers: 6 for one or two, 16 (1.6 seconds) for a full hold. */
    static int steps(int fish) {
        return Math.clamp(5 + fish / 4, FEWEST, MOST);
    }

    /** What is written after a step; the last one is exactly the sum. */
    static long after(long sum, int step, int steps) {
        if (step >= steps) {
            return sum;
        }
        double left = 1 - step / (double) steps;
        return (long) (sum * (1 - left * left));
    }
}
