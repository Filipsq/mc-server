package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Where the living effects of gloves and boots appear: the two hands ({@link GearPose#hand}) or the two feet of a player,
 * and the small shapes drawn there (a circle around the limb, a spike growing out of it). Pure geometry; {@link
 * CosmeticLook#limbs} turns it into particles.
 */
final class LimbFx {

    /** Sideways from the middle of the body to a foot, and the height of the ankle over the ground, in blocks. */
    static final double FOOT_SIDE = 0.13;

    static final double FOOT_HEIGHT = 0.12;

    /** A spike takes this many ticks to grow, then waits as long before the next one. */
    static final int SPIKE_TICKS = 8;

    private LimbFx() {}

    /** The right and the left foot of somebody whose body faces this way (Minecraft yaw in degrees), from between them. */
    static List<AuraPattern.Offset> feet(double bodyYaw) {
        return List.of(
                place(new Vector3f((float) FOOT_SIDE, (float) FOOT_HEIGHT, 0), bodyYaw),
                place(new Vector3f((float) -FOOT_SIDE, (float) FOOT_HEIGHT, 0), bodyYaw));
    }

    /**
     * Where something on a player is in the world, from their feet.
     *
     * @param onBody x to the side of the right hand, y up and z to the back, in blocks
     */
    static AuraPattern.Offset place(Vector3fc onBody, double bodyYaw) {
        double yaw = Math.toRadians(bodyYaw);
        return new AuraPattern.Offset(
                -Math.cos(yaw) * onBody.x() + Math.sin(yaw) * onBody.z(),
                onBody.y(),
                -Math.sin(yaw) * onBody.x() - Math.cos(yaw) * onBody.z());
    }

    /** A point that circles a limb once every {@code period} ticks; {@code phase} shifts it (0..1). */
    static AuraPattern.Offset orbit(long tick, int period, double radius, double phase) {
        double angle = 2 * Math.PI * ((tick % period) / (double) period + phase);
        return new AuraPattern.Offset(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
    }

    /**
     * The points of a spike that grows up and outwards from a limb: none while it waits, then one
     * more every tick. {@code index} gives every spike its own direction and moment.
     */
    static List<AuraPattern.Offset> spike(long tick, int index) {
        long time = tick + index * 5L;
        int grown = (int) (time % (2L * SPIKE_TICKS)) - SPIKE_TICKS + 1;
        List<AuraPattern.Offset> out = new ArrayList<>();
        if (grown <= 0) {
            return out;
        }
        long round = time / (2L * SPIKE_TICKS);
        double angle = (round * 2.399963 + index * 1.7) % (2 * Math.PI);
        for (int i = 0; i < grown; i++) {
            double along = 0.06 + i * 0.045;
            out.add(new AuraPattern.Offset(Math.cos(angle) * along * 0.6, along, Math.sin(angle) * along * 0.6));
        }
        return out;
    }
}
