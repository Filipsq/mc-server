package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the living effects of gloves and boots appear: the two hands or the two feet of a standing
 * player, and the small shapes drawn there (a circle around the limb, a spike growing out of it).
 * Pure geometry; {@link CosmeticLook#limbs} turns it into particles.
 */
final class LimbFx {

    /** Sideways from the middle of the body to a foot and to a hanging hand, in blocks. */
    static final double FOOT_SIDE = 0.13;

    static final double HAND_SIDE = 0.38;

    /** Height of the ankle and of a hanging hand over the feet; a sneaking player's hands are lower. */
    static final double FOOT_HEIGHT = 0.12;

    static final double HAND_HEIGHT = 0.72;
    static final double SNEAK_HAND_HEIGHT = 0.6;

    /** A spike takes this many ticks to grow, then waits as long before the next one. */
    static final int SPIKE_TICKS = 8;

    /** How far from the middle of the body the middle of a leg is. */
    static final double HIP_SIDE = 0.11;

    /** Where a boot's 3D ornament sits: this high over the ground, this far out from the middle of the leg. */
    static final double ANKLE_HEIGHT = 0.24;

    static final double ANKLE_OUT = 0.19;

    /** A sneaking player's legs stand this far behind the middle of the body. */
    static final double SNEAK_BACK = 0.23;

    private LimbFx() {}

    /**
     * How a small wing at the ankle is held. The game does not tell a server where a leg is in its
     * step (every viewer's game counts the steps on its own), so the wing stays at the ankle of the
     * standing leg and shows the speed instead: it beats faster and sweeps back when the player runs.
     *
     * @param splay how far the wing opens away from the leg, radians
     * @param sweep how far it leans back, radians
     */
    record AnkleWing(double splay, double sweep) {}

    static AnkleWing ankleWing(long tick, double speed, int foot) {
        double fast = Math.min(1, Math.max(0, speed) / 0.25);
        double beat = Math.sin(tick * (0.25 + 0.55 * fast) + foot * 0.9);
        return new AnkleWing(0.55 + (0.22 + 0.2 * fast) * beat, 0.75 * fast);
    }

    /**
     * The right and the left foot (or hand) as offsets from the feet. {@code bodyYaw} is Minecraft
     * yaw in degrees (0 = south, 90 = west); the right side of a body looking south is west (-x).
     */
    static List<AuraPattern.Offset> points(boolean feet, double bodyYaw, boolean sneaking) {
        double yaw = Math.toRadians(bodyYaw);
        double rightX = -Math.cos(yaw);
        double rightZ = -Math.sin(yaw);
        double side = feet ? FOOT_SIDE : HAND_SIDE;
        double height = feet ? FOOT_HEIGHT : sneaking ? SNEAK_HAND_HEIGHT : HAND_HEIGHT;
        return List.of(
                new AuraPattern.Offset(rightX * side, height, rightZ * side),
                new AuraPattern.Offset(-rightX * side, height, -rightZ * side));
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
