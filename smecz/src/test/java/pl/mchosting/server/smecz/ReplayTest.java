package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReplayTest {

    private static final UUID ANNA = new UUID(1, 1);

    private static Replay.Frame frame(double ballZ, double annaX) {
        return new Replay.Frame(
                new Vec3(0, 2, ballZ), Map.of(ANNA, new Replay.Pose(new Vec3(annaX, 0, -3), 0f, 0f, false)));
    }

    @Test
    void keepsOnlyTheLastTicks() {
        Replay replay = new Replay();
        for (int i = 0; i < Replay.LENGTH + 25; i++) {
            replay.record(frame(i, 0));
        }

        assertEquals(Replay.LENGTH, replay.size());
        assertEquals(25, replay.frames().getFirst().ball().z(), 1e-9);
        assertEquals(Replay.LENGTH + 24, replay.frames().getLast().ball().z(), 1e-9);
    }

    @Test
    void picturesBetweenFramesAreSmooth() {
        List<Replay.Frame> frames = List.of(frame(0, 0), frame(2, 4));

        Replay.Frame middle = Replay.at(frames, 0.5);

        assertEquals(1, middle.ball().z(), 1e-9);
        assertEquals(2, middle.people().get(ANNA).feet().x(), 1e-9);
        assertEquals(2, Replay.at(frames, 7).ball().z(), 1e-9);
    }

    @Test
    void playbackIsSlowerThanTheRallyAndEndsOnTheLastFrame() {
        int recorded = Replay.LENGTH;
        int duration = Replay.duration(recorded);

        assertTrue(duration > recorded);
        assertEquals(recorded - 1, Replay.timeAt(duration, recorded), 1e-9);
        assertEquals(0, Replay.timeAt(0, recorded), 1e-9);
    }

    @Test
    void yawTurnsTheShortWay() {
        assertEquals(180f, Replay.lerpAngle(170f, -170f, 0.5), 1e-3);
        assertEquals(15f, Replay.lerpAngle(10f, 20f, 0.5), 1e-3);
    }

    @Test
    void onlyNicePointsAreShownAgain() {
        assertTrue(Replay.worthShowing(ShotKind.SPIKE, false, 1, 40, false, Replay.POINTS_BETWEEN));
        assertTrue(Replay.worthShowing(ShotKind.SERVE, true, 0, 40, false, Replay.POINTS_BETWEEN));
        assertTrue(Replay.worthShowing(ShotKind.HIT, false, Replay.LONG_RALLY, 40, false, Replay.POINTS_BETWEEN));
        assertFalse(Replay.worthShowing(ShotKind.HIT, false, 1, 40, false, Replay.POINTS_BETWEEN));
        assertFalse(Replay.worthShowing(ShotKind.SPIKE, false, 1, 5, false, Replay.POINTS_BETWEEN));
    }

    @Test
    void replaysWaitAFewPointsAfterTheLastOne() {
        assertFalse(Replay.worthShowing(ShotKind.SPIKE, false, 1, 40, false, Replay.POINTS_BETWEEN - 1));
        assertFalse(Replay.worthShowing(ShotKind.SERVE, true, 0, 40, false, 0));
    }

    @Test
    void thePointThatEndsASetIsAlwaysShown() {
        assertTrue(Replay.worthShowing(ShotKind.HIT, false, 1, 40, true, 0));
        assertFalse(Replay.worthShowing(ShotKind.SPIKE, false, 1, 5, true, 0));
    }

    @Test
    void theCameraStaysBesideTheCourt() {
        Vec3 camera = Replay.cameraFor(new Vec3(0, 3, 30));

        assertTrue(camera.x() > Court.HALF_WIDTH && camera.x() < CourtPlan.WALL_X);
        assertEquals(12, camera.z(), 1e-9);
    }
}
