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

    /** Ticks in which the rod still swings where the last key has sent it, before the fish pulls it away again. */
    private static final int SWINGS = 6;

    private Moves() {}

    /**
     * @param side degrees to the right of where the double looks, where the fish is right now
     */
    static Stance.Pose of(Tussle fight, double side) {
        return switch (fight.phase()) {
            case OPENS -> new Stance.Pose(15, side * 0.2, 0, 2, 2, 9, side * 0.5, 50, 38, 0, -8);
            case HOLDS -> holds(fight.reel(), side);
            case JERKS ->
                fight.key() > 0 && fight.rests() < SWINGS
                        ? follows(fight.keys().get(fight.key() - 1), 0.72, side)
                        : pulled(fight.order(), side);
            case ANSWERS ->
                fight.took()
                        ? follows(fight.order().opposite(), 1, side)
                        : switch (fight.grade()) {
                            case PERFECT -> follows(fight.order(), 1, side);
                            case GOOD -> follows(fight.order(), 0.78, side);
                            case MISSED -> torn(side);
                        };
            case LANDS -> new Stance.Pose(12, side * 0.2, 0, 1.5, 1.6, 9, side * 0.5, 42, 24, 0, -12);
        };
    }

    /** The rod goes up and down with the green field, and the line is only tight while the fish is in it. */
    private static Stance.Pose holds(Reel reel, double side) {
        double high = reel.field() + reel.width() / 2;
        double pull = reel.inside() ? 1 : 0.3;
        return new Stance.Pose(
                3 + 22 * high,
                side * 0.2,
                0,
                1.2 + 2 * high,
                0.4 + 2.8 * high,
                9 + 2 * high,
                side * 0.5,
                18 + 50 * high,
                16 + 30 * pull,
                0.4,
                -14 + 10 * high);
    }

    /** The fish jerks, and the rod is torn along. */
    private static Stance.Pose pulled(Order order, double side) {
        return switch (order.way()) {
            case UP -> new Stance.Pose(-5, side * 0.2, 0, 3, 0, 10, side * 0.4, 16, 64, 1.5, -20);
            case DOWN -> new Stance.Pose(5, side * 0.2, 0, 1, 1, 8, side * 0.4, 64, 16, 0, 18);
            default -> {
                int way = -order.x;
                yield new Stance.Pose(12, way * 16, way * 5, 2.4, 2, 10, way * 36, 32, 50, 0, -8);
            }
        };
    }

    /**
     * The angler has done the right thing, and the rod goes there.
     *
     * @param much how far it goes, 1 is as far as it gets
     */
    private static Stance.Pose follows(Order order, double much, double side) {
        return switch (order.way()) {
            case UP -> new Stance.Pose(28 * much, side * 0.2, 0, 1.8, 3.4, 11, side * 0.4, 60 + 20 * much, 58, 1, 2);
            case DOWN -> new Stance.Pose(-15 * much, side * 0.2, 0, 3.6, -1, 11, side * 0.4, -8 * much, 26, 3, -4);
            default -> {
                int way = order.x;
                yield new Stance.Pose(
                        20 * much, way * 36 * much, way * 9 * much, 3, 3, 11, way * 62 * much, 26, 58, 1, -6);
            }
        };
    }

    /** Torn forward. */
    private static Stance.Pose torn(double side) {
        return new Stance.Pose(-19, side * 0.5, 0, 2.6, -2.2, 12, side * 0.8, 6, 74, 3.5, 6);
    }
}
