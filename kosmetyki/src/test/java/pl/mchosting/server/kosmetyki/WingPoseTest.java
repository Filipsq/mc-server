package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WingPoseTest {

    @Test
    void sprintingFoldsTheWingsAndFallingSpreadsThem() {
        WingPose sprint = WingPose.of(0.28, 0, false, true, 10);
        WingPose fall = WingPose.of(0.1, -0.5, false, true, 10);
        WingPose jump = WingPose.of(0.1, 0.4, false, false, 10);
        assertEquals(WingPose.FOLDED, sprint.fold());
        assertTrue(fall.fold() < 0.2 && fall.lift() > 0.2);
        assertTrue(jump.fold() < 0.2 && jump.lift() > 0.3);
    }

    @Test
    void sneakingKeepsThemCloseToTheBody() {
        WingPose sneak = WingPose.of(0, 0, true, false, 10);
        assertTrue(sneak.fold() > 0.9 && sneak.lift() < 0);
    }

    @Test
    void standingWingsRestAndBeatOnceEveryFewSeconds() {
        float widest = 1;
        int moving = 0;
        for (int still = 1; still <= WingPose.IDLE_BEAT; still++) {
            WingPose pose = WingPose.resting(still);
            assertTrue(pose.fold() <= WingPose.RESTING.fold() && pose.fold() > 0.1);
            widest = Math.min(widest, pose.fold());
            if (!pose.equals(WingPose.RESTING)) {
                moving++;
            }
            assertTrue(still > WingPose.IDLE_BEAT / 2 || pose.equals(WingPose.RESTING), "still at first");
        }
        assertTrue(widest < WingPose.RESTING.fold() - 0.15);
        assertTrue(moving <= WingPose.IDLE_BEAT / 2, "the wings are still for half of the time");
    }

    @Test
    void walkingMovesThemGently() {
        for (long tick = 0; tick < 40; tick++) {
            WingPose pose = WingPose.of(0.2, 0, false, false, tick);
            assertEquals(WingPose.WALKS, pose.fold());
            assertTrue(pose.lift() >= 0.01 && pose.lift() <= 0.15);
        }
    }
}
