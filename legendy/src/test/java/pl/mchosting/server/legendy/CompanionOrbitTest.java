package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class CompanionOrbitTest {
    @Test
    void twentyFiveCompanionsFlyLikeTheirModels() {
        int count = 0;
        for (int id = 0; id < Roster.NAMES.length; id++) if (CompanionOrbit.flies(id)) count++;
        assertEquals(25, count);
        assertTrue(CompanionOrbit.flies(5) && CompanionOrbit.flies(19) && !CompanionOrbit.flies(0));
    }

    private static double[] at(CompanionStyle style, int side, int rank, long frame, double motion, boolean yielding) {
        return CompanionOrbit.offset(
                new CompanionStyle.Post(style, side, rank), frame, 0, 1, motion, CompanionOrbit.Room.USUAL, yielding);
    }

    @Test
    void inAFightTheyKeepToTheSidesAndTheBiggerTheFurther() {
        // Looking south: the right hand is west (-x).
        var big = new CompanionOrbit.Room(1.6, 2.5);
        for (CompanionStyle style : CompanionStyle.values()) {
            if (style == CompanionStyle.FLYING) continue;
            for (long frame = 0; frame < 300; frame++)
                for (int i = 0; i < 4; i++) {
                    int side = i % 2 == 0 ? 1 : -1;
                    var post = new CompanionStyle.Post(style, side, i / 2);
                    double[] o = at(style, side, i / 2, frame, 1, false);
                    double[] wide = CompanionOrbit.offset(post, frame, 0, 1, 1, big, false);
                    assertTrue(o[0] * side < -.5, "its own side: " + o[0]);
                    // Out of the 110 degrees its player sees, also after a small glance aside.
                    double off = Math.toDegrees(Math.acos(o[2] / Math.hypot(o[0], o[2])));
                    assertTrue(off > 55 + 20, "out of sight: " + off);
                    assertEquals(Math.hypot(o[0], o[2]) + 2.05, Math.hypot(wide[0], wide[2]), 1e-9);
                    assertTrue(Math.hypot(wide[0], wide[2]) < 8.1);
                }
        }
    }

    @Test
    void whileABossWindsUpTheyStepBack() {
        for (CompanionStyle style : CompanionStyle.values())
            for (long frame = 0; frame < 300; frame++) {
                double[] usual = at(style, 1, 0, frame, 0, false), back = at(style, 1, 0, frame, 0, true);
                assertTrue(back[2] < usual[2] - .3 && back[2] < -1, "well behind: " + back[2]);
            }
    }

    @Test
    void everyCompanionKeepsItsBodyOffItsOwner() {
        for (int id = 0; id < Roster.NAMES.length; id++) {
            var size = CompanionScale.size(id, Roster.MAX_STARS, true);
            var room = CompanionOrbit.room(id, Roster.MAX_STARS, true);
            boolean flying = CompanionOrbit.flies(id);
            double[] o = CompanionOrbit.offset(
                    new CompanionStyle.Post(CompanionStyle.of(id), 1, 0), 0, 0, 1, 0, room, false);
            var body = new CompanionVeil.Body(
                    o[0],
                    flying ? o[1] + size.foot() + size.height() / 2 - 1.62 : 0,
                    o[2],
                    CompanionVeil.Body.radius(size.width(), size.length()));
            assertFalse(CompanionVeil.near(body, true), Roster.NAMES[id] + " stays solid in its place");
            if (flying) continue;
            size = CompanionScale.size(id, Roster.MAX_STARS, false);
            room = CompanionOrbit.room(id, Roster.MAX_STARS, false);
            double[] row = CompanionOrbit.triangle(new CompanionOrbit.Room[] {room}, false)[0];
            body = new CompanionVeil.Body(
                    row[0], 0, row[1] + CompanionOrbit.FOLLOW, CompanionVeil.Body.radius(size.width(), size.length()));
            assertFalse(CompanionVeil.near(body, true), Roster.NAMES[id] + " stays solid behind its owner");
        }
    }

    @Test
    void inAnAttackItDoesNotStandInFrontOfItsOwnersEyes() {
        double width = 3;
        // On its way to an enemy it leaves the line free, also when it comes from beyond it.
        for (double along = 0; along <= 5; along += .5)
            for (double across : new double[] {-1, 0, 1, 4})
                assertTrue(across + CompanionOrbit.aside(along, 7 - along, across, 0, width) > width / 2);
        // Not where it strikes, far behind its owner or high above.
        assertEquals(0, CompanionOrbit.aside(7, 0, 0, 0, width));
        assertEquals(0, CompanionOrbit.aside(-4, 11, 0, 0, width));
        assertEquals(0, CompanionOrbit.aside(3, 4, 0, 2.5, width));
        // It walks out of the line and back in, it does not jump.
        double last = 0;
        for (double along = -5; along <= 8; along += .1) {
            double step = CompanionOrbit.aside(along, 7 - along, .2, 0, width);
            assertEquals(last, step, .15);
            last = step;
        }
    }

    @Test
    void inTheLobbyTwoGoBesideEachOtherAndTheBiggestOneLast() {
        var usual = CompanionOrbit.Room.USUAL;
        var big = new CompanionOrbit.Room(1.2, 1.5);
        double[][] three = CompanionOrbit.triangle(new CompanionOrbit.Room[] {usual, big, usual}, false);
        assertEquals(0, three[1][0]);
        assertTrue(three[1][1] > three[0][1] + 1.4 && three[1][1] > three[2][1] + 1.4, "the biggest one last");
        assertEquals(-three[0][0], three[2][0], 1e-9);
        assertTrue(three[0][0] > 1.5);
        double[][] two = CompanionOrbit.triangle(new CompanionOrbit.Room[] {usual, usual}, false);
        assertTrue(two[0][0] > 1.5 && two[1][0] < -1.5 && two[0][1] == two[1][1]);
        assertEquals(0, CompanionOrbit.triangle(new CompanionOrbit.Room[] {usual}, false)[0][0]);
        assertEquals(0, CompanionOrbit.triangle(new CompanionOrbit.Room[0], true).length);
    }

    @Test
    void inTheLobbyNoneStandsInAnotherAndNoneIsLeftFarBehind() {
        var wide = java.util.stream.IntStream.range(0, Roster.NAMES.length)
                .filter(id -> !CompanionOrbit.flies(id))
                .mapToObj(id -> CompanionOrbit.room(id, Roster.MAX_STARS, false))
                .distinct()
                .toList();
        for (var one : wide)
            for (var other : wide)
                for (boolean file : new boolean[] {false, true}) {
                    double[][] at = CompanionOrbit.triangle(new CompanionOrbit.Room[] {one, other, one}, file);
                    for (int i = 0; i < 3; i++) {
                        assertTrue(Math.hypot(at[i][0], at[i][1] + CompanionOrbit.FOLLOW) < (file ? 20 : 10));
                        for (int k = 0; k < i; k++) {
                            double apart = Math.hypot(at[i][0] - at[k][0], at[i][1] - at[k][1]);
                            assertTrue(apart > 2 * CompanionWalk.radius(9) - 1.2, "apart " + apart + one + other);
                        }
                    }
                }
    }

    @Test
    void flyersKeepByTheShouldersDriftWhileWalkingAndHoverWhileStanding() {
        double fx = 0, fz = 1; // looking south: the right hand is west (-x)
        for (long frame = 0; frame < 200; frame++) {
            double[] right = at(CompanionStyle.FLYING, 1, 0, frame, 1, false);
            double[] left = at(CompanionStyle.FLYING, -1, 0, frame, 1, false);
            assertTrue(right[0] < -.5 && left[0] > .5, "one on each side");
            assertTrue(right[2] < 0 && left[2] < 0, "a little behind");
            assertTrue(Math.hypot(right[0], right[2]) < 4.5, "close to the owner");
            assertTrue(right[1] > 1.8 && right[1] < 2.6, "just over the head: " + right[1]);
        }
        double walking = 0, standing = 0;
        for (long frame = 0; frame < 200; frame++) {
            double[] w0 = at(CompanionStyle.FLYING, 1, 0, frame, 1, false);
            double[] w1 = at(CompanionStyle.FLYING, 1, 0, frame + 1, 1, false);
            double[] s0 = at(CompanionStyle.FLYING, 1, 0, frame, 0, false);
            double[] s1 = at(CompanionStyle.FLYING, 1, 0, frame + 1, 0, false);
            walking += Math.abs(w1[0] - w0[0]);
            standing += Math.abs(s1[0] - s0[0]);
        }
        assertTrue(walking > standing * 4, "drifts sideways while walking, almost still while standing");
    }
}
