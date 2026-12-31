package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Random;
import java.util.function.Consumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** The double of the angler stays in one piece, whatever happens in the fight. */
final class StanceTest {

    /** A fish in the water in front of a pier, in pixels. */
    private static final Vector3f FISH = new Vector3f(0, -12, 100);

    /** How far below its own joint every part of a limb ends: there the next one begins, or it is the fist or the sole. */
    private static final float UPPER = 4;

    private static final float LOWER = 5;
    private static final float LEG = 6;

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
                    0,
                    false,
                    false,
                    i % 4 == 0,
                    EnumSet.allOf(Order.class),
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
                boolean holds =
                        fight.phase() == Tussle.Phase.HOLDS && fight.reel().inside();
                stance.reels(holds);
                stance.wind(holds ? 0.06 : 0);
                stance.trembles(fight.phase() == Tussle.Phase.JERKS ? 0.45 : 0.3);
                before = fight.phase();
                stance.tick(new Vector3f(FISH).add((float) side, random.nextFloat() * 30, 0));
                look.accept(stance);
            }
        }
    }

    static Vector3f at(Matrix4f part, float x, float y, float z) {
        return part.transformPosition(new Vector3f(x, y, z).div(16)).div(Stance.PIXEL);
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
        fights(stance -> {
            holdTogether(stance, "in a fight");
            for (Skin.Limb shin : new Skin.Limb[] {Skin.Limb.RIGHT_SHIN, Skin.Limb.LEFT_SHIN}) {
                assertEquals(0, at(stance.limb(shin), 0, -LEG, 0).y, 1, shin + " does not stand on the ground");
            }
        });
    }

    static void holdTogether(Stance stance, String when) {
        for (Skin.Limb[] pair : PAIRS) {
            float length = pair[0].name().contains("ARM") ? UPPER : LEG;
            float gap = at(stance.limb(pair[0]), 0, -length, 0).distance(at(stance.limb(pair[1]), 0, 0, 0));
            assertTrue(gap < 0.1f, pair[0] + " is " + gap + " pixels away from " + pair[1] + " " + when);
        }
    }

    private static final Skin.Limb[][] PAIRS = {
        {Skin.Limb.RIGHT_ARM, Skin.Limb.RIGHT_HAND},
        {Skin.Limb.LEFT_ARM, Skin.Limb.LEFT_HAND},
        {Skin.Limb.RIGHT_THIGH, Skin.Limb.RIGHT_SHIN},
        {Skin.Limb.LEFT_THIGH, Skin.Limb.LEFT_SHIN}
    };

    /** When it comes running over the deck, up and down steps and around corners, it stays in one piece, too, and ends at its place. */
    @Test
    void itAlsoHoldsTogetherWhenItRuns() {
        for (Boat boat : Boat.values()) {
            for (BoatLook.Place place : BoatLook.of(boat).places()) {
                if (place.entry().way().isEmpty()) {
                    continue;
                }
                Runup way = new Runup(RunupTest.pixels(place.entry().way()));
                Stance stance = new Stance(false);
                stance.comes(way, Moves.RUNS);
                for (int i = 0; i < 80; i++) {
                    if (stance.runs()) {
                        stance.take(stance.brakes() ? Moves.BRAKES : Moves.RUNS);
                    }
                    stance.tick(FISH);
                    for (Skin.Limb limb : Skin.Limb.values()) {
                        assertTrue(stance.limb(limb).isFinite(), boat + " " + limb);
                    }
                    holdTogether(stance, "on the way over " + boat);
                }
                assertFalse(stance.runs(), boat + " still runs");
                Vector3f body = at(stance.limb(Skin.Limb.BODY), 0, 0, 0);
                assertTrue(Math.hypot(body.x, body.z) < 8, boat + ": it stands at " + body);
            }
        }
    }

    /** Both hands are at the rod all the time, one of them at the crank when it reels. */
    @Test
    void theHandsHoldTheRod() {
        fights(stance -> {
            Vector3f grip = at(stance.rod(0), 0, 0, 0);
            for (Skin.Limb hand : new Skin.Limb[] {Skin.Limb.RIGHT_HAND, Skin.Limb.LEFT_HAND}) {
                float away = at(stance.limb(hand), 0, -LOWER, 0).distance(grip);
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
