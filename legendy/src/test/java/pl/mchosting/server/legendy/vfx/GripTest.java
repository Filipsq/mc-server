package pl.mchosting.server.legendy.vfx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.junit.jupiter.api.Test;

class GripTest {
    private static void at(double x, double y, double z, Vector3fc point) {
        assertTrue(
                point.distance((float) x, (float) y, (float) z) < 1e-4,
                "expected " + x + " " + y + " " + z + ", got " + point);
    }

    /** The side a weapon strikes with. */
    private static Vector3f face(Grip grip) {
        return grip.turn().transform(new Vector3f(1, 0, 0));
    }

    @Test
    void aimIsReadAsThePlayerSeesIt() {
        at(0, 0, -2, Grip.of(0, 0, 0, 0, 0, 0, 1).along(2));
        at(0, 4, 0, Grip.of(0, 0, 0, 0, 90, 0, 2).along(2));
        at(3, 1, 1, Grip.of(1, 1, -1, 90, 0, 0, 1).along(2));
        at(0, -1, 0, face(Grip.of(0, 0, 0, 0, 0, 0, 1)));
        at(-1, 0, 0, face(Grip.of(0, 0, 0, 0, 0, 90, 1)));
        at(1, 0, 0, face(Grip.of(0, 0, 0, 0, 0, -90, 1)));
        // Over the shoulder the head is behind, and it still comes down with the same side.
        assertTrue(Grip.of(0, 0, 0, 0, 150, 0, 1).along(1).z > .8);
    }

    @Test
    void theHeadOfAWeaponThatReachesLandsOnTheSpot() {
        Vector3f spot = new Vector3f(.8f, -1.62f, -5);
        Grip grip = Grip.of(.4, -.9, 0, 0, 0, 0, 1).reaching(spot, 2, .5, 1, 4);
        Vector3f head = grip.along(2);
        assertEquals(spot.x, head.x, .05);
        assertEquals(spot.z, head.z, .05);
        assertEquals(spot.y, head.y - .5 * grip.size(), 1e-3, "it lies on the ground with the side that strikes");
        at(.4, -.9, 0, grip.place());
        // Too close or too far, it stops growing and points there.
        assertEquals(
                1,
                Grip.of(0, -.9, 0, 0, 0, 0, 1)
                        .reaching(new Vector3f(0, -1.62f, -.4f), 2, .5, 1, 4)
                        .size());
        assertEquals(
                4,
                Grip.of(0, -.9, 0, 0, 0, 0, 1)
                        .reaching(new Vector3f(9, -1.62f, -20), 2, .5, 1, 4)
                        .size());
    }

    @Test
    void aPoseOnTheGroundTurnsAgainstTheLook() {
        Grip down = Grip.of(0, 0, 2, 0, 0, 0, 1);
        // The player looks 90 degrees down: what was ahead is now at the top of the view.
        Grip seen = down.tipped(90);
        at(0, 2, 0, seen.place());
        at(0, 3, 0, seen.along(1));
        Grip back = seen.tipped(-90);
        at(0, 0, -2, back.place());
    }

    @Test
    void halfWayIsHalfWay() {
        Grip from = Grip.of(0, 0, 0, 0, 0, 0, 1), to = Grip.of(1, 0, 0, 0, 90, 0, 3);
        Grip half = from.toward(to, .5f);
        assertEquals(2, half.size(), 1e-5);
        float s = (float) Math.sqrt(2);
        at(.5, s, -s, half.along(1));
        at(1, 6, 0, from.toward(to, 1).along(2));
    }

    @Test
    void inAMirrorEverythingChangesSides() {
        Grip right = Grip.of(.6, -.4, .7, 25, 40, 90, 1.5), left = right.mirrored();
        Vector3f head = right.along(2);
        at(-head.x, head.y, head.z, left.along(2));
        at(
                right.place().x(),
                right.place().y(),
                right.place().z(),
                left.mirrored().place());
        at(head.x, head.y, head.z, left.mirrored().along(2));
        assertEquals(right.size(), left.size());
    }
}
