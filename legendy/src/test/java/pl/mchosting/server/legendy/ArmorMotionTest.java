package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.ArmorMotion.Mount;
import pl.mchosting.server.legendy.combat.ArmorSet;

final class ArmorMotionTest {
    private static final Map<ArmorSet, List<Mount>> MOUNTS = ArmorLook.load();

    private static Mount mount(ArmorSet set, String part) {
        return MOUNTS.get(set).stream()
                .filter(m -> m.part().equals(part))
                .findFirst()
                .orElseThrow();
    }

    /** Someone who has been walking {@code step} blocks a tick for two seconds. */
    private static ArmorMotion walking(double step) {
        ArmorMotion motion = new ArmorMotion(new Random(1));
        for (int i = 0; i < 40; i++) motion.tick(step, 0);
        return motion;
    }

    @Test
    void aBreastplateStaysWhereItWasMadeFor() {
        for (ArmorSet set : ArmorSet.values()) {
            Mount front = mount(set, "front");
            var step = walking(.28).next(front, 0, false);
            assertEquals(ArmorMotion.STILL, step.rest());
            assertEquals(front.y(), step.pose().y(), 1e-9);
            assertEquals(front.size(), step.pose().size(), 1e-9);
        }
    }

    @Test
    void clothFliesBehindARunner() {
        for (Mount cloth : List.of(mount(ArmorSet.VEYRA, "tails"), mount(ArmorSet.NOX, "cape"))) {
            var rest = walking(0).next(cloth, 0, false).pose();
            var run = walking(.28).next(cloth, 0, false).pose();
            assertTrue(run.z() > rest.z() + 2, cloth.part() + " goes back");
            assertTrue(run.y() > rest.y() + .5, cloth.part() + " goes up");
        }
    }

    @Test
    void crystalsKeepTheirDistanceAndFlareOutwards() {
        Mount ring = mount(ArmorSet.SKELD, "crystals");
        double off = Math.hypot(ring.x(), ring.z());
        ArmorMotion motion = walking(.1);
        for (int i = 0; i < 100; i++) {
            motion.tick(.1, 0);
            var pose = motion.next(ring, 0, false).pose();
            assertEquals(off, Math.hypot(pose.x(), pose.z()), 1e-6);
        }
        double calm = motion.next(ring, 0, false).pose().size();
        motion.flare();
        assertTrue(motion.next(ring, 0, false).pose().size() > calm * 1.3);
    }

    @Test
    void sporesRiseAndStartAgainOutOfSight() {
        Mount ring = mount(ArmorSet.ZARODNIK, "spores1");
        ArmorMotion motion = new ArmorMotion(new Random(1));
        double height = 0;
        int falls = 0;
        for (int i = 0, next = 0; i < 400; i++) {
            motion.tick(0, 0);
            if (i < next) continue;
            var step = motion.next(ring, 0, false);
            next = i + step.rest();
            if (step.pose().y() < height) {
                falls++;
                assertEquals(0, step.pose().ticks(), "a jump, not a way down");
                assertTrue(step.pose().size() < ring.size() * .05, "too small to be seen");
            }
            height = step.pose().y();
        }
        assertTrue(falls >= 3, falls + " rounds");
    }

    @Test
    void bladesOfNoxOpenLikeAFanOnBothSides() {
        Mount blade = mount(ArmorSet.NOX, "blade");
        assertEquals(6, blade.copies());
        ArmorMotion motion = walking(0);
        double calm = motion.next(blade, 5, false).pose().x()
                - motion.next(blade, 0, false).pose().x();
        motion.flare();
        double open = motion.next(blade, 5, false).pose().x()
                - motion.next(blade, 0, false).pose().x();
        assertTrue(calm > 5 && open > calm * 1.5, calm + " then " + open);
    }
}
