package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class CompanionWalkTest {
    /** Three ordinary companions behind one owner, moved the way Expedition moves them. */
    private static final class Trio {
        final CompanionFollow follow = new CompanionFollow();
        final double[][] at = new double[3][];
        final float[] yaw = new float[3];
        final double[] speed = new double[3];
        double x, z, travelled, nearest = 99, sideways, crossed = 99;

        Trio() {
            follow.update(0, 0, 0);
            for (int i = 0; i < 3; i++) at[i] = goal(i);
        }

        double[] goal(int i) {
            var rooms = new CompanionOrbit.Room[3];
            java.util.Arrays.fill(rooms, CompanionOrbit.Room.USUAL);
            double[] place = CompanionOrbit.triangle(rooms, false)[i];
            double beside = place[0] * follow.side();
            return new double[] {
                follow.tailX() - follow.headZ() * beside - follow.headX() * place[1],
                follow.tailZ() + follow.headX() * beside - follow.headZ() * place[1]
            };
        }

        void walk(double dx, double dz, float camera, int frames) {
            for (int f = 0; f < frames; f++) {
                x += dx;
                z += dz;
                follow.update(x, z, camera);
                for (int i = 0; i < 3; i++) {
                    double[] goal = goal(i);
                    var step = CompanionWalk.step(
                            at[i][0],
                            at[i][1],
                            yaw[i],
                            goal[0],
                            goal[1],
                            x,
                            z,
                            follow.paceX(),
                            follow.paceZ(),
                            CompanionWalk.CLEAR,
                            i % 2 == 0 ? 1 : -1,
                            new CompanionBuild(45, .5, 0),
                            speed[i]);
                    speed[i] = step.moved();
                    double mx = step.x() - at[i][0], mz = step.z() - at[i][1];
                    if (step.moved() > .35)
                        sideways = Math.max(sideways, Math.abs(Facing.delta(step.yaw(), Facing.yaw(mx, mz))));
                    travelled += step.moved();
                    at[i] = new double[] {step.x(), step.z()};
                    yaw[i] = step.yaw();
                    nearest = Math.min(nearest, Math.hypot(at[i][0] - x, at[i][1] - z));
                }
                for (int i = 0; i < 3; i++)
                    for (int j = 0; j < i; j++)
                        crossed = Math.min(crossed, Math.hypot(at[i][0] - at[j][0], at[i][1] - at[j][1]));
            }
        }
    }

    @Test
    void anOwnerWhoOnlyLooksAroundMovesNobody() {
        var trio = new Trio();
        for (int turn = 0; turn < 72; turn++) trio.walk(0, 0, Facing.wrap(turn * 25), 2);
        assertEquals(0, trio.travelled);
    }

    @Test
    void theyFollowTheWalkAndNotTheEyes() {
        var trio = new Trio();
        trio.walk(0, 1.4, 130, 40);
        for (double[] at : trio.at) assertTrue(trio.z - at[1] > 2 && trio.z - at[1] < 7, "behind: " + at[1]);
        assertTrue(trio.sideways < 5, "front first");
    }

    @Test
    void turningBackOpensTheRowAndNobodyIsWalkedThrough() {
        for (double pace : new double[] {.3, 1.1, 1.7}) {
            var trio = new Trio();
            trio.walk(0, pace, 0, 40);
            trio.walk(0, -pace, 180, 60);
            assertTrue(trio.nearest > .9, pace + " nearest " + trio.nearest);
            assertTrue(trio.crossed > .7, pace + " crossed " + trio.crossed);
            for (double[] at : trio.at) assertTrue(at[1] - trio.z > 2, "behind again");
        }
    }

    @Test
    void aSharpTurnIsWalkedFrontFirst() {
        var trio = new Trio();
        trio.walk(0, 1.1, 0, 30);
        trio.walk(1.1, 0, -90, 30);
        trio.walk(0, -1.1, 180, 30);
        assertTrue(trio.nearest > 1.4, "nearest " + trio.nearest);
        assertTrue(trio.sideways < 70, "sideways " + trio.sideways);
        double before = trio.travelled;
        trio.walk(0, 0, 90, 20);
        before = trio.travelled - before;
        double rest = trio.travelled;
        trio.walk(0, 0, 0, 20);
        assertTrue(before < 25, "they come to rest: " + before);
        assertEquals(rest, trio.travelled, 1e-9);
    }

    @Test
    void theWayRoundTheOwnerTouchesTheCircleOnly() {
        double[] way = CompanionWalk.around(0, -5, 0, 5, 0, 0, 1.9, 1);
        assertEquals(1, Math.hypot(way[0], way[1]), 1e-9);
        assertEquals(1.9, Math.abs(way[0] * 5), 1e-9);
        assertArrayEquals(new double[] {0, 1}, CompanionWalk.around(3, -5, 3, 5, 0, 0, 1.9, 1), 1e-9);
    }

    @Test
    void aHeavyOneTakesItsTimeAndEverybodySoonGoesAsFastAsNeeded() {
        var light = CompanionBuild.of(0, new pl.mchosting.server.legendy.act.Size(.8, 0, .6, .6));
        var heavy = CompanionBuild.of(0, new pl.mchosting.server.legendy.act.Size(3.5, 0, 5, 7));
        assertTrue(light.turn() > heavy.turn() && light.haste() > heavy.haste());
        for (var build : java.util.List.of(light, heavy)) {
            double z = 0, speed = 0;
            for (int i = 0; i < 6; i++) {
                var step = CompanionWalk.step(0, z, 0, 0, z + 4.9, 90, 90, 0, 0, 1.9, 1, build, speed);
                assertTrue(step.moved() <= speed + build.haste() + 1e-9);
                speed = step.moved();
                z = step.z();
            }
            assertTrue(speed > 1.6, "faster than a player runs: " + speed);
        }
    }

    @Test
    void whoComesTooCloseIsMovedAsideAndNobodyElse() {
        var others = java.util.List.of(new double[] {1, 0, .8}, new double[] {-5, 0, .8});
        double[] push = CompanionWalk.apart(0, 0, .8, others);
        assertTrue(push[0] < -.1 && push[0] >= -.35 && push[1] == 0);
        assertNull(CompanionWalk.apart(-1.5, 0, .8, others));
    }

    @Test
    void aTakenPlaceIsNoPlaceToGoTo() {
        var others = java.util.List.of(new double[] {1, 0, .8}, new double[] {-1.4, 0, 1.3}, new double[] {0, 0, .8});
        double[] spot = CompanionWalk.free(.2, .1, .8, others);
        for (double[] other : others)
            assertTrue(Math.hypot(spot[0] - other[0], spot[1] - other[1]) > .8 + other[2] - .02, other[0] + "");
        assertNull(CompanionWalk.apart(spot[0], spot[1], .75, others), "and nobody pushes it away from there");
        assertArrayEquals(new double[] {5, 5}, CompanionWalk.free(5, 5, .8, others));
        // One that found a spot stays there, whatever the others do to its place.
        assertArrayEquals(new double[] {0, 2.5}, CompanionWalk.settle(0, 2.5, .2, .1, .8, others));
        assertArrayEquals(new double[] {5, 5}, CompanionWalk.settle(0, 2.5, 5, 5, .8, others));
    }

    @Test
    void whoCannotGetPastTheOthersStaysWhereItIs() {
        var others = java.util.List.of(new double[] {2, 0, 1.3});
        assertTrue(CompanionWalk.stuck(0, 0, .01, 0, 6, 0, .7, others));
        assertFalse(CompanionWalk.stuck(0, 0, .2, .1, 6, 0, .7, others), "it gets on");
        assertFalse(CompanionWalk.stuck(1, 0, .8, 0, 6, 0, .7, others), "the other stands on it");
    }

    @Test
    void oneThatIsLeftBehindHurries() {
        assertEquals(1, CompanionWalk.hurry(0));
        assertEquals(1, CompanionWalk.hurry(5));
        assertEquals(2, CompanionWalk.hurry(8), 1e-9);
        assertEquals(3, CompanionWalk.hurry(30));
    }
}
