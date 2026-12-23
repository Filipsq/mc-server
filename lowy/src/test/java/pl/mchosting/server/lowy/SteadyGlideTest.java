package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

final class SteadyGlideTest {

    /** What a player's game makes of the messages about a display entity. */
    private static final class Client {
        private final double[] at;
        private double[] sent;
        private int left;

        Client(SteadyGlide.Pose start) {
            at = learnt(start);
            sent = at.clone();
        }

        /** Turns come in 256 steps, rounded down. */
        private static double[] learnt(SteadyGlide.Pose pose) {
            double step = 360.0 / 256;
            // The game adds a little to every angle it sends.
            return new double[] {
                pose.x(),
                pose.y(),
                pose.z(),
                Math.floor((pose.yaw() + .01) / step) * step,
                Math.floor((pose.pitch() + .01) / step) * step
            };
        }

        void message(SteadyGlide.Pose pose) {
            double[] next = learnt(pose);
            if (!Arrays.equals(next, sent)) {
                sent = next;
                left = SteadyGlide.TICKS;
            }
        }

        void tick() {
            if (left == 0) return;
            for (int i = 0; i < at.length; i++) {
                double way = i == 3 ? Math.IEEEremainder(sent[i] - at[i], 360) : sent[i] - at[i];
                at[i] += way / left;
            }
            left--;
        }

        double away(SteadyGlide.Pose pose) {
            return Math.sqrt(
                    Math.pow(at[0] - pose.x(), 2) + Math.pow(at[1] - pose.y(), 2) + Math.pow(at[2] - pose.z(), 2));
        }

        double turned(SteadyGlide.Pose pose) {
            return Math.max(Math.abs(Math.IEEEremainder(at[3] - pose.yaw(), 360)), Math.abs(at[4] - pose.pitch()));
        }
    }

    /** A slow flight in a bow over the corner where the angles start again, that stops at tick 80. */
    private static SteadyGlide.Pose flight(int tick) {
        double part = Math.clamp(tick / 80.0, 0, 1);
        double eased = part * part * (3 - 2 * part);
        double yaw = 351.5625 + 28.125 * eased;
        return new SteadyGlide.Pose(
                10 * Math.sin(Math.toRadians(yaw)),
                70 + 4 * eased + .8 * Math.abs(Math.sin(tick * .3)),
                10 * Math.cos(Math.toRadians(yaw)),
                yaw % 360,
                14.0625 + 25.3125 * eased);
    }

    @Test
    void theDisplayIsSeenWhereItShouldBeAndTurnsWithoutJerks() {
        SteadyGlide glide = new SteadyGlide(flight(0));
        Client client = new Client(flight(0));
        for (int tick = 1; tick < 120; tick++) {
            SteadyGlide.Pose wanted = flight(tick);
            client.message(glide.next(wanted));
            client.tick();
            assertTrue(client.away(wanted) < .001, "place at " + tick + ": " + client.away(wanted));
            assertTrue(client.turned(wanted) < .08, "turn at " + tick + ": " + client.turned(wanted));
            assertEquals(wanted.x(), glide.seen().x(), .001);
        }
    }

    @Test
    void itFliesOnWhenAMessageIsLate() {
        SteadyGlide glide = new SteadyGlide(flight(0));
        Client client = new Client(flight(0));
        SteadyGlide.Pose late = null;
        for (int tick = 1; tick < 80; tick++) {
            SteadyGlide.Pose next = glide.next(flight(tick));
            if (tick % 7 == 0) {
                late = next;
            } else {
                if (late != null) client.message(late);
                late = null;
                client.message(next);
            }
            client.tick();
            assertTrue(client.turned(flight(tick)) < .25, "turn at " + tick + ": " + client.turned(flight(tick)));
        }
    }

    @Test
    void aJumpIsNotSentOutOfSight() {
        SteadyGlide glide = new SteadyGlide(new SteadyGlide.Pose(0, 0, 0, 0, 0));
        SteadyGlide.Pose far = new SteadyGlide.Pose(30, 0, 0, 179, 0);
        SteadyGlide.Pose first = glide.next(far);
        assertTrue(first.x() <= 25, "sent to " + first.x());
        assertTrue(first.yaw() > 90 && first.yaw() < 180, "turned to " + first.yaw());
        for (int tick = 0; tick < 60; tick++) {
            glide.next(far);
        }
        assertEquals(30, glide.seen().x(), .001);
        assertEquals(179, glide.seen().yaw(), .1);
    }
}
