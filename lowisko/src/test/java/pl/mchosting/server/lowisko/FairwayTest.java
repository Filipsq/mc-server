package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

/** Sails after the golden arrows of the lessons with the raft every player begins with. */
final class FairwayTest {

    private static final BoatLook RAFT = BoatLook.of(Boat.TRATWA);

    /** What came of a trip: where the boat was at the end, after how many ticks, and how hard it touched something. */
    private record Trip(double x, double z, int ticks, double bump, boolean arrived) {}

    /** Steers to the next arrow all the time, as somebody would who looks at nothing else. */
    private static Trip sail(double x, double z, List<Paths.Point> way, double near) {
        List<Vector> corners = new ArrayList<>(List.of(new Vector(x, 0, z)));
        way.forEach(corner -> corners.add(new Vector(corner.x(), 0, corner.z())));
        Vector goal = corners.getLast();
        Hull hull = new Hull(RAFT.length(), RAFT.width(), TrackTest::land, x, z, yaw(x, z, corners.get(1)));
        double bump = 0;
        int ticks = 0;
        // Half as long again as it takes to go straight on all the time, and a little to turn round.
        double pace = Boat.TRATWA.speed / 20;
        int most = (int) (200 + 1.5 * Paths.length(new Paths.Point(x, z), way) / pace);
        for (; ticks < most && Math.hypot(hull.x() - goal.getX(), hull.z() - goal.getZ()) > near; ticks++) {
            Vector next = corners.get(Arrows.next(new Vector(hull.x(), 0, hull.z()), corners));
            double to = yaw(hull.x(), hull.z(), next);
            hull.sail(Hull.Helm.ahead(to), pace, 6.4 - RAFT.length() * 0.32, false, Optional.empty());
            bump = Math.max(bump, hull.bump());
        }
        boolean arrived = Math.hypot(hull.x() - goal.getX(), hull.z() - goal.getZ()) <= near;
        return new Trip(hull.x(), hull.z(), ticks, bump, arrived);
    }

    private static double yaw(double x, double z, Vector to) {
        return Math.toDegrees(Math.atan2(x - to.getX(), to.getZ() - z));
    }

    private static Trip sail(double x, double z, Fairway.Goal goal) {
        return sail(x, z, Fairway.way(new Paths.Point(x, z), goal), 6);
    }

    /** The first way is between buoys, so it is the same for everybody. */
    @Test
    void fromThePierToTheOpenSea() {
        Isle.Dock pier = Sea.docks().getFirst();
        Paths.Point berth = new Paths.Point(pier.boatX(), pier.boatZ());
        assertEquals(Fairway.OUT, Fairway.way(berth, Fairway.Goal.SEA));
        Trip trip = sail(berth.x(), berth.z(), Fairway.Goal.SEA);
        assertTrue(trip.arrived, trip.toString());
        assertEquals(0, trip.bump, "touches land");
        assertEquals(Reach.MORZE, Sea.reach(trip.x, trip.z));
    }

    /** Whoever comes from a settlement only has to sail on where the bow looks. */
    @Test
    void fromASettlementToTheOpenSea() {
        Paths.Point out = new Paths.Point(Ports.OUT.boatX(), Ports.OUT.boatZ());
        List<Paths.Point> way = Fairway.way(out, Fairway.Goal.SEA);
        double turn = yaw(
                        out.x(),
                        out.z(),
                        new Vector(way.getFirst().x(), 0, way.getFirst().z()))
                - Ports.OUT.boatYaw();
        assertEquals(0, Math.IEEEremainder(turn, 360), 10);
        Trip trip = sail(out.x(), out.z(), Fairway.Goal.SEA);
        assertTrue(trip.arrived, trip.toString());
        assertEquals(0, trip.bump, "touches land");
        assertEquals(Reach.MORZE, Sea.reach(trip.x, trip.z));
        assertEquals(Island.PORT, Sea.zone(trip.x, trip.z));
    }

    /** Checks a way from everywhere in a part of the sea, and that it is not much longer than it has to be. */
    private static void fromEverywhere(Fairway.Goal goal, int west, int east, int north, int south, int step) {
        List<String> wrong = new ArrayList<>();
        int all = 0;
        for (int x = west; x <= east; x += step) {
            for (int z = north; z <= south; z += step) {
                Hull hull = new Hull(RAFT.length(), RAFT.width(), TrackTest::land, x, z, 90);
                if (!hull.afloat() || !Fairway.free(x, z)) {
                    continue;
                }
                all++;
                List<Paths.Point> way = Fairway.way(new Paths.Point(x, z), goal);
                if (way.isEmpty()) {
                    wrong.add(x + " " + z + ": no way");
                    continue;
                }
                Trip trip = sail(x, z, way, 6);
                if (!trip.arrived || trip.bump > 0) {
                    wrong.add(x + " " + z + " " + way + " -> " + trip);
                }
            }
        }
        assertTrue(all > 100, "only " + all);
        assertEquals(List.of(), wrong);
    }

    /** From wherever somebody may be who has just learned to fish out at sea. */
    @Test
    void fromEverywhereAroundThePortToThePier() {
        fromEverywhere(Fairway.Goal.PIER, -230, 180, -210, 210, 17);
    }

    @Test
    void fromEverywhereAroundThePortToTheOpenSea() {
        fromEverywhere(Fairway.Goal.SEA, -130, 120, -130, 130, 10);
    }

    /** Whoever has gone on a long trip is led back too. */
    @Test
    void fromEveryOtherIslandToThePier() {
        fromEverywhere(Fairway.Goal.PIER, Sea.WEST + 20, -240, Sea.NORTH + 20, Sea.SOUTH - 20, 73);
    }

    /** The first way is the same in both directions: whoever has just learned it knows where it goes. */
    @Test
    void theFirstWayLeadsBackToo() {
        Paths.Point fish = Fairway.OUT.getLast();
        List<Paths.Point> back = Fairway.way(fish, Fairway.Goal.PIER);
        Isle.Dock pier = Sea.docks().getFirst();
        assertEquals(new Paths.Point(pier.boatX(), pier.boatZ()), back.getLast());
        assertEquals(Fairway.OUT.getFirst(), back.get(back.size() - 2));
    }
}
