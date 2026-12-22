package pl.mchosting.server.legendy.rig;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.joml.Quaternionf;

/**
 * How a creature holds itself at one moment: the shift of its hips, a turn for every bone (radians, seen from its
 * parent) and where both feet stand. Angles are kept as numbers and not as quaternions, so a whole spin blends
 * the long way round.
 */
public final class Stance {
    /** Where an ankle is, in model units from the middle of the creature on the floor, and how the foot is turned. */
    public record Foot(float x, float y, float z, float pitch, float yaw) {
        Foot towards(Foot to, float t) {
            return new Foot(
                    x + (to.x - x) * t,
                    y + (to.y - y) * t,
                    z + (to.z - z) * t,
                    pitch + (to.pitch - pitch) * t,
                    yaw + (to.yaw - yaw) * t);
        }

        public Foot move(float dx, float dy, float dz) {
            return new Foot(x + dx, y + dy, z + dz, pitch, yaw);
        }

        public Foot pitched(float add) {
            return new Foot(x, y, z, pitch + add, yaw);
        }
    }

    private static final float[] NONE = new float[3];

    private final Map<String, float[]> turns = new HashMap<>();
    /** Shift of the hips in model units. */
    public float x, y, z;
    /** Turn of the whole body around the upright axis, on top of where the boss looks (for spinning attacks). */
    public float spin;

    public Foot right, left;
    /** The front feet of a creature on four legs; null for one on two. */
    public Foot foreRight, foreLeft;

    /** Bones whose turn is seen from the whole creature and not from their parent: a lance keeps its aim. */
    private final Set<String> free = new HashSet<>();

    public Stance(Foot right, Foot left) {
        this.right = right;
        this.left = left;
    }

    public Stance copy() {
        Stance s = new Stance(right, left);
        s.x = x;
        s.y = y;
        s.z = z;
        s.spin = spin;
        s.foreRight = foreRight;
        s.foreLeft = foreLeft;
        s.free.addAll(free);
        turns.forEach((bone, turn) -> s.turns.put(bone, turn.clone()));
        return s;
    }

    /** Sets a bone's turn: forward (nodding), to its left (towards +x) and sideways. */
    public Stance set(String bone, double pitch, double yaw, double roll) {
        turns.put(bone, new float[] {(float) pitch, (float) yaw, (float) roll});
        return this;
    }

    /** Turns a pair of bones as mirror images of each other. */
    public Stance both(String bone, double pitch, double yaw, double roll) {
        return set(bone + "_r", pitch, yaw, roll).set(bone + "_l", pitch, -yaw, -roll);
    }

    public Stance add(String bone, double pitch, double yaw, double roll) {
        float[] t = turns.computeIfAbsent(bone, b -> new float[3]);
        t[0] += (float) pitch;
        t[1] += (float) yaw;
        t[2] += (float) roll;
        return this;
    }

    public Stance hips(double x, double y, double z) {
        this.x = (float) x;
        this.y = (float) y;
        this.z = (float) z;
        return this;
    }

    public Stance spin(double angle) {
        spin = (float) angle;
        return this;
    }

    public Stance feet(Foot right, Foot left) {
        this.right = right;
        this.left = left;
        return this;
    }

    public Stance foreFeet(Foot right, Foot left) {
        foreRight = right;
        foreLeft = left;
        return this;
    }

    /** From now on the turn of this bone is seen from the whole creature, however its parent is turned. */
    public Stance free(String bone) {
        free.add(bone);
        return this;
    }

    boolean isFree(String bone) {
        return free.contains(bone);
    }

    public float[] angles(String bone) {
        return turns.getOrDefault(bone, NONE);
    }

    Quaternionf turn(String bone) {
        float[] t = angles(bone);
        return new Quaternionf().rotateY(t[1]).rotateX(t[0]).rotateZ(t[2]);
    }

    /** The stance {@code t} of the way from this one to {@code to}. */
    public Stance towards(Stance to, float t) {
        Stance s = copy();
        s.x += (to.x - x) * t;
        s.y += (to.y - y) * t;
        s.z += (to.z - z) * t;
        s.spin += (to.spin - spin) * t;
        s.right = right.towards(to.right, t);
        s.left = left.towards(to.left, t);
        if (foreRight != null) {
            s.foreRight = foreRight.towards(to.foreRight, t);
            s.foreLeft = foreLeft.towards(to.foreLeft, t);
        }
        for (String bone : to.turns.keySet()) s.turns.putIfAbsent(bone, new float[3]);
        s.turns.forEach((bone, turn) -> {
            float[] goal = to.angles(bone);
            for (int i = 0; i < 3; i++) turn[i] += (goal[i] - turn[i]) * t;
        });
        return s;
    }

    /** Takes the turn of one bone from another stance: a hand that follows the shoulder a moment later. */
    public void take(String bone, Stance from) {
        turns.put(bone, from.angles(bone).clone());
    }
}
