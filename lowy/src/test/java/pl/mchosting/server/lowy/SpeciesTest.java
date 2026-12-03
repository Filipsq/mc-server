package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

class SpeciesTest {

    @Test
    void everyZoneHasAtLeastThreeSpeciesWithRarestLast() {
        RandomGenerator random = new SplittableRandom(42);
        for (Zone zone : Zone.values()) {
            List<Species> list = Species.in(zone);
            assertTrue(list.size() >= 3, zone.name());

            Species rarest = list.getLast();
            for (int i = 0; i < list.size() - 1; i++) {
                Species other = list.get(i);
                assertTrue(rarest.weight() < other.weight(), zone + ": " + rarest + " vs " + other);
                assertTrue(rarest.income() > other.income(), zone + ": " + rarest + " vs " + other);
            }

            for (int i = 0; i < 100; i++) {
                assertEquals(zone, Species.pick(zone, random).zone());
            }
        }
    }
}
