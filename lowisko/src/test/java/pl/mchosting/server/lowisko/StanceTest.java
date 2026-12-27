package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import java.util.function.Consumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** The double of the angler stays in one piece, whatever happens in the fight. */
final class StanceTest {

    /** A fish in the water in front of a pier, in pixels. */
    private static final Vector3f FISH = new Vector3f(0, -12, 100);

    /** Half of the length of the parts of an arm and of a leg. */
    private static final float ARM = 3;

    private static final float LEG = 3;

    /** Whole fights, with what the body does in every tick of them. */
    private static void fights(Consumer<Stance> look) {
        Random random = new Random(8);
        for (int i = 0; i < 40; i++) {
            Tussle fight = new Tussle(
                    i % 7,
                    Temper.values()[i % 5],
                    FightLevel.SREDNI,
                    Grip.of(FightLevel.SREDNI.field),
                    Power.BRAK,
                    false,
                    false,
                    false,
                    random);
            TussleSim hands = new TussleSim(i % 2 == 0 ? TussleSim.CLUMSY : TussleSim.USUAL, random);
            Stance stance = new Stance(i % 2 == 0);
            Tussle.Phase before = fight.phase();
            while (fight.state() == Tussle.State.FIGHTING) {
                hands.step(fight);
                double side = random.nextGaussian() * 15;
                stance.take(Moves.of(fight, side));
                boolean answers = fight.phase() == Tussle.Phase.ANSWERS;
                if (answers && before != Tussle.Phase.ANSWERS) {
                    // As hard as it gets in TussleShow.
                    stance.jolt(-14, 0, -18, 26);
                }
                stance.reels(fight.order() == Order.REEL && !answers);
                stance.wind(fight.order() == Order.REEL ? 0.5 : 0);
                stance.trembles(fight.gauge());
                before = fight.phase();
                stance.tick(new Vector3f(FISH).add((float) side, random.nextFloat() * 30, 0));
                look.accept(stance);
            }
        }
    }

    private static Vector3f at(Matrix4f part, float x, float y, float z) {
        return part.transformPosition(new Vector3f(x, y, z).mul(Stance.PIXEL)).div(Stance.PIXEL);
    }

    @Test
    void noNumberIsEverBroken() {
        fights(stance -> {
            for (Skin.Limb limb : Skin.Limb.values()) {
                assertTrue(stance.limb(limb).isFinite(), limb.name());
            }
            for (int i = 0; i < Stance.PIECES; i++) {
                assertTrue(stance.rod(i).isFinite(), "rod " + i);
            }
        });
    }

    /** The upper and the lower half of every arm and leg meet, and the feet stay on the planks. */
    @Test
    void theLimbsHoldTogether() {
        Skin.Limb[][] pairs = {
            {Skin.Limb.RIGHT_ARM, Skin.Limb.RIGHT_HAND},
            {Skin.Limb.LEFT_ARM, Skin.Limb.LEFT_HAND},
            {Skin.Limb.RIGHT_THIGH, Skin.Limb.RIGHT_SHIN},
            {Skin.Limb.LEFT_THIGH, Skin.Limb.LEFT_SHIN}
        };
        fights(stance -> {
            for (Skin.Limb[] pair : pairs) {
                float half = pair[0].name().contains("ARM") ? ARM : LEG;
                float gap = at(stance.limb(pair[0]), 0, -half, 0).distance(at(stance.limb(pair[1]), 0, half, 0));
                // A limb is four pixels wide, so what is bent still touches.
                assertTrue(gap < 4.6f, pair[0] + " is " + gap + " pixels away from " + pair[1]);
            }
            for (Skin.Limb shin : new Skin.Limb[] {Skin.Limb.RIGHT_SHIN, Skin.Limb.LEFT_SHIN}) {
                float sole = at(stance.limb(shin), 0, -LEG, 0).y;
                assertTrue(sole > -1.5f && sole < 3.5f, shin + " stands at " + sole);
            }
        });
    }

    /** Both hands are at the rod all the time, one of them at the crank when it reels. */
    @Test
    void theHandsHoldTheRod() {
        fights(stance -> {
            Vector3f grip = at(stance.rod(0), 0, 0, 0);
            for (Skin.Limb hand : new Skin.Limb[] {Skin.Limb.RIGHT_HAND, Skin.Limb.LEFT_HAND}) {
                float away = at(stance.limb(hand), 0, -ARM, 0).distance(grip);
                assertTrue(away < 16, hand + " is " + away + " pixels away from the rod");
            }
        });
    }

    @Test
    void theRodBendsTowardsThePull() {
        Stance stance = new Stance(false);
        float straight = bent(stance, 0);
        float bent = bent(stance, 60);
        assertTrue(bent < straight - 4, "the tip came down from " + straight + " only to " + bent);
    }

    private static float bent(Stance stance, double bend) {
        stance.take(new Stance.Pose(8, 0, 0, 1.2, 1, 8, 0, 46, bend, 0, -8));
        for (int i = 0; i < 80; i++) {
            stance.tick(FISH);
        }
        return stance.tip().y;
    }

    /** What nobody asks for comes to rest: a display that is sent the same pose again and again would never arrive. */
    @Test
    void afterAPushItStandsStillAgain() {
        Stance stance = new Stance(false);
        stance.take(Stance.READY);
        stance.jolt(20, 10, 20, 30);
        for (int i = 0; i < 200; i++) {
            stance.tick(FISH);
        }
        Matrix4f before = stance.limb(Skin.Limb.BODY);
        stance.tick(FISH);
        assertTrue(before.equals(stance.limb(Skin.Limb.BODY), 0.02f), "it still moves");
        assertFalse(before.equals(new Matrix4f(), 0.02f));
    }
}
