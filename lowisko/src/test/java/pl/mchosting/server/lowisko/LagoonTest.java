package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The settlements far in the east: every one the same, no house in the way of another and the boats free. */
final class LagoonTest {

    private static final Sea MAP = new Sea();

    @Test
    void theSettlementsAreFarFromTheOldSea() {
        assertTrue(Lagoon.WEST - Sea.EAST > 400, "nobody sees one from the other");
        assertFalse(Lagoon.here(Sea.EAST));
        for (int number : new int[] {0, 1, 9, 80}) {
            int middle = Lagoon.middle(number);
            assertEquals(number, Lagoon.number(middle));
            assertTrue(Sea.sailed(middle, 0) && Sea.sailed(middle + Lagoon.RIM, 0));
            assertFalse(Sea.sailed(middle, 300));
            assertEquals(Island.PORT, Sea.zone(middle, 0));
        }
        assertFalse(Sea.sailed(Sea.EAST + 100, 0));
    }

    @Test
    void everySettlementLooksLikeTheFirst() {
        for (int x = -250; x < 250; x += 7) {
            for (int z = -250; z < 250; z += 9) {
                int y = 45 + Math.floorMod(x * 31 + z * 17, 40);
                assertEquals(
                        MAP.at(Lagoon.middle(0) + x, y, z), MAP.at(Lagoon.middle(5) + x, y, z), x + " " + y + " " + z);
                assertEquals(Sea.floor(Lagoon.middle(0) + x, z), Sea.floor(Lagoon.middle(5) + x, z));
            }
        }
    }

    @Test
    void noPlotTouchesAnotherOrThePier() {
        Map<Long, Integer> owners = new HashMap<>();
        for (int number = 0; number < 2 * Plot.PLACES; number++) {
            Plot plot = new Plot(number);
            for (int x = -Plot.WIDE; x <= Plot.WIDE; x++) {
                for (int z = 0; z <= Plot.HEAD; z++) {
                    long key = plot.x(x, z) * 100_000L + plot.z(x, z);
                    Integer other = owners.put(key, number);
                    assertTrue(other == null, "plots " + other + " and " + number + " share a block");
                    double off =
                            Math.max(Math.abs(plot.x(x, z) - Lagoon.middle(plot.settlement())), Math.abs(plot.z(x, z)));
                    assertTrue(off > Lagoon.RING + 2, "plot " + number + " stands on the common pier");
                }
            }
        }
    }

    @Test
    void aPlaceInABlockTurnsLikeTheBlock() {
        for (int number = 0; number < 2 * Plot.PLACES; number++) {
            Plot plot = new Plot(number);
            for (int[] at : new int[][] {{0, 0}, {5, 9}, {-13, 25}, {3, -3}}) {
                assertEquals(plot.x(at[0], at[1]), Math.floor(plot.worldX(at[0] + 0.5, at[1] + 0.5)));
                assertEquals(plot.z(at[0], at[1]), Math.floor(plot.worldZ(at[0] + 0.5, at[1] + 0.5)));
                assertTrue(plot.near(plot.x(at[0], at[1]), plot.z(at[0], at[1]), 1));
            }
            double yaw = Math.toRadians(plot.yaw(0));
            assertEquals(plot.worldX(0.5, 10) - plot.worldX(0.5, 0), -Math.sin(yaw) * 10, 1e-6);
            assertEquals(plot.worldZ(0.5, 10) - plot.worldZ(0.5, 0), Math.cos(yaw) * 10, 1e-6);
        }
    }

    @Test
    void nothingStandsOnTheWayToAHouse() {
        for (int number = 0; number < Plot.PLACES; number++) {
            Plot plot = new Plot(number);
            for (int x = -1; x <= 1; x++) {
                for (int z = -9; z < 0; z++) {
                    for (int y = Harbour.DECK + 1; y <= Harbour.DECK + 3; y++) {
                        assertEquals(
                                "air",
                                MAP.at(plot.x(x, z), y, plot.z(x, z)),
                                "on the way to house " + number + " at " + x + " " + y + " " + z);
                    }
                }
            }
        }
        // Neither on the piers between the square and the houses.
        for (int along = 16; along <= Lagoon.RING; along++) {
            for (int[] at : new int[][] {{0, along}, {0, -along}, {along, 0}, {-along, 0}}) {
                assertEquals(
                        "air",
                        MAP.at(Lagoon.FIRST + at[0], Harbour.DECK + 1, at[1]),
                        "from the square to " + at[0] + " " + at[1]);
            }
        }
    }

    @Test
    void everyBoatLiesFreeAndGetsOutToTheGates() {
        for (int number = 0; number < Plot.PLACES; number++) {
            Isle.Dock dock = new Plot(number).dock();
            assertTrue(water(dock.boatX(), dock.boatZ(), 2.4), "boat " + number + " lies in something");
            // The largest boat straight ahead to the open water and from there around to the nearest gate.
            Set<Long> seen = new HashSet<>();
            List<int[]> open = new ArrayList<>(List.of(new int[] {(int) dock.boatX(), (int) dock.boatZ()}));
            int gates = 0;
            for (int i = 0; i < open.size(); i++) {
                int[] at = open.get(i);
                if (Math.max(Math.abs(at[0] - Lagoon.FIRST), Math.abs(at[1])) == Lagoon.GATE
                        && Math.min(Math.abs(at[0] - Lagoon.FIRST), Math.abs(at[1])) < 4) {
                    gates++;
                }
                for (int[] way : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int x = at[0] + way[0];
                    int z = at[1] + way[1];
                    if (Lagoon.away(x, z) < Lagoon.RIM && seen.add(x * 10_000L + z) && water(x, z, 2)) {
                        open.add(new int[] {x, z});
                    }
                }
            }
            assertTrue(gates >= 4, "boat " + number + " reaches " + gates + " places in the gates");
        }
    }

    private static boolean water(double x, double z, double room) {
        for (double dx = -room; dx <= room; dx++) {
            for (double dz = -room; dz <= room; dz++) {
                int bx = (int) Math.floor(x + dx);
                int bz = (int) Math.floor(z + dz);
                if (!MAP.at(bx, Harbour.SEA, bz).equals("water")
                        || !MAP.at(bx, Harbour.SEA + 1, bz).equals("air")) {
                    return false;
                }
            }
        }
        return true;
    }

    @Test
    void theCurrentAtTheRimBringsBoatsBack() {
        for (int degrees = 0; degrees < 360; degrees += 15) {
            double x = Lagoon.middle(2) + 168 * Math.cos(Math.toRadians(degrees));
            double z = 168 * Math.sin(Math.toRadians(degrees));
            Edge edge = Lagoon.edge(x, z, 20).orElseThrow();
            assertTrue(edge.outX() * (x - Lagoon.middle(2)) + edge.outZ() * z < 0, "to the middle at " + degrees);
        }
        assertTrue(Lagoon.edge(Lagoon.middle(2) + Lagoon.GATE, 0, 20).isEmpty(), "none in the gates");
    }
}
