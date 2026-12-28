package pl.mchosting.server.lowisko;

/** What the body of the angler does in every moment of a {@link Tussle}; the springs of {@link Stance} make it a movement. */
final class Moves {

    /** Everything has gone well: the rod straight up. */
    static final Stance.Pose WINS = new Stance.Pose(24, 0, 0, 0.6, 2, 9, 0, 84, 6, 1, 14);

    /** The line is torn, and what pulled is gone. */
    static final Stance.Pose LOSES = new Stance.Pose(38, 14, 5, 5.5, 6, 11, 18, 74, 0, 1, 10);

    /** It comes running, the rod in one hand, and the line already pulls at it. */
    static final Stance.Pose RUNS = new Stance.Pose(-15, 0, 0, 1.6, 0, 6, 14, 52, 26, 1, -4);

    /** The heels in the ground. */
    static final Stance.Pose BRAKES = new Stance.Pose(30, 0, 0, 4.6, 3.5, 14, 0, 66, 62, 0.5, -10);

    private Moves() {}

    /**
     * @param side degrees to the right of where the double looks, where the fish is right now
     */
    static Stance.Pose of(Tussle fight, double side) {
        return switch (fight.phase()) {
            case OPENS -> new Stance.Pose(15, side * 0.2, 0, 2, 2, 9, side * 0.5, 50, 38, 0, -8);
            case RESTS -> new Stance.Pose(9, side * 0.2, 0, 1.4, 1.2, 8, side * 0.6, 46, 24, 0, -8);
            case ASKS -> asks(fight, side);
            case ANSWERS -> fight.grade() == Tussle.Grade.MISSED ? missed(side) : done(fight, side);
        };
    }

    /** The fish pulls, and the rod already follows the hand. */
    private static Stance.Pose asks(Tussle fight, double side) {
        double x = fight.handX();
        double y = fight.handY();
        return switch (fight.order()) {
            case LEFT, RIGHT -> {
                int way = -fight.order().x;
                yield new Stance.Pose(
                        13, way * 14 + x * 18, way * 4, 2.2, 2, 9, way * 30 + x * 42, 34 + y * 14, 46, 0, -8);
            }
            case UP ->
                new Stance.Pose(-5 + y * 12, side * 0.2, 0, 3, 0, 10, side * 0.4 + x * 14, 16 + y * 34, 64, 1.5, -20);
            case DOWN ->
                new Stance.Pose(5 + y * 8, side * 0.2, 0, 1, 1, 8, side * 0.4 + x * 14, 64 + y * 34, 16, 0, 18);
            case HOLD -> {
                double much = fight.gauge();
                yield much == 0
                        ? new Stance.Pose(1, side * 0.2, 0, 1.6, 0, 9, side * 0.5, 30, 48, 1.5, -8)
                        : new Stance.Pose(
                                14 + 20 * much,
                                side * 0.2,
                                0,
                                1.8 + 2.6 * much,
                                1.5 + 3.5 * much,
                                9 + 3 * much,
                                side * 0.4,
                                50 + 14 * much,
                                34 + 34 * much,
                                1,
                                -6);
            }
            case STRIKE -> new Stance.Pose(10, side * 0.2, 0, 1.8, 1.5, 9, side * 0.6, 42, 34, 0, -8);
            case REEL -> new Stance.Pose(12, side * 0.2, 0, 1.6, 1.5, 9, side * 0.5, 40, 26, 0, -12);
        };
    }

    /** The order was followed; what was perfect goes farther. */
    private static Stance.Pose done(Tussle fight, double side) {
        double much = fight.grade() == Tussle.Grade.PERFECT ? 1 : 0.78;
        return switch (fight.order()) {
            case LEFT, RIGHT -> {
                int way = fight.order().x;
                yield new Stance.Pose(
                        20 * much, way * 36 * much, way * 9 * much, 3, 3, 11, way * 62 * much, 26, 58, 1, -6);
            }
            case UP -> new Stance.Pose(28 * much, side * 0.2, 0, 1.8, 3.4, 11, side * 0.4, 60 + 20 * much, 58, 1, 2);
            case DOWN -> new Stance.Pose(-15 * much, side * 0.2, 0, 3.6, -1, 11, side * 0.4, -8 * much, 26, 3, -4);
            case HOLD -> new Stance.Pose(6, side * 0.2, 0, 1, 0.5, 9, side * 0.4, 66, 14, 0, -4);
            case STRIKE -> new Stance.Pose(24 * much, side * 0.2, 0, 2, 2.6, 10, side * 0.5, 74 * much, 52, 0, 0);
            case REEL -> new Stance.Pose(16, side * 0.2, 0, 1.4, 1.5, 9, side * 0.5, 56, 28, 0, -8);
        };
    }

    /** Torn forward. */
    private static Stance.Pose missed(double side) {
        return new Stance.Pose(-19, side * 0.5, 0, 2.6, -2.2, 12, side * 0.8, 6, 74, 3.5, 6);
    }
}
