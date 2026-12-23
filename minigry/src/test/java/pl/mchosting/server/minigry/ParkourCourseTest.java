package pl.mchosting.server.minigry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.ParkourCourses;

class ParkourCourseTest {

    private static final Checkpoint START = new Checkpoint(new SpawnPoint(0.5, 101, 0.5, -90, 0), 95);
    private static final Checkpoint CP1 = new Checkpoint(new SpawnPoint(10.5, 101, 0.5, -90, 0), 96);
    private static final Checkpoint CP2 = new Checkpoint(new SpawnPoint(20.5, 102, 0.5, -90, 0), 97);
    private static final BlockPos FINISH = new BlockPos(30, 100, 0);

    @Test
    void newCourseHasTwoProblemsAndIsNotReadyUntilEnabled() {
        ParkourCourse course = ParkourCourse.create("trasa1", "Trasa 1", 3, "parkour");
        assertEquals(2, course.problems().size());
        assertFalse(course.isReady());

        course = course.withStart(START);
        assertEquals(1, course.problems().size());
        assertFalse(course.isReady());

        course = course.withFinish(FINISH);
        assertTrue(course.problems().isEmpty());
        assertFalse(course.isReady());

        course = course.withEnabled(true);
        assertTrue(course.isReady());
    }

    @Test
    void respawnAfterReturnsStartOrCheckpointAndRejectsOutOfRange() {
        ParkourCourse course = ParkourCourse.create("trasa1", "Trasa 1", 3, "parkour")
                .withStart(START)
                .withCheckpointAdded(CP1)
                .withCheckpointAdded(CP2)
                .withFinish(FINISH);

        assertEquals(START, course.respawnAfter(0));
        assertEquals(CP1, course.respawnAfter(1));
        assertEquals(CP2, course.respawnAfter(2));
        assertThrows(IllegalArgumentException.class, () -> course.respawnAfter(-1));
        assertThrows(IllegalArgumentException.class, () -> course.respawnAfter(3));
    }

    @Test
    void rejectsInvalidIdAndDifficulty() {
        assertThrows(IllegalArgumentException.class, () -> ParkourCourse.create("Trasa", "Trasa", 3, "parkour"));
        assertThrows(IllegalArgumentException.class, () -> ParkourCourse.create("trasa1", "Trasa", 0, "parkour"));
        assertThrows(IllegalArgumentException.class, () -> ParkourCourse.create("trasa1", "Trasa", 11, "parkour"));
    }

    @Test
    void difficultyGroupsMatchRanges() {
        for (int d = 1; d <= 3; d++) {
            assertEquals(ParkourCourse.Difficulty.LATWA, ParkourCourse.Difficulty.of(d));
        }
        for (int d = 4; d <= 5; d++) {
            assertEquals(ParkourCourse.Difficulty.SREDNIA, ParkourCourse.Difficulty.of(d));
        }
        for (int d = 6; d <= 8; d++) {
            assertEquals(ParkourCourse.Difficulty.TRUDNA, ParkourCourse.Difficulty.of(d));
        }
        for (int d = 9; d <= 10; d++) {
            assertEquals(ParkourCourse.Difficulty.BARDZO_TRUDNA, ParkourCourse.Difficulty.of(d));
        }
    }

    @Test
    void standingBlockRequiresFeetNearBlockTop() {
        assertEquals(new BlockPos(0, 100, 0), ParkourCourse.standingBlock(0.5, 101.0, 0.5));
        assertEquals(new BlockPos(0, 101, 0), ParkourCourse.standingBlock(0.5, 101.4, 0.5));
    }

    @Test
    void checkpointRejectsFallHeightAtOrAboveSpawn() {
        SpawnPoint spawn = new SpawnPoint(0.5, 101, 0.5, 0, 0);
        assertThrows(IllegalArgumentException.class, () -> new Checkpoint(spawn, 101));
    }

    @Test
    void aCourseInTheHubKeepsItsPlatforms() {
        ParkourCourses.Point start = new ParkourCourses.Point(12.5, 102, 8.5, 0, 101.5);
        ParkourCourses.Point rest = new ParkourCourses.Point(7.5, 115, 31.5, 90, 112);
        ParkourCourses.Point top = new ParkourCourses.Point(1.5, 159, 19.5, 180, 156);
        ParkourCourse course = ParkourCourse.of(
                new ParkourCourses.Course("drzewo", "Na szczyt drzewa", 4, "hub", start, List.of(rest), top));

        assertTrue(course.isReady());
        assertTrue(course.isStart(new BlockPos(13, 101, 9)));
        assertEquals(1, course.checkpointAt(new BlockPos(6, 114, 31)).orElseThrow());
        assertEquals(new BlockPos(1, 158, 19), course.finish());

        ParkourRun run = new ParkourRun(course);
        assertFalse(run.fellAt(102));
        // One step down onto the meadow.
        assertTrue(run.fellAt(101));
    }
}
