package pl.mchosting.server.kosmetyki;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A cape of cloth: a few boards one under the other, each hanging on the last. The upper one swings with the player, the
 * lower ones do the same a moment later and further, so a wave runs down the cape. Plain maths.
 */
final class CapeFlow {

    /** The boards are moved once in this many ticks, and glide there in between. */
    static final int STEP = 2;

    /** How much of the swing each board takes from the top to the hem. */
    private static final double[] SWING = {0.65, 0.95, 1.2};

    /** How much of the way to where it wants to be a board goes in one tick. */
    private static final double[] QUICK = {0.6, 0.3, 0.18};

    /** How far each board leans with the back of a sneaking player; the hem hangs over their legs. */
    private static final double[] LEAN = {0.5, 0.46, 0.3};

    /** The upper board never swings closer to the back than this, or it would sink into armour. */
    private static final double[] LEAST = {0.06, 0.07, 0.08};

    /** No board flies further than this, however fast the player falls. */
    private static final double MOST = 2;

    /** Where the cape hangs on the body, in pixels: how high over the ground, and how far behind the middle. */
    private static final float HEIGHT = 24.57f;

    private static final float BEHIND = 2.99f;

    private final double[] swing = LEAST.clone();
    private final double[] sway = new double[SWING.length];

    /**
     * One tick later.
     *
     * @param swinging how far the cape flies back, radians ({@link AuraPattern#capeSwing} of somebody who stands upright)
     * @param swaying how far it sways to the side, radians
     */
    void tick(double swinging, double swaying, boolean sneaking) {
        for (int i = 0; i < SWING.length; i++) {
            double goal = Math.clamp(swinging * SWING[i], LEAST[i], MOST) + (sneaking ? LEAN[i] : 0);
            swing[i] += (goal - swing[i]) * QUICK[i];
            sway[i] += (swaying * (i + 1) / SWING.length - sway[i]) * QUICK[i];
        }
    }

    /** How far a board flies back from hanging straight down, radians. */
    double swing(int board) {
        return swing[board];
    }

    /**
     * Where the boards are now, for displays on top of the player.
     *
     * @param boards the parts of the cape from the top to the hem
     * @param gap how much further from the back than usual, in pixels
     */
    List<Transformation> pose(List<GearPart> boards, boolean sneaking, double gap) {
        List<Transformation> poses = new ArrayList<>();
        Vector3f joint = GearPose.place(
                        new Quaternionf(),
                        new Vector3f(0, HEIGHT, BEHIND + (float) gap),
                        1,
                        sneaking,
                        GearPose.Sneak.LEANS)
                .getTranslation();
        Quaternionf turn = new Quaternionf();
        Vector3f last = new Vector3f();
        for (int i = 0; i < boards.size(); i++) {
            GearPart board = boards.get(i);
            Vector3f down = GearPose.seen(new Vector3f(board.joint()).sub(last));
            joint.add(turn.transform(down));
            last.set(board.joint());
            turn.identity().rotateZ((float) sway[i]).rotateX((float) swing[i]);
            Vector3f middle = turn.transform(GearPose.seen(board.middle())).add(joint);
            float size = board.size();
            poses.add(new Transformation(
                    middle, new Quaternionf(turn), new Vector3f(size, size, size), new Quaternionf()));
        }
        return poses;
    }
}
