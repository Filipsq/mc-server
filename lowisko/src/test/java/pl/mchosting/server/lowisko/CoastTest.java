package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Good fish and groundbait begin a few casts off the shore, and never nearer than a float flies. */
final class CoastTest {

    /** The longest cast of a rod, from a high deck, in blocks. */
    private static final double CAST = 13.2;

    @Test
    void fromTheLandAndThePiersNobodyReachesTheGoodFish() {
        for (Isle.Dock dock : Sea.docks()) {
            assertTrue(Coast.shore(dock.x(), dock.z()), dock.toString());
            for (int angle = 0; angle < 360; angle += 10) {
                double x = dock.x() + CAST * Math.sin(Math.toRadians(angle));
                double z = dock.z() + CAST * Math.cos(Math.toRadians(angle));
                assertEquals(Reach.BRZEG, Sea.reach(x, z), dock.island() + " " + angle);
            }
        }
        for (Harbour.Place place : Sea.fishing()) {
            assertEquals(Reach.BRZEG, Sea.reach(place.x(), place.z()), place.name());
        }
    }

    /** Three or four of the longest casts, as the players wished, and the same for every island. */
    @Test
    void behindFourCastsTheGoodFishBegin() {
        assertTrue(Coast.SMALL > 3 * CAST && Coast.SMALL < 4 * CAST);
        int good = 0;
        for (Island island : Island.values()) {
            for (int dx = -Sea.WATERS; dx <= Sea.WATERS; dx += 3) {
                for (int dz = -Sea.WATERS; dz <= Sea.WATERS; dz += 3) {
                    double x = island.x + dx;
                    double z = island.z + dz;
                    if (Sea.open(x, z)) {
                        continue;
                    }
                    int farther = Coast.farther(x, z);
                    assertEquals(farther == 0, Sea.reach(x, z) == Reach.MORZE, x + " " + z);
                    assertTrue(farther <= Coast.SMALL, x + " " + z);
                    good += farther == 0 ? 1 : 0;
                }
            }
        }
        assertTrue(good > 5_000, "only " + good);
    }

    /** What was open sea before is still the same. */
    @Test
    void theOpenSeaStaysAsItWas() {
        for (int x = Sea.WEST; x < Sea.EAST; x += 7) {
            for (int z = Sea.NORTH; z < Sea.SOUTH; z += 7) {
                if (Sea.open(x, z)) {
                    assertFalse(Sea.reach(x, z) == Reach.BRZEG, x + " " + z);
                }
            }
        }
        // In the settlements there is nothing but small fish.
        for (Isle.Dock dock : Sea.LAGOON.docks()) {
            assertEquals(Reach.BRZEG, Sea.reach(dock.boatX(), dock.boatZ()));
        }
    }

    /** The lake under the volcano is inside of an island, however far it is from its beaches. */
    @Test
    void theLakeUnderTheVolcanoIsNoSea() {
        Isle.Dock dock = Sea.docks().stream()
                .filter(one -> one.island() == Island.WULKAN)
                .findFirst()
                .orElseThrow();
        assertEquals(Reach.BRZEG, Sea.reach(dock.boatX(), dock.boatZ()));
    }

    @Test
    void theWayIsToldInBlocks() {
        assertEquals("1 kratkę", Coast.blocks(1));
        assertEquals("23 kratki", Coast.blocks(23));
        assertEquals("45 kratek", Coast.blocks(45));
        // Farther out it is less and less.
        int before = Coast.SMALL + 1;
        for (int away = 0; away < 60; away += 5) {
            int now = Coast.farther(-41 - away, 0.5);
            assertTrue(now < before || now == 0, away + ": " + now);
            before = now;
        }
        assertEquals(0, before);
    }
}
