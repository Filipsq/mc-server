package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The settlements far in the east: every one the same, fifty houses that are not in the way of each other and a way to all of them. */
final class LagoonTest {

    private static final int FEET = Harbour.DECK + 1;

    /** Everywhere one gets on foot from the market. */
    private static final Set<HarbourTest.Stand> REACH =
            HarbourTest.reach(Lagoon.FIRST + 0.5, FEET, Marina.NORTH - 1.5, 260);

    private static boolean reached(int x, int z) {
        return REACH.contains(new HarbourTest.Stand(x, z, FEET));
    }

    @Test
    void theSettlementsAreFarFromTheOldSea() {
        assertTrue(Lagoon.WEST - Sea.EAST > 400, "nobody sees one from the other");
        assertFalse(Lagoon.here(Sea.EAST));
        for (int number : new int[] {0, 1, 9, 80}) {
            int middle = Lagoon.middle(number);
            assertEquals(number, Lagoon.number(middle));
            assertTrue(Sea.sailed(middle, 0) && Sea.sailed(middle + Lagoon.OUTER, 0));
            assertFalse(Sea.sailed(middle, 300));
            assertEquals(Island.PORT, Sea.zone(middle, 0));
        }
        assertFalse(Sea.sailed(Sea.EAST + 100, 0));
    }

    /** Between the old sea and here lie the settlements of the first version: chunks that were made then stay as they are. */
    @Test
    void theOldSettlementsAreLeftAlone() {
        assertTrue(Lagoon.WEST > 1600);
        assertEquals(0, Math.floorMod(Lagoon.STEP, 16), "every settlement begins with a whole chunk");
        assertEquals(0, Math.floorMod(Lagoon.WEST, 16));
    }

    @Test
    void everySettlementLooksLikeTheFirst() {
        for (int x = -250; x < 250; x += 7) {
            for (int z = -250; z < 250; z += 9) {
                int y = 45 + Math.floorMod(x * 31 + z * 17, 40);
                assertEquals(
                        HarbourTest.at(Lagoon.middle(0) + x, y, z),
                        HarbourTest.at(Lagoon.middle(5) + x, y, z),
                        x + " " + y + " " + z);
                assertEquals(Sea.floor(Lagoon.middle(0) + x, z), Sea.floor(Lagoon.middle(5) + x, z));
            }
        }
    }

    @Test
    void noPlotTouchesAnotherOrTheMarket() {
        Map<Long, Integer> owners = new HashMap<>();
        for (int number = 0; number < 2 * Plot.PLACES; number++) {
            Plot plot = new Plot(number);
            for (int x = -Plot.WIDE; x <= Plot.WIDE; x++) {
                for (int z = 0; z <= Plot.BACK; z++) {
                    long key = plot.x(x, z) * 100_000L + plot.z(x, z);
                    Integer other = owners.put(key, number);
                    assertTrue(other == null, "plots " + other + " and " + number + " share a block");
                    double off =
                            Math.max(Math.abs(plot.x(x, z) - Lagoon.middle(plot.settlement())), Math.abs(plot.z(x, z)));
                    assertTrue(off > Lagoon.ISLAND + 1, "plot " + number + " stands on the market");
                }
            }
        }
    }

    /** What the settlement itself has on a plot, a house would have to take away and could never give back. */
    @Test
    void thePlotsAreEmpty() {
        List<String> wrong = new ArrayList<>();
        for (int number = 0; number < Plot.PLACES; number++) {
            Plot plot = new Plot(number);
            for (int x = -Plot.WIDE; x <= Plot.WIDE; x++) {
                for (int z = 0; z <= Plot.BACK; z++) {
                    for (int y = Harbour.SEA; y <= Harbour.DECK + 12; y++) {
                        String block = HarbourTest.at(plot.x(x, z), y, plot.z(x, z));
                        if (!block.equals(y == Harbour.SEA ? "water" : "air")) {
                            wrong.add(block + " on plot " + plot.label() + " at " + x + " " + y + " " + z);
                        }
                    }
                }
            }
        }
        assertTrue(
                wrong.isEmpty(), wrong.size() + ": " + wrong.stream().limit(8).toList());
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
            // Who comes to a house looks away from the harbour.
            double middle = Lagoon.middle(plot.settlement()) + 0.5;
            assertEquals(
                    10,
                    plot.turn() % 2 == 0
                            ? Math.abs(plot.worldZ(0.5, 10) - 0.5) - Math.abs(plot.worldZ(0.5, 0) - 0.5)
                            : Math.abs(plot.worldX(0.5, 10) - middle) - Math.abs(plot.worldX(0.5, 0) - middle),
                    1e-6,
                    "house " + number);
        }
    }

    @Test
    void oneCanWalkFromTheMarketToEveryHouse() {
        List<String> wrong = new ArrayList<>();
        for (int number = 0; number < Plot.PLACES; number++) {
            Plot plot = new Plot(number);
            for (int x = -1; x <= 1; x++) {
                if (!reached(plot.x(x, -1), plot.z(x, -1))) {
                    wrong.add("the door of house " + plot.label());
                }
            }
            if (!reached(plot.x(0, plot.head()), plot.z(0, plot.head())) && plot.firstRow()) {
                wrong.add("the way behind house " + plot.label());
            }
        }
        assertTrue(wrong.isEmpty(), wrong.toString());
    }

    @Test
    void oneCanWalkToEverySellerAndEverySeat() {
        List<String> wrong = new ArrayList<>();
        for (Isle.Stand seller : Lagoon.stands(0)) {
            int x = (int) Math.floor(seller.x());
            int z = (int) Math.floor(seller.z());
            boolean near = REACH.stream()
                    .anyMatch(stand -> stand.feet() == FEET && stand.x() == x && stand.z() > z && stand.z() - z <= 3);
            if (!near) {
                wrong.add("nobody can stand before " + seller.role());
            }
            assertEquals("air", HarbourTest.at(x, FEET, z), seller.role() + " stands in something");
            assertEquals("air", HarbourTest.at(x, FEET + 1, z), seller.role() + " stands in something");
            // The name hangs there, wherever one looks from: between 2.75 and nearly 4 blocks over the feet.
            for (int beside = -1; beside <= 1; beside++) {
                for (int up = 2; up <= 3; up++) {
                    assertEquals("air", HarbourTest.at(x + beside, FEET + up, z), "in the name of " + seller.role());
                    assertEquals("air", HarbourTest.at(x, FEET + up, z + beside), "in the name of " + seller.role());
                }
            }
        }
        int seats = 0;
        for (int x = -Lagoon.ISLAND; x <= Lagoon.ISLAND; x++) {
            for (int z = -Lagoon.ISLAND; z <= Lagoon.ISLAND; z++) {
                String block = HarbourTest.at(Lagoon.FIRST + x, FEET, z);
                if (block.startsWith("spruce_stairs") && block.contains("half=bottom") && above(x, z)) {
                    seats++;
                    int[] at = {Lagoon.FIRST + x, z};
                    if (REACH.stream().noneMatch(stand -> Math.hypot(stand.x() - at[0], stand.z() - at[1]) < 1.1)) {
                        wrong.add("nobody gets to the seat at " + x + " " + z);
                    }
                }
            }
        }
        assertTrue(seats > 100, "room to sit for a whole settlement: " + seats);
        assertTrue(wrong.isEmpty(), wrong.toString());
    }

    @Test
    void oneCanClimbTheLighthouse() {
        int x = Lagoon.FIRST - Lagoon.CORNER;
        int z = -Lagoon.CORNER;
        assertTrue(
                REACH.stream()
                        .anyMatch(stand -> stand.feet() > FEET + 20
                                && Math.hypot(stand.x() - x, stand.z() - z) > 4.5
                                && Math.hypot(stand.x() - x, stand.z() - z) < 5.5),
                "nobody gets out on the gallery");
    }

    private static boolean above(int x, int z) {
        return HarbourTest.at(Lagoon.FIRST + x, FEET + 1, z).equals("air")
                && HarbourTest.at(Lagoon.FIRST + x, FEET + 2, z).equals("air");
    }

    /** Whoever falls into the water of the harbour or between the houses finds a ladder. */
    @Test
    void thereIsAWayOutOfTheWaterNearby() {
        List<int[]> ladders = new ArrayList<>();
        Lagoon.plan().each((spot, block) -> {
            if (block.startsWith("ladder") && spot.y() == Harbour.SEA) {
                ladders.add(new int[] {spot.x() - Lagoon.FIRST, spot.z()});
            }
        });
        assertTrue(ladders.size() > 40, "ladders: " + ladders.size());
        for (int x = -Lagoon.OUTER; x <= Lagoon.OUTER; x += 6) {
            for (int z = -Lagoon.OUTER; z <= Lagoon.OUTER; z += 6) {
                int[] at = {x, z};
                if (HarbourTest.at(Lagoon.FIRST + x, Harbour.SEA, z).equals("water")
                        && HarbourTest.at(Lagoon.FIRST + x, Harbour.DECK, z).equals("air")) {
                    double nearest = ladders.stream()
                            .mapToDouble(ladder -> Math.hypot(ladder[0] - at[0], ladder[1] - at[1]))
                            .min()
                            .orElseThrow();
                    assertTrue(nearest < 45, "from " + x + " " + z + " it is far to a ladder: " + nearest);
                }
            }
        }
    }

    @Test
    void nothingHangsInTheAir() {
        List<String> loose = HarbourTest.loose(Lagoon.plan()::each);
        assertTrue(
                loose.isEmpty(),
                loose.size() + " loose blocks, such as "
                        + loose.stream().limit(12).toList());
        Set<Harbour.Spot> things = new HashSet<>();
        Lagoon.plan().each((spot, block) -> {
            if (!block.equals("air") && !block.equals("water")) {
                things.add(spot);
            }
        });
        Set<Harbour.Spot> firm = new HashSet<>();
        Deque<Harbour.Spot> open = new ArrayDeque<>();
        for (Harbour.Spot spot : things) {
            if (spot.y() <= Sea.floor(spot.x(), spot.z()) + 1) {
                firm.add(spot);
                open.add(spot);
            }
        }
        while (!open.isEmpty()) {
            Harbour.Spot from = open.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        // Leaves and ropes may also hang on a corner.
                        var next = new Harbour.Spot(from.x() + dx, from.y() + dy, from.z() + dz);
                        if (things.contains(next) && firm.add(next)) {
                            open.add(next);
                        }
                    }
                }
            }
        }
        things.removeAll(firm);
        assertTrue(
                things.isEmpty(),
                things.size() + " in the air, such as "
                        + things.stream().limit(8).toList());
    }

    @Test
    void everyBlockIsWrittenTheWayTheGameReadsIt() {
        assertEquals(Set.of(), HarbourTest.misspelled(Lagoon.plan()::each));
    }
}
