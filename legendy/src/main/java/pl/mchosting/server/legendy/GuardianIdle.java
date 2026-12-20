package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3d;

/**
 * Idle poses of the four monumental guardians on the Colosseum bastions. No Bukkit here: {@link Guardians} moves the
 * item displays to these placements.
 *
 * <p>Every guardian breathes (the chest rises and swells, the shoulders lift with it), turns its head slowly towards
 * a player or looks around, shifts its weight on the weapon now and then and pulses with energy. All guardians share
 * the same clock but each runs a little out of step, so they never move in unison.
 *
 * <p>The joints are the numbers of resourcepack/legendy_guardians.py (JOINTS): design units in guardian space, feet
 * at y = 0, facing +z, +x being the guardian's left.
 */
final class GuardianIdle {
    /** One of the four guardians: models {@code mchosting:legendy/guardian/<id>_<part>}. */
    enum Kind {
        KOLOS("kolos", 8, j(0, 17, 0), j(0, 20, 0), j(0, 37, 1), j(15, 34, 0), j(-14, 32, 0), null),
        TROLL("troll", 8.6f, j(0, 14, 0), j(0, 16, -1), j(0, 32, 6), j(14, 28, 1), j(-14, 28, 1), j(-1, -18, 4)),
        TYTAN("tytan", 8.2f, j(0, 16, 0), j(0, 19, 0), j(0, 37, 1), j(15, 34, 0), j(-15, 34, 0), j(-1, -21, 3)),
        MAGMA("magma", 8.2f, j(0, 16, 0), j(0, 19, 0), j(0, 37, 1), j(14, 34, 0), j(-14, 34, 0), j(-1, -21, 3));

        final String id;
        /** Display scale of every part: one design unit is scale/16 blocks. */
        final float scale;

        final float[] legs, torso, head, armL, armR;
        /** Where the weapon's grip sits relative to the right shoulder; null without a weapon. */
        final float[] hand;

        Kind(
                String id,
                float scale,
                float[] legs,
                float[] torso,
                float[] head,
                float[] armL,
                float[] armR,
                float[] hand) {
            this.id = id;
            this.scale = scale;
            this.legs = legs;
            this.torso = torso;
            this.head = head;
            this.armL = armL;
            this.armR = armR;
            this.hand = hand;
        }

        private static float[] j(float x, float y, float z) {
            return new float[] {x, y, z};
        }

        /** Displays of one guardian: legs, torso, head, two arms, the glow layer and maybe a weapon. */
        int parts() {
            return hand == null ? 6 : 7;
        }

        /** Height of the top of the guardian above its feet, in blocks. */
        double height() {
            return switch (this) {
                        case KOLOS -> 49;
                        case TROLL -> 44;
                        case TYTAN -> 53;
                        case MAGMA -> 57;
                    }
                    * scale
                    / 16;
        }
    }

    /** Ticks of one breath, of the energy pulse and between two weight shifts. */
    static final int BREATH = 110, PULSE = 70, SHIFT_PERIOD = 520, SHIFT_LENGTH = 100;

    /** Furthest the head turns from looking at the arena, radians. */
    static final double REACH = .75;

    /** Fastest head turn, radians per tick: slow and heavy. */
    static final double TURN = .012;

    private GuardianIdle() {}

    /** Where a guardian's head is turned; the one bit of state, so the head never snaps to a new target. */
    static final class Gaze {
        double yaw;

        /** Turns towards {@code target} (clamped to {@link #REACH}) for {@code ticks} ticks at most {@link #TURN}. */
        void follow(double target, double ticks) {
            double want = Math.clamp(target, -REACH, REACH);
            double most = TURN * ticks;
            yaw += Math.clamp(want - yaw, -most, most);
        }
    }

    /** Where the head looks when nobody is near: a slow look along the wall, different for every guardian. */
    static double scan(Kind kind, double t) {
        double phase = kind.ordinal() * 1.9;
        return .55 * Math.sin(t / 190 + phase) * Math.max(0, Math.sin(t / 470 + phase * .7) + .3);
    }

    /**
     * The head turn (relative to facing the arena) that looks at a point {@code dx, dz} blocks from the guardian,
     * or NaN when it is behind the guardian's shoulders.
     */
    static double lookAt(Skyline.Bastion base, double dx, double dz) {
        // A turn by a around +y sends the face (-z) to (-sin a, 0, -cos a).
        double toward = Math.atan2(-dx, -dz);
        double rel = Math.IEEEremainder(toward - base.facing(), 2 * Math.PI);
        return Math.abs(rel) > Math.PI / 2 + .2 ? Double.NaN : rel;
    }

    private static double wave(double t, int period, double phase) {
        return Math.sin(2 * Math.PI * t / period + phase);
    }

    /** 0..1..0 while the guardian shifts its weight on the weapon. */
    static double shift(Kind kind, double t) {
        double p = ((t + kind.ordinal() * 131) % SHIFT_PERIOD + SHIFT_PERIOD) % SHIFT_PERIOD;
        if (p >= SHIFT_LENGTH) return 0;
        double s = Math.sin(Math.PI * p / SHIFT_LENGTH);
        return s * s;
    }

    /** Whether the energy pulse is at its brightest (the glow layer swaps to its hot model). */
    static boolean hot(Kind kind, double t) {
        return wave(t, PULSE, kind.ordinal() * 2.3) > .45;
    }

    /** Blocks from the pivot of a part turned by {@code rotation}, for a point given in design units. */
    private static Vector3d local(Quaternionf rotation, float scale, float x, float y, float z) {
        return AurelionFlight.local(rotation, scale, x, y, z);
    }

    private static Vector3d joint(Vector3d from, Quaternionf rotation, float scale, float[] a, float[] b) {
        return new Vector3d(from).add(local(rotation, scale, b[0] - a[0], b[1] - a[1], b[2] - a[2]));
    }

    /**
     * Every display of the guardian at tick {@code t} with its head turned {@code yaw} radians from looking at the
     * arena. Order: legs, torso, head, arm_l, arm_r, glow, weapon.
     */
    static List<ShowPart> pose(Kind kind, Skyline.Bastion base, double t, double yaw) {
        List<ShowPart> out = new ArrayList<>(kind.parts());
        float s = kind.scale;
        double phase = kind.ordinal() * 1.7;
        double breath = wave(t, BREATH, phase);
        double shift = kind.hand == null ? 0 : shift(kind, t);
        Quaternionf root = new Quaternionf().rotateY((float) base.facing());
        Vector3d feet = new Vector3d(base.x(), base.y(), base.z());
        String id = "guardian/" + kind.id + "_";

        // Legs stand still; the weight shift sways the hips a little.
        Quaternionf legs = new Quaternionf(root).rotateZ((float) (.012 * shift));
        Vector3d legsAt = new Vector3d(feet).add(local(root, s, kind.legs[0], kind.legs[1], kind.legs[2]));
        out.add(new ShowPart(id + "legs", legsAt, legs, s));

        // Torso: rises and swells with the breath, follows the head a quarter of the way, leans into the shift.
        float torsoScale = (float) (s * (1 + .012 * breath));
        Quaternionf torso = new Quaternionf(root)
                .rotateY((float) (yaw * .25))
                .rotateX((float) (.018 * breath - .03 * shift))
                .rotateZ((float) (.02 * shift));
        Vector3d torsoAt = new Vector3d(feet)
                .add(local(root, s, kind.torso[0], kind.torso[1], kind.torso[2]))
                .add(0, .12 * breath * s / 8, 0);
        out.add(new ShowPart(id + "torso", torsoAt, torso, torsoScale));

        Quaternionf head = new Quaternionf(torso).rotateY((float) (yaw * .75)).rotateX((float)
                (.05 * Math.sin(t / 77 + phase) - .02 * breath));
        out.add(new ShowPart(id + "head", joint(torsoAt, torso, torsoScale, kind.torso, kind.head), head, s));

        // Arms: shoulders lift and spread with the breath; the weapon arm leans forward in the weight shift.
        for (int side = 0; side < 2; side++) {
            float[] shoulder = side == 0 ? kind.armL : kind.armR;
            double out1 = (.025 + .02 * breath) * (side == 0 ? -1 : 1);
            double swing = .03 * Math.sin(t / 61 + phase + side) + (side == 1 ? .1 * shift : 0);
            Quaternionf arm = new Quaternionf(torso).rotateZ((float) out1).rotateX((float) swing);
            Vector3d at =
                    joint(torsoAt, torso, torsoScale, kind.torso, shoulder).add(0, .08 * breath * s / 8, 0);
            out.add(new ShowPart(id + (side == 0 ? "arm_l" : "arm_r"), at, arm, s));
        }
        out.add(new ShowPart(id + (hot(kind, t) ? "glow_hot" : "glow"), torsoAt, torso, torsoScale));
        if (kind.hand != null) {
            ShowPart arm = out.get(4);
            Quaternionf weapon = new Quaternionf(arm.rotation()).rotateX((float) (-.06 * shift));
            Vector3d grip = new Vector3d(arm.position())
                    .add(local(arm.rotation(), s, kind.hand[0], kind.hand[1], kind.hand[2]));
            out.add(new ShowPart(id + "weapon", grip, weapon, s));
        }
        return out;
    }
}
