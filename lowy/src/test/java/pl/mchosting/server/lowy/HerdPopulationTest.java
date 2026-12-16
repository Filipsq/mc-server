package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class HerdPopulationTest {
    @Test
    void preservesLaunchAndFlightZonesWithoutOpeningLockedZones() {
        int[] counts = new int[Zone.values().length];
        double start = Layout.FIRST_ZONE_Z + 10;
        HerdPopulation.include(counts, 6, start, start + 6 * Layout.ZONE_DEPTH, 8);
        HerdPopulation.include(counts, 3, start + 3 * Layout.ZONE_DEPTH, start + 3 * Layout.ZONE_DEPTH, 0);
        assertEquals(Herd.PER_ZONE + 8, counts[0]);
        assertEquals(Herd.PER_ZONE + 8, counts[1]);
        assertEquals(Herd.PER_ZONE, counts[3]);
        assertEquals(5, counts[4]);
        assertEquals(Herd.PER_ZONE + 8, counts[5]);
        assertEquals(Herd.PER_ZONE + 8, counts[6]);
        assertEquals(0, counts[7]);
    }
}
