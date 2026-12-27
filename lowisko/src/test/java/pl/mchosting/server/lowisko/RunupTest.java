package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The double comes running to its place and stands there when the first order comes. */
final class RunupTest {

    /** Ticks until the eyes are so far out of the head that the double is there, at the latest. */
    private static final int LATEST = 9;

    private static Runup straight(double pixels) {
        return new Runup(List.of(new Vector3f(0, 0, (float) -pixels), new Vector3f()));
    }

    /** Never back, never faster than it runs, and in the end exactly at its place. */
    @ParameterizedTest
    @ValueSource(doubles = {5, 12, 30, 64, 71})
    void itRunsAndStops(double pixels) {
        Runup way = straight(pixels);
        double before = way.left();
        assertEquals(pixels, before, 1e-3);
        int ticks = 0;
        boolean goes = true;
        while (goes) {
            goes = way.tick();
            ticks++;
            double step = before - way.left();
            assertTrue(step >= 0 && step <= Runup.FAST + 1e-6, "a step of " + step + " pixels");
            before = way.left();
        }
        assertEquals(way.lasts, ticks);
        assertEquals(0, way.at().length(), 1e-3);
        assertEquals(0, way.heading(), 1e-3);
        assertEquals(0, way.runs(), 1e-6);
    }

    /** Whoever plays has to answer the first order with a double that stands. */
    @Test
    void theLongestWayIsOverBeforeTheFirstOrder() {
        for (Boat boat : Boat.values()) {
            for (BoatLook.Place place : BoatLook.of(boat).places()) {
                List<Vector3f> run = place.entry().way();
                if (!run.isEmpty()) {
                    int lasts = new Runup(pixels(run)).lasts;
                    assertTrue(lasts + LATEST <= Tussle.OPENING, boat + " needs " + lasts + " ticks");
                }
            }
        }
        List<Vector3f> land = Runway.find((left, ahead, height) -> 0, point -> true, 1);
        assertTrue(new Runup(pixels(land)).lasts + LATEST <= Tussle.OPENING);
    }

    static List<Vector3f> pixels(List<Vector3f> blocks) {
        return blocks.stream()
                .map(point -> new Vector3f(point).div(Stance.PIXEL))
                .toList();
    }

    /** A foot on the ground stays where it is while the body goes on, or it would glide like on ice. */
    @Test
    void theFeetDoNotSlide() {
        Runup way = straight(400);
        for (boolean left : new boolean[] {true, false}) {
            Double stood = null;
            int still = 0;
            for (int i = 0; i < 60; i++) {
                way.tick();
                Vector3f foot = way.foot(left);
                double place = way.at().z + foot.z;
                if (foot.y == 0 && stood != null) {
                    assertEquals(stood, place, 0.4, "it slides");
                    still++;
                }
                stood = foot.y == 0 ? place : null;
            }
            assertTrue(still > 5, "the foot was never on the ground");
        }
    }

    @Test
    void oneFootComesDownAfterTheOther() {
        Runup way = straight(300);
        List<Integer> steps = new ArrayList<>();
        for (int i = 0; way.tick(); i++) {
            if (way.steps()) {
                steps.add(i);
            }
        }
        assertTrue(steps.size() >= 300 / Runup.STEP - 3, "only " + steps);
        for (int i = 1; i < steps.size(); i++) {
            int between = steps.get(i) - steps.get(i - 1);
            assertTrue(between >= 2 && between <= 5, "steps at " + steps);
        }
    }

    /** It looks where it runs and turns to the fish only at the end. */
    @Test
    void itLooksAlongItsWay() {
        Runup way = new Runup(List.of(new Vector3f(50, 0, 0), new Vector3f()));
        assertEquals(90, way.heading(), 1e-3);
        while (!way.brakes()) {
            way.tick();
        }
        assertTrue(way.heading() > 0);
        while (way.tick()) {
            assertTrue(way.heading() < 90);
        }
        assertEquals(0, way.heading(), 1e-3);
    }

    @Test
    void theHeelsAreInTheGroundOnlyAtTheEnd() {
        Runup way = straight(64);
        assertFalse(way.brakes());
        assertEquals(1, way.runs(), 1e-6);
        while (way.left() > Runup.FAST * Runup.BRAKES / 2 + 1e-6) {
            assertFalse(way.brakes());
            way.tick();
        }
        assertTrue(way.brakes());
    }
}
