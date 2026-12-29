package pl.mchosting.server.kosmetyki;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A cape of cloth: a few boards one under the other, each hanging on the last. The upper one swings with the player, the
 * lower ones do the same a moment later and further, so a wave runs down the cape. When the player sneaks it leans with
 * their back, and at once like it. Plain maths.
 */
final class CapeFlow {

    /** The boards are moved once in this many ticks, and glide there in between. */
    static final int STEP = 2;

    /** How much of the swing each board takes from the top to the hem. */
    private static final double[] SWING = {0.85, 1, 1.2};

    /** How much of the way to where it wants to be a board goes in one tick. */
    private static final double[] QUICK = {0.7, 0.4, 0.25};

    /** How far each board leans with the back of a sneaking player; the hem hangs over their legs. */
    private static final double[] LEAN = {0.5, 0.46, 0.3};

    /** The upper board never swings closer to the back than this, or it would sink into armour. */
    private static final double[] LEAST = {0.06, 0.07, 0.08};

    /** A high collar gives way to the cloth this far and no further: the head is before it. */
    private static final double COLLAR = 0.12;

    /** No board flies further than this, however fast the player falls. */
    private static final double MOST = 2;

    /** Where the cape hangs on the body, in pixels: how high over the ground, and how far behind the middle. */
    private static final float HEIGHT = 24.57f;

    private static final float BEHIND = 2.99f;

    /** How long a board is, in blocks, for something that comes off the cloth. */
    private static final double BOARD = 0.37;

    private final double[] swing = LEAST.clone();
    private final double[] sway = new double[SWING.length];

    /**
     * One tick later.
     *
     * @param swinging how far the cape flies back, radians ({@link AuraPattern#capeSwing} of somebody who stands upright)
     * @param swaying how far it sways to the side, radians
     */
    void tick(double swinging, double swaying) {
        for (int i = 0; i < SWING.length; i++) {
            swing[i] += (Math.clamp(swinging * SWING[i], LEAST[i], MOST) - swing[i]) * QUICK[i];
            sway[i] += (swaying * (i + 1) / SWING.length - sway[i]) * QUICK[i];
        }
    }

    /**
     * Where the boards are now, for displays on top of the player.
     *
     * @param parts of the cape: its boards from the top to the hem, and its collar if it has a high one
     * @param gap how much further from the back than usual, in pixels
     */
    Map<GearPart, Transformation> pose(List<GearPart> parts, boolean sneaking, double gap) {
        Map<GearPart, Transformation> poses = new HashMap<>();
        Vector3f neck = neck(sneaking, gap);
        Vector3f joint = new Vector3f(neck);
        Quaternionf turn = new Quaternionf();
        Vector3f last = new Vector3f();
        int i = 0;
        for (GearPart part : parts) {
            if (part.hold() == GearPart.Hold.COLLAR) {
                Quaternionf upright =
                        new Quaternionf().rotateZ((float) sway[0]).rotateX((float) Math.min(swing[0], COLLAR));
                poses.put(part, hung(part, upright, neck));
                continue;
            }
            Vector3f down = GearPose.seen(new Vector3f(part.joint()).sub(last));
            joint.add(turn.transform(down));
            last.set(part.joint());
            turn.identity().rotateZ((float) sway[i]).rotateX((float) (swing[i] + (sneaking ? LEAN[i] : 0)));
            poses.put(part, hung(part, turn, joint));
            i++;
        }
        return poses;
    }

    /** Where the cape hangs, for displays on top of the player. */
    private static Vector3f neck(boolean sneaking, double gap) {
        Vector3f at = new Vector3f(0, HEIGHT, BEHIND + (float) gap);
        return GearPose.place(new Quaternionf(), at, 1, sneaking, GearPose.Sneak.LEANS)
                .getTranslation();
    }

    /**
     * A place on the cloth now, from the feet of the player, in blocks: x to the side of the right hand, y up and z to the
     * back.
     *
     * @param down how far down the cloth, and {@code side} how far from its middle, in blocks
     */
    Vector3f spot(double down, double side, boolean sneaking, double gap) {
        Vector3f neck = neck(sneaking, gap);
        double y = neck.y() + (sneaking ? Wearers.SNEAKING_HEIGHT : Wearers.HEIGHT);
        double back = -neck.z();
        double left = down;
        for (int i = 0; i < SWING.length; i++) {
            double piece = i == SWING.length - 1 ? left : Math.min(left, BOARD);
            double angle = swing[i] + (sneaking ? LEAN[i] : 0);
            y -= Math.cos(angle) * piece;
            back += Math.sin(angle) * piece;
            left -= piece;
        }
        return new Vector3f((float) side, (float) y, (float) back);
    }

    private static Transformation hung(GearPart part, Quaternionf turn, Vector3f joint) {
        Vector3f middle = turn.transform(GearPose.seen(part.middle())).add(joint);
        float size = part.size();
        return new Transformation(middle, new Quaternionf(turn), new Vector3f(size, size, size), new Quaternionf());
    }
}
