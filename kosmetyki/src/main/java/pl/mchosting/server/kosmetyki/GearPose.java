package pl.mchosting.server.kosmetyki;

import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Where the 3D parts of what a player wears are, exactly as the game holds the player's own body. Plain maths.
 *
 * <p>Bodies are measured in pixels of the skin, x to the right hand, y up from the ground and z to the back. A display
 * that rides the player sits on top of them and has another space: +z is ahead, +x to the left, and an item in it is
 * drawn turned half a circle, so the player's right and back become minus.
 */
final class GearPose {

    /** Blocks in one pixel of a player's skin. */
    static final float PIXEL = 0.9375f / 16;

    /** Where the neck is; a sneaking player's body leans around it and sinks. */
    private static final float NECK = 24;

    private static final float LEAN = 0.5f;
    private static final float SINK = 3.2f;

    /** The game draws all of a sneaking player this much lower, in blocks. */
    private static final float SINK_ALL = 0.125f;

    /** The joints of the arms: how far to the side, and how high, standing and sneaking. */
    private static final float SHOULDER = 5;

    private static final float SHOULDER_HEIGHT = 22;
    private static final float SHOULDER_SNEAKING = 18.8f;

    /** The middle of a leg, and how far back the legs of a sneaking player are. */
    private static final float HIP = 1.9f;

    private static final float LEG_BACK = 4;

    /** The place inside a limb where its closed shell shrinks to. */
    private static final Vector3fc ELBOW = new Vector3f(1, -5, 0);

    private static final Vector3fc SHIN = new Vector3f(0, 6, 0);

    /** How much further from the back the animal in a backpack keeps its head while its player sneaks. */
    private static final float ASIDE = 1;

    /** The middle of a hand, from the joint of its arm. */
    private static final Vector3fc HAND = new Vector3f(1, -9.5f, 0);

    /** A shell this small is hidden inside its limb. */
    static final float CLOSED = 0.35f;

    /** How high the belt is that a skirt hangs from, and how much of its length is left when it is gathered up. */
    private static final float BELT = 12.3f;

    static final float GATHERED = 0.5f;

    /** What a sneaking player's body does with something on it. */
    enum Sneak {
        /** It leans forward around the neck and sinks: the trunk. */
        LEANS,
        SINKS,
        /** Its place is already that of a sneaking player. */
        STAYS
    }

    private GearPose() {}

    /** A part of the trunk. */
    static Transformation body(GearPart part, boolean sneaking) {
        return place(new Quaternionf(), new Vector3f(part.middle()), part.size(), sneaking, Sneak.LEANS);
    }

    /** A skirt of an armour. @param length 1 for all of it, less for one that is gathered up to the belt */
    static Transformation skirt(GearPart part, boolean sneaking, float length) {
        Vector3f middle = new Vector3f(part.middle());
        middle.y = BELT + (middle.y - BELT) * length;
        Transformation whole = place(new Quaternionf(), middle, part.size(), sneaking, Sneak.LEANS);
        return new Transformation(
                whole.getTranslation(),
                whole.getLeftRotation(),
                whole.getScale().mul(1, length, 1),
                whole.getRightRotation());
    }

    /**
     * A part of an arm: a pauldron or a glove.
     *
     * @param open 1 for the whole shell, less for one that is closing into the arm
     */
    static Transformation arm(GearPart part, boolean sneaking, Posture posture, float open) {
        int side = part.hold().side();
        Quaternionf turn = turn(posture.arm(side));
        Vector3f at = turn.transform(shrunk(part, new Vector3f(side * ELBOW.x(), ELBOW.y(), ELBOW.z()), open))
                .add(shoulder(side, sneaking, posture.twist()));
        return place(turn, at, part.size() * open, sneaking, Sneak.STAYS);
    }

    /** From the axes of an arm that hangs straight down to the body's: the game measures two of its angles the other way. */
    private static Quaternionf turn(Posture.Arm arm) {
        return new Quaternionf().rotateZ(arm.z()).rotateY(-arm.y()).rotateX(-arm.x());
    }

    /** Where the joint of an arm is: the shoulders turn with the trunk. */
    private static Vector3f shoulder(int side, boolean sneaking, float twist) {
        return new Vector3f(side * SHOULDER, sneaking ? SHOULDER_SNEAKING : SHOULDER_HEIGHT, 0).rotateY(-twist);
    }

    /**
     * Where a hand is, from the feet of the player, in blocks: x to the side of the right hand, y up, z to the back.
     *
     * @param side 1 for the right hand, -1 for the left one
     */
    static Vector3f hand(int side, boolean sneaking, Posture posture) {
        return turn(posture.arm(side))
                .transform(new Vector3f(side * HAND.x(), HAND.y(), HAND.z()))
                .add(shoulder(side, sneaking, posture.twist()))
                .mul(PIXEL)
                .sub(0, sneaking ? SINK_ALL : 0, 0);
    }

    /** A part of a leg that stands still. */
    static Transformation leg(GearPart part, boolean sneaking, float open) {
        Vector3f at = shrunk(part, SHIN, open).add(part.hold().side() * HIP, 0, sneaking ? LEG_BACK : 0);
        return place(new Quaternionf(), at, part.size() * open, sneaking, Sneak.STAYS);
    }

    /**
     * A part of a backpack, which leans with the trunk.
     *
     * @param turn around its joint
     * @param down how far it is down in the bag, and {@code out} how much further from the back than usual, in pixels
     */
    static Transformation pack(GearPart part, Quaternionf turn, float down, float out, boolean sneaking) {
        // The head of an animal stays upright when the bag leans: so does the player's own, which is right before it.
        boolean upright = sneaking && part.hold() == GearPart.Hold.FRIEND;
        Quaternionf turned = upright ? new Quaternionf(turn).rotateLocalX(LEAN) : turn;
        Vector3f at = turned.transform(new Vector3f(part.middle()))
                .add(part.joint())
                .add(0, -down, out + (upright ? ASIDE : 0));
        return place(turned, at, part.size(), sneaking, Sneak.LEANS);
    }

    /**
     * A part of a pet, whose display is at its zero.
     *
     * @param turn of the model, and {@code at} the place of its middle, on a pet that looks to -z
     */
    static Transformation pet(Quaternionf turn, Vector3fc at, float size) {
        return new Transformation(seen(at), seen(turn), new Vector3f(size, size, size), new Quaternionf());
    }

    private static Vector3f shrunk(GearPart part, Vector3fc into, float open) {
        return new Vector3f(part.middle()).sub(into).mul(open).add(into);
    }

    /**
     * From the body to a display on top of it.
     *
     * @param turn of the model, and {@code at} the place of its middle, both on a body that stands upright
     * @param sneak what happens to it when the player sneaks
     */
    static Transformation place(Quaternionf turn, Vector3f at, float size, boolean sneaking, Sneak sneak) {
        Quaternionf turned = new Quaternionf(turn);
        Vector3f middle = new Vector3f(at);
        if (sneaking && sneak == Sneak.LEANS) {
            Quaternionf lean = new Quaternionf().rotateX(-LEAN);
            lean.transform(middle.sub(0, NECK, 0)).add(0, NECK, 0);
            turned.premul(lean);
        }
        if (sneaking && sneak != Sneak.STAYS) {
            middle.sub(0, SINK, 0);
        }
        float seat = sneaking ? Wearers.SNEAKING_HEIGHT + SINK_ALL : Wearers.HEIGHT;
        return new Transformation(
                seen(middle).sub(0, seat, 0), seen(turned), new Vector3f(size, size, size), new Quaternionf());
    }

    /** A way on the body, in pixels, as a display has it, in blocks. */
    static Vector3f seen(Vector3fc onBody) {
        return new Vector3f(-onBody.x(), onBody.y(), -onBody.z()).mul(PIXEL);
    }

    private static Quaternionf seen(Quaternionf onBody) {
        return new Quaternionf(-onBody.x, onBody.y, -onBody.z, onBody.w);
    }
}
