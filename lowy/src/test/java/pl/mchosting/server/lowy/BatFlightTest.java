package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

final class BatFlightTest {

    @Test
    void fliesSlowlyLowAndCloseToItsSpot() {
        Random random = new Random(7);
        for (int bat = 0; bat < 20; bat++) {
            BatFlight flight = BatFlight.around(3, 700, random);
            Point before = flight.at(0);
            for (long tick = 1; tick < 4000; tick++) {
                Point now = flight.at(tick);
                double step = Math.sqrt(Math.pow(now.x() - before.x(), 2)
                        + Math.pow(now.y() - before.y(), 2)
                        + Math.pow(now.z() - before.z(), 2));
                // At most about 2.5 blocks a second.
                assertTrue(step < 0.125, "step " + step);
                assertTrue(Math.abs(now.x() - 3) <= BatFlight.MAX_RADIUS);
                assertTrue(Math.abs(now.z() - 700) <= BatFlight.MAX_RADIUS);
                assertTrue(now.y() > Layout.FIELD_Y + 2.5 && now.y() < Layout.FIELD_Y + 5.5);
                before = now;
            }
        }
    }
}
