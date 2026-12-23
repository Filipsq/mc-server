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
        Stance.Foot[] feet = {s.right, s.left, s.foreRight, s.foreLeft, s.midRight, s.midLeft};
        // On six legs every knee points where its foot looks: to the side.
        boolean six = legs[4][0] >= 0;
        for (int i = 0; i < legs.length; i++)
            if (legs[i][0] >= 0) leg(out, legs[i], feet[i], !six && (i == 2 || i == 3), s.arms);
        // What hangs from a leg or is held in a hand goes where the hand went.
        for (int i = 0; i < out.length; i++) if (carried[i]) out[i] = place(out, i, s);
        return out;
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
     * @param front a front leg: its elbow points backwards, where a knee points ahead
     * @param free the limb may reach any way (arms, a kneeling leg): an elbow hangs down, back and outwards, and the
     *     bones turn with the bend of the limb
     */
    private void leg(Placed[] out, int[] leg, Stance.Foot goal, boolean front, boolean free) {
        Placed hip = out[leg[0]];
        float upper = bones.get(leg[1]).joint.length();
        float lower = bones.get(leg[2]).joint.length();
        Vector3f way = new Vector3f(goal.x(), goal.y(), goal.z()).sub(hip.at);
        float far = Math.clamp(way.length(), Math.abs(upper - lower) + .1f, (upper + lower) * .998f);
        way.normalize();
        // A knee points forward and a little to the side the foot is turned to.
        Vector3f ahead = new Vector3f((float) Math.sin(goal.yaw()), 0, (float) Math.cos(goal.yaw()));
        Vector3f knee = new Vector3f(ahead).fma(-ahead.dot(way), way).normalize();
        if (free && front) {
            Vector3f hang = new Vector3f(Math.signum(hip.at.x) * .5f, -.8f, -.5f);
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
