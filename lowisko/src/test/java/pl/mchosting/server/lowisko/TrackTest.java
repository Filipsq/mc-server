package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Sails every track with a simple helmsman, who looks at the middle of the next gate and at nothing else. */
class TrackTest {

    private static final BoatLook LOOK = BoatLook.of(Races.BOAT);
    private static final Map<Long, Boolean> LAND = new HashMap<>();

    /** The rule of {@link Depths}: water, and nothing in the way close above it. */
    static boolean land(int x, int z) {
        return LAND.computeIfAbsent((long) x << 32 | z & 0xFFFFFFFFL, key -> {
            String water = HarbourTest.at(x, Harbour.SEA, z);
            boolean free = water.equals("water") || water.equals("seagrass");
            for (int y = Harbour.SEA + 1; y <= Harbour.SEA + 3; y++) {
                free &= HarbourTest.free(x, y, z);
            }
            return !free;
        });
    }

    /** What came of a race. */
    record Sailed(RaceRun run, RaceGhost ghost, boolean missed, double bump) {}

    static Sailed sail(Track track) {
        return sail(track, 0);
    }

    private static Sailed sail(Track track, int lane) {
        Glide.Pose waits = track.lane(lane);
        Hull hull = new Hull(LOOK.length(), LOOK.width(), TrackTest::land, waits.x(), waits.z(), waits.yaw());
        assertTrue(hull.afloat(), "the start is on land");
        RaceRun run = new RaceRun(track);
        RaceGhost ghost = new RaceGhost(track);
        boolean missed = false;
        double bump = 0;
        while (!run.over() && run.ticks() < 20 * 240) {
            Track.Gate gate = run.next();
            double yaw = Math.toDegrees(Math.atan2(hull.x() - gate.x(), gate.z() - hull.z()));
            // A boat without anything fitted to it, see Boats.tune.
            hull.sail(Hull.Helm.ahead(yaw), Races.BOAT.speed / 20, 6.4 - LOOK.length() * 0.32, false, Optional.empty());
            missed |= run.step(hull.x(), hull.z()) == RaceRun.Event.MISSED;
            ghost.tick(hull.x(), hull.z(), hull.yaw());
            bump = Math.max(bump, hull.bump());
        }
        assertTrue(run.over(), "never came to the finish of " + track.label);
        return new Sailed(run, ghost, missed, bump);
    }

    @ParameterizedTest
    @EnumSource
    void aSimpleHelmsmanSailsEveryTrackAndTouchesNothing(Track track) {
        Sailed sailed = sail(track);
        int time = sailed.run().time();
        assertEquals(0, sailed.bump(), "touches land");
        assertFalse(sailed.missed(), "misses a gate");
        assertTrue(time >= 45_000 && time <= 90_000, "takes " + time);
        // The medals come from this time; after a change of a track or of the boats write the new one there.
        assertEquals(track.par, time, 1_000, "par of " + track);
        assertEquals(Optional.of(RaceMedal.ZLOTO), RaceMedal.of(track, time));
    }

    @ParameterizedTest
    @EnumSource
    void allPlacesAtTheStartLineAreAsGood(Track track) {
        assertEquals(track.startX(), track.lane(0).x(), 1e-9);
        assertEquals(track.startZ(), track.lane(0).z(), 1e-9);
        int middle = sail(track, 0).run().time();
        for (int lane = 1; lane < Track.LANES; lane++) {
            Glide.Pose waits = track.lane(lane);
            double aside = track.start.aside(waits.x(), waits.z());
            assertEquals(lane == 1 ? -3 : 3, aside, 0.1, "blocks from the middle");
            Sailed sailed = sail(track, lane);
            assertEquals(0, sailed.bump(), "touches land");
            assertFalse(sailed.missed(), "misses a gate");
            assertEquals(middle, sailed.run().time(), 250, "place " + lane);
        }
    }

    @ParameterizedTest
    @EnumSource
    void everyGateLiesOnOpenWaterOfItsIsland(Track track) {
        List<Track.Gate> all = new ArrayList<>(track.gates);
        assertTrue(all.size() >= 8 && all.size() <= 14, "gates: " + all.size());
        all.addFirst(track.start);
        for (Track.Gate gate : all) {
            assertEquals(track.island, Sea.zone(gate.x(), gate.z()));
            for (int side = -1; side <= 1; side += 2) {
                double x = gate.buoyX(side);
                double z = gate.buoyZ(side);
                assertTrue(Sea.inside(x, z));
                assertFalse(land((int) Math.floor(x), (int) Math.floor(z)), "a buoy on land at " + x + " " + z);
            }
        }
    }

    /** Whoever stands at the pier sees the buoy and reaches it with one click. */
    @ParameterizedTest
    @EnumSource
    void theStartBuoyFloatsBesideThePier(Track track) {
        for (int degrees = 0; degrees < 360; degrees += 15) {
            double angle = Math.toRadians(degrees);
            int x = (int) Math.floor(track.buoyX + 1.4 * Math.cos(angle));
            int z = (int) Math.floor(track.buoyZ + 1.4 * Math.sin(angle));
            assertFalse(land(x, z), "it rubs against " + x + " " + z);
        }
        double away = Sea.docks().stream()
                .filter(dock -> dock.island() == track.island)
                .mapToDouble(dock -> Math.hypot(dock.x() - track.buoyX, dock.z() - track.buoyZ))
                .min()
                .orElseThrow();
        assertTrue(away < 11, "blocks from the pier: " + away);
    }

    @Test
    void theRightBuoyIsOnTheRight() {
        Track.Gate north = new Track.Gate(0, 0, 4, 0, -1);
        assertEquals(4, north.buoyX(1), 1e-9);
        assertEquals(180, Math.abs(north.yaw()), 1e-9);
        assertEquals(4, north.aside(4, 7), 1e-9);
        assertEquals(-7, north.past(4, 7), 1e-9);
    }
}
