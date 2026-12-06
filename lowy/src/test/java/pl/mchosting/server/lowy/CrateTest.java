package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class CrateTest {

    private static Crate crate() {
        return new Crate(
                "drewniana",
                "Drewniana",
                "CHEST",
                10,
                0,
                List.of(
                        new Crate.Entry(new CrateReward.Coins(1_000), 50),
                        new Crate.Entry(new CrateReward.Coins(10_000), 30),
                        new Crate.Entry(new CrateReward.Coins(100_000), 20)));
    }

    @Test
    void chancesSumToOne() {
        Crate crate = crate();
        double sum = 0;
        for (Crate.Entry entry : crate.rewards()) {
            sum += crate.chance(entry);
        }
        assertEquals(1.0, sum, 1e-9);
    }

    @Test
    void rollMatchesWeights() {
        Crate crate = crate();
        Random random = new Random(1);
        int[] counts = new int[3];
        int rolls = 100_000;
        for (int i = 0; i < rolls; i++) {
            Crate.Entry drawn = crate.roll(random);
            counts[crate.rewards().indexOf(drawn)]++;
        }
        double[] expected = {0.50, 0.30, 0.20};
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], counts[i] / (double) rolls, 0.01);
        }
    }

    @Test
    void badWeightOrEmptyRewardsThrow() {
        assertThrows(IllegalArgumentException.class, () -> new Crate.Entry(new CrateReward.Coins(1), 0));
        assertThrows(IllegalArgumentException.class, () -> new Crate("pusta", "Pusta", "CHEST", 1, 0, List.of()));
        assertTrue(true);
    }
}
