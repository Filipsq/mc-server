package pl.mchosting.server.lowisko;

import java.util.List;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * How the double of an angler comes running to the place where it fights with a fish ({@link Stance}): along a way over the deck or
 * the pier, its feet as fast as the ground below them, and the last step with the heels in the ground.
 *
 * <p>Everything is in pixels and counted as in {@link Stance}, from the place where it will stand.
 */
final class Runup {

    /** Pixels in a tick, a little more than a block in four of them: as fast as a player who sprints. */
    static final double FAST = 4.5;

    /** Ticks in which it stops. */
    static final int BRAKES = 7;

    /** Pixels of one step. */
    static final double STEP = 15;

    /** The part of two steps in which a foot is on the ground; less than a half, so it flies between them. */
    private static final double GROUND = 0.42;

    /** How far a foot comes before the hips and how high behind them. */
    private static final double SWING = STEP * GROUND * 0.97;

    private static final double HEEL = 6;

    /** Pixels that a step lifts the body. */
    private static final double BOUNCE = 1.3;

    /** The way behind it from which on it turns to the fish. */
    private static final double TURNS = 22;

    private final Vector3f[] way;

    /** How far every point of the way is from the end. */
    private final double[] left;

    /** Ticks from the first step until it stands. */
    final int lasts;

    private int tick;

    /** @param way from where it begins to run, over the ground, to the place where it fights */
    Runup(List<? extends Vector3fc> way) {
        if (way.size() < 2) {
            throw new IllegalArgumentException("a way has two ends");
        }
        this.way = way.stream().map(Vector3f::new).toArray(Vector3f[]::new);
        this.left = new double[way.size()];
        for (int i = left.length - 2; i >= 0; i--) {
            left[i] = left[i + 1] + Math.hypot(this.way[i + 1].x - this.way[i].x, this.way[i + 1].z - this.way[i].z);
        }
        this.lasts = (int) Math.ceil(needs(left[0]));
    }

    /** Ticks for the last pixels of a way. */
    private static double needs(double pixels) {
        double stop = FAST * BRAKES / 2;
        return pixels < stop ? Math.sqrt(pixels * 2 * BRAKES / FAST) : BRAKES + (pixels - stop) / FAST;
    }

    /** One tick; false when it stands. */
    boolean tick() {
        return ++tick < lasts;
    }

    /** Pixels that are still to go. */
    double left() {
        double time = Math.max(0, lasts - tick);
        double far = time < BRAKES ? FAST * time * time / (2 * BRAKES) : FAST * (time - BRAKES / 2.0);
        return Math.min(far, left[0]);
    }

    /** 1 while it runs; it goes down to 0 while it stops. */
    double runs() {
        double time = Math.clamp((lasts - tick) / (double) BRAKES, 0, 1);
        return time * time * (3 - 2 * time);
    }

    /** Whether it has its heels in the ground by now. */
    boolean brakes() {
        return lasts - tick <= BRAKES;
    }

    /** Where it is. */
    Vector3f at() {
        double far = left();
        int i = 1;
        while (i < left.length - 1 && left[i] > far) {
            i++;
        }
        double piece = left[i - 1] - left[i];
        double done = piece < 1e-6 ? 1 : Math.clamp((left[i - 1] - far) / piece, 0, 1);
        return new Vector3f(way[i - 1]).lerp(way[i], (float) done);
    }

    /** Degrees to the right of the fish that it looks: along its way, and at the end to the fish. */
    double heading() {
        double far = left();
        int i = 1;
        while (i < left.length - 1 && left[i] > far) {
            i++;
        }
        Vector3f ahead = new Vector3f(way[i]).sub(way[i - 1]);
        double turned = Math.toDegrees(Math.atan2(-ahead.x, ahead.z));
        double much = Math.clamp(far / TURNS, 0, 1);
        return turned * much * much * (3 - 2 * much);
    }

    /** Where in its two steps a foot is, 0 to 1: at 0 it comes down before the body. The way ends with the left foot ahead. */
    private double phase(boolean leftFoot) {
        double steps = -left() / (2 * STEP) + (leftFoot ? 0 : 0.5);
        return steps - Math.floor(steps);
    }

    /** Where a foot is while it runs, from the place below the hips: x is left as always. */
    Vector3f foot(boolean leftFoot) {
        double phase = phase(leftFoot);
        double x = leftFoot ? 2 : -2;
        if (phase < GROUND) {
            return new Vector3f((float) x, 0, (float) (SWING * (1 - 2 * phase / GROUND)));
        }
        double air = (phase - GROUND) / (1 - GROUND);
        // The heel goes up behind first, and the knee brings the foot ahead then.
        double high = HEEL * Math.sin(Math.PI * Math.pow(air, 0.75));
        return new Vector3f((float) x, (float) high, (float) (-SWING * Math.cos(Math.PI * air)));
    }

    /** How far ahead the free hand swings, -1 to 1: against the left leg. */
    double swing() {
        return -Math.cos(2 * Math.PI * phase(true));
    }

    /** Pixels that the body is higher than between two steps; most when no foot is on the ground. */
    double bounce() {
        return BOUNCE * Math.cos(4 * Math.PI * (phase(true) - (1 + GROUND) / 2));
    }

    /** Whether a foot comes down in this tick. */
    boolean steps() {
        double before = -(left() + FAST) / STEP;
        return tick > 0 && Math.floor(-left() / STEP) > Math.floor(before) && runs() > 0.2;
    }
}
