package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class HullTest {

    private static final Hull.Land SEA = (x, z) -> false;

    private static Hull hull(Hull.Land land, double x, double z, double yaw) {
        return new Hull(8, 3, land, x, z, yaw);
    }

    private static void sail(Hull hull, int ticks, double way, double power, double speed) {
        for (int i = 0; i < ticks; i++) {
            hull.sail(new Hull.Helm(way, power), speed, 4, false, Optional.empty());
        }
    }

    @Test
    void twoBoatsAreNearWhenLessWaterIsBetweenThem() {
        Hull one = hull(SEA, 0, 0, 0);
        assertTrue(one.near(hull(SEA, 3.9, 0, 0), 1), "side by side");
        assertFalse(one.near(hull(SEA, 4.1, 0, 0), 1));
        assertTrue(one.near(hull(SEA, 4.1, 0, 180), 1.2), "the other way round it is as wide");
        assertTrue(one.near(hull(SEA, 0, 8.9, 0), 1), "bow to stern");
        assertFalse(one.near(hull(SEA, 0, 9.1, 0), 1));
        assertTrue(one.near(hull(SEA, 6.4, 0, 90), 1), "one across the side of the other");
        assertFalse(one.near(hull(SEA, 6.6, 0, 90), 1));
        assertTrue(one.near(hull(SEA, 1, 1, 33), 0), "one on top of the other");
    }

    @Test
    void sailsWhereTheCaptainLooks() {
        Hull hull = hull(SEA, 0, 0, 0);
        sail(hull, 200, 90, 1, 0.4);
        assertEquals(90, hull.yaw(), 0.5);
        assertTrue(hull.x() < -50, "west is where x gets smaller: " + hull.x());
        assertEquals(0.4, hull.pace(), 0.01);
    }

    /** One steps into a boat with a click at any part of it: whatever way it is turned, but not with one at the water beside it. */
    @Test
    void whoeverPointsAtItHitsItAndNobodyElse() {
        for (int yaw = 0; yaw < 360; yaw += 15) {
            Hull hull = hull(SEA, 3, 7, yaw);
            double[][] places = {{0, 0}, {3.9, 0}, {-3.9, 1.4}, {-3.9, -1.4}, {2, 1.4}, {4.3, 0}, {0, 1.8}, {0, -1.8}};
            for (double[] place : places) {
                double x = hull.x() + hull.aheadX() * place[0] + hull.rightX() * place[1];
                double z = hull.z() + hull.aheadZ() * place[0] + hull.rightZ() * place[1];
                boolean aboard = Math.abs(place[0]) < 4 && Math.abs(place[1]) < 1.5;
                Vector3d above = new Vector3d(x, 5, z);
                assertEquals(
                        aboard ? 4 : 99,
                        hull.seen(above, new Vector3d(0, -1, 0), 1).orElse(99),
                        1e-9,
                        yaw + " " + x);
                assertEquals(aboard, hull.over(x, z, 0));
            }
            Vector3d pier = new Vector3d(hull.x() + hull.rightX() * 5, 2.6, hull.z() + hull.rightZ() * 5);
            Vector3d over = new Vector3d(-hull.rightX(), -0.1, -hull.rightZ()).normalize();
            assertTrue(hull.seen(pier, over, 1).isEmpty(), "a cast over a low boat is no click at it");
            assertEquals(3.5, hull.seen(pier, over, 3).orElseThrow(), 0.1, "but a high side is in the way");
            assertTrue(hull.seen(pier, over.negate(new Vector3d()), 3).isEmpty(), "it is behind them");
        }
        Vector3d swims = new Vector3d(3, 0.2, 7);
        assertEquals(
                0, hull(SEA, 3, 7, 40).seen(swims, new Vector3d(1, 0, 0), 1).orElseThrow());
    }

    @Test
    void neverJerks() {
        Hull hull = hull(SEA, 0, 0, 0);
        double pace = 0;
        double spin = 0;
        for (int i = 0; i < 400; i++) {
            double way = i / 80 * 130;
            hull.sail(i % 160 < 120 ? new Hull.Helm(way, 1) : Hull.Helm.NONE, 0.5, 4, false, Optional.empty());
            assertTrue(Math.abs(hull.pace() - pace) < 0.05, "tick " + i + " speed " + pace + " to " + hull.pace());
            assertTrue(Math.abs(hull.spin() - spin) < 0.5, "tick " + i + " turn " + spin + " to " + hull.spin());
            pace = hull.pace();
            spin = hull.spin();
        }
    }

    @Test
    void aSprintIsShortAndNeedsARest() {
        Sprint sprint = new Sprint();
        assertFalse(sprint.tick(0, true, true), "nobody sprints who has not learned it");
        sprint.tick(3, false, true);
        assertTrue(sprint.tick(3, true, true));
        int fast = 1;
        for (int i = 1; i < Sprint.REST; i++) {
            // Holding the key or tapping it does nothing before the rest is over.
            assertFalse(sprint.tick(3, i % 5 > 1, true));
            fast += sprint.on() ? 1 : 0;
        }
        assertEquals(60, fast);
        sprint.tick(3, false, true);
        assertEquals(0, sprint.rest());
        assertFalse(sprint.tick(3, true, false), "not with a line in the water");
        sprint.tick(3, false, true);
        assertTrue(sprint.tick(3, true, true));
        assertEquals(20, sprint.rest());
        sprint.tick(3, false, false);
        assertFalse(sprint.on(), "a cast ends it");
    }

    @Test
    void aSprintPushesTheBoatAhead() {
        Hull hull = hull(SEA, 0, 0, 0);
        sail(hull, 200, 0, 1, 0.5);
        double usual = hull.z();
        sail(hull, 60, 0, 1, 0.5);
        usual = hull.z() - usual;
        double from = hull.z();
        hull.push(0.5 * 0.45);
        sail(hull, 60, 0, 1, 0.5 * Sprint.FAST);
        assertTrue(hull.z() - from > usual * 1.45, "sprint " + (hull.z() - from) + ", usual " + usual);
        sail(hull, 200, 0, 1, 0.5);
        assertEquals(0.5, hull.pace(), 0.01);
    }

    @Test
    void glidesOnAndComesToRest() {
        Hull hull = hull(SEA, 0, 0, 0);
        sail(hull, 100, 0, 1, 0.5);
        double from = hull.z();
        for (int i = 0; i < 20; i++) {
            hull.sail(Hull.Helm.NONE, 0.5, 4, false, Optional.empty());
        }
        assertTrue(hull.z() - from > 5, "it glides");
        for (int i = 0; i < 300; i++) {
            hull.sail(Hull.Helm.NONE, 0.5, 4, false, Optional.empty());
        }
        assertEquals(0, hull.pace(), 0.001);
    }

    @Test
    void backwardsIsSlow() {
        Hull hull = hull(SEA, 0, 0, 0);
        for (int i = 0; i < 200; i++) {
            hull.sail(Hull.Helm.of(false, true, false, false, 180, hull.yaw()), 0.5, 4, false, Optional.empty());
        }
        assertEquals(-0.15, hull.ahead(), 0.01);
        assertEquals(0, hull.yaw(), 0.001);
        assertTrue(hull.z() < -20);
    }

    @Test
    void keysAreThoseOfWalking() {
        assertEquals(30, Hull.Helm.of(true, false, false, false, 30, 0).way(), 0.001);
        assertEquals(-15, Hull.Helm.of(true, false, true, false, 30, 0).way(), 0.001);
        assertEquals(120, Hull.Helm.of(false, false, false, true, 30, 0).way(), 0.001);
        assertTrue(!Hull.Helm.of(false, false, false, false, 30, 0).steers());
        assertTrue(!Hull.Helm.of(true, true, false, false, 30, 0).steers());
    }

    @Test
    void neverSlipsThroughAThinPier() {
        for (int angle = -80; angle <= 80; angle += 5) {
            Hull hull = hull((x, z) -> z == 40, 0, 0, angle);
            sail(hull, 400, angle, 1, 1.0);
            assertTrue(hull.z() < 40, angle + " degrees: " + hull.z());
            assertTrue(hull.afloat(), angle + " degrees");
        }
    }

    @Test
    void aSinglePostStopsIt() {
        for (double beside = -1.2; beside <= 1.2; beside += 0.1) {
            Hull hull = hull((x, z) -> x == 0 && z == 30, 0.5 + beside, 0, 0);
            for (int i = 0; i < 200; i++) {
                double before = hull.z();
                hull.sail(new Hull.Helm(0, 1), 1, 4, false, Optional.empty());
                assertTrue(hull.afloat(), "beside " + beside + " at " + before);
            }
        }
    }

    @Test
    void slidesAlongAPierAndGetsAwayFromIt() {
        Hull.Land pier = (x, z) -> z >= 10;
        Hull hull = hull(pier, 0, 0, 0);
        sail(hull, 200, -60, 1, 0.4);
        assertTrue(hull.x() > 20, "it slides along: " + hull.x());
        assertTrue(hull.afloat());
        double alongside = hull.z();
        sail(hull, 120, 180, 1, 0.4);
        assertTrue(hull.z() < alongside - 15, "it turns away from the pier: " + hull.z());
    }

    @Test
    void getsFreeWhenItIsPutOnLand() {
        Hull hull = hull((x, z) -> z >= 2, 0, 0, 0);
        assertTrue(!hull.afloat());
        sail(hull, 300, 180, 1, 0.3);
        assertTrue(hull.afloat());
        assertTrue(hull.z() < -10, "at " + hull.z());
    }

    @Test
    void theBowLooksOutToSea() {
        // A pier ahead and one on the left: the way out is on the right.
        Hull hull = hull((x, z) -> z >= 15 || x >= 6, 0, 0, 0);
        hull.faceTheSea(45);
        assertTrue(hull.yaw() > 60 && hull.yaw() < 120, "looks to " + hull.yaw());
        sail(hull, 200, hull.yaw(), 1, 0.4);
        assertTrue(hull.x() < -40);
    }

    @Test
    void inABayTheBowTakesTheLongestWay() {
        // Rocks all around: ten blocks of water behind and on the left, thirty on the right.
        Hull hull = hull((x, z) -> Math.abs(z) >= 15 || x >= 15 || x <= -35, 0, 0, 0);
        hull.faceTheSea(45);
        assertTrue(hull.yaw() > 60 && hull.yaw() < 120, "looks to " + hull.yaw());
    }

    @Test
    void holdStopsSoon() {
        Hull hull = hull(SEA, 0, 0, 0);
        sail(hull, 100, 0, 1, 0.5);
        double from = hull.z();
        for (int i = 0; i < 60; i++) {
            hull.sail(new Hull.Helm(0, 1), 0.5, 4, true, Optional.empty());
        }
        assertTrue(hull.z() - from < 6, "went on for " + (hull.z() - from));
        assertTrue(hull.pace() < 0.005);
    }

    @ParameterizedTest
    @EnumSource(Boat.class)
    void aFishTowsItAndTheCaptainSeesIt(Boat boat) {
        Hull.View view = Trim.view(boat);
        Hull hull = hull(SEA, 0, 0, 0);
        for (int i = 0; i < 120; i++) {
            hull.tow(60, 0, 0.35, view);
            hull.sail(Hull.Helm.NONE, 0.5, 4, true, Optional.empty());
            assertTrue(hull.pace() <= 0.36, "pace " + hull.pace());
        }
        assertEquals(view.beside(), beside(hull, view, 60, 0), 5);
        assertTrue(hull.x() > 30, "at " + hull.x());
        assertEquals(0, hull.z(), 1.5, "it goes where the fish pulls, however it lies");
        // The fish leaps a sixth of a turn around him: the boat turns with it and stays where it is.
        double x = hull.x();
        double toX = x + 9;
        double toZ = 12;
        for (int i = 0; i < 50; i++) {
            hull.turn(toX, toZ, view, 4.5);
            hull.sail(Hull.Helm.NONE, 0.5, 4, true, Optional.empty());
        }
        assertEquals(view.beside(), beside(hull, view, toX, toZ), 8);
        assertTrue(hull.x() - x < 4, "went on for " + (hull.x() - x));
    }

    /** Degrees to the right of the bow where the captain sees a place. */
    private static double beside(Hull hull, Hull.View view, double x, double z) {
        double yaw = Math.toRadians(hull.yaw());
        double wayX = x - (hull.x() + Math.sin(yaw) * view.behind());
        double wayZ = z - (hull.z() - Math.cos(yaw) * view.behind());
        return Math.IEEEremainder(Math.toDegrees(Math.atan2(-wayX, wayZ)) - hull.yaw(), 360);
    }

    @Test
    void aShipTurnsItsSideToTheFish() {
        assertTrue(Trim.view(Boat.FREGATA).beside() > 45);
        assertTrue(Trim.view(Boat.FREGATA).behind() > 3, "the captain stands at the stern");
        assertEquals(Hull.View.AHEAD, Trim.view(Boat.LODZ), "over the bow of a small boat he sees all of it");
    }

    @Test
    void knowsWhatLiesBelowIt() {
        // Eight long and three wide, and the bow looks west.
        Hull hull = hull(SEA, 100, 50, 90);
        assertTrue(hull.over(100, 50, 0));
        assertTrue(hull.over(96.2, 51.3, 0), "below the bow");
        assertFalse(hull.over(95.8, 50, 0), "ahead of the bow");
        assertFalse(hull.over(100, 51.7, 0), "beside it");
        assertTrue(hull.over(95.8, 50, 0.5), "near the bow");
        assertTrue(hull.over(100, 51.7, 0.5), "near its side");
    }

    @ParameterizedTest
    @EnumSource(Boat.class)
    void aFishCannotTowItOntoLand(Boat boat) {
        Hull hull = hull((x, z) -> x >= 20, 0, 0, 0);
        for (int i = 0; i < 300; i++) {
            hull.tow(60, 5, 0.35, Trim.view(boat));
            hull.sail(Hull.Helm.NONE, 0.5, 4, true, Optional.empty());
            assertTrue(hull.afloat(), "tick " + i);
        }
    }

    @ParameterizedTest
    @EnumSource(Boat.class)
    void aBoatIsTurnedBackByWatersItIsNotBuiltFor(Boat boat) {
        for (Island island : Island.values()) {
            // From the open sea straight at the island, as fast as the best engine makes it, with a fish that pulls.
            double x = island.x + (island.x < -300 ? 175 : -175);
            double z = island.z;
            Hull hull = hull(SEA, x, z, 0);
            double way = Math.toDegrees(Math.atan2(-(island.x - x), island.z - z));
            double nearest = Double.MAX_VALUE;
            for (int i = 0; i < 1200; i++) {
                hull.tow(island.x, island.z, i % 400 < 200 ? 0.35 : 0, Trim.view(boat));
                hull.sail(new Hull.Helm(way, 1), boat.speed / 20 * 1.4, 4, false, Edge.at(hull.x(), hull.z(), boat));
                nearest = Math.min(nearest, island.away(hull.x(), hull.z()));
            }
            if (boat.sails(island.water)) {
                assertTrue(nearest < 60, boat + " gets to " + island + ": " + nearest);
            } else {
                assertTrue(nearest > Edge.RIM - 6, boat + " stays out of " + island + ": " + nearest);
                // Away from it, from wherever the fish and the current have left it.
                double away = Math.toDegrees(Math.atan2(-(hull.x() - island.x), hull.z() - island.z));
                sail(hull, 200, away, 1, 0.3);
                assertTrue(island.away(hull.x(), hull.z()) > nearest + 20, boat + " gets away from " + island);
            }
        }
    }

    @Test
    void nobodyLeavesTheMap() {
        for (int angle = 0; angle < 360; angle += 15) {
            Hull hull = hull(SEA, Sea.WEST + 100, Sea.NORTH + 100, angle);
            for (int i = 0; i < 4000; i++) {
                hull.sail(new Hull.Helm(angle, 1), 1, 4, false, Edge.at(hull.x(), hull.z(), Boat.WIDMO));
                assertTrue(Sea.inside(hull.x(), hull.z()), angle + " degrees: " + hull.x() + " " + hull.z());
            }
        }
    }
}
