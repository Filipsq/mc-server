package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.DangerShape.Patch;

/** The floor marks are the only warning of an attack, so they have to match the ground that really hurts. */
class DangerShapeTest {
    private static final int[] MOVES = {0, 1, 2, 3, 4, 5, Hazard.SIGNATURE};

    @Test
    void theMarksMatchTheAttackAndLeaveSomewhereToGo() {
        Random random = new Random(4);
        for (int zone = 0; zone < 10; zone++)
            for (int move : MOVES)
                for (boolean rage : new boolean[] {false, true})
                    for (int round = 0; round < 4; round++) {
                        Hazard hazard = new Hazard(
                                zone,
                                random.nextDouble() * 18 - 9,
                                random.nextDouble() * 18 - 9,
                                rage,
                                move,
                                random.nextDouble() * 12 - 6,
                                random.nextDouble() * 12 - 6);
                        String name = "zone " + zone + " move " + move;
                        DangerShape shape = DangerShape.of(hazard, hazard.bossX(), hazard.bossZ(), 6);
                        assertTrue(shape.fields().size() + shape.rim().size() <= DangerShape.MAX_DISPLAYS, name);
                        int wrong = 0, safe = 0, all = 0;
                        for (double x = -13; x < 13; x += .37)
                            for (double z = -13; z < 13; z += .37) {
                                if (Math.hypot(x, z) > 12.5) continue;
                                int marks = marks(shape.fields(), x, z);
                                assertTrue(marks <= 1, name + " marks the same ground twice");
                                assertEquals(marks == 1, shape.covers(x, z), name);
                                if (marks == 1 != hazard.hits(x, z)) wrong++;
                                if (marks == 0) safe++;
                                all++;
                            }
                        // Only squares cut by the edge of the attack may differ from it.
                        assertTrue(wrong < all / 5, name + " is drawn wrong in " + wrong + " of " + all);
                        assertTrue(safe > all / 10, name + " leaves " + safe + " of " + all);
                    }
    }

    private static int marks(List<Patch> fields, double x, double z) {
        int marks = 0;
        for (Patch f : fields) if (Math.abs(x - f.x()) < f.width() / 2 && Math.abs(z - f.z()) < f.depth() / 2) marks++;
        return marks;
    }

    @Test
    void theWavesFillAwayFromTheBossAndEndJustBeforeTheBlow() {
        DangerShape shape = DangerShape.of(new Hazard(5, 0, 0, true, 1, 0, 0), 0, 0, 4);
        for (Patch a : shape.fields())
            for (Patch b : shape.fields())
                if (a.wave() + 1 < b.wave()) assertTrue(Math.hypot(a.x(), a.z()) < Math.hypot(b.x(), b.z()));
        for (int warn : new int[] {5, 6, 8, 10})
            for (int waves = 1; waves <= warn - 2; waves++) {
                assertEquals(0, DangerShape.filled(waves, warn, warn));
                assertEquals(waves, DangerShape.filled(waves, 2, warn));
                for (int left = warn; left > 1; left--)
                    assertTrue(DangerShape.filled(waves, left - 1, warn) >= DangerShape.filled(waves, left, warn));
            }
    }

    @Test
    void aBeltOfFireFillsFromEndToEnd() {
        DangerShape belt = DangerShape.belt(10, 3, 16, 3);
        assertEquals(1, marks(belt.fields(), 10, -15.9));
        assertEquals(1, marks(belt.fields(), 12.9, 15.9));
        assertEquals(0, marks(belt.fields(), 13.1, 0));
        assertFalse(belt.rim().isEmpty());
    }
}
