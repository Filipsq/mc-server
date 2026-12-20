package pl.mchosting.server.smecz;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The last moments of a rally, tick by tick, and how to play them back slowly. Positions are in
 * court coordinates, so this class knows nothing about the world.
 */
final class Replay {

    /** Ticks kept: the last three seconds of the rally. */
    static final int LENGTH = 60;
    /** Playback speed: recorded ticks shown per real tick. */
    static final double SPEED = 0.6;
    /** The picture stays still this long at the end of the replay. */
    static final int HOLD = 15;
    /** A rally with this many crossings of the net is worth a replay even without a spike. */
    static final int LONG_RALLY = 5;
    /** After a replay this many points go by without one: a replay is a highlight, not a routine. */
    static final int POINTS_BETWEEN = 3;

    /** One person on the court: feet, where they look and whether their arms are up. */
    record Pose(Vec3 feet, float yaw, float pitch, boolean armsUp) {}

    /** One tick: the ball and every person on the court. */
    record Frame(Vec3 ball, Map<UUID, Pose> people) {
        Frame {
            people = Map.copyOf(people);
        }
    }

    private final ArrayDeque<Frame> frames = new ArrayDeque<>();

    void record(Frame frame) {
        if (frames.size() == LENGTH) {
            frames.removeFirst();
        }
        frames.addLast(frame);
    }

    void clear() {
        frames.clear();
    }

    int size() {
        return frames.size();
    }

    List<Frame> frames() {
        return List.copyOf(frames);
    }

    /**
     * Is this point worth showing again? The point that ends a set always is. Other points only when
     * {@link #POINTS_BETWEEN} points went by since the last replay, and only spikes, quick attacks,
     * blocks, aces and long rallies.
     */
    static boolean worthShowing(
            ShotKind lastShot, boolean ace, int crossings, int recorded, boolean setEnds, int pointsSinceReplay) {
        if (recorded < 20) {
            return false;
        }
        if (setEnds) {
            return true;
        }
        if (pointsSinceReplay < POINTS_BETWEEN) {
            return false;
        }
        return ace
                || lastShot == ShotKind.SPIKE
                || lastShot == ShotKind.QUICK
                || lastShot == ShotKind.BLOCK
                || crossings >= LONG_RALLY;
    }

    /** Real ticks the replay of this many recorded frames takes, the still end included. */
    static int duration(int recorded) {
        if (recorded <= 1) {
            return HOLD;
        }
        return (int) Math.ceil((recorded - 1) / SPEED) + HOLD;
    }

    /** The recorded time shown at this tick of the playback. */
    static double timeAt(int playTick, int recorded) {
        return Math.min(playTick * SPEED, Math.max(0, recorded - 1));
    }

    /**
     * The picture at a recorded time between two frames, smoothly in between. People missing from
     * one of the two frames are taken as they are in the other.
     */
    static Frame at(List<Frame> frames, double time) {
        if (frames.isEmpty()) {
            throw new IllegalArgumentException("no frames");
        }
        double clamped = Math.clamp(time, 0, frames.size() - 1);
        int index = (int) Math.floor(clamped);
        if (index >= frames.size() - 1) {
            return frames.getLast();
        }
        double t = clamped - index;
        Frame a = frames.get(index);
        Frame b = frames.get(index + 1);
        Map<UUID, Pose> people = new HashMap<>();
        for (Map.Entry<UUID, Pose> entry : a.people().entrySet()) {
            Pose next = b.people().get(entry.getKey());
            people.put(entry.getKey(), next == null ? entry.getValue() : lerp(entry.getValue(), next, t));
        }
        for (Map.Entry<UUID, Pose> entry : b.people().entrySet()) {
            people.putIfAbsent(entry.getKey(), entry.getValue());
        }
        return new Frame(lerp(a.ball(), b.ball(), t), people);
    }

    static Vec3 lerp(Vec3 a, Vec3 b, double t) {
        return a.plus(b.minus(a).times(t));
    }

    private static Pose lerp(Pose a, Pose b, double t) {
        return new Pose(
                lerp(a.feet(), b.feet(), t),
                lerpAngle(a.yaw(), b.yaw(), t),
                (float) (a.pitch() + (b.pitch() - a.pitch()) * t),
                t < 0.5 ? a.armsUp() : b.armsUp());
    }

    /** Turns the short way round between two yaws in degrees. */
    static float lerpAngle(float from, float to, double t) {
        double diff = ((to - from) % 360 + 540) % 360 - 180;
        return (float) (from + diff * t);
    }

    /**
     * Where the side camera stands for a ball at this spot: beside the court, a little above, and
     * following the ball along the court.
     */
    static Vec3 cameraFor(Vec3 ball) {
        double z = Math.clamp(ball.z() * 0.6, -12.0, 12.0);
        return new Vec3(CourtPlan.WALL_X - 1.5, 6.5, z);
    }
}
