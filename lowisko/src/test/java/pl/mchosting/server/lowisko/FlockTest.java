package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Where the birds are, and where groundbait falls and the little boat goes. */
final class FlockTest {

    /** A day in the summer of 2027, in seconds since 1970. */
    private static final long DAY = 1_814_400_000L;

    /** Whatever the clock says, every flock has a place on deep, open water, far from everything else. */
    @Test
    void thereIsAlwaysAPlaceForEveryFlock() {
        for (long second = DAY; second < DAY + 40L * Flock.STAYS; second += Flock.STAYS) {
            for (Flock flock : Flock.at(second)) {
                String where = flock.toString();
                assertTrue(Flock.free(flock.island(), flock.x(), flock.z()), where);
                assertEquals(flock.island(), Sea.zone(flock.x(), flock.z()), where);
                for (int angle = 0; angle < 360; angle += 30) {
                    double x = flock.x() + Math.sin(Math.toRadians(angle)) * (Flock.REACH - 1);
                    double z = flock.z() + Math.cos(Math.toRadians(angle)) * (Flock.REACH - 1);
                    assertTrue(flock.over(x, z), where);
                    assertNotEquals(Reach.BRZEG, Sea.reach(x, z), where);
                }
            }
        }
    }

    @Test
    void aFlockStaysForItsTimeAndThenFliesToAnotherPlace() {
        for (Island island : Island.values()) {
            for (int index = 0; index < Flock.EACH; index++) {
                Flock now = Flock.at(island, index, DAY);
                assertTrue(now.begins() <= DAY && DAY < now.ends());
                assertEquals(now, Flock.at(island, index, now.begins()));
                assertEquals(now, Flock.at(island, index, now.ends() - 1));
                Flock next = Flock.at(island, index, now.ends());
                assertEquals(now.number() + 1, next.number());
                assertTrue(next.away(now.x(), now.z()) > 5, now + " and " + next);
            }
        }
        // Not all of them leave at the same moment.
        Set<Long> ends = new HashSet<>();
        Flock.at(DAY).forEach(flock -> ends.add(flock.ends()));
        assertEquals(Island.values().length * Flock.EACH, ends.size());
    }

    @Test
    void theTwoFlocksOfAnIslandKeepApart() {
        int near = 0;
        int all = 0;
        for (long second = DAY; second < DAY + 60L * Flock.STAYS; second += Flock.STAYS) {
            for (Island island : Island.values()) {
                Flock one = Flock.at(island, 0, second);
                Flock other = Flock.at(island, 1, second);
                near += one.away(other.x(), other.z()) < 2 * Flock.REACH ? 1 : 0;
                all++;
            }
        }
        assertTrue(near * 20 < all, near + " of " + all + " pairs over the same place");
        Flock flock = Flock.at(Island.FIORD, 1, DAY);
        assertEquals(Optional.of(flock), Flock.nearest(flock.x() + 3, flock.z() - 2, DAY));
    }

    // ---------------------------------------------------------------- groundbait

    private static final Hull.Land SEA = (x, z) -> false;

    @Test
    void groundbaitFallsWhereThePlayerLooks() {
        // Eyes three blocks over the water, looking south and down.
        Aim.Spot spot = Aim.at(10, 20, 3, 0, 45, 18, SEA).orElseThrow();
        assertEquals(10, spot.x(), 1e-9);
        assertEquals(23, spot.z(), 1e-9);
        // West, nearly to the horizon and above it: as far as it gets.
        for (double pitch : new double[] {1, 0, -40}) {
            Aim.Spot far = Aim.at(0, 0, 3, 90, pitch, 18, SEA).orElseThrow();
            assertEquals(-18, far.x(), 1e-9);
            assertEquals(0, far.z(), 1e-9);
        }
        // Straight down is still not on the own feet.
        assertEquals(3, Aim.at(0, 0, 2, 0, 90, 10, SEA).orElseThrow().z(), 1e-9);
    }

    @Test
    void groundbaitFallsShortOfLandAndNotOnIt() {
        Hull.Land beach = (x, z) -> z >= 9;
        Aim.Spot spot = Aim.at(0, 0, 2, 0, 0, 18, beach).orElseThrow();
        assertTrue(spot.z() < 9 && spot.z() > 7.9, spot.toString());
        assertEquals(Optional.empty(), Aim.at(0, 0, 2, 0, 0, 18, (x, z) -> true));
    }

    @Test
    void theLittleBoatGoesAroundItsCircleAndComesBack() {
        for (Aim.Spot middle : List.of(new Aim.Spot(30, 4), new Aim.Spot(-3, 0), new Aim.Spot(0, 0.05))) {
            double radius = Thrower.LODKA.radius;
            Dinghy boat = new Dinghy(Aim.launch(0, 0, middle, SEA), middle, radius);
            Set<Integer> sides = new HashSet<>();
            int ticks = 0;
            double x = boat.x();
            double z = boat.z();
            Dinghy.Phase phase = Dinghy.Phase.OUT;
            while (phase != Dinghy.Phase.GONE) {
                phase = boat.tick(1, -2);
                assertTrue(Math.hypot(boat.x() - x, boat.z() - z) <= Dinghy.SPEED + 1e-9, "it jumps");
                assertTrue(Double.isFinite(boat.yaw()));
                x = boat.x();
                z = boat.z();
                if (phase == Dinghy.Phase.SPREADS) {
                    double away = Math.hypot(x - middle.x(), z - middle.z());
                    assertTrue(away < radius, "outside of its circle: " + away);
                    sides.add((int) Math.floor(4 * (Math.PI + Math.atan2(z - middle.z(), x - middle.x())) / Math.PI));
                }
                assertTrue(++ticks < 600, "it never comes back");
            }
            assertTrue(sides.size() >= 8, "it does not go all the way round");
            assertTrue(Math.hypot(x - 1, z + 2) < 3, "it is not back");
        }
    }

    @Test
    void theLittleBoatGivesUpWhenItsOwnerIsGone() {
        Dinghy boat = new Dinghy(new Aim.Spot(0, 0), new Aim.Spot(0, 20), 14);
        int ticks = 0;
        while (boat.tick(5000, 5000) != Dinghy.Phase.GONE) {
            assertTrue(++ticks < 600);
        }
    }

    @Test
    void theLittleBoatStartsOnTheWater() {
        Hull.Land pier = (x, z) -> z < 4;
        Aim.Spot start = Aim.launch(0, 0, new Aim.Spot(0, 20), pier);
        assertTrue(start.z() >= 4 && start.z() < 5, start.toString());
    }
}
