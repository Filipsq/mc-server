package pl.mchosting.server.legendy.vfx;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.combat.Vec;

/**
 * Where the copies of a layer are and how they are turned, as matrices for the game's display entities. Pure maths:
 * the same poses are used in the game and in tests.
 *
 * <p>A pose is written in the frame of the effect: the model's -z is forward, +x right and +y up. {@link #shown}
 * and {@link #block} turn it into what the client needs.
 */
public final class Pose {
    private Pose() {}

    /**
     * Pose of one copy of a layer.
     *
     * @param t 0..1 of the layer's life
     * @param age ticks since the layer began, for wings that keep beating
     * @param size size of the attack in blocks; layers marked as sized scale with it
     * @param pitchUp how far the view points up, for layers that follow the view
     * @param turns how much of the layer's {@code spin} and {@code tumble} is done by now; a projectile keeps turning
     *     past 1 for as long as it flies
     */
    public static Matrix4f of(Layer layer, int copy, double t, double age, double size, float pitchUp, double turns) {
        return of(layer, copy, t, age, size, pitchUp, turns, Turned.PLAIN);
    }

    /** The same for a picture shown with the model that has it turned by {@code quarter} quarters (see {@link Turned}). */
    public static Matrix4f of(
            Layer layer, int copy, double t, double age, double size, float pitchUp, double turns, int quarter) {
        double spin = layer.spin() * turns, tumble = layer.tumble() * turns;
        float s = (float) (layer.sized() ? size : 1);
        double turned = layer.turned(t, age);
        double wide = layer.scale(0, t), high = layer.scale(1, t), deep = layer.scale(2, t);
        Matrix4f m = new Matrix4f();
        if (layer.face()) {
            // A picture that turns to the viewer: its entity already stands on the spot, and what is left happens
            // in the plane of the screen (copies fly apart like the rays of a star).
            m.rotateZ(rad(placed(layer, copy, spin)));
            if (layer.copies() > 1 && !layer.around())
                m.translate(0, (float) (layer.ringAt(t) * (1 + .5 * layer.quirk(copy, 1))) * s, 0);
            m.rotateZ(-rad(layer.roll() + turned + tumble));
            if (quarter != Turned.PLAIN) {
                m.rotateZ(-rad(90 * quarter));
                // The measures of a shape that is stood up are those of the shape lying down.
                if (layer.pitch() == 90) {
                    double up = deep;
                    deep = high;
                    high = up;
                }
                if (quarter % 2 == 1) {
                    double side = high;
                    high = wide;
                    wide = side;
                }
            } else if (layer.pitch() != 0)
                // Shapes drawn lying down are stood up with their pitch so that they can face the viewer too.
                m.rotateX(rad(layer.pitch()));
        } else {
            if (pitchUp != 0) m.rotateX(rad(pitchUp));
            double lift = layer.lift(t) * (1 + .6 * layer.quirk(copy, 5));
            m.translate((float) layer.sideAt(t) * s, (float) (layer.up() + lift), (float) -layer.forwardAt(t) * s);
            if (layer.circles()) {
                double apart = 360.0 / layer.copies() * .4 * layer.quirk(copy, 0);
                m.rotateY(-rad(layer.copyAngle(copy) + apart + spin));
                m.translate(0, 0, (float) (-layer.ringAt(t) * (1 + .35 * layer.quirk(copy, 1))) * s);
            }
            m.rotateY(-rad(layer.yaw() + 40 * layer.quirk(copy, 2)))
                    .rotateX(rad(layer.pitch()))
                    .rotateZ(-rad((layer.roll() + turned) * (1 + .5 * layer.quirk(copy, 3))));
            if (!layer.circles() && spin != 0) m.rotateY(-rad(spin));
            // Pieces that fly apart turn over themselves, every copy from its own starting angle.
            if (layer.tumble() != 0) m.rotateX(rad(tumble + 47.0 * copy));
        }
        float grown = s * (float) (1 + .45 * layer.quirk(copy, 4));
        m.scale((float) wide * grown, (float) high * grown, (float) deep * grown);
        double[] pivot = layer.pivot();
        if (pivot[0] != 0 || pivot[1] != 0 || pivot[2] != 0)
            m.translate((float) -pivot[0], (float) -pivot[1], (float) -pivot[2]);
        return m;
    }

    /** Where the way of a copy points on the screen: the copies of a ring fly apart like the rays of a star. */
    private static double placed(Layer layer, int copy, double spin) {
        return layer.copies() > 1 && !layer.around()
                ? layer.copyAngle(copy) * (1 + .3 * layer.quirk(copy, 0)) + spin
                : spin + 90 * layer.quirk(copy, 3);
    }

    /**
     * How far a copy of a picture that faces the viewer is rolled on the screen, in degrees to the left; the arguments
     * are those of its pose.
     */
    public static double rolled(Layer layer, int copy, double t, double age, double turns) {
        return placed(layer, copy, layer.spin() * turns) - layer.roll() - layer.turned(t, age) - layer.tumble() * turns;
    }

    /**
     * Pose of one copy of a {@link Layer.Anchor#CORD}: a piece of the way from the origin to {@code end}, a point of
     * the model's frame, all copies together as long as the whole way.
     */
    public static Matrix4f along(Layer layer, int copy, Vector3f end) {
        float piece = Math.max(.01f, end.length() / layer.copies());
        return new Matrix4f()
                .rotateY((float) Math.atan2(-end.x, -end.z))
                .rotateX((float) Math.atan2(end.y, Math.hypot(end.x, end.z)))
                .rotateZ(-rad(layer.roll()))
                .translate(0, 0, -piece * (copy + .5f))
                .scale((float) layer.scale(0, 0), (float) layer.scale(1, 0), piece * (float) layer.scale(2, 0));
    }

    /**
     * The pose for an item display. The client turns item models half a circle before drawing them; wrapping the
     * pose in the same turn lets everything be written in the model's own frame.
     */
    public static Matrix4f shown(Matrix4f pose) {
        return new Matrix4f().rotateY((float) Math.PI).mul(pose).rotateY((float) Math.PI);
    }

    /** The pose for a block display, whose block has its corner, not its middle, on the origin. */
    public static Matrix4f block(Matrix4f pose) {
        return new Matrix4f().rotateY((float) Math.PI).mul(pose).translate(-.5f, -.5f, -.5f);
    }

    /** Where a pose puts its model in the world, as an offset from the effect's place when it looks along {@code yaw}. */
    public static Vec at(Matrix4f pose, float yaw) {
        Vector3f v = pose.getTranslation(new Vector3f());
        double angle = Math.toRadians(yaw), sin = Math.sin(angle), cos = Math.cos(angle);
        // Half a turn from the model's frame to the entity's, then the entity's own yaw.
        return new Vec(-v.x * cos + v.z * sin, v.y, -v.z * cos - v.x * sin);
    }

    /**
     * How much of its full size a picture of a hit has, {@code away} blocks from the eyes of the attacker. Enemies that
     * were pulled close would otherwise fill the whole screen with it.
     */
    public static double nearby(double away) {
        return Math.clamp(away / 2.6, .35, 1);
    }

    /** The same for a damage number. A crowd in a melee sends up dozens of them, so they start to shrink further away. */
    public static double legible(double away) {
        return Math.clamp(away / 4, .3, 1);
    }

    private static float rad(double degrees) {
        return (float) Math.toRadians(degrees);
    }
}
