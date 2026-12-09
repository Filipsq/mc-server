package pl.mchosting.server.smecz;

/**
 * Size of a court in its own coordinates: the origin is the middle of the net on the floor
 * surface, x runs along the net, z across it, y up. Team 0 (blue) plays on the side with negative z,
 * team 1 (red) on the positive side. One unit is one block.
 */
final class Court {

    static final int BLUE = 0;
    static final int RED = 1;

    /** The court is 19 blocks wide... */
    static final double HALF_WIDTH = 9.5;
    /** ...and 35 long: 17 blocks on each side plus the row of the net. */
    static final double HALF_LENGTH = 17.5;
    /** Height of the top of the net above the floor. */
    static final double NET_TOP = 3.0;
    /** The net reaches a little past the side lines, to the posts. */
    static final double NET_HALF_SPAN = HALF_WIDTH + 1.5;

    static final double BALL_RADIUS = 0.5;
    /** A ball touching the line is in, like in real volleyball. */
    private static final double LINE_MARGIN = BALL_RADIUS;

    private Court() {}

    /** Team whose half holds {@code z}. The net row counts as the side the ball came from. */
    static int sideOf(double z) {
        return z < 0 ? BLUE : RED;
    }

    static int opponent(int team) {
        return 1 - team;
    }

    /** +1 or -1: which way along z the team's own half lies. */
    static double direction(int team) {
        return team == BLUE ? -1 : 1;
    }

    static boolean inBounds(double x, double z) {
        return Math.abs(x) <= HALF_WIDTH + LINE_MARGIN && Math.abs(z) <= HALF_LENGTH + LINE_MARGIN;
    }

    /** Where the server of {@code team} stands, a step behind the end line. */
    static Vec3 serveSpot(int team) {
        return new Vec3(0, 0, direction(team) * (HALF_LENGTH + 1.5));
    }

    /**
     * Where the {@code index}-th of {@code size} players of a team starts: spread across the court,
     * halfway between the net and the end line.
     */
    static Vec3 startSpot(int team, int index, int size) {
        double x = size <= 1 ? 0 : -6 + 12.0 * index / (size - 1);
        return new Vec3(x, 0, direction(team) * 8.5);
    }
}
