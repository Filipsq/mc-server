package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class CompanionWalkTest {
    /** Three ordinary companions behind one owner, moved the way Expedition moves them. */
    private static final class Trio {
        final CompanionFollow follow = new CompanionFollow();
        final double[][] at = new double[3][];
        final float[] yaw = new float[3];
        double x, z, travelled, nearest = 99, sideways, crossed = 99;

        Trio() {
            follow.update(0, 0, 0);
            for (int i = 0; i < 3; i++) at[i] = goal(i);
        }

        double[] goal(int i) {
            double[] place =
                    CompanionOrbit.row(i, 3, follow.headX(), follow.headZ(), follow.side(), CompanionOrbit.Room.USUAL);
            return new double[] {follow.tailX() + place[0], follow.tailZ() + place[1]};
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
                            i % 2 == 0 ? 1 : -1);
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
}
