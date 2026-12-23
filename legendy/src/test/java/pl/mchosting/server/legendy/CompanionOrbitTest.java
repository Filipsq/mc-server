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
    void inAFightTheyKeepToTheSidesAndTheBiggerTheFurther() {
        double fx = 0, fz = 1; // looking south: the right hand is west (-x)
        var big = new CompanionOrbit.Room(1.6, 2.5, 0);
        for (long frame = 0; frame < 300; frame++)
            for (int i = 0; i < 3; i++) {
                double[] o = CompanionOrbit.offset(i, false, frame, fx, fz, 1, CompanionOrbit.Room.USUAL, false);
                double[] wide = CompanionOrbit.offset(i, false, frame, fx, fz, 1, big, false);
                assertTrue(i % 2 == 0 ? o[0] < -1 : o[0] > 1, "its own side: " + o[0]);
                // Even after a glance aside of 45 degrees it is out of the middle.
                double off = Math.toDegrees(Math.acos(o[2] / Math.hypot(o[0], o[2])));
                assertTrue(off - 45 > 45, "out of sight: " + off);
                assertEquals(Math.hypot(o[0], o[2]) + 2.05, Math.hypot(wide[0], wide[2]), 1e-9);
                assertTrue(Math.hypot(wide[0], wide[2]) < 6.5);
            }
    }

    @Test
    void whileABossWindsUpTheyStepBackBehindTheirOwner() {
        for (long frame = 0; frame < 300; frame++)
            for (int i = 0; i < 3; i++) {
                double[] usual = CompanionOrbit.offset(i, i == 1, frame, 0, 1, 0, CompanionOrbit.Room.USUAL, false);
                double[] back = CompanionOrbit.offset(i, i == 1, frame, 0, 1, 0, CompanionOrbit.Room.USUAL, true);
                assertTrue(back[2] < usual[2] && back[2] < -1.8, "well behind: " + back[2]);
            }
    }

    @Test
    void everyCompanionKeepsItsBodyOffItsOwner() {
        for (int id = 0; id < Roster.NAMES.length; id++) {
            int[] stars = new int[Roster.NAMES.length];
            java.util.Arrays.fill(stars, Roster.MAX_STARS);
            var size = CompanionScale.size(id, Roster.MAX_STARS, true);
            var room = CompanionOrbit.room(java.util.List.of(id), stars, 0, true);
            boolean flying = CompanionOrbit.flies(id);
            double[] o = CompanionOrbit.offset(0, flying, 0, 0, 1, 0, room, false);
            var body = new CompanionVeil.Body(
                    o[0],
                    flying ? o[1] + size.foot() + size.height() / 2 - 1.62 : 0,
                    o[2],
                    CompanionVeil.Body.radius(size.width(), size.length()));
            assertFalse(CompanionVeil.near(body, true), Roster.NAMES[id] + " stays solid in its place");
            if (flying) continue;
            size = CompanionScale.size(id, Roster.MAX_STARS, false);
            room = CompanionOrbit.room(java.util.List.of(id), stars, 0, false);
            double[] row = CompanionOrbit.row(0, 1, 0, 1, 1, room);
            body = new CompanionVeil.Body(
                    row[0], 0, row[1] - CompanionOrbit.FOLLOW, CompanionVeil.Body.radius(size.width(), size.length()));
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
    void inTheLobbyWalkersFollowInARowBehindTheOwner() {
        double fx = 1, fz = 0;
        for (int total = 1; total <= 4; total++) {
            double last = Double.NaN;
            for (int i = 0; i < total; i++) {
                double[] o = CompanionOrbit.row(i, total, fx, fz, 1, CompanionOrbit.Room.USUAL);
                assertTrue(o[0] <= 0 && o[0] > -2, "behind the owner: " + o[0]);
                if (i > 0) assertTrue(o[1] - last > 2.4, "room between two companions");
                last = o[1];
            }
        }
    }

    @Test
    void bigCompanionsGetTheirRoomInTheRow() {
        int[] stars = new int[Roster.NAMES.length];
        java.util.Arrays.fill(stars, Roster.MAX_STARS);
        assertEquals(
                0, CompanionOrbit.room(java.util.List.of(0, 1), stars, 1, false).shift());
        // A griffin with its wings between two ordinary ones, and one on each side of it.
        for (var team : java.util.List.of(
                java.util.List.of(0, Ultimate.HETMAN.id(), 1),
                java.util.List.of(Ultimate.HETMAN.id(), Ultimate.TROJPYSK.id(), Ultimate.HETMAN.id(), 3))) {
            double end = Double.NaN, start = 0;
            for (int i = 0; i < team.size(); i++) {
                var room = CompanionOrbit.room(team, stars, i, false);
                double at = CompanionOrbit.row(i, team.size(), 1, 0, 1, room)[1];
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
            double[] right = CompanionOrbit.offset(0, true, frame, fx, fz, 1, CompanionOrbit.Room.USUAL, false);
            double[] left = CompanionOrbit.offset(1, true, frame, fx, fz, 1, CompanionOrbit.Room.USUAL, false);
            assertTrue(right[0] < -.5 && left[0] > .5, "one on each side");
            assertTrue(right[2] < 0 && left[2] < 0, "a little behind");
            assertTrue(Math.hypot(right[0], right[2]) < 4, "close to the owner");
            assertTrue(right[1] > 1.8 && right[1] < 2.6, "just over the head: " + right[1]);
        }
        double walking = 0, standing = 0;
        for (long frame = 0; frame < 200; frame++) {
            double[] w0 = CompanionOrbit.offset(0, true, frame, fx, fz, 1, CompanionOrbit.Room.USUAL, false);
            double[] w1 = CompanionOrbit.offset(0, true, frame + 1, fx, fz, 1, CompanionOrbit.Room.USUAL, false);
            double[] s0 = CompanionOrbit.offset(0, true, frame, fx, fz, 0, CompanionOrbit.Room.USUAL, false);
            double[] s1 = CompanionOrbit.offset(0, true, frame + 1, fx, fz, 0, CompanionOrbit.Room.USUAL, false);
            walking += Math.abs(w1[0] - w0[0]);
            standing += Math.abs(s1[0] - s0[0]);
        }
        assertTrue(walking > standing * 4, "drifts sideways while walking, almost still while standing");
    }
}
