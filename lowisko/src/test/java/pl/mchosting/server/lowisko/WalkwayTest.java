package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Golden arrows lead a new player from everywhere in a settlement to everybody there. */
final class WalkwayTest {

    /** The outer street has a way to the market only at the corners and in the middle of every side. */
    private static final double STREETS = 130;

    /** Some houses have their berth on the other side of the harbour. */
    private static final double HARBOUR = 270;

    /** In front of a seller, where one can click at them. */
    private static Paths.Point before(Isle.Stand stand) {
        return new Paths.Point(stand.x() - Lagoon.FIRST, stand.z() + 3.3);
    }

    private static Paths.Point front(Plot plot) {
        return new Paths.Point(plot.worldX(0.5, -4.5) - Lagoon.FIRST, plot.worldZ(0.5, -4.5));
    }

    /** Checks that nobody runs through a wall or into the water, and that the way is not much longer than it has to be. */
    private static void walks(String who, Paths.Point from, Paths.Point to, double detour) {
        List<Paths.Point> way = Walkway.way(from, to);
        assertFalse(way.isEmpty(), who + ": no way");
        assertTrue(way.getLast().away(to.x(), to.z()) < 2.5, who + ": ends at " + way.getLast());
        Paths.Point last = way.getFirst();
        for (Paths.Point corner : way) {
            double length = corner.away(last.x(), last.z());
            for (double done = 0; done <= length; done += 0.2) {
                double part = length == 0 ? 0 : done / length;
                double x = last.x() + (corner.x() - last.x()) * part;
                double z = last.z() + (corner.z() - last.z()) * part;
                assertTrue(Walkway.cost(x, z) > 0, who + ": something stands at " + x + " " + z);
            }
            last = corner;
        }
        double around = Math.abs(from.x() - to.x()) + Math.abs(from.z() - to.z());
        double length = Paths.length(from, way);
        assertTrue(length <= around * 1.15 + detour, who + ": " + length + " instead of about " + around);
        assertTrue(way.size() <= 4 + length / 12, who + ": " + way.size() + " corners on " + length);
    }

    @Test
    void everybodyFindsEverySeller() {
        for (int place = 0; place < Plot.PLACES; place++) {
            for (Isle.Stand stand : Lagoon.stands(0)) {
                walks("house " + (place + 1) + " to " + stand.role(), front(new Plot(place)), before(stand), STREETS);
            }
        }
    }

    @Test
    void fromOneSellerToTheNext() {
        for (Isle.Stand one : Lagoon.stands(0)) {
            for (Isle.Stand other : Lagoon.stands(0)) {
                walks(one.role() + " to " + other.role(), before(one), before(other), STREETS);
            }
        }
    }

    @Test
    void fromTheBoatToTheHouse() {
        // All others have it right behind the house.
        for (int place = 0; place < Plot.FIRST_ROW; place++) {
            Berth berth = Marina.BERTHS.get(place);
            Paths.Point shore = new Paths.Point(berth.shoreX(), berth.shoreZ());
            walks("berth of house " + (place + 1), shore, front(new Plot(place)), HARBOUR);
        }
    }

    /** Whoever follows the arrows must not be taken somewhere else on the way. */
    @Test
    void noWayLeadsThroughAPortal() {
        for (Portals.Portal portal : Portals.near(Lagoon.FIRST + 0.5)) {
            double x = portal.door().x() - Lagoon.FIRST;
            double z = portal.door().z();
            for (double aside = -2; aside <= 2; aside++) {
                assertEquals(0, Walkway.cost(x + aside, z), portal.toString());
            }
            double[] front = portal.door().front(3);
            assertTrue(Walkway.cost(front[0] - Lagoon.FIRST, front[1]) > 0, "nobody gets to " + portal);
        }
    }

    @Test
    void whoStandsWhereNobodyCanWalkBeginsBesideIt() {
        // In the middle of the fountain is water all around: no arrows are better than arrows through it.
        Paths.Point market = new Paths.Point(0.5, -19.5);
        assertEquals(List.of(), Walkway.way(market, new Paths.Point(0.5, 20.5)));
        // Behind a counter.
        assertFalse(Walkway.way(market, new Paths.Point(-34.5, -27.5)).isEmpty());
        assertEquals(List.of(), Walkway.way(new Paths.Point(400, 0), market));
    }

    @Test
    void aWayToWhereOneIsIsThatPlace() {
        Paths.Point market = new Paths.Point(0.3, -19.7);
        assertEquals(List.of(market), Walkway.way(market, market));
    }
}
