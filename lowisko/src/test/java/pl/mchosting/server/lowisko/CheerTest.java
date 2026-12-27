package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** After a won fight the double is glad and shows its fish, and it looks alive all the time. */
final class CheerTest {

    private static final Vector3f WATER = new Vector3f(0, -12, 80);

    /** Ticks in which the fish is there: the soonest and the latest one ({@link FishShow}). */
    private static final int[] ARRIVES = {13, 19, 25, 43};

    private static final int SHOWN = 90;

    /** How much higher the hand holds a tall fish than one that can be held at any height, in pixels. */
    private static final double[] HIGHER = {0, 3, 99};

    /** From the elbow to the end of the fist and from the knee to the sole. */
    private static final float FIST = -5;

    private static final float SOLE = -6;

    private interface Look {
        void at(Stance stance, int side, double heavy, double hand, int since);
    }

    private static void all(Look look) {
        for (int arrives : ARRIVES) {
            for (int side : new int[] {1, -1}) {
                for (int i = 0; i < 9; i++) {
                    double heavy = i % 3 / 2.0;
                    double hand = Math.min(Cheer.HIGHEST, Cheer.lifted(heavy) + HIGHER[i / 3]);
                    Stance stance = new Stance(false);
                    Cheer cheer = new Cheer(side, heavy, hand, arrives);
                    for (int tick = 0; tick < 30; tick++) {
                        stance.tick(WATER);
                    }
                    for (int since = -arrives; since < SHOWN; since++) {
                        cheer.tick(stance);
                        stance.tick(WATER);
                        look.at(stance, side, heavy, hand, since);
                    }
                }
            }
        }
    }

    private static Vector3f at(Matrix4f part, float y) {
        return StanceTest.at(part, 0, y, 0);
    }

    private static Skin.Limb upper(int side) {
        return side > 0 ? Skin.Limb.RIGHT_ARM : Skin.Limb.LEFT_ARM;
    }

    private static Skin.Limb lower(int side) {
        return side > 0 ? Skin.Limb.RIGHT_HAND : Skin.Limb.LEFT_HAND;
    }

    /** An arm stretched out to the side looks like a scarecrow: this one is bent, or it holds up a tall fish. */
    @Test
    void theArmWithTheFishIsNeverStretchedOut() {
        all((stance, side, heavy, hand, since) -> {
            if (since < 4) {
                return;
            }
            Vector3f shoulder = at(stance.limb(upper(side)), 0);
            Vector3f elbow = at(stance.limb(lower(side)), 0);
            Vector3f arm = at(stance.limb(lower(side)), FIST).sub(shoulder);
            double bent = Math.toDegrees(elbow.sub(shoulder).angle(arm)) * 2;
            double aside = Math.abs(arm.x) / arm.length();
            String when = bent + " degrees and " + aside + " to the side with a hand at " + hand + " after " + since;
            assertTrue(bent > 30 || arm.y > 1.5, "bent only by " + when);
            assertTrue(aside < 0.9, "bent by " + when);
        });
    }

    /** The fish goes up and down with the hand, on the side where it is shown. */
    @Test
    void theFishLiesInTheHand() {
        all((stance, side, heavy, hand, since) -> {
            if (since < 5) {
                return;
            }
            Vector3f fist = at(stance.limb(lower(side)), FIST);
            double fish = hand + Cheer.lifts(heavy, since) / Stance.PIXEL;
            assertEquals(fish, fist.y, 1.6, "after " + since);
            assertEquals(Cheer.PALM, -side * fist.x, 1.6, "after " + since);
        });
    }

    /** Whoever looks at it for half a second always sees that something moves. */
    @Test
    void itIsNeverStiff() {
        Matrix4f[] before = new Matrix4f[1];
        all((stance, side, heavy, hand, since) -> {
            if (since > 0 && since % 10 == 0) {
                Matrix4f now = stance.limb(Skin.Limb.BODY).mul(stance.limb(Skin.Limb.HEAD));
                assertTrue(before[0] == null || !before[0].equals(now, 0.01f), "nothing moved until " + since);
                before[0] = now;
            } else if (since <= 0) {
                before[0] = null;
            }
        });
    }

    /** It jumps while the fish is in the air, also if that is soon there, and stands again when it comes. */
    @Test
    void itJumpsForJoyAndLandsBeforeTheFish() {
        double[] high = new double[1];
        all((stance, side, heavy, hand, since) -> {
            double feet = Math.min(sole(stance, Skin.Limb.LEFT_SHIN), sole(stance, Skin.Limb.RIGHT_SHIN));
            high[0] = since < 0 ? Math.max(high[0], feet) : 0;
            if (since == -1) {
                assertTrue(high[0] > 5, "it jumped only " + high[0] + " pixels");
            }
            if (since >= -1 && since < 15) {
                assertEquals(0, feet, 0.5, "it does not stand after " + since);
            }
        });
    }

    private static double sole(Stance stance, Skin.Limb shin) {
        return at(stance.limb(shin), SOLE).y;
    }

    /** Whatever happens, the parts of a limb touch each other. */
    @Test
    void theLimbsHoldTogether() {
        all((stance, side, heavy, hand, since) ->
                StanceTest.holdTogether(stance, since + " ticks after the fish came"));
    }
}
