package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

final class AurelionFlightTest {
    private static final Skyline SKY = Skyline.lobby();
    private static final AurelionFlight FLIGHT = new AurelionFlight(SKY);
    /** Ticks of one whole loop. */
    private static final int CYCLE = (int) Math.ceil(FLIGHT.length() / AurelionFlight.SPEED);

    @Test
    void theDragonIsHugeButFitsTheBrief() {
        double body = FLIGHT.bodyLength();
        assertTrue(body >= 45 && body <= 65, "45-65 blocks long, is " + body);
        assertEquals(AurelionFlight.PARTS, FLIGHT.pose(0).size());
        assertTrue(AurelionFlight.PARTS <= 40, "at most ~40 displays");
    }

    @Test
    void thePathIsClosedAndContinuous() {
        double length = FLIGHT.length();
        assertTrue(FLIGHT.point(0).distance(FLIGHT.point(length)) < 1e-6, "closed loop");
        assertTrue(FLIGHT.point(-1).distance(FLIGHT.point(length - 1)) < 1e-6, "wraps around");
        Vector3d last = FLIGHT.point(0);
        Vector3d lastWay = FLIGHT.forward(0);
        for (double s = .25; s <= length + .25; s += .25) {
            Vector3d p = FLIGHT.point(s);
            double step = p.distance(last);
            assertTrue(step <= .2501 && step > .2, "steady speed at " + s + ": " + step);
            Vector3d way = FLIGHT.forward(s);
            double turn = Math.toDegrees(way.angle(lastWay));
            assertTrue(turn < 2.5, "no kinks: " + turn + " degrees at " + s);
            assertTrue(Math.abs(way.y) < .62, "climbs and dives at most ~38 degrees: " + way.y + " at " + s);
            last = p;
            lastWay = way;
        }
    }

    @Test
    void bodyRingsFollowTheHeadAtFixedSpacing() {
        for (int t = 0; t < CYCLE; t += 37) {
            List<ShowPart> pose = FLIGHT.pose(t);
            Vector3d head = pose.get(AurelionFlight.HEAD).position();
            double s = t * AurelionFlight.SPEED;
            assertTrue(head.distance(FLIGHT.point(s)) < 1e-6);
            for (int i = 0; i < AurelionFlight.SPINE.length; i++) {
                Vector3d ring = pose.get(AurelionFlight.FIRST_RING + i).position();
                assertTrue(ring.distance(FLIGHT.point(s - FLIGHT.offset(i))) < 1e-6, "ring on the head's track");
                Vector3d front = i == 0
                        ? head
                        : pose.get(AurelionFlight.FIRST_RING + i - 1).position();
                double gap = FLIGHT.offset(i) - (i == 0 ? 0 : FLIGHT.offset(i - 1));
                double chord = ring.distance(front);
                assertTrue(chord <= gap + 1e-6 && chord >= gap * .97, "ring " + i + " keeps its spacing: " + chord);
            }
        }
    }

    @Test
    void ringsLookAlongTheTrackAndBankIntoTurns() {
        double most = 0;
        for (int t = 0; t < CYCLE; t += 11) {
            double s = t * AurelionFlight.SPEED;
            var frame = FLIGHT.frame(s);
            Vector3f look = frame.transform(new Vector3f(0, 0, -1));
            Vector3d way = FLIGHT.forward(s);
            assertTrue(look.dot((float) way.x, (float) way.y, (float) way.z) > .999, "looks where it flies");
            Vector3f up = frame.transform(new Vector3f(0, 1, 0));
            assertTrue(up.y > Math.cos(AurelionFlight.MAX_BANK + .7), "never flips over");
            Vector3f side = new Vector3f(look).cross(0, 1, 0).normalize();
            most = Math.max(most, Math.abs(Math.asin(side.dot(up))));
        }
        assertTrue(most > .2, "banks visibly in the turns: " + most);
        assertTrue(most <= AurelionFlight.MAX_BANK + .08, "but not much more than the limit: " + most);
    }

    @Test
    void neverEntersThePlazaNorTheGuardians() {
        double closest = 1e9, lowest = 1e9, guardianGap = 1e9;
        for (int t = 0; t < CYCLE; t += 2)
            for (ShowPart p : FLIGHT.pose(t)) {
                Vector3d at = p.position();
                double r = Math.hypot(at.x, at.z);
                closest = Math.min(closest, r);
                lowest = Math.min(lowest, at.y);
                for (Skyline.Bastion b : SKY.bastions())
                    if (at.y < b.y() + Skyline.GUARDIAN_TOP)
                        guardianGap = Math.min(guardianGap, Math.hypot(at.x - b.x(), at.z - b.z()));
            }
        // Part pivots: the body is ~1.7 blocks thick around them, legs and whiskers ~3.
        assertTrue(closest >= SKY.wallRadius() - 6, "stays over the wall rim, never over the plaza: " + closest);
        assertTrue(lowest >= SKY.wallHeight() + 3, "always above the wall: " + lowest);
        assertTrue(guardianGap >= Skyline.GUARDIAN_REACH + 2.5, "flies around the guardians: " + guardianGap);
    }

    @Test
    void swoopsLowSometimesAndClimbsSometimes() {
        double low = 1e9, high = 0;
        int dips = 0;
        boolean inDip = FLIGHT.dip(FLIGHT.length() - 1) > .9;
        for (double s = 0; s < FLIGHT.length(); s += 1) {
            Vector3d p = FLIGHT.point(s);
            low = Math.min(low, p.y);
            high = Math.max(high, p.y);
            boolean deep = FLIGHT.dip(s) > .9;
            if (deep && !inDip) dips++;
            inDip = deep;
        }
        assertEquals(3, dips, "three swoops over the wall a loop");
        assertTrue(low < SKY.wallHeight() + 8, "comes close to the players: " + low);
        assertTrue(high > SKY.wallHeight() + 30, "climbs above the guardians: " + high);
    }

    @Test
    void movesSmoothlyBetweenUpdates() {
        for (int t = 0; t < CYCLE; t += 13) {
            var a = FLIGHT.pose(t);
            var b = FLIGHT.pose(t + 4);
            for (int i = 0; i < a.size(); i++) {
                double moved = a.get(i).position().distance(b.get(i).position());
                assertTrue(moved < 4 * AurelionFlight.SPEED * 1.6, "part " + i + " jumps " + moved);
                double turned = new org.joml.Quaternionf(a.get(i).rotation())
                        .conjugate()
                        .mul(b.get(i).rotation())
                        .angle();
                turned = Math.min(turned, 2 * Math.PI - turned);
                assertTrue(turned < Math.toRadians(25), "part " + i + " turns too fast: " + turned);
            }
        }
    }

    @Test
    void jawOpensForRoarsAndBreathAndEyesBlink() {
        assertEquals(0, AurelionFlight.jaw(150), 1e-9, "closed most of the time");
        double wide = AurelionFlight.jaw(AurelionFlight.ROAR_AT + AurelionFlight.ROAR_LENGTH / 2.0);
        assertTrue(wide > .5, "wide open when roaring: " + wide);
        int roars = 0, blinks = 0;
        boolean was = false;
        for (long t = 0; t < 20 * 60 * 5; t += 4) {
            if (AurelionFlight.roars(t, t + 4)) roars++;
            boolean now = AurelionFlight.blinks(t);
            if (now && !was) blinks++;
            was = now;
        }
        assertTrue(roars >= 3 && roars <= 6, "roars about once a minute: " + roars);
        assertTrue(blinks > 30, "every 4-tick update sees the blinks: " + blinks);
        assertTrue(AurelionFlight.breathes(AurelionFlight.BREATH_AT + 30));
        assertFalse(AurelionFlight.breathes(AurelionFlight.BREATH_AT + 200));
        int hot = 0;
        for (int t = 0; t < 700; t++) if (AurelionFlight.eyeModel(t).equals("eyes_hot")) hot++;
        assertTrue(hot > 100 && hot < 300, "the eyes flare now and then: " + hot);
    }

    @Test
    void crossingCountsEachMomentOnce() {
        assertTrue(AurelionFlight.crossed(0, 4, 100, 3));
        assertFalse(AurelionFlight.crossed(3, 7, 100, 3), "the moment itself belongs to the update before");
        assertTrue(AurelionFlight.crossed(98, 104, 100, 3));
        assertFalse(AurelionFlight.crossed(10, 10, 100, 10));
    }
}
