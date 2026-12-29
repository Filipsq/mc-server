package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Where a stolen fish falls into the water, see {@link Booty#falls}. */
final class BootyFallsTest {

    /** As far as a line can be thrown from a boat, in blocks. */
    private static final double THROW = 12;

    /** However two boats lie beside each other: whoever can hook on to somebody can throw into the ring, and the other one too. */
    @Test
    void bothCanReachTheFishBetweenAnyTwoBoats() {
        for (Boat one : Boat.values()) {
            for (Boat two : Boat.values()) {
                int narrow = 0;
                int all = 0;
                int easy = 0;
                for (int turn = 0; turn < 360; turn += 60) {
                    for (int way = 0; way < 360; way += 40) {
                        Hull first = hull(one, 0, 0, turn);
                        Hull second = beside(first, one, two, way, turn + way * 7);
                        double[] thief = seat(first, one);
                        double[] owner = seat(second, two);
                        if (Math.hypot(thief[0] - owner[0], thief[1] - owner[1]) > THROW) {
                            continue;
                        }
                        String where = one + " and " + two + ", " + turn + " " + way;
                        Aim.Spot spot = Booty.falls(
                                        thief[0],
                                        thief[1],
                                        owner[0],
                                        owner[1],
                                        (x, z, room) -> !first.over(x, z, room) && !second.over(x, z, room))
                                .orElseThrow(() -> new AssertionError("no water between " + where));
                        double far = Math.hypot(spot.x() - thief[0], spot.z() - thief[1]);
                        double near = Math.hypot(spot.x() - owner[0], spot.z() - owner[1]);
                        assertTrue(far < Booty.FAR && near < Booty.FAR, where + ": " + far + " and " + near);
                        easy += far < THROW && near < THROW ? 1 : 0;
                        assertFalse(first.over(spot.x(), spot.z(), 1) || second.over(spot.x(), spot.z(), 1), where);
                        all++;
                        narrow += first.over(spot.x(), spot.z(), Booty.RING)
                                        || second.over(spot.x(), spot.z(), Booty.RING)
                                ? 1
                                : 0;
                    }
                }
                assertTrue(easy * 10 >= all * 9, one + " and " + two + ": both reach only " + easy + " of " + all);
                assertTrue(
                        narrow * 4 <= all, one + " and " + two + ": the ring has no room in " + narrow + " of " + all);
            }
        }
    }

    @Test
    void itFallsBetweenTheTwoAndALittleNearerToItsOwner() {
        Aim.Spot spot = Booty.falls(0, 0, 10, 0, (x, z, room) -> true).orElseThrow();
        assertEquals(0, spot.z(), 0.5);
        assertTrue(spot.x() > 5 && spot.x() < 7, "at " + spot.x());
    }

    @Test
    void withoutWaterNothingFalls() {
        assertTrue(Booty.falls(0, 0, 10, 0, (x, z, room) -> false).isEmpty());
    }

    /** The other boat as near as it gets, in a direction. */
    private static Hull beside(Hull first, Boat one, Boat two, int way, int turn) {
        for (double off = 2; ; off += 0.5) {
            Hull second = hull(two, off * Math.sin(Math.toRadians(way)), off * Math.cos(Math.toRadians(way)), turn);
            if (!touch(first, second, one, two)) {
                return second;
            }
        }
    }

    private static Hull hull(Boat boat, double x, double z, double yaw) {
        BoatLook look = BoatLook.of(boat);
        return new Hull(look.length(), look.width(), (a, b) -> false, x, z, yaw);
    }

    private static double[] seat(Hull hull, Boat boat) {
        var at = new org.joml.Quaternionf()
                .rotateY((float) -Math.toRadians(hull.yaw()))
                .transform(new org.joml.Vector3f(BoatLook.of(boat).seats().getFirst()));
        return new double[] {hull.x() + at.x, hull.z() + at.z};
    }

    private static boolean touch(Hull one, Hull two, Boat first, Boat second) {
        BoatLook a = BoatLook.of(first);
        BoatLook b = BoatLook.of(second);
        for (double along = -0.5; along <= 0.5; along += 0.05) {
            for (double across = -0.5; across <= 0.5; across += 0.25) {
                double[] mine = point(one, along * a.length(), across * a.width());
                double[] theirs = point(two, along * b.length(), across * b.width());
                if (two.over(mine[0], mine[1], 0) || one.over(theirs[0], theirs[1], 0)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static double[] point(Hull hull, double ahead, double right) {
        double yaw = Math.toRadians(hull.yaw());
        return new double[] {
            hull.x() - Math.sin(yaw) * ahead - Math.cos(yaw) * right,
            hull.z() + Math.cos(yaw) * ahead - Math.sin(yaw) * right
        };
    }
}
