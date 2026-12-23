package pl.mchosting.server.lowy;

import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * The rules of the shooting range, without Bukkit: the weapon shoots by itself where the hunter looks,
 * a golden field that keeps moving over the board counts three times, and the weapon rests once the
 * mouse has not moved for a quarter of an hour (Fiq 22.12).
 */
final class TrainingDrill {

    /** Ticks between two shots: 60 a minute, as fast as a bow drawn to the end. */
    static final int SHOT_TICKS = 20;
    /** Shots the golden field stays in one place. */
    static final int SHOTS_PER_FIELD = 2;
    /** A shot into the golden field counts this many times. */
    static final int GOLD_FACTOR = 3;
    /** Without a move of the mouse the weapon rests after this many ticks: 15 minutes. */
    static final int REST_TICKS = 15 * 60 * 20;

    /** Radius of the board in blocks. */
    static final double BOARD_RADIUS = 1.7;
    /** Radius of the golden field in blocks. */
    static final double FIELD_RADIUS = 0.6;
    /**
     * The field never moves closer than this to where the hunter aims, so whoever only stands there
     * never gets the golden points.
     */
    static final double FIELD_AWAY = 0.95;

    private static final double FIELD_REACH = BOARD_RADIUS - FIELD_RADIUS;
    private static final int TRIES = 32;
    /** A smaller turn of the head than this, in degrees, is not a move of the mouse. */
    private static final float STILL_DEGREES = 0.01f;

    /** A place on the board: blocks to the right of its middle, as the hunter sees it, and up. */
    record Mark(double right, double up) {
        static final Mark MIDDLE = new Mark(0, 0);

        double distance(Mark other) {
            return Math.hypot(right - other.right, up - other.up);
        }
    }

    /**
     * One shot: where it hits, whether that is the golden field, how many golden shots in a row that
     * makes, and whether the field moves on after it.
     */
    record Shot(Mark at, boolean gold, int streak, boolean fieldMoves) {
        int factor() {
            return gold ? GOLD_FACTOR : 1;
        }
    }

    private final RandomGenerator random;
    private Mark field;
    private int shotsAtField;
    private int streak;
    private int load;
    private int still;
    private float yaw = Float.NaN;
    private float pitch = Float.NaN;

    TrainingDrill(RandomGenerator random) {
        this.random = random;
        this.field = away(Mark.MIDDLE, Mark.MIDDLE);
    }

    /**
     * Where on the board a look from {@code eye} in the direction {@code look} ends, or nothing past its
     * edge. The board stands east of the hunter with its front to the west, {@code middle} is the middle
     * of that front.
     */
    static Optional<Mark> aim(Point eye, Point look, Point middle) {
        double ahead = middle.x() - eye.x();
        if (look.x() < 1e-6 || ahead <= 0) {
            return Optional.empty();
        }
        double reach = ahead / look.x();
        Mark mark = new Mark(eye.z() + look.z() * reach - middle.z(), eye.y() + look.y() * reach - middle.y());
        return mark.distance(Mark.MIDDLE) <= BOARD_RADIUS ? Optional.of(mark) : Optional.empty();
    }

    /**
     * One tick. {@code aim} is the place on the board the hunter looks at, nothing if they look past it:
     * then the loaded weapon waits. The turn of the head tells whether the mouse still moves.
     */
    Optional<Shot> tick(Optional<Mark> aim, float yaw, float pitch) {
        // The first tick has nothing to compare with and counts as a move.
        boolean moved = !(Math.abs(yaw - this.yaw) <= STILL_DEGREES && Math.abs(pitch - this.pitch) <= STILL_DEGREES);
        this.yaw = yaw;
        this.pitch = pitch;
        still = moved ? 0 : Math.min(REST_TICKS, still + 1);
        if (resting()) {
            load = 0;
            streak = 0;
            return Optional.empty();
        }
        load = Math.min(SHOT_TICKS, load + 1);
        if (load < SHOT_TICKS || aim.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(shoot(aim.get()));
    }

    private Shot shoot(Mark aim) {
        load = 0;
        boolean gold = aim.distance(field) <= FIELD_RADIUS;
        streak = gold ? streak + 1 : 0;
        shotsAtField++;
        boolean moves = shotsAtField >= SHOTS_PER_FIELD;
        if (moves) {
            shotsAtField = 0;
            field = away(aim, field);
        }
        return new Shot(aim, gold, streak, moves);
    }

    /** A place for the field away from the aim and, if one is found, from where the field was. */
    private Mark away(Mark aim, Mark before) {
        for (int i = 0; i < TRIES; i++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            double out = FIELD_REACH * Math.sqrt(random.nextDouble());
            Mark mark = new Mark(out * Math.cos(angle), out * Math.sin(angle));
            if (mark.distance(aim) >= FIELD_AWAY && mark.distance(before) >= FIELD_AWAY) {
                return mark;
            }
        }
        // The other side of the board.
        double length = aim.distance(Mark.MIDDLE);
        return length < 1e-6
                ? new Mark(FIELD_REACH, 0)
                : new Mark(-aim.right() / length * FIELD_REACH, -aim.up() / length * FIELD_REACH);
    }

    /** Where the golden field is now. */
    Mark field() {
        return field;
    }

    /** Ticks since the last shot, up to {@link #SHOT_TICKS} when the weapon is ready. */
    int load() {
        return load;
    }

    /** True while the weapon rests, until the mouse moves again. */
    boolean resting() {
        return still >= REST_TICKS;
    }
}
