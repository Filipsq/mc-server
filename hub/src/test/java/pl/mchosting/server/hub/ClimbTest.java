package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.ParkourCourses;

class ClimbTest {

    private static final BlockMap MAP = HubPlan.create().map();
    private static final List<Climb.Step> STEPS = Climb.steps();

    private record Block(int x, int z) {}

    private static List<Block> platform(Climb.Step step) {
        List<Block> blocks = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (step.kind().covers(dx, dz)) {
                    blocks.add(new Block(step.x() + dx, step.z() + dz));
                }
            }
        }
        return blocks;
    }

    /** Blocks of air between the nearest edges of two platforms. */
    private static double gap(Climb.Step from, Climb.Step to) {
        double nearest = Double.MAX_VALUE;
        for (Block a : platform(from)) {
            for (Block b : platform(to)) {
                double x = Math.max(0, Math.abs(a.x() - b.x()) - 1);
                double z = Math.max(0, Math.abs(a.z() - b.z()) - 1);
                nearest = Math.min(nearest, Math.hypot(x, z));
            }
        }
        return nearest;
    }

    private static boolean soft(String block) {
        return block.equals(BlockMap.AIR) || block.equals("short_grass") || !Paint.solid(block) && flower(block);
    }

    private static boolean flower(String block) {
        return List.of("oxeye_daisy", "cornflower", "allium", "lily_of_the_valley", "wildflowers", "pink_petals")
                .contains(BlockMap.name(block));
    }

    @Test
    void everyJumpCanBeMade() {
        for (int i = 1; i < STEPS.size(); i++) {
            Climb.Step from = STEPS.get(i - 1);
            Climb.Step to = STEPS.get(i);
            if (from.kind() == Climb.Kind.LADDER) {
                continue;
            }
            int up = to.h() - from.h();
            assertTrue(up <= 1, "too high from " + from + " to " + to);
            assertTrue(gap(from, to) <= (up > 0 ? 2.3 : 3), "too far from " + from + " to " + to);
        }
    }

    @Test
    void everyPlatformIsThereWithRoomOverIt() {
        for (Climb.Step step : STEPS) {
            for (Block block : platform(step)) {
                assertTrue(!MAP.isAir(block.x(), step.h(), block.z()), "a hole in " + step);
                for (int h = 1; h <= Climb.HEADROOM; h++) {
                    String over = MAP.get(block.x(), step.h() + h, block.z());
                    // The checkpoint on top of the ladder is a trapdoor's width away from it.
                    assertTrue(soft(over), over + " over " + step);
                }
            }
        }
    }

    @Test
    void theLadderGoesAllTheWay() {
        for (int i = 1; i < STEPS.size(); i++) {
            Climb.Step foot = STEPS.get(i - 1);
            if (foot.kind() != Climb.Kind.LADDER) {
                continue;
            }
            int top = STEPS.get(i).h();
            int x = foot.x() + 2;
            for (int h = foot.h() + 1; h <= top; h++) {
                assertTrue(MAP.get(x, h, foot.z()).startsWith("ladder"), "no ladder at height " + h);
                assertTrue(MAP.isAir(x - 1, h, foot.z()), "no room beside the ladder at height " + h);
            }
            assertTrue(MAP.isAir(x, top + 1, foot.z()), "no way off the ladder");
        }
    }

    @Test
    void theCourseHasACheckpointAtEveryPlaceToRest() {
        ParkourCourses.Course course = Climb.course("world");
        assertEquals(5, course.checkpoints().size());
        assertTrue(course.id().matches("[a-z0-9_]{1,24}"));
        double before = course.start().y();
        for (ParkourCourses.Point point : course.checkpoints()) {
            assertTrue(point.y() > before, "the climb only goes up");
            assertTrue(point.fallY() < point.y());
            before = point.y();
        }
        // Who steps off the start onto the meadow is not running any more.
        assertTrue(course.start().fallY() > HubPlan.FLOOR_Y + 1);
        assertTrue(course.start().fallY() < course.start().y());
    }

    @Test
    void nobodyIsLowerThanTheFallHeightOnTheWayToTheNextCheckpoint() {
        ParkourCourses.Course course = Climb.course("world");
        List<ParkourCourses.Point> points = new ArrayList<>(List.of(course.start()));
        points.addAll(course.checkpoints());
        int reached = 0;
        for (Climb.Step step : STEPS) {
            if (step.kind() == Climb.Kind.CHECKPOINT) {
                reached++;
            }
            double feet = HubPlan.FLOOR_Y + step.h() + 1;
            assertTrue(feet > points.get(reached).fallY(), step + " counts as a fall");
        }
    }
}
