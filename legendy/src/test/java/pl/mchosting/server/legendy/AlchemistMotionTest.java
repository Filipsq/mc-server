package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** The work of the alchemist on the square: his arms, and which potion is where. */
final class AlchemistMotionTest {
    private static final int ROUNDS = AlchemistMotion.ROUND * AlchemistMotion.BREWS;

    @Test
    void theKettleTakesTheColourOfTheFlaskThatIsPoured() {
        for (int frame = 0; frame < 2 * ROUNDS; frame++) {
            if (AlchemistMotion.flows(frame)) assertTrue(AlchemistMotion.pouring(frame), "poured by nobody: " + frame);
            if (AlchemistMotion.brew(frame + 1) == AlchemistMotion.brew(frame)) continue;
            assertTrue(AlchemistMotion.flows(frame + 1), "the colour changes by itself: " + frame);
            assertEquals(AlchemistMotion.held(frame + 1), AlchemistMotion.brew(frame + 1));
        }
        assertEquals(AlchemistMotion.brew(0), AlchemistMotion.brew(ROUNDS));
        assertNotEquals(AlchemistMotion.brew(0), AlchemistMotion.brew(AlchemistMotion.ROUND));
    }

    @Test
    void aFlaskIsChangedWhileHeHoldsIt() {
        for (int frame = 0; frame < ROUNDS; frame++) {
            if (AlchemistMotion.held(frame + 1) == AlchemistMotion.held(frame)) continue;
            assertFalse(AlchemistMotion.pouring(frame + 1));
            assertEquals(AlchemistMotion.NEXT, Math.floorMod(frame + 1, AlchemistMotion.ROUND));
        }
    }

    @Test
    void thePotionFallsIntoTheKettle() {
        Vector3f brew = Alchemist.brew(), mouth = Alchemist.mouth();
        double beside = Math.hypot(mouth.x - brew.x, mouth.z - brew.z);
        assertTrue(beside < .6, "the potion misses the kettle by " + beside);
        assertTrue(mouth.y > brew.y + .3, "the flask is in the kettle");
    }

    @Test
    void theSpoonGoesRoundWithoutAJump() {
        for (int frame = 0; frame < AlchemistMotion.CIRCLE; frame++) {
            var now = AlchemistMotion.stir(frame);
            var next = AlchemistMotion.stir(frame + 1);
            assertTrue(Math.hypot(next.aside() - now.aside(), next.up() - now.up()) < 7);
            var again = AlchemistMotion.stir(frame + AlchemistMotion.CIRCLE);
            assertEquals(now.aside(), again.aside(), .001);
            assertEquals(now.up(), again.up(), .001);
        }
    }
}
