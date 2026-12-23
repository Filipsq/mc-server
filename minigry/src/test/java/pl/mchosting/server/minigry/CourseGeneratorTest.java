package pl.mchosting.server.minigry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;

class CourseGeneratorTest {

    private static final long[] SEEDS = {1, 42, 1001};
    private static final BlockPos ORIGIN = new BlockPos(10, 80, 20);

    @Test
    void everyJumpFitsTheVanillaLimits() {
        for (int difficulty = 1; difficulty <= 10; difficulty++) {
            for (long seed : SEEDS) {
                CourseGenerator.Blueprint blueprint = CourseGenerator.generate(difficulty, ORIGIN, seed);
                List<BlockPos> steps = jumpSteps(blueprint);
                for (int i = 1; i < steps.size(); i++) {
                    BlockPos from = steps.get(i - 1);
                    BlockPos to = steps.get(i);
                    int gap = to.x() - from.x() - 1;
                    int up = to.y() - from.y();
                    int side = Math.abs(to.z() - from.z());
                    assertTrue(gap >= 1 && gap <= CourseGenerator.MAX_GAP, steps.get(i) + " after " + from);
                    assertTrue(up >= -1 && up <= 1);
                    assertTrue(side <= 1);
                    assertTrue(gap <= CourseGenerator.Jump.maxGap(up, side));
                }
            }
        }
    }

    @Test
    void sameSeedBuildsTheSameCourse() {
        for (int difficulty = 1; difficulty <= 10; difficulty++) {
            for (long seed : SEEDS) {
                CourseGenerator.Blueprint first = CourseGenerator.generate(difficulty, ORIGIN, seed);
                CourseGenerator.Blueprint second = CourseGenerator.generate(difficulty, ORIGIN, seed);
                assertEquals(first, second);
            }
        }
    }

    @Test
    void checkpointsMatchTheJumpTableAndTheCourseEndsOnAFinishPlatform() {
        for (int difficulty = 1; difficulty <= 10; difficulty++) {
            CourseGenerator.Blueprint blueprint = CourseGenerator.generate(difficulty, ORIGIN, 42);
            int expected = (CourseGenerator.jumpCount(difficulty) - 1) / CourseGenerator.jumpsPerCheckpoint(difficulty);
            assertEquals(expected, blueprint.checkpoints().size());
            long finishBlocks = blueprint.pieces().stream()
                    .filter(piece -> piece.kind() == CourseGenerator.Kind.FINISH)
                    .count();
            assertEquals(9, finishBlocks);
        }
    }

    @Test
    void fallLineSitsBelowEveryBlockOfItsSection() {
        for (int difficulty = 1; difficulty <= 10; difficulty++) {
            CourseGenerator.Blueprint blueprint = CourseGenerator.generate(difficulty, ORIGIN, 1001);
            List<Checkpoint> points = new ArrayList<>();
            points.add(blueprint.start());
            points.addAll(blueprint.checkpoints());
            for (int i = 0; i < points.size(); i++) {
                int fromX = blockX(points.get(i)) - 1;
                int toX = i + 1 < points.size()
                        ? blockX(points.get(i + 1)) - 1
                        : blueprint.finish().x() + 2;
                double fallY = points.get(i).fallY();
                for (CourseGenerator.Piece piece : blueprint.pieces()) {
                    int x = piece.pos().x();
                    if (x >= fromX && x < toX) {
                        assertTrue(fallY < piece.pos().y());
                    }
                }
            }
        }
    }

    @Test
    void blocksStayInsideTheCourseBounds() {
        for (int difficulty = 1; difficulty <= 10; difficulty++) {
            for (long seed : SEEDS) {
                CourseGenerator.Blueprint blueprint = CourseGenerator.generate(difficulty, ORIGIN, seed);
                for (CourseGenerator.Piece piece : blueprint.pieces()) {
                    assertTrue(Math.abs(piece.pos().z() - ORIGIN.z()) <= CourseGenerator.MAX_DRIFT + 1);
                    assertTrue(piece.pos().y() >= ORIGIN.y() + CourseGenerator.MIN_RISE);
                    assertTrue(piece.pos().y() <= ORIGIN.y() + CourseGenerator.MAX_RISE);
                }
            }
        }
    }

    @Test
    void impossibleJumpsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CourseGenerator.Jump(5, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new CourseGenerator.Jump(4, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new CourseGenerator.Jump(4, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new CourseGenerator.Jump(0, 0, 0));
    }

    @Test
    void jumpTableCoversDifficultiesOneToTen() {
        assertEquals(13, CourseGenerator.jumpCount(1));
        assertEquals(40, CourseGenerator.jumpCount(10));
        assertThrows(IllegalArgumentException.class, () -> CourseGenerator.jumpsFor(0));
        assertThrows(IllegalArgumentException.class, () -> CourseGenerator.jumpsFor(11));
    }

    private static int blockX(Checkpoint point) {
        return (int) point.spawn().x();
    }

    /** Standing blocks a jump leaves or lands on, in course order. Platforms contribute their edges. */
    private static List<BlockPos> jumpSteps(CourseGenerator.Blueprint blueprint) {
        List<CourseGenerator.Piece> pieces = blueprint.pieces();
        List<BlockPos> steps = new ArrayList<>();
        steps.add(edge(platform(pieces, CourseGenerator.Kind.START).get(0), true));
        for (List<CourseGenerator.Piece> checkpoint : platform(pieces, CourseGenerator.Kind.CHECKPOINT)) {
            steps.add(edge(checkpoint, false));
            steps.add(edge(checkpoint, true));
        }
        steps.add(edge(platform(pieces, CourseGenerator.Kind.FINISH).get(0), false));
        for (CourseGenerator.Piece piece : pieces) {
            if (piece.kind() == CourseGenerator.Kind.JUMP) {
                steps.add(piece.pos());
            }
        }
        steps.sort(Comparator.comparingInt(BlockPos::x));
        return steps;
    }

    private static List<List<CourseGenerator.Piece>> platform(
            List<CourseGenerator.Piece> pieces, CourseGenerator.Kind kind) {
        List<CourseGenerator.Piece> matching = pieces.stream()
                .filter(piece -> piece.kind() == kind)
                .sorted(Comparator.comparingInt(piece -> piece.pos().x()))
                .toList();
        List<List<CourseGenerator.Piece>> groups = new ArrayList<>();
        List<CourseGenerator.Piece> current = new ArrayList<>();
        for (CourseGenerator.Piece piece : matching) {
            if (!current.isEmpty() && piece.pos().x() - current.get(0).pos().x() > 2) {
                groups.add(current);
                current = new ArrayList<>();
            }
            current.add(piece);
        }
        if (!current.isEmpty()) {
            groups.add(current);
        }
        return groups;
    }

    private static BlockPos edge(List<CourseGenerator.Piece> platform, boolean leaving) {
        List<Integer> zs =
                platform.stream().map(piece -> piece.pos().z()).sorted().toList();
        int z = zs.get(zs.size() / 2);
        int y = platform.get(0).pos().y();
        int x = leaving
                ? platform.stream().mapToInt(piece -> piece.pos().x()).max().orElseThrow()
                : platform.stream().mapToInt(piece -> piece.pos().x()).min().orElseThrow();
        return new BlockPos(x, y, z);
    }
}
