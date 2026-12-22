package pl.mchosting.server.legendy;

/**
 * Manners of a crowd of enemies: only a few of them strike at once, and those who wait for their turn circle round
 * the player at arm's length instead of piling up on one spot. Pure logic, used by {@link Pack}.
 */
final class Crowd {
    /** How far from the prey the waiting ones keep, in blocks, and from where on they start to circle. */
    static final double RING = 3.6, NEAR = 5;

    private static final double SIDESTEP = .42, APPROACH = .45;

    private Crowd() {}

    /** How many may prepare a blow at the same time; those who shoot are counted apart from those who strike. */
    static int turns(int players) {
        return 1 + 2 * Math.max(1, players);
    }

    /** Whether a kind of enemy waits for its turn on the ring: shield bearers, berserkers, trackers and guards. */
    static boolean waits(int role) {
        return role == 0 || role == 5 || role == 8 || role == 9;
    }

    /**
     * One frame of waiting: a step to the side, and in or out towards the ring.
     *
     * @param x the way to the prey, one block long
     * @param side +1 or -1, which way round it goes
     * @return the step as x and z, in blocks
     */
    static double[] circle(double x, double z, double distance, int side) {
        double in = Math.clamp(distance - RING, -APPROACH, APPROACH);
        return new double[] {x * in - z * SIDESTEP * side, z * in + x * SIDESTEP * side};
    }
}
