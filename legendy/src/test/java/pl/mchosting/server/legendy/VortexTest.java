package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

final class VortexTest {
    @Test
    void ringsFlowInwardsAndDeeperUntilTheyStartAgain() {
        for (int i = 0; i < Vortex.RINGS; i++)
            for (int age = 1; age < 3 * Vortex.LIFE; age++) {
                Vortex.Ring before = Vortex.ring(i, age - 1), now = Vortex.ring(i, age);
                assertTrue(now.depth() >= Vortex.MOUTH && now.depth() < Vortex.END, "inside the gate");
                if (now.fresh()) assertEquals(Vortex.RIM, now.radius(), 1e-9);
                else {
                    assertTrue(now.radius() < before.radius());
                    assertTrue(now.depth() > before.depth());
                    assertTrue(Math.abs(now.turn() - before.turn()) < .5, "the client glides the short way round");
                }
            }
    }

    @Test
    void everyPlaceIsTakenByOneRingInEveryFrame() {
        for (int age = 0; age < 2 * Vortex.LIFE; age++) {
            int now = age;
            assertArrayEquals(
                    IntStream.range(0, Vortex.RINGS).toArray(),
                    IntStream.range(0, Vortex.RINGS)
                            .map(i -> Vortex.ring(i, now).place())
                            .sorted()
                            .toArray());
        }
    }

    @Test
    void coloursGetDarkerInTheDepthAndLightAtTheEnd() {
        for (Chart.Site site : Chart.Site.values()) {
            assertEquals(site.tint(), Vortex.shade(site.tint(), 0));
            assertTrue(light(Vortex.shade(site.tint(), 4)) < light(site.tint()) * .6);
            assertTrue(light(Vortex.shade(site.tint(), 7)) > light(Vortex.shade(site.tint(), 4)));
        }
    }

    private static int light(int rgb) {
        return Math.max(rgb >> 16 & 255, Math.max(rgb >> 8 & 255, rgb & 255));
    }
}
