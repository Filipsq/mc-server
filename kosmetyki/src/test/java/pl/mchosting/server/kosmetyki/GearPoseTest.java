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

    private static final GearPart PAULDRON =
            new GearPart("pauldron", GearPart.Hold.SHOULDER_P, new Vector3f(3, 1, 0), .5f, new Vector3f(), true);

    /** Somebody who stands, walks or strikes, with this in their hands and looking ahead. */
    private static Posture posture(boolean sneaking, Posture.Grip grip, Steps.Stride stride, float over) {
        Swing swing = new Swing();
        swing.start(true, true, Swing.TICKS);
        return Posture.of(new Posture.Doing(sneaking, false, grip, grip, false, 0, 0), stride, swing, over);
    }

    private static Posture still(boolean sneaking, Posture.Grip grip) {
        return posture(sneaking, grip, Steps.Stride.NONE, 0);
    }

    /** Where the middle of the model is, in pixels from the ground: x to the right hand, y up, z to the back. */
    private static Vector3f middle(Transformation pose, boolean sneaking) {
        Vector3f at = pose.getTranslation();
        float seat = sneaking ? Wearers.SNEAKING_HEIGHT : Wearers.HEIGHT;
        return new Vector3f(-at.x, at.y + seat, -at.z).div(GearPose.PIXEL);
    }

    @Test
    void aStillArmHangsAtTheSideAndIsRaisedWithSomethingInTheHand() {
        Vector3f still = middle(GearPose.arm(GLOVE, false, still(false, Posture.Grip.EMPTY), 1), false);
        assertEquals(8, still.x, .4, "outside of the shoulder joint, which is 5 pixels from the middle");
        assertEquals(16, still.y, .4);
        assertEquals(1, still.z, .01);
        Vector3f raised = middle(GearPose.arm(GLOVE, false, still(false, Posture.Grip.HOLDS), 1), false);
        assertTrue(raised.z < still.z - 1.5, "the hand goes forward");
        Vector3f sneaking = middle(GearPose.arm(GLOVE, true, still(true, Posture.Grip.EMPTY), 1), true);
        assertTrue(sneaking.z > still.z + 1.5, "and back in a sneak");
        assertTrue(sneaking.y < still.y - 4);
    }

    @Test
    void theLeftSideIsTheMirrorOfTheRight() {
        for (boolean sneaking : new boolean[] {false, true}) {
            Posture both = still(sneaking, Posture.Grip.HOLDS);
            Vector3f right = middle(GearPose.arm(GLOVE, sneaking, both, 1), sneaking);
            Vector3f left = middle(GearPose.arm(LEFT_GLOVE, sneaking, both, 1), sneaking);
            assertEquals(0, right.mul(-1, 1, 1).distance(left), 1e-3);
        }
    }

    @Test
    void whatIsOnAnArmGoesUpAndAheadWithAStrike() {
        Vector3f before = middle(GearPose.arm(GLOVE, false, still(false, Posture.Grip.HOLDS), 1), false);
        Posture strikes = posture(false, Posture.Grip.HOLDS, Steps.Stride.NONE, .3f);
        Vector3f fist = middle(GearPose.arm(GLOVE, false, strikes, 1), false);
        assertTrue(fist.y > before.y + 3 && fist.z < before.z - 4, "the fist flies up in front: " + fist);
        Vector3f shoulder = middle(GearPose.arm(PAULDRON, false, strikes, 1), false);
        assertTrue(shoulder.distance(middle(GearPose.arm(PAULDRON, false, Posture.REST, 1), false)) > 1);
        assertTrue(shoulder.distance(new Vector3f(5, 22, 0)) < 5, "and the pauldron stays at the joint: " + shoulder);
    }

    @Test
    void aPauldronSwingsWithTheStepsAgainstTheLegOfItsSide() {
        Posture stride = posture(false, Posture.Grip.EMPTY, new Steps.Stride(0, 1), 0);
        assertTrue(stride.right().x() < -.9 && stride.left().x() > .9, "one arm ahead, the other one back");
        Vector3f ahead = middle(GearPose.arm(GLOVE, false, stride, 1), false);
        assertTrue(ahead.z < -3, ahead.toString());
        Posture held = posture(false, Posture.Grip.HOLDS, new Steps.Stride(0, 1), 0);
        assertTrue(held.right().x() > stride.right().x(), "somebody who holds something swings less");
    }

    @Test
    void aHandIsWhereTheGloveIs() {
        for (boolean sneaking : new boolean[] {false, true}) {
            Posture posture = posture(sneaking, Posture.Grip.HOLDS, Steps.Stride.NONE, .4f);
            GearPart fist =
                    new GearPart("fist", GearPart.Hold.ARM_P, new Vector3f(1, -9.5f, 0), .5f, new Vector3f(), false);
            Vector3f glove = middle(GearPose.arm(fist, sneaking, posture, 1), sneaking);
            Vector3f hand = GearPose.hand(1, sneaking, posture).div(GearPose.PIXEL);
            float sunk = sneaking ? .125f / GearPose.PIXEL : 0;
            assertEquals(0, glove.distance(hand.add(0, 0, 0)), 1e-3 + sunk * 1e-6, "sneaking " + sneaking);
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
    void aSkirtIsGatheredUpToTheBelt() {
        GearPart skirt = new GearPart("skirt", GearPart.Hold.SKIRT, new Vector3f(0, 8, 0), .5f, new Vector3f(), true);
        Transformation whole = GearPose.skirt(skirt, false, 1);
        assertEquals(0, middle(whole, false).distance(new Vector3f(0, 8, 0)), 1e-3);
        assertEquals(new Vector3f(.5f), whole.getScale());
        Transformation gathered = GearPose.skirt(skirt, false, GearPose.GATHERED);
        assertEquals(0, middle(gathered, false).distance(new Vector3f(0, 10.15f, 0)), 1e-3);
        assertEquals(new Vector3f(.5f, .25f, .5f), gathered.getScale());
        Vector3f sneaking = middle(GearPose.skirt(skirt, true, 1), true);
        assertTrue(sneaking.z > 7, "back with the hips of a trunk that leans: " + sneaking);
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
        assertTrue(sneaking.y > body.y + 4 && sneaking.z < 7.2, "over a back that leans forward: " + sneaking);
        Quaternionf upright = GearPose.pack(head, ahead, 0, 0, true).getLeftRotation();
        assertEquals(0, upright.angle(), 1e-3, "like the head of the player");
    }

    @Test
    void theBoardsOfACapeHangOnEachOther() {
        List<GearPart> boards = List.of(board(0), board(-6), board(-12));
        CapeFlow flow = new CapeFlow();
        for (int i = 0; i < 100; i++) {
            flow.tick(0, 0);
        }
        List<Transformation> still = poses(flow, boards, false);
        assertTrue(still.get(2).getTranslation().y < still.get(1).getTranslation().y);
        for (int i = 0; i < 100; i++) {
            flow.tick(1, 0);
        }
        List<Transformation> flying = poses(flow, boards, false);
        assertTrue(
                back(flying.get(0)) < back(flying.get(1)) && back(flying.get(1)) < back(flying.get(2)),
                "the hem flies furthest");
        for (int i = 0; i < 3; i++) {
            assertTrue(flying.get(i).getTranslation().z < still.get(i).getTranslation().z, "back from the player");
            Vector3f above = end(flying.get(Math.max(0, i - 1)), i == 0 ? 3 : -3);
            Vector3f top = end(flying.get(i), 3);
            assertEquals(0, above.distance(top), 1e-4, "no gap over board " + i);
        }
        for (int i = 0; i < 100; i++) {
            flow.tick(9, 0);
        }
        assertTrue(back(poses(flow, boards, false).get(2)) <= 2.01, "never over the head");
    }

    /** The game bends the body in a moment: a cape that took its time would let the back come through. */
    @Test
    void aCapeLeansWithTheBackAtOnce() {
        List<GearPart> boards = List.of(board(0), board(-6), board(-12));
        CapeFlow flow = new CapeFlow();
        flow.tick(0, 0);
        double lean = back(poses(flow, boards, true).getFirst())
                - back(poses(flow, boards, false).getFirst());
        assertEquals(.5, lean, 1e-4, "like the trunk");
    }

    @Test
    void aHighCollarStaysBehindTheHeadWhileTheClothFlies() {
        GearPart collar =
                new GearPart("collar", GearPart.Hold.COLLAR, new Vector3f(0, 4, 0), .5f, new Vector3f(), false);
        List<GearPart> cape = List.of(board(0), board(-6), board(-12), collar);
        CapeFlow flow = new CapeFlow();
        for (int i = 0; i < 100; i++) {
            flow.tick(1, 0);
        }
        List<Transformation> flying = poses(flow, cape, false);
        assertTrue(back(flying.getFirst()) > .5 && back(flying.getLast()) < .15);
        assertEquals(0, end(flying.getFirst(), 3).distance(end(flying.getLast(), -4)), 1e-4, "at the same neck");
        assertTrue(back(poses(flow, cape, true).getLast()) < .15, "upright over a back that leans, like the head");
        assertEquals(3, flow.pose(cape.subList(0, 3), false, 0).size());
    }

    @Test
    void aSparkComesOffTheClothWhereverItFlies() {
        CapeFlow flow = new CapeFlow();
        Vector3f still = flow.spot(.8, .2, false, 0);
        assertTrue(still.y > .6 && still.y < .7 && still.z > .2 && still.z < .3, "down the back: " + still);
        assertEquals(.2, still.x, 1e-6);
        for (int i = 0; i < 100; i++) {
            flow.tick(1, 0);
        }
        Vector3f flying = flow.spot(.8, .2, false, 0);
        assertTrue(flying.y > still.y + .2 && flying.z > still.z + .5, "up and back: " + flying);
        List<GearPart> boards = List.of(board(0), board(-6), board(-12));
        Vector3f top = middle(poses(flow, boards, false).getFirst(), false).mul(GearPose.PIXEL);
        assertEquals(0, top.distance(flow.spot(3 * GearPose.PIXEL, 0, false, 0)), 1e-3, "on the first board");
        Vector3f low = middle(poses(flow, boards, true).getFirst(), true).mul(GearPose.PIXEL);
        assertEquals(0, low.distance(flow.spot(3 * GearPose.PIXEL, 0, true, 0)), 1e-3, "and in a sneak");
    }

    private static List<Transformation> poses(CapeFlow flow, List<GearPart> boards, boolean sneaking) {
        return boards.stream().map(flow.pose(boards, sneaking, 0)::get).toList();
    }

    /** How far a board flies back from hanging straight down, radians. */
    private static double back(Transformation pose) {
        return pose.getLeftRotation().angle();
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
}
