package pl.mchosting.server.legendy.rig;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How a creature holds itself at one moment: the shift of its hips, a turn for every bone (radians, seen from its
 * parent) and where both feet stand. Angles are kept as numbers and not as quaternions, so a whole spin blends
 * the long way round.
 */
public final class Stance {
    /** Where an ankle is, in model units from the middle of the creature on the floor, and how the foot is turned. */
    public record Foot(float x, float y, float z, float pitch, float yaw) {
        public Foot towards(Foot to, float t) {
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

        /**
         * Where it is in a walk: it stays where it has come down while the body goes on over it, then it swings ahead.
         *
         * @param cycle steps gone so far, a whole number in the moment it comes down
         * @param stride units the body goes while it stands
         * @param stands the share of a step in which it does
         * @param amount how much of the walk is seen, 0 to 1
         * @param height units it is lifted
         */
        public Foot step(double cycle, float stride, float stands, float amount, double height) {
            double c = cycle - Math.floor(cycle);
            if (c < stands) {
                double k = c / stands;
                // It lands on the heel and leaves on the toes.
                double pitch = k < .15 ? -.25 * (1 - k / .15) : k > .75 ? .5 * (k - .75) / .25 : 0;
                double heel = k > .75 ? 1.1 * (k - .75) / .25 : 0;
                return move(0, (float) (heel * amount), (float) (stride * (.5 - k) * amount))
                        .pitched((float) pitch * amount);
            }
            double k = (c - stands) / (1 - stands);
            double glide = k * k * (3 - 2 * k);
            double lift = Math.sin(Math.PI * k) * height + 1.1 * (1 - k);
            double pitch = .5 * (1 - k) * (1 - k) - .25 * k;
            return move(0, (float) (lift * amount), (float) (stride * (glide - .5) * amount))
                    .pitched((float) pitch * amount);
        }
    }

    /** A hand closed around the handle of what it holds: the bone held and the point of its z axis inside the fist. */
    public record Grip(String bone, float along) {}

    /** Three angles, then how far the joint is moved off its place. */
    private static final float[] NONE = new float[6];

    private final Map<String, float[]> turns = new HashMap<>();
    /** Shift of the hips in model units. */
    public float x, y, z;
    /** Turn of the whole body around the upright axis, on top of where the boss looks (for spinning attacks). */
    public float spin;

    public Foot right, left;
    /** The front feet of a creature on four legs; null for one on two. */
    public Foot foreRight, foreLeft;
    /** The front feet are hands: the arms may point ahead and up, which no leg does. */
    public boolean arms;
    /** Which way the elbows of such arms point: outwards, up and ahead. As a rule they hang down, back and outwards. */
    public float elbowX = .5f, elbowY = -.8f, elbowZ = -.5f;
    /** What the hands hold, or null. A hand that holds something goes wherever that goes, its front foot is not used. */
    public Grip gripRight, gripLeft;
    /** The middle feet of a creature on six legs; null for the others. */
    public Foot midRight, midLeft;
    /** How much the knees of a creature on six legs point up, and not only to where its feet look. */
    public float knees;
    /**
     * Where the joint of the head is held, in model units from the feet of the creature, or null when the head goes
     * wherever the turns of the neck carry it. Those turns then only say which way the neck bends.
     */
    public Vector3f reach;

    /** Bones whose turn is seen from the whole creature and not from their parent: a lance keeps its aim. */
    private final Set<String> free = new HashSet<>();

    public Stance(Foot right, Foot left) {
        this.right = right;
        this.left = left;
    }

    /** A creature without legs, which hangs in the air. */
    public static Stance floating() {
        Foot nowhere = new Foot(0, 0, 0, 0, 0);
        return new Stance(nowhere, nowhere);
    }

    public Stance copy() {
        Stance s = new Stance(right, left);
        s.x = x;
        s.y = y;
        s.z = z;
        s.spin = spin;
        s.foreRight = foreRight;
        s.foreLeft = foreLeft;
        s.arms = arms;
        s.elbows(elbowX, elbowY, elbowZ);
        s.gripRight = gripRight;
        s.gripLeft = gripLeft;
        s.midRight = midRight;
        s.midLeft = midLeft;
        s.knees = knees;
        s.reach = reach == null ? null : new Vector3f(reach);
        s.free.addAll(free);
        turns.forEach((bone, turn) -> s.turns.put(bone, turn.clone()));
        return s;
    }

    /** Sets a bone's turn: forward (nodding), to its left (towards +x) and sideways. */
    public Stance set(String bone, double pitch, double yaw, double roll) {
        float[] t = turns.computeIfAbsent(bone, b -> new float[6]);
        t[0] = (float) pitch;
        t[1] = (float) yaw;
        t[2] = (float) roll;
        return this;
    }

    /** Moves a bone off its joint, seen from its parent: for what is held by magic and not by a shoulder. */
    public Stance shift(String bone, double x, double y, double z) {
        float[] t = turns.computeIfAbsent(bone, b -> new float[6]);
        t[3] = (float) x;
        t[4] = (float) y;
        t[5] = (float) z;
        return this;
    }

    /** Moves a pair of bones as mirror images of each other. */
    public Stance shiftBoth(String bone, double x, double y, double z) {
        return shift(bone + "_r", x, y, z).shift(bone + "_l", -x, y, z);
    }

    Vector3f shifted(String bone) {
        float[] t = angles(bone);
        return new Vector3f(t[3], t[4], t[5]);
    }

    /** Turns a pair of bones as mirror images of each other. */
    public Stance both(String bone, double pitch, double yaw, double roll) {
        return set(bone + "_r", pitch, yaw, roll).set(bone + "_l", pitch, -yaw, -roll);
    }

    public Stance add(String bone, double pitch, double yaw, double roll) {
        float[] t = turns.computeIfAbsent(bone, b -> new float[6]);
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

    /** Shifts the hips from where they are. */
    public Stance move(double dx, double dy, double dz) {
        x += (float) dx;
        y += (float) dy;
        z += (float) dz;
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

    public Stance hold(Grip right, Grip left) {
        gripRight = right;
        gripLeft = left;
        return this;
    }

    public Stance elbows(double out, double up, double ahead) {
        elbowX = (float) out;
        elbowY = (float) up;
        elbowZ = (float) ahead;
        return this;
    }

    public Stance reach(double x, double y, double z) {
        reach = new Vector3f((float) x, (float) y, (float) z);
        return this;
    }

    public Stance midFeet(Foot right, Foot left) {
        midRight = right;
        midLeft = left;
        return this;
    }

    public Stance knees(double up) {
        knees = (float) up;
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
        s.elbows(
                elbowX + (to.elbowX - elbowX) * t,
                elbowY + (to.elbowY - elbowY) * t,
                elbowZ + (to.elbowZ - elbowZ) * t);
        s.right = right.towards(to.right, t);
        s.left = left.towards(to.left, t);
        if (foreRight != null) {
            s.foreRight = foreRight.towards(to.foreRight, t);
            s.foreLeft = foreLeft.towards(to.foreLeft, t);
        }
        if (midRight != null) {
            s.midRight = midRight.towards(to.midRight, t);
            s.midLeft = midLeft.towards(to.midLeft, t);
            s.knees = knees + (to.knees - knees) * t;
        }
        if (reach != null && to.reach != null) s.reach.lerp(to.reach, t);
        for (String bone : to.turns.keySet()) s.turns.putIfAbsent(bone, new float[6]);
        s.turns.forEach((bone, turn) -> {
            float[] goal = to.angles(bone);
            for (int i = 0; i < turn.length; i++) turn[i] += (goal[i] - turn[i]) * t;
        });
        return s;
    }

    /** Takes the turn of one bone from another stance: a hand that follows the shoulder a moment later. */
    public void take(String bone, Stance from) {
        turns.put(bone, from.angles(bone).clone());
    }
}
