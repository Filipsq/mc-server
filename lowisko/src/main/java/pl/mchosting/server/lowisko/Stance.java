package pl.mchosting.server.lowisko;

import java.util.EnumMap;
import java.util.Map;
import org.joml.Math;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * How the double of an angler stands in a fight ({@link Twin}): the legs against the planks, the body against the pull and both
 * hands on a rod that bends towards the fish. Whatever is asked of it comes on springs, so nothing ever starts or stops at once.
 *
 * <p>Everything is counted in pixels of a skin from the middle between the feet: z goes to the fish, y up and x to the left of the
 * angler. Angles are degrees; to the right and up are positive.
 */
final class Stance {

    /** Blocks of one pixel of a player in the game. */
    static final float PIXEL = 0.9375f / 16;

    /** Pieces of a rod, and where they begin, in pixels from the end of its grip; as in resourcepack/lowisko_twin.py. */
    static final int PIECES = 5;

    private static final int[] JOINTS = {0, 14, 20, 26, 32, 39};

    /** How much of the whole bend every joint of the rod takes; it is thinner towards the tip. */
    private static final float[] SOFT = {0, 0.16f, 0.24f, 0.28f, 0.32f};

    private static final int LEG = 6;
    private static final int UPPER = 4;
    private static final int LOWER = 5;

    /** An arm is never pulled longer than this. */
    private static final float STRETCH = 1.18f;

    /** Where the hands hold the rod, and where its reel is with the crank on the right. */
    private static final float GRIP = 5;

    private static final float FORE = 13;
    private static final float REEL = 11.5f;

    /** How far from the middle of the body the open hand is that shows a fish. */
    static final float SHOWS = 14;

    /**
     * What the angler does with their body.
     *
     * @param lean degrees that the body leans back
     * @param twist degrees that it is turned to the right
     * @param tilt degrees that it hangs over to the right
     * @param drop pixels that it sinks into the knees
     * @param back pixels that it is behind its feet
     * @param stride pixels between the feet
     * @param yaw degrees that the rod points to the right
     * @param pitch degrees that it points up
     * @param bend degrees that the pull bends it
     * @param reach pixels that the rod is away from the belly
     * @param nod degrees that the head looks up
     */
    record Pose(
            double lean,
            double twist,
            double tilt,
            double drop,
            double back,
            double stride,
            double yaw,
            double pitch,
            double bend,
            double reach,
            double nod) {

        private double[] all() {
            return new double[] {lean, twist, tilt, drop, back, stride, yaw, pitch, bend, reach, nod};
        }
    }

    /** Waiting for what the fish does next. */
    static final Pose READY = new Pose(8, 0, 0, 1.2, 1, 8, 0, 46, 22, 0, -8);

    /** How fast every number of a pose follows, and how soon it stops swinging. */
    private static final double[] STIFF = {0.17, 0.26, 0.2, 0.22, 0.2, 0.2, 0.34, 0.34, 0.34, 0.24, 0.25};

    private static final double CALM = 0.58;

    private final double shoulder;
    private final double[] now = READY.all();
    private final double[] speed = new double[now.length];
    private double[] goal = READY.all();

    /** Turns of the crank, those it still has to make, and whether the right hand is on it. */
    private double crank;

    private double owed;

    private double onCrank;
    private boolean reels;

    /** Which hand shows what was caught, 1 the right one, -1 the left one and 0 none, and how far it is on its way. */
    private int shows;

    private double shown;
    private double trembles;
    private int ticks;

    private final Map<Skin.Limb, Matrix4f> limbs = new EnumMap<>(Skin.Limb.class);
    private final Matrix4f[] rod = new Matrix4f[PIECES];
    private final Vector3f tip = new Vector3f();
    private final Vector3f pull = new Vector3f(0, -0.3f, 1);

    Stance(boolean slim) {
        shoulder = slim ? 5.5 : 6;
        lay();
    }

    void take(Pose pose) {
        goal = pose.all();
    }

    /** A sudden push that the springs take back. */
    void jolt(double lean, double yaw, double pitch, double bend) {
        speed[0] += lean;
        speed[6] += yaw;
        speed[7] += pitch;
        speed[8] += bend;
    }

    /** The right hand turns the crank as long as this is on. */
    void reels(boolean on) {
        reels = on;
    }

    /**
     * One hand lets the rod go and shows what was caught.
     *
     * @param side 1 the right hand, -1 the left one
     */
    void shows(int side) {
        shows = side;
    }

    /** One click of the reel. */
    void wind(double turns) {
        owed += turns;
    }

    /** How much everything shakes under the pull, 0 to 1. */
    void trembles(double much) {
        trembles = much;
    }

    /**
     * Where the line goes.
     *
     * @param place in pixels, as everything here
     */
    void tick(Vector3fc place) {
        ticks++;
        for (int i = 0; i < now.length; i++) {
            speed[i] = (speed[i] + (goal[i] - now[i]) * STIFF[i]) * CALM;
            now[i] += speed[i];
        }
        onCrank += ((reels ? 1 : 0) - onCrank) * 0.35;
        shown += ((shows == 0 ? 0 : 1) - shown) * 0.2;
        crank += owed * 0.3;
        owed *= 0.7;
        pull.set(place).sub(tip);
        if (pull.lengthSquared() < 1) {
            pull.set(0, 0, 1);
        }
        pull.normalize();
        lay();
    }

    private void lay() {
        double shake = trembles * java.lang.Math.sin(ticks * 2.4);
        float lean = (float) (now[0] + shake * 1.2);
        float twist = (float) now[1];
        float tilt = (float) now[2];
        Vector3f hips = new Vector3f(
                (float) (-now[2] * 0.06), (float) (12 - now[3] - shake * 0.12), (float) (-now[4] - now[5] * 0.05));
        // Turned to the side, bent back and hanging over, in this order from the outside in.
        Matrix3f body = new Matrix3f().rotateY(-rad(twist)).rotateX(-rad(lean)).rotateZ(rad(tilt));
        put(Skin.Limb.BODY, hips, body);
        Vector3f neck = body.transform(new Vector3f(0, 12, 0)).add(hips);
        Matrix3f look = new Matrix3f()
                .rotateY(-rad((float) (twist * 0.35 + now[6] * 0.4)))
                .rotateX(-rad((float) now[10]))
                .rotateZ(rad(tilt * 0.35f));
        put(Skin.Limb.HEAD, neck, look);

        // The end of the grip sits against the belly.
        Vector3f butt = body.transform(new Vector3f(0, 3, 3 + (float) now[9])).add(hips);
        float yaw = rad((float) (now[6] + shake * 0.8));
        float pitch = rad((float) (now[7] + shake * 1.6));
        Vector3f along =
                new Vector3f(-Math.cos(pitch) * Math.sin(yaw), Math.sin(pitch), Math.cos(pitch) * Math.cos(yaw));
        Vector3f above =
                new Vector3f(Math.sin(pitch) * Math.sin(yaw), Math.cos(pitch), -Math.sin(pitch) * Math.cos(yaw));
        Vector3f straight = new Vector3f(along);
        Vector3f right = new Vector3f(along).cross(above);
        Vector3f place = new Vector3f(butt);
        double bend = java.lang.Math.max(0, now[8] + shake * 2.5);
        for (int i = 0; i < PIECES; i++) {
            if (SOFT[i] > 0) {
                lean(along, above, (float) (bend * SOFT[i]));
            }
            rod[i] = matrix(place, basis(above, along));
            place.fma(JOINTS[i + 1] - JOINTS[i], along);
        }
        tip.set(place);

        Vector3f grip = new Vector3f(butt).fma(GRIP, straight);
        double angle = crank * java.lang.Math.PI * 2;
        Vector3f wheel = new Vector3f(butt)
                .fma(REEL + 2.2f * (float) java.lang.Math.cos(angle), straight)
                .fma(4, right)
                .fma(-4.5f + 2.2f * (float) java.lang.Math.sin(angle), new Vector3f(right).cross(straight));
        grip.lerp(wheel, (float) onCrank);
        Vector3f fore = new Vector3f(butt).fma(FORE, straight);
        if (shows != 0) {
            Vector3f open =
                    body.transform(new Vector3f(-shows * SHOWS, -3.2f, 4.5f)).add(neck);
            (shows > 0 ? grip : fore).lerp(open, (float) shown);
        }
        arm(false, body, neck, grip);
        arm(true, body, neck, fore);

        float ahead = (float) (now[5] * 0.55);
        float behind = (float) (-now[5] * 0.45);
        leg(true, body, hips, new Vector3f(3.2f, 0, ahead));
        leg(false, body, hips, new Vector3f(-3.4f, 0, behind));
    }

    /** Turns a direction towards the pull by an angle, but never beyond it. */
    private void lean(Vector3f along, Vector3f above, float degrees) {
        float between = along.angle(pull);
        float angle = Math.min(rad(degrees), between * 0.6f);
        if (angle < 1e-4f) {
            return;
        }
        Vector3f axis = new Vector3f(along).cross(pull);
        if (axis.lengthSquared() < 1e-8f) {
            return;
        }
        axis.normalize();
        along.rotateAxis(angle, axis.x, axis.y, axis.z).normalize();
        above.rotateAxis(angle, axis.x, axis.y, axis.z).normalize();
    }

    private void arm(boolean left, Matrix3f body, Vector3f neck, Vector3f hand) {
        float side = left ? 1 : -1;
        Vector3f from =
                body.transform(new Vector3f((float) shoulder * side, -2, 0)).add(neck);
        // The shoulder goes a little with the hand.
        Vector3f way = new Vector3f(hand).sub(from);
        float far = way.length();
        if (far > UPPER + LOWER) {
            from.fma(Math.min(2, far - UPPER - LOWER) / far, way);
        }
        limb(
                left ? Skin.Limb.LEFT_ARM : Skin.Limb.RIGHT_ARM,
                left ? Skin.Limb.LEFT_HAND : Skin.Limb.RIGHT_HAND,
                from,
                hand,
                UPPER,
                LOWER,
                new Vector3f(0.75f * side, -1, -0.35f),
                -1);
    }

    private void leg(boolean left, Matrix3f body, Vector3f hips, Vector3f foot) {
        float side = left ? 1 : -1;
        // The hips turn with the body, but only half as much.
        Vector3f from = body.transform(new Vector3f(2 * side, 0, 0))
                .mul(0.5f)
                .add(side, 0, 0)
                .add(hips);
        limb(
                left ? Skin.Limb.LEFT_THIGH : Skin.Limb.RIGHT_THIGH,
                left ? Skin.Limb.LEFT_SHIN : Skin.Limb.RIGHT_SHIN,
                from,
                foot,
                LEG,
                LEG,
                new Vector3f(0.3f * side, 0.1f, 1),
                1);
    }

    /**
     * Two bones from a joint to a place, with the joint between them pushed out to one side.
     *
     * @param out where the middle joint goes
     * @param front whether the front of the limb is on that side (1, a knee) or on the other one (-1, an elbow)
     */
    private void limb(
            Skin.Limb first, Skin.Limb second, Vector3f from, Vector3f to, float a, float b, Vector3f out, int front) {
        Vector3f way = new Vector3f(to).sub(from);
        float far = Math.max(1, way.length());
        way.div(far);
        float longer = Math.clamp(1, STRETCH, far / ((a + b) * 0.999f));
        float upper = a * longer;
        float lower = b * longer;
        float reach = Math.min(far, (upper + lower) * 0.999f);
        float along = (upper * upper + reach * reach - lower * lower) / (2 * reach);
        float aside = Math.sqrt(Math.max(0, upper * upper - along * along));
        Vector3f side = new Vector3f(out).fma(-out.dot(way), way);
        if (side.lengthSquared() < 1e-6f) {
            side.set(0, 0, 1).fma(-way.z, way);
        }
        side.normalize();
        Vector3f middle = new Vector3f(from).fma(along, way).fma(aside, side);
        Vector3f end = new Vector3f(from).fma(reach, way);
        Vector3f face = new Vector3f(side).mul(front);
        limbs.put(
                first,
                matrix(from, hanging(new Vector3f(middle).sub(from), face)).scale(1, longer, 1));
        // A little smaller, so that the two never flicker where they lie in each other.
        limbs.put(
                second,
                matrix(middle, hanging(new Vector3f(end).sub(middle), face)).scale(0.985f, longer, 0.985f));
    }

    /** A part that hangs along a bone. */
    private static Matrix3f hanging(Vector3f bone, Vector3f face) {
        Vector3f up = new Vector3f(bone).normalize().negate();
        Vector3f ahead = new Vector3f(face).fma(-face.dot(up), up);
        if (ahead.lengthSquared() < 1e-6f) {
            ahead.set(0, 0, 1).fma(-up.z, up);
        }
        return basis(up, ahead.normalize());
    }

    private static Matrix3f basis(Vector3f up, Vector3f ahead) {
        return new Matrix3f()
                .setColumn(0, new Vector3f(up).cross(ahead))
                .setColumn(1, up)
                .setColumn(2, ahead);
    }

    private void put(Skin.Limb limb, Vector3f place, Matrix3f turned) {
        limbs.put(limb, matrix(place, turned));
    }

    private static Matrix4f matrix(Vector3f place, Matrix3f turned) {
        return new Matrix4f()
                .translation(place.x * PIXEL, place.y * PIXEL, place.z * PIXEL)
                .mul(new Matrix4f().set(turned))
                .scale(PIXEL * 16);
    }

    private static float rad(float degrees) {
        return degrees * 0.017453292f;
    }

    /** Where a part of the body is, for a display between the feet that looks at the fish. */
    Matrix4f limb(Skin.Limb limb) {
        return new Matrix4f(limbs.get(limb));
    }

    Matrix4f rod(int piece) {
        return new Matrix4f(rod[piece]);
    }

    /** The tip of the rod, in pixels. */
    Vector3f tip() {
        return new Vector3f(tip);
    }
}
