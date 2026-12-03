package pl.mchosting.server.minigry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DefaultCoursesTest {

    @Test
    void tenCoursesAreReadyAndDoNotShareBlocks() {
        List<DefaultCourses.Generated> generated = DefaultCourses.generate("parkour");
        assertEquals(10, generated.size());

        Set<String> ids = new HashSet<>();
        Set<BlockPos> blocks = new HashSet<>();
        for (int i = 0; i < generated.size(); i++) {
            DefaultCourses.Generated entry = generated.get(i);
            ParkourCourse course = entry.course();
            assertEquals(i + 1, course.difficulty());
            assertTrue(ParkourCourse.ID.matcher(course.id()).matches());
            assertTrue(ids.add(course.id()));
            assertTrue(course.problems().isEmpty());
            assertTrue(course.isReady());
            for (CourseGenerator.Piece piece : entry.blueprint().pieces()) {
                assertTrue(blocks.add(piece.pos()), course.id() + " shares " + piece.pos());
            }
        }
        assertEquals(DefaultCourses.ALL.size(), ids.size());
    }
}
