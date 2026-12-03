package pl.mchosting.server.minigry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ParkourRunTest {

    private static final Instant T0 = Instant.parse("2026-11-27T12:00:00Z");

    private static final Checkpoint START = new Checkpoint(new SpawnPoint(0.5, 101, 0.5, -90, 0), 95);
    private static final Checkpoint CP1 = new Checkpoint(new SpawnPoint(10.5, 101, 0.5, -90, 0), 96);
    private static final Checkpoint CP2 = new Checkpoint(new SpawnPoint(20.5, 102, 0.5, -90, 0), 97);
    private static final BlockPos FINISH = new BlockPos(30, 100, 0);

    private static ParkourCourse course() {
        return ParkourCourse.create("trasa1", "Trasa 1", 3, "parkour")
                .withStart(START)
                .withCheckpointAdded(CP1)
                .withCheckpointAdded(CP2)
                .withFinish(FINISH)
                .withEnabled(true);
    }

    private static ParkourRun startedRun() {
        ParkourRun run = new ParkourRun(course());
        run.moved(new BlockPos(2, 101, 0), new BlockPos(2, 100, 0), T0);
        return run;
    }

    @Test
    void clockStartsOnlyAfterLeavingStartPlatform() {
        ParkourRun run = new ParkourRun(course());
        assertEquals(ParkourRun.Step.NOTHING, run.moved(new BlockPos(0, 101, 0), new BlockPos(0, 100, 0), T0));
        assertEquals(
                ParkourRun.Step.NOTHING,
                run.moved(new BlockPos(1, 101, 1), new BlockPos(1, 100, 1), T0.plusSeconds(2)));
        assertEquals(
                ParkourRun.Step.NOTHING,
                run.moved(new BlockPos(-1, 101, -1), new BlockPos(-1, 100, -1), T0.plusSeconds(4)));
        assertFalse(run.started());
        assertEquals(Duration.ZERO, run.elapsed(T0.plusSeconds(5)));

        assertEquals(
                ParkourRun.Step.STARTED,
                run.moved(new BlockPos(2, 101, 0), new BlockPos(2, 100, 0), T0.plusSeconds(10)));
        assertTrue(run.started());
        assertEquals(Duration.ofSeconds(3), run.elapsed(T0.plusSeconds(13)));
    }

    @Test
    void checkpointsCountInOrderAndIgnoreReentry() {
        ParkourRun run = startedRun();
        assertEquals(
                ParkourRun.Step.CHECKPOINT,
                run.moved(new BlockPos(10, 101, 0), new BlockPos(10, 100, 0), T0.plusSeconds(5)));
        assertEquals(1, run.reached());
        assertEquals(
                ParkourRun.Step.NOTHING,
                run.moved(new BlockPos(10, 101, 0), new BlockPos(10, 100, 0), T0.plusSeconds(6)));
        assertEquals(1, run.reached());

        assertEquals(
                ParkourRun.Step.CHECKPOINT,
                run.moved(new BlockPos(20, 102, 0), new BlockPos(20, 101, 0), T0.plusSeconds(12)));
        assertEquals(2, run.reached());
        assertEquals(
                ParkourRun.Step.NOTHING,
                run.moved(new BlockPos(10, 101, 0), new BlockPos(10, 100, 0), T0.plusSeconds(13)));
        assertEquals(2, run.reached());
    }

    @Test
    void skippingCheckpointReturnsSkippedWithoutProgress() {
        ParkourRun run = startedRun();
        assertEquals(
                ParkourRun.Step.SKIPPED,
                run.moved(new BlockPos(20, 102, 0), new BlockPos(20, 101, 0), T0.plusSeconds(5)));
        assertEquals(0, run.reached());
    }

    @Test
    void finishRequiresAllCheckpointsAndFreezesElapsedTime() {
        ParkourRun run = startedRun();
        assertEquals(
                ParkourRun.Step.FINISH_MISSING_CHECKPOINTS,
                run.moved(new BlockPos(30, 101, 0), FINISH, T0.plusSeconds(10)));
        assertFalse(run.finished());

        run.moved(new BlockPos(10, 101, 0), new BlockPos(10, 100, 0), T0.plusSeconds(12));
        assertEquals(
                ParkourRun.Step.FINISH_MISSING_CHECKPOINTS,
                run.moved(new BlockPos(30, 101, 0), FINISH, T0.plusSeconds(14)));
        assertFalse(run.finished());

        run.moved(new BlockPos(20, 102, 0), new BlockPos(20, 101, 0), T0.plusSeconds(16));
        assertEquals(ParkourRun.Step.FINISHED, run.moved(new BlockPos(30, 101, 0), FINISH, T0.plusSeconds(25)));
        assertTrue(run.finished());
        assertEquals(Duration.ofSeconds(25), run.elapsed(T0.plusSeconds(25)));
        assertEquals(Duration.ofSeconds(25), run.elapsed(T0.plusSeconds(99)));
        assertEquals(
                ParkourRun.Step.NOTHING,
                run.moved(new BlockPos(31, 101, 0), new BlockPos(31, 100, 0), T0.plusSeconds(30)));
    }

    @Test
    void steppingBackOnStartBeforeFirstCheckpointResetsClock() {
        ParkourRun run = startedRun();
        run.fall();
        assertEquals(1, run.falls());

        assertEquals(
                ParkourRun.Step.RESET, run.moved(new BlockPos(0, 101, 0), new BlockPos(0, 100, 0), T0.plusSeconds(5)));
        assertFalse(run.started());
        assertEquals(0, run.falls());
        assertEquals(Duration.ZERO, run.elapsed(T0.plusSeconds(10)));
    }

    @Test
    void midAirAboveCheckpointDoesNotCount() {
        ParkourRun run = startedRun();
        assertEquals(ParkourRun.Step.NOTHING, run.moved(new BlockPos(10, 101, 0), null, T0.plusSeconds(5)));
        assertEquals(0, run.reached());
    }

    @Test
    void checkpointPlatformIsThreeByThreeAtExactHeight() {
        ParkourRun run = startedRun();
        assertEquals(
                ParkourRun.Step.NOTHING,
                run.moved(new BlockPos(12, 101, 0), new BlockPos(12, 100, 0), T0.plusSeconds(2)));
        assertEquals(
                ParkourRun.Step.NOTHING,
                run.moved(new BlockPos(10, 102, 0), new BlockPos(10, 101, 0), T0.plusSeconds(3)));
        assertEquals(
                ParkourRun.Step.NOTHING,
                run.moved(new BlockPos(10, 100, 0), new BlockPos(10, 99, 0), T0.plusSeconds(4)));
        assertEquals(0, run.reached());

        assertEquals(
                ParkourRun.Step.CHECKPOINT,
                run.moved(new BlockPos(11, 101, -1), new BlockPos(11, 100, -1), T0.plusSeconds(5)));
        assertEquals(1, run.reached());
    }

    @Test
    void fallsUseLastReachedCheckpointAndRestartClearsState() {
        ParkourRun run = startedRun();
        assertFalse(run.fellAt(95.0));
        assertTrue(run.fellAt(94.9));
        assertEquals(START, run.fall());
        assertEquals(1, run.falls());

        run.moved(new BlockPos(10, 101, 0), new BlockPos(10, 100, 0), T0.plusSeconds(5));
        assertFalse(run.fellAt(96.0));
        assertTrue(run.fellAt(95.9));
        assertEquals(CP1, run.fall());
        assertEquals(2, run.falls());

        run.moved(new BlockPos(20, 102, 0), new BlockPos(20, 101, 0), T0.plusSeconds(10));
        assertFalse(run.fellAt(97.0));
        assertTrue(run.fellAt(96.9));
        assertEquals(CP2, run.fall());
        assertEquals(3, run.falls());

        run.restart();
        assertFalse(run.started());
        assertFalse(run.finished());
        assertEquals(0, run.reached());
        assertEquals(0, run.falls());
        assertEquals(Duration.ZERO, run.elapsed(T0.plusSeconds(20)));
    }

    @Test
    void constructorRejectsCourseWithoutFinish() {
        ParkourCourse incomplete =
                ParkourCourse.create("trasa1", "Trasa 1", 3, "parkour").withStart(START);
        assertThrows(IllegalArgumentException.class, () -> new ParkourRun(incomplete));
    }
}
