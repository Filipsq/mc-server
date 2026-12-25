package pl.mchosting.server.legendy.rig;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The bones of a boss: a tree of joints read from the table {@code resourcepack/legendy_rigs.py} writes. Turns a
 * {@link Stance} into the place and turn of every bone. Two-boned legs are solved backwards from the feet, so a foot
 * that stands on the floor stays there while the hips move.
 *
 * <p>Pure math in model units (16 to {@link #scale()} blocks) with the creature facing +z.
 */
public final class Rig {
    /** One bone: its parent's index (-1 for the root) and its joint, seen from the parent's joint. */
    public record Bone(String name, int parent, Vector3f joint) {}

    /** Where a bone's joint is and how the bone is turned, both seen from the feet of the creature. */
    public record Placed(Vector3f at, Quaternionf turn) {}

    /** How far under the wrist the handle runs through a closed fist, along the z axis of the hand. */
    public static final float PALM = 2.2f;
    /** The least room between two hands on one handle. */
    private static final float APART = 4.4f;

    private final List<Bone> bones;
    private final float scale;
    /** Names of the bones of a leg: hind, front (of a creature on four or six), middle (on six). */
    private static final String[][] LEGS = {
        {"thigh", "shin", "foot"}, {"upper", "lower", "paw"}, {"mid", "midshin", "midfoot"}
    };

    /** Two-boned legs, right and left of each pair of {@link #LEGS}; -1 where the creature has none. */
    private final int[][] legs = new int[6][];
    /** Bones that hang from a leg without being part of it. */
    private final boolean[] carried;
    /** The links of a neck that can hold its head in one place ({@link Stance#reach}) and the head; empty without. */
    private final int[] neck;

    private Rig(List<Bone> bones, float scale) {
        this.bones = List.copyOf(bones);
        this.scale = scale;
        for (int i = 0; i < legs.length; i++) {
            String[] leg = LEGS[i / 2];
            String end = i % 2 == 0 ? "_r" : "_l";
            legs[i] = new int[] {index(leg[0] + end), index(leg[1] + end), index(leg[2] + end)};
        }
        carried = new boolean[bones.size()];
        for (int i = 0; i < carried.length; i++) {
            int bone = i, parent = bones.get(i).parent;
            boolean own = Arrays.stream(legs).flatMapToInt(Arrays::stream).anyMatch(b -> b == bone);
            boolean leg = Arrays.stream(legs).flatMapToInt(Arrays::stream).anyMatch(b -> b == parent);
            carried[i] = !own && parent >= 0 && (leg || carried[parent]);
        }
        List<Integer> links = new ArrayList<>();
        for (int i = 1; index("neck" + i) >= 0; i++) links.add(index("neck" + i));
        links.add(index("head"));
        neck = links.stream().mapToInt(Integer::intValue).toArray();
    }

    /** Reads a bone table. {@code scale s} comes first, then one {@code bone parent x y z} per line, parents first. */
    public static Rig parse(List<String> lines) {
        List<Bone> bones = new ArrayList<>();
        float scale = 1;
        for (String raw : lines) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] w = line.split("\\s+");
            if (w[0].equals("scale")) {
                scale = Float.parseFloat(w[1]);
                continue;
            }
            int parent = -1;
            for (int i = 0; i < bones.size(); i++) if (bones.get(i).name.equals(w[1])) parent = i;
            if (parent < 0 && !w[1].equals("-")) throw new IllegalArgumentException("Unknown parent bone: " + line);
            bones.add(new Bone(
                    w[0],
                    parent,
                    new Vector3f(Float.parseFloat(w[2]), Float.parseFloat(w[3]), Float.parseFloat(w[4]))));
        }
        return new Rig(bones, scale);
    }

    public List<Bone> bones() {
        return bones;
    }

    /** Blocks per 16 model units. */
    public float scale() {
        return scale;
    }

    /** The index of a bone, or -1 when this creature has no such bone. */
    public int index(String name) {
        for (int i = 0; i < bones.size(); i++) if (bones.get(i).name.equals(name)) return i;
        return -1;
    }

    /** Places every bone for a stance, in the order of {@link #bones()}. */
    public Placed[] solve(Stance s) {
        Placed[] out = new Placed[bones.size()];
        for (int i = 0; i < out.length; i++) out[i] = place(out, i, s);
        if (s.reach != null) stretch(out, s);
        Stance.Foot[] feet = {s.right, s.left, s.foreRight, s.foreLeft, s.midRight, s.midLeft};
        // On six legs every knee points where its foot looks: to the side.
        boolean six = legs[4][0] >= 0;
        for (int i = 0; i < legs.length; i++)
            if (legs[i][0] >= 0) {
                if (i == 2 && s.gripRight != null) hold(out, legs[2], s.gripRight, null, s);
                else if (i == 3 && s.gripLeft != null) {
                    // Whatever the left hand pulls closer, the right one follows if it holds the same thing.
                    boolean shared = s.gripRight != null && s.gripRight.bone().equals(s.gripLeft.bone());
                    for (int k = 0;
                            k < 6 && hold(out, legs[3], s.gripLeft, shared ? s.gripRight : null, s) && shared;
                            k++) hold(out, legs[2], s.gripRight, null, s);
                } else leg(out, legs[i], feet[i], !six && (i == 2 || i == 3), s.arms, s);
            }
        // What hangs from a leg or is held in a hand goes where the hand went.
        for (int i = 0; i < out.length; i++) if (carried[i]) out[i] = place(out, i, s);
        return out;
    }

    /** Pulls the neck, as the stance bends it, so that its last joint is where the head is held. */
    private void stretch(Placed[] out, Stance s) {
        int n = neck.length;
        Vector3f[] at = new Vector3f[n];
        float[] length = new float[n];
        for (int i = 0; i < n; i++) {
            at[i] = new Vector3f(out[neck[i]].at);
            if (i > 0) length[i] = bones.get(neck[i]).joint.length();
        }
        Vector3f root = new Vector3f(at[0]);
        for (int round = 0; round < 16; round++) {
            at[n - 1].set(s.reach);
            for (int i = n - 2; i >= 0; i--) apart(at[i + 1], at[i], length[i + 1]);
            at[0].set(root);
            for (int i = 1; i < n; i++) apart(at[i - 1], at[i], length[i]);
        }
        // Every link turns as little as it can against the one before, so the neck never twists.
        Vector3f up = bones.get(neck[0]).parent < 0
                ? new Vector3f(0, 1, 0)
                : out[bones.get(neck[0]).parent].turn.transform(new Vector3f(0, 1, 0));
        for (int i = 0; i < n - 1; i++) {
            Vector3f z = new Vector3f(at[i + 1]).sub(at[i]).normalize();
            up = new Vector3f(up).fma(-up.dot(z), z).normalize();
            Vector3f x = new Vector3f(up).cross(z);
            out[neck[i]] = new Placed(at[i], new Quaternionf().setFromNormalized(new Matrix3f(x, up, z)));
        }
        int head = neck[n - 1];
        for (int i = head; i < out.length; i++) {
            if (i == head) out[i] = new Placed(at[n - 1], place(out, i, s).turn);
            else if (hangs(i, head)) out[i] = place(out, i, s);
        }
    }

    /** Whether a bone is carried by another one, directly or not. */
    private boolean hangs(int bone, int from) {
        for (int i = bones.get(bone).parent; i >= 0; i = bones.get(i).parent) if (i == from) return true;
        return false;
    }

    /** Moves a point along the line to another one until they are {@code length} apart. */
    private static void apart(Vector3f fixed, Vector3f moved, float length) {
        Vector3f way = new Vector3f(moved).sub(fixed);
        moved.set(fixed).fma(length / Math.max(1e-4f, way.length()), way);
    }

    private Placed place(Placed[] out, int i, Stance s) {
        Bone bone = bones.get(i);
        Vector3f at = s.shifted(bone.name).add(bone.joint);
        Quaternionf turn = s.turn(bone.name);
        if (bone.parent < 0) return new Placed(at.add(s.x, s.y, s.z), turn);
        Placed parent = out[bone.parent];
        parent.turn.transform(at).add(parent.at);
        if (!s.isFree(bone.name)) turn.premul(parent.turn);
        return new Placed(at, turn);
    }

    /**
     * Closes a hand around a handle, coming from the side of the shoulder. What is out of reach is pulled closer; a
     * second hand first slides along the handle towards the other one.
     *
     * @param first what the other hand holds, if it is the same handle
     * @return whether it had to be pulled closer
     */
    private boolean hold(Placed[] out, int[] arm, Stance.Grip grip, Stance.Grip first, Stance s) {
        int index = index(grip.bone());
        Placed held = out[index];
        Vector3f shoulder = out[arm[0]].at;
        float reach =
                (bones.get(arm[1]).joint.length() + bones.get(arm[2]).joint.length()) * .985f;
        float along = grip.along();
        Hand hand = hand(held, along, shoulder);
        if (first != null) {
            float side = Math.signum(along - first.along());
            while (hand.wrist.distance(shoulder) > reach && (along - first.along()) * side > APART) {
                along -= side * .4f;
                hand = hand(held, along, shoulder);
            }
        }
        boolean pulled = hand.wrist.distance(shoulder) > reach;
        if (pulled) {
            Vector3f back = new Vector3f(shoulder).sub(hand.wrist);
            back.mul(1 - reach / back.length());
            held.at.add(back);
            hand.wrist.add(back);
        }
        leg(out, arm, new Stance.Foot(hand.wrist.x, hand.wrist.y, hand.wrist.z, 0, 0), true, true, s);
        out[arm[2]] = new Placed(out[arm[2]].at, hand.turn);
        return pulled;
    }

    private record Hand(Vector3f wrist, Quaternionf turn) {}

    private static Hand hand(Placed held, float along, Vector3f shoulder) {
        Vector3f fist = held.turn.transform(new Vector3f(0, 0, along)).add(held.at);
        Vector3f way = new Quaternionf(held.turn).conjugate().transform(new Vector3f(shoulder).sub(fist));
        Quaternionf turn = new Quaternionf(held.turn).rotateZ((float) Math.atan2(-way.x, way.y));
        return new Hand(turn.transform(new Vector3f(0, PALM, 0)).add(fist), turn);
    }

    /**
     * @param front a front leg: its elbow points backwards, where a knee points ahead
     * @param free the limb may reach any way (arms, a kneeling leg): an elbow points where the stance says, and
     *     the bones turn with the bend of the limb
     */
    private void leg(Placed[] out, int[] leg, Stance.Foot goal, boolean front, boolean free, Stance s) {
        Placed hip = out[leg[0]];
        float upper = bones.get(leg[1]).joint.length();
        float lower = bones.get(leg[2]).joint.length();
        Vector3f way = new Vector3f(goal.x(), goal.y(), goal.z()).sub(hip.at);
        float far = Math.clamp(way.length(), Math.abs(upper - lower) + .1f, (upper + lower) * .998f);
        way.normalize();
        // A knee points forward and a little to the side the foot is turned to; on six legs it may also point up.
        Vector3f ahead = new Vector3f((float) Math.sin(goal.yaw()), 0, (float) Math.cos(goal.yaw()));
        Vector3f bends = new Vector3f(ahead).add(0, s.knees, 0);
        Vector3f knee = bends.fma(-bends.dot(way), way).normalize();
        if (free && front) {
            // Outwards is away from the middle of the body, which may lean to the side.
            Vector3f hang = new Vector3f(Math.signum(hip.at.x - s.x) * s.elbowX, s.elbowY, s.elbowZ);
            knee = hang.fma(-hang.dot(way), way).normalize();
            ahead = new Vector3f(knee).negate();
        } else if (free) {
            ahead = new Vector3f(knee);
        } else if (front) knee.negate();
        float cos = Math.clamp((upper * upper + far * far - lower * lower) / (2 * upper * far), -1, 1);
        float sin = (float) Math.sqrt(1 - cos * cos);
        Vector3f middle =
                new Vector3f(way).mul(cos * upper).fma(sin * upper, knee).add(hip.at);
        Vector3f sole = new Vector3f(way).mul(far).add(hip.at);
        out[leg[0]] = new Placed(hip.at, along(hip.at, middle, ahead));
        out[leg[1]] = new Placed(middle, along(middle, sole, ahead));
        out[leg[2]] = new Placed(sole, new Quaternionf().rotateY(goal.yaw()).rotateX(goal.pitch()));
    }

    /** The turn of a bone that hangs from {@code from} to {@code to} with its front towards {@code front}. */
    private static Quaternionf along(Vector3f from, Vector3f to, Vector3f front) {
        Vector3f y = new Vector3f(from).sub(to).normalize();
        Vector3f z = new Vector3f(front).fma(-front.dot(y), y).normalize();
        Vector3f x = new Vector3f(y).cross(z);
        return new Quaternionf().setFromNormalized(new Matrix3f(x, y, z));
    }
}
