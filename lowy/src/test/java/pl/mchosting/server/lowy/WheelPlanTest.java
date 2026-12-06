package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class WheelPlanTest {

    @Test
    void pointerStopsOnTheWonReward() {
        CrateReward won = new CrateReward.Coins(100_000);
        Crate crate = new Crate(
                "drewniana",
                "Drewniana",
                "CHEST",
                10,
                0,
                List.of(new Crate.Entry(new CrateReward.Coins(1_000), 1), new Crate.Entry(won, 1)));
        WheelPlan plan = WheelPlan.plan(crate, won, 8, new Random(2));
        assertEquals(won, plan.fields().get(plan.fieldAfter(plan.steps())));
    }

    @Test
    void delaysGrow() {
        List<Integer> delays = WheelPlan.delays(20);
        for (int i = 1; i < delays.size(); i++) {
            assertTrue(delays.get(i) >= delays.get(i - 1));
        }
    }
}
