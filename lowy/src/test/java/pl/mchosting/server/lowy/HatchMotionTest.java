package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class HatchMotionTest {
    @Test
    void halvesStayTogetherUntilRevealAndThenFlyApart() {
        for (int steps = 0; steps < Rarity.values().length; steps++) {
            int end = 24 + 7 * steps;
            float previous = 0;
            for (int age = 0; age <= end + HatchMotion.OPEN; age++) {
                var v = HatchMotion.frame(age, end);
                assertTrue(v.scale() >= 0 && Float.isFinite(v.spin()));
                if (age <= end) assertEquals(0f, v.separation());
                else assertTrue(v.separation() > previous);
                previous = v.separation();
            }
            assertEquals(0f, HatchMotion.frame(end + HatchMotion.OPEN, end).scale());
        }
    }
}
