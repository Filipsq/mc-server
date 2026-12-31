package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** The mouse in a fight: every quick move to one side counts once. */
final class WristTest {

    /** All swings that are found in some moves, each of them so many degrees to the right and upwards in a tick. */
    private static List<Order> swings(double[]... moves) {
        Wrist wrist = new Wrist();
        List<Order> found = new ArrayList<>();
        for (double[] move : moves) {
            wrist.moves(move[0], move[1]).ifPresent(found::add);
        }
        return found;
    }

    private static double[] to(double right, double up) {
        return new double[] {right, up};
    }

    @Test
    void aQuickMoveIsASwing() {
        assertEquals(List.of(Order.SWING_LEFT), swings(to(-12, 0)));
        assertEquals(List.of(Order.SWING_RIGHT), swings(to(4, 0), to(4, 1), to(4, 1)));
        assertEquals(List.of(Order.SWING_UP), swings(to(-1, 5), to(1, 6)));
        assertEquals(List.of(Order.SWING_DOWN), swings(to(3, -8), to(3, -8)));
    }

    /** Hardly anybody moves the mouse straight. */
    @Test
    void aCrookedMoveCountsForTheSideWhereItGoesMost() {
        assertEquals(List.of(Order.SWING_LEFT), swings(to(-7, 4), to(-7, 4)));
        assertEquals(List.of(Order.SWING_LEFT), swings(to(-12, 10), to(-12, 10)));
        assertEquals(List.of(Order.SWING_UP), swings(to(-5, 7), to(-5, 7)));
    }

    @Test
    void howeverFarItGoesItCountsOnce() {
        assertEquals(List.of(Order.SWING_LEFT), swings(to(-20, 0), to(-30, 0), to(-30, 2), to(-10, 0), to(-4, 0)));
    }

    @Test
    void theHandHasToRestOrToTurnBeforeTheNextOne() {
        assertEquals(
                List.of(Order.SWING_LEFT, Order.SWING_LEFT),
                swings(to(-20, 0), to(0, 0), to(0, 0), to(0, 0), to(-20, 0)));
        assertEquals(List.of(Order.SWING_LEFT, Order.SWING_RIGHT), swings(to(-20, 0), to(20, 0)));
        assertEquals(List.of(Order.SWING_LEFT, Order.SWING_UP), swings(to(-20, 0), to(1, 12)));
    }

    /** On a slow connection a tick may see nothing, and the next one twice as much. */
    @Test
    void aGapInTheMiddleMakesNoSecondSwing() {
        assertEquals(List.of(Order.SWING_LEFT), swings(to(-14, 0), to(0, 0), to(-19, 2)));
        assertEquals(List.of(Order.SWING_UP), swings(to(1, 12), to(0, 0), to(0, 0), to(-2, 15)));
    }

    /** What begins askew is not decided before it is clear where it goes. */
    @Test
    void aBowCountsForTheSideWhereItEnds() {
        assertEquals(List.of(Order.SWING_UP), swings(to(-8, 6), to(-4, 15), to(0, 20), to(0, 8)));
        List<Order> two = swings(to(-9, 0), to(-9, 1), to(0, 0), to(5, 1), to(8, 3), to(6, 9), to(2, 14), to(0, 12));
        assertEquals(Order.SWING_LEFT, two.getFirst());
        assertEquals(Order.SWING_UP, two.getLast());
    }

    /** The hand comes back slowly to where it was. */
    @Test
    void aCalmWayBackIsNoSwing() {
        Wrist wrist = new Wrist();
        assertEquals(Order.SWING_LEFT, wrist.moves(-20, 0).orElseThrow());
        for (int tick = 0; tick < 40; tick++) {
            assertTrue(wrist.moves(2, 0).isEmpty());
        }
    }

    /** Whoever only looks around, or whose hand shakes, has not swung anything. */
    @Test
    void lookingAroundIsNoSwing() {
        Wrist wrist = new Wrist();
        Random random = new Random(3);
        for (int tick = 0; tick < 2000; tick++) {
            double slow = Math.sin(tick * 0.02);
            assertTrue(wrist.moves(slow + random.nextGaussian() * 0.3, random.nextGaussian() * 0.3)
                    .isEmpty());
        }
    }
}
