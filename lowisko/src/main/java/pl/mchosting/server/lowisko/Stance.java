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

    /** Where a hand holds it that has it alone. */
    private static final float ALONE = 6;

    /** Pixels from the hips to the ground when nothing is bent. */
    private static final float LEGS = 12;

    /** Degrees that the shoulders turn against the legs in a run. */
    private static final float SHOULDERS = 9;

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
     * @param aside pixels that the end of its grip is to the right of the middle
     * @param look degrees that the head looks to the right, besides what the body and the rod do with it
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
            double nod,
            double aside,
            double look) {

        /** With the rod in front of the belly. */
        Pose(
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
            this(lean, twist, tilt, drop, back, stride, yaw, pitch, bend, reach, nod, 0, 0);
        }

        private double[] all() {
            return new double[] {lean, twist, tilt, drop, back, stride, yaw, pitch, bend, reach, nod, aside, look};
        }
    }

    /** Waiting for what the fish does next. */
    static final Pose READY = new Pose(8, 0, 0, 1.2, 1, 8, 0, 46, 22, 0, -8);

    /** How fast every number of a pose follows, and how soon it stops swinging. */
    private static final double[] STIFF = {0.17, 0.26, 0.2, 0.22, 0.2, 0.2, 0.34, 0.34, 0.34, 0.24, 0.25, 0.24, 0.2};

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

    /** Which hand is not at the rod, 1 the right one and -1 the left one, how far it is on its way and where it goes. */
    private int free = 1;

    private boolean lets;
    private double away;
    private final Vector3f open = new Vector3f();
    private boolean holds;

    /** Where that hand is, and where it was when it began to go with the body or stopped that; how much of this is left. */
    private final Vector3f hand = new Vector3f();

    private final Vector3f before = new Vector3f();
    private double turns;

    /** The way on which it comes running, or null when it stands. */
    private Runup comes;

    /** How high it is in the air. */
    private double hop;

    private double trembles;
    private int ticks;

    private final Map<Skin.Limb, Matrix4f> limbs = new EnumMap<>(Skin.Limb.class);
    private final Matrix4f[] rod = new Matrix4f[PIECES];
    private final Vector3f tip = new Vector3f();
    private final Vector3f pull = new Vector3f(0, -0.3f, 1);

    /** From the place between its feet to the one where the fight is. */
    private final Matrix4f root = new Matrix4f();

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
     * One hand lets the rod go and moves with the body.
     *
     * @param side 1 the right hand, -1 the left one
     * @param place where it goes, counted from the neck
     */
    void opens(int side, Vector3fc place) {
        lets(side, place, false);
    }

    /**
     * One hand lets the rod go and stays at a place, whatever the body does.
     *
     * @param side 1 the right hand, -1 the left one
     */
    void holds(int side, Vector3fc place) {
        lets(side, place, true);
    }

    private void lets(int side, Vector3fc place, boolean stays) {
        if (side != free && away > 0.05) {
            return; // the other one has to be back first
        }
        free = side;
        // From one place to the other it goes, it does not jump.
        boolean there = lets && away > 0.05;
        if (there && stays != holds) {
            before.set(hand);
            turns = 1;
        }
        open.lerp(place, there && stays == holds ? 0.4f : 1);
        holds = stays;
        lets = true;
    }

    /** Both hands are at the rod. */
    void grips() {
        lets = false;
    }

    /** It is in the air, so many pixels. */
    void hops(double high) {
        hop = high;
    }

    /** From now on it comes running on this way, and it already runs like this. */
    void comes(Runup way, Pose pose) {
        comes = way;
        take(pose);
        System.arraycopy(goal, 0, now, 0, now.length);
        lay();
    }

    /** The place between its feet, in blocks from the one where the fight is. */
    Vector3f at() {
        return root.getTranslation(new Vector3f());
    }

    /** Whether it is still on its way. */
    boolean runs() {
        return comes != null;
    }

    /** Whether it has its heels in the ground, at the end of its way. */
    boolean brakes() {
        return comes != null && comes.brakes();
    }

    /** Whether a foot has come down right now. */
    boolean steps() {
        return comes != null && comes.steps();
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
        away += ((lets ? 1 : 0) - away) * 0.28;
        turns *= 0.66;
        crank += owed * 0.3;
        owed *= 0.7;
        if (comes != null && !comes.tick()) {
            comes = null;
            grips();
        }
        pull.set(place).mul(PIXEL);
        new Matrix4f(root).invert().transformPosition(pull).div(PIXEL).sub(tip);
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
                (float) (-now[2] * 0.06), (float) (LEGS - now[3] - shake * 0.12), (float) (-now[4] - now[5] * 0.05));
        float runs = comes == null ? 0 : (float) comes.runs();
        root.identity();
        if (comes != null) {
            Vector3f at = comes.at().mul(PIXEL);
            root.translation(at).rotateY(-rad((float) comes.heading()));
            hips.y += runs * (float) comes.bounce();
            twist += runs * SHOULDERS * (float) comes.swing();
            double swing = comes.swing();
            opens(-1, new Vector3f(6.4f, (float) (-8 + 1.8 * swing), (float) (1 + 5.5 * swing)));
            if (comes.brakes()) {
                grips();
            }
        }
        root.translateLocal(0, (float) hop * PIXEL, 0);
        // Turned to the side, bent back and hanging over, in this order from the outside in.
        Matrix3f body = new Matrix3f().rotateY(-rad(twist)).rotateX(-rad(lean)).rotateZ(rad(tilt));
        put(Skin.Limb.BODY, hips, body);
        Vector3f neck = body.transform(new Vector3f(0, 12, 0)).add(hips);
        Matrix3f look = new Matrix3f()
                .rotateY(-rad((float) (twist * 0.35 + now[6] * 0.4 * (1 - away) + now[12])))
                .rotateX(-rad((float) now[10]))
                .rotateZ(rad(tilt * 0.35f));
        put(Skin.Limb.HEAD, neck, look);

        // The end of the grip sits against the belly.
        Vector3f butt = body.transform(new Vector3f((float) -now[11], 3, 3 + (float) now[9]))
                .add(hips);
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
        if (away > 1e-3) {
            Vector3f alone = new Vector3f(butt).fma(ALONE, straight);
            Vector3f goes = holds
                    ? new Vector3f(open)
                    : body.transform(new Vector3f(open)).add(neck);
            hand.set(goes.lerp(before, (float) turns));
            (free > 0 ? fore : grip).lerp(alone, (float) away);
            (free > 0 ? grip : fore).lerp(goes, (float) away);
        }
        arm(false, body, neck, grip);
        arm(true, body, neck, fore);

        // In the air the feet come up a little to the body, the one behind more.
        Vector3f ahead = new Vector3f(3.2f, (float) (hop * 0.25), (float) (now[5] * 0.55));
        Vector3f behind = new Vector3f(-3.4f, (float) (hop * 0.55), (float) (-now[5] * 0.45 - hop * 0.5));
        if (comes != null) {
            ahead.lerp(comes.foot(true), runs);
            behind.lerp(comes.foot(false), runs);
        }
        leg(true, body, hips, ahead);
        leg(false, body, hips, behind);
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
        return new Matrix4f(root).mul(limbs.get(limb));
    }

    Matrix4f rod(int piece) {
        return new Matrix4f(root).mul(rod[piece]);
    }

    /** The tip of the rod, in pixels. */
    Vector3f tip() {
        return root.transformPosition(new Vector3f(tip).mul(PIXEL)).div(PIXEL);
    }
}
