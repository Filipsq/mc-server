package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ZoneEventTest {

    @Test
    void everyZoneHasItsOwnEventWithItsOwnAnimals() {
        Set<String> titles = new HashSet<>();
        for (Zone zone : Zone.values()) {
            ZoneEvent event = ZoneEvent.of(zone);
            assertEquals(zone, event.zone());
            assertTrue(titles.add(event.title()));
            assertTrue(event.animals() >= 3, event + ": more hunters than one can catch something");
            for (int animal = 0; animal < event.animals(); animal++) {
                assertEquals(zone, event.species(animal).zone());
            }
            assertTrue(event.scale(0) > event.scale(1), event + ": the leader stands out");
        }
    }

    @Test
    void eventsComeBetweenSafaris() {
        int starts = 0;
        for (int phase = 0; phase < SafariEvent.CYCLE; phase++) {
            if (!ZoneEvent.startsAt(phase)) continue;
            starts++;
            assertTrue(phase > SafariEvent.DURATION, "after the safari");
            assertTrue(phase + EventPath.TICKS / 20 < SafariEvent.CYCLE, "over before the next one");
        }
        assertEquals(2, starts);
    }

    @ParameterizedTest
    @EnumSource(ZoneEvent.class)
    void animalsStayInTheirZoneAndCanBeHit(ZoneEvent event) {
        Zone zone = event.zone();
        for (int seed = 0; seed < 5; seed++) {
            EventPath path = new EventPath(event, seed);
            int most = 0;
            for (int animal = 0; animal < event.animals(); animal++) {
                int there = 0;
                EventPath.Pose before = null;
                for (int tick = 0; tick < EventPath.TICKS; tick++) {
                    EventPath.Pose pose = path.at(animal, tick);
                    if (pose != null) {
                        there++;
                        String where = event + " animal " + animal + " tick " + tick + " " + pose;
                        assertTrue(Math.abs(pose.x() - .5) <= EventPath.SIDE, where);
                        assertTrue(pose.z() > Layout.zoneStartZ(zone) + Layout.GATE_DEPTH, where);
                        assertTrue(pose.z() < Layout.zoneEndZ(zone), where);
                        assertTrue(pose.y() > Layout.FIELD_Y - 2 && pose.y() < Layout.TUNNEL_TOP_Y, where);
                        if (before != null) {
                            double step = Math.hypot(pose.x() - before.x(), pose.z() - before.z());
                            assertTrue(step < .65, "too fast to hit, " + step + ": " + where);
                        }
                    }
                    before = pose;
                }
                assertTrue(there >= 160, event + " animal " + animal + " is there only " + there + " ticks");
                most = Math.max(most, there);
                assertNull(path.at(animal, EventPath.TICKS), event + " is over");
            }
        }
    }

    @ParameterizedTest
    @EnumSource(ZoneEvent.class)
    void waysGoRoundWhatStandsInTheZone(ZoneEvent event) {
        LandCanvas land = Lands.draw(event.zone());
        int startZ = Layout.zoneStartZ(event.zone());
        EventPath path = EventPath.clearest(
                event, new Random(5), (x, y, z) -> LandCanvas.opaque(land.get(x, y - Layout.FIELD_Y, z - startZ)));
        assertNotNull(path);
        int looks = 0;
        for (int animal = 0; animal < event.animals(); animal++) {
            for (int tick = 0; tick < EventPath.TICKS; tick += 6) if (path.at(animal, tick) != null) looks++;
        }
        int bumps = path.bumps((x, y, z) -> LandCanvas.opaque(land.get(x, y - Layout.FIELD_Y, z - startZ)));
        assertTrue(bumps < looks * .08, event + ": " + bumps + " bumps in " + looks);
    }

    @ParameterizedTest
    @EnumSource(
            value = ZoneEvent.class,
            names = {"TAJGA", "WYPACZONY"})
    void burrowsAndPortalsStandOnFlatGround(ZoneEvent event) {
        int homes = 0;
        int flat = 0;
        for (int seed = 0; seed < 20; seed++) {
            EventPath path = new EventPath(event, seed);
            for (int animal = 0; animal < event.animals(); animal++) {
                EventPath.Pose home = path.home(animal);
                assertEquals(0, path.over(home), 1e-6);
                homes++;
                if (steps(event.zone(), home) <= 1) flat++;
            }
        }
        assertTrue(flat > homes * .8, event + ": " + flat + " flat places of " + homes);
    }

    /** Blocks between the lowest and the highest place around. */
    private static int steps(Zone zone, EventPath.Pose at) {
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int top = Lands.groundY(zone, (int) Math.floor(at.x()) + dx, (int) Math.floor(at.z()) + dz);
                low = Math.min(low, top);
                high = Math.max(high, top);
            }
        }
        return high - low;
    }

    @Test
    void theLeaderIsWorthMoreThanTheOthers() {
        assertTrue(ZoneEvent.leads(0));
        assertFalse(ZoneEvent.leads(1));
        assertTrue(ZoneEvent.LEADER.luck() > ZoneEvent.FOLLOWER.luck());
    }
}
