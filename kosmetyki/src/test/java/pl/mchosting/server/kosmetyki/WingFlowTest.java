package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class WingFlowTest {

    private static final double WALK = 0.2158;
    private static final double RUN = 0.2806;

    private static float fold(Transformation drawn) {
        Vector3f tip = drawn.getLeftRotation().transform(new Vector3f(1, 0, 0));
        return (float) Math.atan2(-tip.z, tip.x);
    }

    /** What a player's game draws after a stop, whatever the wings did before it: they settle once and lie still. */
    @Test
    void wingsSettleAfterAStopAndDoNotShake() {
        for (int before = 1; before < 2 * WingPose.IDLE_BEAT; before++) {
            boolean runs = before % 2 == 0;
            WingFlow wings = new WingFlow();
            DrawnDisplay drawn = new DrawnDisplay();
            double speed = 0;
            float last = Float.NaN;
            int settled = -1;
            for (int tick = 0; tick < before + WingPose.IDLE_BEAT / 2; tick++) {
                boolean stopped = tick >= before;
                speed = speed * 0.7 + (stopped ? 0 : runs ? RUN : WALK) * 0.3;
                WingPose pose = wings.tick(speed, 0, false, runs && !stopped);
                if (tick % WingFlow.STEP == 0) {
                    Quaternionf turn = new Quaternionf().rotateY(pose.fold());
                    Glide.to(
                            drawn.display(),
                            new Transformation(new Vector3f(), turn, new Vector3f(1), new Quaternionf()),
                            WingFlow.GLIDE);
                }
                drawn.tick();
                for (int frame = 0; frame < 4; frame++) {
                    float fold = fold(drawn.frame(frame / 4f));
                    if (tick > before + 8) {
                        assertTrue(fold <= last + 1e-4, "they open to where they rest: " + last + " " + fold);
                    }
                    if (settled < 0 && stopped && Math.abs(fold - WingPose.RESTING.fold()) < 0.01) {
                        settled = tick - before;
                    }
                    last = fold;
                }
            }
            assertTrue(settled >= 0 && settled < 20, "they settle in a second: " + settled);
            assertEquals(WingPose.RESTING.fold(), last, 1e-4);
        }
    }

    @Test
    void wingsAtRestAreNotSentAnywhere() {
        WingFlow wings = new WingFlow();
        for (int i = 0; i < 40; i++) {
            wings.tick(RUN, 0, false, true);
        }
        assertEquals(WingPose.FOLDED, wings.tick(RUN, 0, false, true).fold(), 0.01);
        for (int i = 0; i < 30; i++) {
            wings.tick(0, 0, false, false);
        }
        assertEquals(WingPose.RESTING, wings.tick(0, 0, false, false));
        assertEquals(WingPose.RESTING, wings.tick(0, 0, false, false));
    }

    @Test
    void aJumpOpensThemAtOnce() {
        WingFlow wings = new WingFlow();
        WingPose pose = WingPose.RESTING;
        for (int i = 0; i < 3; i++) {
            pose = wings.tick(0, 0.3, false, false);
        }
        assertTrue(pose.fold() < 0.15 && pose.lift() > 0.3, pose.toString());
    }
}
