package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class CompanionOrbitTest {
    @Test
    void twentyFourCompanionsFlyLikeTheirModels() {
        int count = 0;
        for (int id = 0; id < Roster.NAMES.length; id++) if (CompanionOrbit.flies(id)) count++;
        assertEquals(24, count);
        assertTrue(CompanionOrbit.flies(5) && CompanionOrbit.flies(19) && !CompanionOrbit.flies(0));
    }

    @Test
    void inAFightWalkersGoRoundButKeepTheMiddleOfTheViewClear() {
        double fx = 0, fz = 1;
        for (int total = 1; total <= 4; total++)
            for (int i = 0; i < total; i++) {
                boolean seenAhead = false, seenBehind = false;
                for (long frame = 0; frame < CompanionOrbit.WALK_TURN; frame++) {
                    double[] o = CompanionOrbit.offset(i, total, false, true, frame, fx, fz, 1);
                    double r = Math.hypot(o[0], o[2]);
                    assertTrue(r > 1.8 && r < 7, "distance " + r);
                    assertEquals(0, o[1]);
                    double ahead = (o[0] * fx + o[2] * fz) / r;
                    if (ahead > Math.cos(CompanionOrbit.VIEW) + 1e-6) fail("walker in the middle of the view");
                    if (ahead > .5) seenAhead = true;
                    if (ahead < -.5) seenBehind = true;
                }
                assertTrue(seenAhead && seenBehind, "walker " + i + "/" + total + " goes all the way round");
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
    void inTheLobbyWalkersFollowInARowBehindTheOwner() {
        double fx = 1, fz = 0;
        for (int total = 1; total <= 4; total++)
            for (long frame = 0; frame < 120; frame++) {
                double last = Double.NaN;
                for (int i = 0; i < total; i++) {
                    double[] o = CompanionOrbit.offset(i, total, false, false, frame, fx, fz, 1);
                    assertTrue(o[0] < -2.5 && o[0] > -5, "behind the owner: " + o[0]);
                    assertEquals(0, o[1]);
                    if (i > 0) assertTrue(o[2] - last > 2.4, "room between two companions");
                    last = o[2];
                }
            }
    }

    @Test
    void bigCompanionsGetTheirRoomInTheRow() {
        int[] stars = new int[Roster.NAMES.length];
        java.util.Arrays.fill(stars, Roster.MAX_STARS);
        assertEquals(0, CompanionOrbit.room(java.util.List.of(0, 1), stars, 1).shift());
        // A griffin with its wings between two ordinary ones, and one on each side of it.
        for (var team : java.util.List.of(
                java.util.List.of(0, Ultimate.HETMAN.id(), 1),
                java.util.List.of(Ultimate.HETMAN.id(), Ultimate.TROJPYSK.id(), Ultimate.HETMAN.id(), 3))) {
            double end = Double.NaN, start = 0;
            for (int i = 0; i < team.size(); i++) {
                var room = CompanionOrbit.room(team, stars, i);
                double at = CompanionOrbit.offset(i, team.size(), false, false, 0, 1, 0, 1, room)[2];
                double half = CompanionOrbit.ROW / 2 + room.wide();
                if (i == 0) start = at - half;
                else assertEquals(end, at - half, 1e-9, "no gap and no overlap");
                end = at + half;
            }
            assertEquals(0, start + end, 1e-9, "the row stays in the middle");
        }
    }

    @Test
    void flyersKeepByTheShouldersDriftWhileWalkingAndHoverWhileStanding() {
        double fx = 0, fz = 1; // looking south: the right hand is west (-x)
        for (long frame = 0; frame < 200; frame++) {
            double[] right = CompanionOrbit.offset(0, 2, true, false, frame, fx, fz, 1);
            double[] left = CompanionOrbit.offset(1, 2, true, false, frame, fx, fz, 1);
            assertTrue(right[0] < -.5 && left[0] > .5, "one on each side");
            assertTrue(right[2] < 0 && left[2] < 0, "a little behind");
            assertTrue(Math.hypot(right[0], right[2]) < 4, "close to the owner");
            assertTrue(right[1] > 1.8 && right[1] < 2.6, "just over the head: " + right[1]);
        }
        double walking = 0, standing = 0;
        for (long frame = 0; frame < 200; frame++) {
            double[] w0 = CompanionOrbit.offset(0, 1, true, false, frame, fx, fz, 1);
            double[] w1 = CompanionOrbit.offset(0, 1, true, false, frame + 1, fx, fz, 1);
            double[] s0 = CompanionOrbit.offset(0, 1, true, false, frame, fx, fz, 0);
            double[] s1 = CompanionOrbit.offset(0, 1, true, false, frame + 1, fx, fz, 0);
            walking += Math.abs(w1[0] - w0[0]);
            standing += Math.abs(s1[0] - s0[0]);
        }
        assertTrue(walking > standing * 4, "drifts sideways while walking, almost still while standing");
    }
}
