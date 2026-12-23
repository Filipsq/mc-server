package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Shapes and turns that the attacks share. */
final class ShotKit {

    static final Vector3dc UP = new Vector3d(0, 1, 0);

    private static final double LEAST_ASIDE = .01;

    private ShotKit() {}

    /**
     * The way of a shot with this speed, one block long. It is never quite straight up or down, because the attacks
     * turn their pictures to where the shot goes over the ground.
     */
    static Vector3d way(double x, double y, double z) {
        Vector3d way = new Vector3d(x, y, z);
        if (way.lengthSquared() < 1e-9) {
            return new Vector3d(0, 0, 1);
        }
        way.normalize();
        return Math.hypot(way.x, way.z) < LEAST_ASIDE ? new Vector3d(0, way.y, LEAST_ASIDE).normalize() : way;
    }

    /** The side on the right hand of someone who looks along {@code ahead}. */
    static Vector3d right(Vector3dc ahead) {
        Vector3d right = new Vector3d(ahead).cross(UP);
        return right.lengthSquared() < 1e-6 ? new Vector3d(1, 0, 0) : right.normalize();
    }

    /** The turn of a model that looks along {@code ahead} with its back as close to {@code up} as it can be. */
    static Quaternionf facing(Vector3dc ahead, Vector3dc up) {
        Vector3d side = new Vector3d(up).cross(ahead);
        if (side.lengthSquared() < 1e-6) {
            side = right(ahead).negate();
        }
        side.normalize();
        Vector3d back = new Vector3d(ahead).cross(side);
        return new Quaternionf()
                .setFromNormalized(new Matrix3f(
                        (float) side.x,
                        (float) side.y,
                        (float) side.z,
                        (float) back.x,
                        (float) back.y,
                        (float) back.z,
                        (float) ahead.x(),
                        (float) ahead.y(),
                        (float) ahead.z()));
    }

    /** The turn of a model that lies on the ground, like a ring, when its upper side has to look along {@code ahead}. */
    static Quaternionf standing(Vector3dc ahead) {
        return facing(ahead, UP).rotateX((float) (Math.PI / 2));
    }

    /** The turn of a model that stands upright, {@code angle} radians around itself. */
    static Quaternionf turned(double angle) {
        return new Quaternionf().rotationY((float) angle);
    }

    /** From 0 to 1 between two ticks, slow at both ends. */
    static double between(double age, double start, double end) {
        return ease((age - start) / (end - start));
    }

    static double ease(double t) {
        double k = Math.clamp(t, 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** Grows from 0 to 1 and swings a little past it on the way: for things that pop out. */
    static double pop(double t) {
        double k = Math.clamp(t, 0, 1) - 1;
        return 1 + k * k * (2.7 * k + 1.7);
    }

    /** How high something thrown up is, {@code since} ticks after it left the ground for {@code ticks}. */
    static double hop(double since, double height, double ticks) {
        return since <= 0 || since >= ticks ? 0 : height * Math.sin(Math.PI * since / ticks);
    }

    /** Always the same number from 0 to 1 for piece {@code index} of an attack; {@code what} tells its uses apart. */
    static double noise(int index, int what) {
        long mixed = (index * 0x9E3779B97F4A7C15L) ^ (what * 0xC2B2AE3D27D4EB4FL);
        mixed = (mixed ^ (mixed >>> 32)) * 0xD6E8FEB86659FD93L;
        return ((mixed ^ (mixed >>> 32)) >>> 11) * 0x1.0p-53;
    }

    static double mix(double from, double to, double k) {
        return from + (to - from) * k;
    }

    static Vector3d cube(double size) {
        return new Vector3d(size, size, size);
    }

    /** A picture that lies on the ground. */
    static Vector3d flat(double size) {
        return new Vector3d(size, 1, size);
    }

    /** The name of a picture as it fades: whole at 0, gone at 1. */
    static String fading(String model, double gone) {
        int step = (int) (Math.clamp(gone, 0, .999) * 4);
        return step == 0 ? model : model + "_" + step;
    }

    /**
     * The points of a flash of lightning from one place to another: straight pieces, each joint thrown aside by
     * up to {@code wild} blocks.
     */
    static List<Vector3d> zigzag(Vector3dc from, Vector3dc to, int pieces, double wild, Dice dice) {
        List<Vector3d> points = new ArrayList<>();
        points.add(new Vector3d(from));
        for (int i = 1; i < pieces; i++) {
            points.add(new Vector3d(from)
                    .lerp(to, (double) i / pieces)
                    .add(dice.wobble() * wild, dice.wobble() * wild * .5, dice.wobble() * wild));
        }
        points.add(new Vector3d(to));
        return points;
    }

    /**
     * The place {@code behind} blocks back along a path from where it is at {@code time}, so that a body follows
     * its head.
     */
    static Vector3d trailing(DoubleFunction<Vector3d> path, double time, double behind) {
        double step = .1;
        double left = behind;
        Vector3d here = path.apply(time);
        for (double t = time - step; t > time - 60; t -= step) {
            Vector3d next = path.apply(t);
            double way = next.distance(here);
            if (way >= left) {
                return here.lerp(next, way == 0 ? 0 : left / way);
            }
            left -= way;
            here = next;
        }
        return here;
    }

    /** Chance for the attacks; a test gives a fixed one. */
    @FunctionalInterface
    interface Dice {

        /** From 0 to 1. */
        double roll();

        /** From -1 to 1. */
        default double wobble() {
            return roll() * 2 - 1;
        }

        /** Any direction, length up to 1. */
        default Vector3d anywhere() {
            return new Vector3d(wobble(), wobble(), wobble()).mul(.58);
        }
    }
}
