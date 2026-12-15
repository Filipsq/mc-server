package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class CrateOddsTest {

    private static final double EPSILON = 1e-9;

    private static Crate wooden(int keyDropOdds) {
        List<Crate.Entry> rewards = List.of(
                entry("pieniadze-100k", 3000),
                entry("pieniadze-500k", 1800),
                entry("pieniadze-1m", 1000),
                entry("pieniadze-10m", 200),
                entry("pieniadze-100m", 30),
                entry("mnoznik-pieniedzy-x1.1", 1500),
                entry("mnoznik-pieniedzy-x1.3", 700),
                entry("mnoznik-pieniedzy-x1.5", 300),
                entry("mnoznik-pieniedzy-x2", 80),
                entry("mnoznik-zasiegu-x1.1", 1500),
                entry("mnoznik-zasiegu-x1.3", 700),
                entry("mnoznik-zasiegu-x1.5", 300),
                entry("mnoznik-zasiegu-x2", 80));
        return new Crate("drewniana", "Drewniana skrzynia", "CHEST", 0, keyDropOdds, rewards);
    }

    private static Crate.Entry entry(String id, long weight) {
        CrateReward reward = CrateReward.parse(id, 600).orElseThrow();
        return new Crate.Entry(reward, weight);
    }

    private static Crate.Entry reward(Crate crate, String id) {
        return crate.rewards().stream()
                .filter(entry -> entry.reward().id().equals(id))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void totalWeightIsTheSumOfAllWeights() {
        assertEquals(11190, wooden(0).totalWeight());
    }

    @Test
    void chanceIsWeightOverTotalWeight() {
        Crate crate = wooden(0);
        assertEquals(30 / 11190.0, crate.chance(reward(crate, "pieniadze-100m")), EPSILON);
        assertEquals(3000 / 11190.0, crate.chance(reward(crate, "pieniadze-100k")), EPSILON);
        double sum = 0;
        for (Crate.Entry entry : crate.rewards()) {
            sum += crate.chance(entry);
        }
        assertEquals(1.0, sum, EPSILON);
    }

    @Test
    void rewardIdsAreParsed() {
        assertEquals(
                new CrateReward.Coins(10_000_000),
                CrateReward.parse("pieniadze-10m", 600).orElseThrow());
        assertEquals(
                new CrateReward.Boost(Boosts.Kind.PIENIADZE, 150, 600),
                CrateReward.parse("mnoznik-pieniedzy-x1.5", 600).orElseThrow());
    }

    @Test
    void receivingRewardsChangesTheHunter() {
        Hunter hunter = Hunter.fresh();
        hunter.receive(new CrateReward.Coins(1_000_000));
        assertEquals(1_000_000, hunter.money().longValueExact());
        hunter.receive(new CrateReward.Boost(Boosts.Kind.PIENIADZE, 200, 600));
        assertEquals(200, hunter.boosts().multiplier(Boosts.Kind.PIENIADZE));
    }

    @Test
    void freeKeysDropAboutOnceInTheOdds() {
        Crate crate = wooden(150);
        SplittableRandom random = new SplittableRandom(7);
        int keys = 0;
        for (int i = 0; i < 150_000; i++) {
            if (crate.dropsKey(random)) {
                keys++;
            }
        }
        assertTrue(keys >= 850 && keys <= 1150, "keys " + keys);
    }

    @Test
    void zeroOddsNeverDropsAKey() {
        Crate crate = wooden(0);
        SplittableRandom random = new SplittableRandom(7);
        for (int i = 0; i < 150_000; i++) {
            assertTrue(!crate.dropsKey(random));
        }
    }
}
