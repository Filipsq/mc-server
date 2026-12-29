package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StepsTest {

    /** A walking player, blocks a tick. */
    private static final double WALK = .216;

    private final Steps steps = new Steps();

    private void walk(int ticks, double way) {
        for (int i = 0; i < ticks; i++) {
            steps.step(way);
        }
    }

    /** How far it is from one place in the stride to another. */
    private static double apart(double one, double other) {
        double d = Math.abs(one - other) % (2 * Math.PI);
        return Math.min(d, 2 * Math.PI - d);
    }

    @Test
    void theLimbsSwingWiderTheFasterTheyGo() {
        walk(30, WALK);
        assertEquals(WALK * 4, steps.ahead(0).wide(), 1e-3);
        walk(30, .28);
        assertEquals(1, steps.ahead(0).wide(), 1e-3);
        walk(30, 0);
        assertEquals(0, steps.ahead(0).wide(), 1e-3);
    }

    @Test
    void knowsWhereTheLimbsWillBeWhenTheWalkGoesOn() {
        walk(7, WALK);
        Steps.Stride expected = steps.ahead(3);
        walk(3, WALK);
        assertEquals(0, apart(expected.phase(), steps.ahead(0).phase()), 1e-4);
        assertEquals(expected.wide(), steps.ahead(0).wide(), 1e-5);
        double between = steps.ahead(.5).phase();
        assertTrue(apart(between, steps.ahead(0).phase())
                < apart(steps.ahead(1).phase(), steps.ahead(0).phase()));
    }

    @Test
    void aTeleportIsNoStepButTheWalkGoesOnUntilTheGameHearsOfIt() {
        Steps same = new Steps();
        for (int i = 0; i < 13; i++) {
            same.step(WALK);
        }
        walk(10, WALK);
        steps.coast(2);
        walk(2, 0);
        steps.step(WALK);
        assertEquals(0, apart(same.ahead(0).phase(), steps.ahead(0).phase()), 1e-4);
        double before = steps.ahead(0).wide();
        steps.step(300);
        assertTrue(steps.ahead(0).wide() < before);
    }

    @Test
    void aBlowShakesTheLimbsAndANewBodyStandsStill() {
        steps.shake();
        assertEquals(1, steps.ahead(0).wide());
        walk(1, 0);
        assertEquals(.9, steps.ahead(0).wide(), 1e-6);
        steps.stop();
        assertEquals(Steps.Stride.NONE, steps.ahead(3));
    }
}
