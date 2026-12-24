package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class GearPoseTest {

    private static final GearPart GLOVE =
            new GearPart("glove", GearPart.Hold.ARM_P, new Vector3f(3, -6, 1), .5f, new Vector3f(), true);
    private static final GearPart LEFT_GLOVE =
            new GearPart("glove", GearPart.Hold.ARM_L, new Vector3f(-3, -6, 1), .5f, new Vector3f(), true);
    private static final GearPart BOOT =
            new GearPart("boot", GearPart.Hold.LEG_P, new Vector3f(1, 6, 0), .5f, new Vector3f(), false);

    /** Where the middle of the model is, in pixels from the ground: x to the right hand, y up, z to the back. */
    private static Vector3f middle(Transformation pose, boolean sneaking) {
        Vector3f at = pose.getTranslation();
        float seat = sneaking ? Wearers.SNEAKING_HEIGHT : Wearers.HEIGHT;
        return new Vector3f(-at.x, at.y + seat, -at.z).div(GearPose.PIXEL);
    }

    @Test
    void aStillArmHangsAtTheSideAndIsRaisedWithSomethingInTheHand() {
        Vector3f still = middle(GearPose.arm(GLOVE, false, false, 1), false);
        assertEquals(8, still.x, .4, "outside of the shoulder joint, which is 5 pixels from the middle");
        assertEquals(16, still.y, .4);
        assertEquals(1, still.z, .01);
        Vector3f raised = middle(GearPose.arm(GLOVE, false, true, 1), false);
        assertTrue(raised.z < still.z - 1.5, "the hand goes forward");
        Vector3f sneaking = middle(GearPose.arm(GLOVE, true, false, 1), true);
        assertTrue(sneaking.z > still.z + 1.5, "and back in a sneak");
        assertTrue(sneaking.y < still.y - 4);
    }

    @Test
    void theLeftSideIsTheMirrorOfTheRight() {
        for (boolean sneaking : new boolean[] {false, true}) {
            Vector3f right = middle(GearPose.arm(GLOVE, sneaking, true, 1), sneaking);
            Vector3f left = middle(GearPose.arm(LEFT_GLOVE, sneaking, true, 1), sneaking);
            assertEquals(0, right.mul(-1, 1, 1).distance(left), 1e-3);
        }
    }

    @Test
    void legsOfASneakingPlayerStandFurtherBack() {
        Vector3f still = middle(GearPose.leg(BOOT, false, 1), false);
        assertEquals(0, still.distance(new Vector3f(2.9f, 6, 0)), 1e-3);
        Vector3f sneaking = middle(GearPose.leg(BOOT, true, 1), true);
        assertEquals(4, sneaking.z, 1e-3);
    }

    @Test
    void aClosedShellIsSmallAndInsideItsLimb() {
        Transformation closed = GearPose.leg(BOOT, false, GearPose.CLOSED);
        assertEquals(BOOT.size() * GearPose.CLOSED, closed.getScale().x, 1e-6);
        Vector3f middle = middle(closed, false);
        assertTrue(Math.abs(middle.x - 1.9) < .5 && middle.y > 4 && middle.y < 8, middle.toString());
    }

    @Test
    void theHeadInABackpackTurnsOnItsNeckAndLeansWithTheTrunk() {
        GearPart head =
                new GearPart("head", GearPart.Hold.FRIEND, new Vector3f(0, 2, 1), .5f, new Vector3f(0, 24, 6), true);
        Quaternionf ahead = new Quaternionf();
        assertEquals(0, middle(GearPose.pack(head, ahead, 0, 0, false), false).distance(new Vector3f(0, 26, 7)), 1e-3);
        assertEquals(0, middle(GearPose.pack(head, ahead, 2, 1, false), false).distance(new Vector3f(0, 24, 8)), 1e-3);
        Vector3f aside = middle(GearPose.pack(head, new Quaternionf().rotateY(1), 0, 0, false), false);
        assertTrue(aside.x > .5 && Math.abs(aside.y - 26) < 1e-3, "around its neck: " + aside);
        Vector3f sneaking = middle(GearPose.pack(head, ahead, 0, 0, true), true);
        Vector3f body = middle(
                GearPose.body(
                        new GearPart("neck", GearPart.Hold.BODY, new Vector3f(0, 24, 0), .5f, new Vector3f(), true),
                        true),
                true);
        assertTrue(sneaking.y > body.y + 4 && sneaking.z < 7, "over a back that leans forward: " + sneaking);
    }

    @Test
    void theBoardsOfACapeHangOnEachOther() {
        List<GearPart> boards = List.of(board(0), board(-6), board(-12));
        CapeFlow flow = new CapeFlow();
        for (int i = 0; i < 100; i++) {
            flow.tick(0, 0, false);
        }
        List<Transformation> still = flow.pose(boards, false, 0);
        assertTrue(still.get(2).getTranslation().y < still.get(1).getTranslation().y);
        for (int i = 0; i < 100; i++) {
            flow.tick(1, 0, false);
        }
        assertTrue(flow.swing(0) < flow.swing(1) && flow.swing(1) < flow.swing(2), "the hem flies furthest");
        List<Transformation> flying = flow.pose(boards, false, 0);
        for (int i = 0; i < 3; i++) {
            assertTrue(flying.get(i).getTranslation().z < still.get(i).getTranslation().z, "back from the player");
            Vector3f above = end(flying.get(Math.max(0, i - 1)), i == 0 ? 3 : -3);
            Vector3f top = end(flying.get(i), 3);
            assertEquals(0, above.distance(top), 1e-4, "no gap over board " + i);
        }
        for (int i = 0; i < 100; i++) {
            flow.tick(9, 0, false);
        }
        assertTrue(flow.swing(2) <= 2.01, "never over the head");
    }

    /** A board six pixels long, with its joint at the top. */
    private static GearPart board(float top) {
        return new GearPart("cape", GearPart.Hold.CAPE, new Vector3f(0, -3, 0), .5f, new Vector3f(0, top, 0), false);
    }

    /** The place of a board this far above its middle, in pixels. */
    private static Vector3f end(Transformation pose, float up) {
        return pose.getLeftRotation()
                .transform(new Vector3f(0, up * GearPose.PIXEL, 0))
                .add(pose.getTranslation());
    }

    @Test
    void shellsWaitUntilTheLimbsAreStill() {
        Stance stance = new Stance();
        for (int i = 0; i < Stance.STEP - 1; i++) {
            stance.tick(0, false, false);
        }
        assertTrue(!stance.legs() && !stance.arms());
        stance.tick(0, false, false);
        assertTrue(stance.legs() && stance.arms());
        stance.tick(0, false, true);
        assertTrue(stance.legs() && !stance.arms(), "a swing takes only the gloves");
        for (int i = 0; i < Stance.SWING; i++) {
            stance.tick(0, false, false);
        }
        assertTrue(stance.arms());
        stance.tick(.1, false, false);
        assertTrue(!stance.legs() && !stance.arms(), "gone with the first step");
        for (int i = 0; i < Stance.STEP; i++) {
            stance.tick(0, i == 3, false);
        }
        assertTrue(!stance.legs(), "a blow shakes the legs again");
    }
}
