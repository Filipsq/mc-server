package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** On land the double comes from where there is room for it. */
final class RunwayTest {

    private static final double NOTHING = Double.NaN;

    private static double length(List<Vector3f> way) {
        double all = 0;
        for (int i = 1; i < way.size(); i++) {
            all += Math.hypot(way.get(i).x - way.get(i - 1).x, way.get(i).z - way.get(i - 1).z);
        }
        return all;
    }

    /** It never ends anywhere else, and somebody who looks from the right sees it come from the left. */
    @Test
    void onAWidePierItComesFromBehindOnTheOtherSideOfTheEyes() {
        for (int eyes : new int[] {1, -1}) {
            List<Vector3f> way = Runway.find((left, ahead, height) -> 0, eyes);
            assertEquals(4.2, length(way), 0.01);
            assertEquals(0, way.getLast().length(), 1e-6);
            Vector3f from = way.getFirst();
            assertTrue(from.z < -3.5, "it comes from " + from);
            assertTrue(from.x * eyes > 0.5, "it comes from " + from);
        }
    }

    @Test
    void onANarrowPierItComesStraightFromBehind() {
        List<Vector3f> way = Runway.find((left, ahead, height) -> Math.abs(left) < 0.8 ? 0 : NOTHING, 1);
        assertTrue(length(way) > 3.5);
        assertTrue(Math.abs(way.getFirst().x) < 0.8);
    }

    @Test
    void whereTheWallIsBehindItComesFromTheSide() {
        List<Vector3f> way = Runway.find((left, ahead, height) -> ahead > -0.5 ? 0 : NOTHING, 1);
        assertTrue(length(way) > 3.5);
        assertTrue(way.getFirst().x > 3.5, "it comes from " + way.getFirst());
        // And from the side of the eyes only if the other one is closed.
        way = Runway.find((left, ahead, height) -> ahead > -0.5 && left < 0.2 ? 0 : NOTHING, 1);
        assertTrue(way.getFirst().x < -3.5, "it comes from " + way.getFirst());
    }

    /** Nobody climbs onto a roof or falls from it, and a flat way is better than stairs. */
    @Test
    void itTakesStepsButNoWalls() {
        assertTrue(Runway.find((left, ahead, height) -> ahead < -0.5 || Math.abs(left) > 0.5 ? 2 : 0, 1)
                .isEmpty());
        List<Vector3f> stairs = Runway.find((left, ahead, height) -> Math.floor(-ahead) * 0.5, 1);
        assertTrue(stairs.getFirst().y < 0.6, "there is a way without stairs, not from " + stairs.getFirst());
        List<Vector3f> down =
                Runway.find((left, ahead, height) -> ahead < -1 ? 0.5 : Math.abs(left) > 1 ? NOTHING : 0, 1);
        assertEquals(0.5, down.getFirst().y, 1e-6);
        assertTrue(length(down) > 3.5);
    }

    @Test
    void withoutRoomThereIsNoWay() {
        assertTrue(Runway.find((left, ahead, height) -> NOTHING, 1).isEmpty());
        assertTrue(Runway.find((left, ahead, height) -> Math.hypot(left, ahead) < 1 ? 0 : NOTHING, -1)
                .isEmpty());
    }
}
