package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.stream.DoubleStream;
import org.junit.jupiter.api.Test;

/** An angler with a fish on the line can step back and pull, but not run out into the world. */
final class LeashTest {

    /** Stands on a pier and looks along +x. */
    private static final Leash EAST = new Leash(100, 50, 112, 50);

    @Test
    void nearThePlaceOfTheBiteTheLineHangsLoose() {
        for (double[] at : new double[][] {{100, 50}, {97.1, 50}, {101.4, 50}, {99, 51.9}, {99, 48.1}, {97.2, 51.8}}) {
            assertEquals(Optional.empty(), EAST.pull(at[0], at[1]));
        }
    }

    @Test
    void behindItsEndTheLinePullsBackToWhereOneMayBe() {
        double[][] all = {{96, 50}, {103, 50}, {100, 53}, {100, 46}, {95, 55}, {104, 45}, {80, 50}};
        for (double[] at : all) {
            Leash.Pull pull = EAST.pull(at[0], at[1]).orElseThrow();
            double before = Math.hypot(at[0] - 99.25, at[1] - 50);
            double after = Math.hypot(at[0] + pull.x() - 99.25, at[1] + pull.z() - 50);
            assertTrue(after < before, at[0] + " " + at[1]);
            // Strong enough for somebody who runs, and never like a catapult.
            double hard = Math.hypot(pull.x(), pull.z());
            assertTrue(hard >= 0.14 && hard <= 0.42 + 1e-9, hard + " at " + at[0] + " " + at[1]);
        }
    }

    /** Whoever runs away as fast as a player can never gets more than a step behind the end of the line. */
    @Test
    void nobodyRunsAway() {
        for (int way = 0; way < 360; way += 15) {
            Leash leash = new Leash(0, 0, 3, -9);
            double x = 0;
            double z = 0;
            double speedX = 0;
            double speedZ = 0;
            double far = 0;
            for (int tick = 0; tick < 200; tick++) {
                Optional<Leash.Pull> pull = leash.pull(x, z);
                speedX = pull.map(Leash.Pull::x).orElse(speedX) + 0.13 * Math.cos(Math.toRadians(way));
                speedZ = pull.map(Leash.Pull::z).orElse(speedZ) + 0.13 * Math.sin(Math.toRadians(way));
                x += speedX;
                z += speedZ;
                speedX *= 0.546;
                speedZ *= 0.546;
                far = Math.max(far, Math.hypot(x, z));
            }
            assertTrue(far < Math.hypot(Leash.BACK, Leash.ASIDE) + 0.7, way + ": " + far);
            assertTrue(far > Leash.AHEAD - 0.1, way + ": " + far);
        }
    }

    /** Every block back counts once, also for somebody who goes to and fro. */
    @Test
    void stepsBackPullTheFishOnlyOnce() {
        Leash leash = new Leash(0, 0, 0, 10);
        double all = DoubleStream.of(0, -0.5, -1, 0.5, -1, -2, -1, -2.5, -9, 0, -3)
                .map(z -> leash.back(0.7, z))
                .sum();
        assertEquals(Leash.BACK, all, 1e-9);
        assertEquals(0, leash.back(0, -3), 1e-9);
        assertEquals(0, new Leash(0, 0, 0, 10).back(2, 1), 1e-9);
    }

    @Test
    void aFloatAtTheFeetHasAWayToo() {
        Leash leash = new Leash(5, 5, 5, 5);
        assertEquals(Optional.empty(), leash.pull(5, 5));
        assertTrue(leash.pull(5, 9).orElseThrow().z() < 0);
    }
}
