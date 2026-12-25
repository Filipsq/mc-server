package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.joml.Vector3f;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class LairTest {
    @ParameterizedTest
    @EnumSource(Lair.class)
    void nobodyIsPushedIntoTheWall(Lair lair) {
        Random random = new Random(1);
        int turned = 0;
        for (int i = 0; i < 4000; i++) {
            double x = 44 * random.nextDouble() - 22, z = 44 * random.nextDouble() - 22;
            if (lair.edge(x, z) > -.3) continue;
            double angle = 2 * Math.PI * random.nextDouble(), far = .2 + 2 * random.nextDouble();
            Vector3f way = new Vector3f((float) (far * Math.sin(angle)), 0, (float) (far * Math.cos(angle)));
            Vector3f goes = lair.along(x, z, new Vector3f(way), 0, lair.north);
            assertEquals(far, goes.length(), 1e-4);
            if (lair.edge(x + way.x, z + way.z) < -.4) {
                assertEquals(way, goes);
                continue;
            }
            turned++;
            // In the middle of a nook every way leads to some wall: then it has to be the one that gets there last.
            double step = .1 / far, least = Double.MAX_VALUE;
            for (int j = 0; j < 36; j++) {
                double turn = j * Math.PI / 18;
                least = Math.min(least, lair.edge(x + .1 * Math.sin(turn), z + .1 * Math.cos(turn)));
            }
            assertTrue(
                    lair.edge(x + goes.x * step, z + goes.z * step) < Math.max(least, lair.edge(x, z)) + .01,
                    lair + ": from " + x + " " + z + " into the wall");
        }
        assertTrue(turned > 100, lair + " turns " + turned);
        Vector3f calm = new Vector3f(1, 0, 0);
        assertSame(calm, lair.along(0, 2, calm, 0, lair.north));
    }
}
