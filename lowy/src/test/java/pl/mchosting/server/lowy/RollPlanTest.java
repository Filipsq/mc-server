package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class RollPlanTest {

    private static final CrateReward SMALL = new CrateReward.Boost(Boosts.Kind.PIENIADZE, 150, 600);
    private static final CrateReward BIG = new CrateReward.AllBoost(300, 1800);
    private static final Crate CRATE = new Crate(
            "drewniana", "Drewniana", "CHEST", 10, 0, List.of(new Crate.Entry(SMALL, 99), new Crate.Entry(BIG, 1)));

    @Test
    void stripLandsOnTheWonReward() {
        for (int seed = 0; seed < 50; seed++) {
            RollPlan plan = RollPlan.plan(CRATE, BIG, new Random(seed));
            assertEquals(BIG, plan.cards().get(plan.stop()));
            assertEquals(plan.stop(), plan.middleCard(plan.ticks()));
            assertTrue(plan.done(plan.ticks()));
        }
    }

    @Test
    void stripStartsAtTheFirstCardAndSlowsDown() {
        RollPlan plan = RollPlan.plan(CRATE, SMALL, new Random(1));
        assertEquals(0, plan.position(0), 1e-9);
        double first = plan.position(10) - plan.position(0);
        double last = plan.position(plan.ticks()) - plan.position(plan.ticks() - 10);
        assertTrue(first > last * 10);
    }

    @Test
    void purseGrowsWithThePen() {
        CrateReward.Purse purse = new CrateReward.Purse(30);
        assertEquals(
                1_000 * 1_800L, purse.coins(java.math.BigInteger.valueOf(1_000)).longValueExact());
        assertEquals(
                CrateReward.Purse.MIN_PER_SECOND * 1_800,
                purse.coins(java.math.BigInteger.valueOf(0)).longValueExact());
    }

    @Test
    void readsBuffsWithTheirOwnTime() {
        assertEquals(
                new CrateReward.Boost(Boosts.Kind.SZCZESCIE, 200, 1800),
                CrateReward.parse("mnoznik-szczescia-x2-30min", 600).orElseThrow());
        assertEquals(
                new CrateReward.AllBoost(200, 900),
                CrateReward.parse("wszystko-x2-15min", 600).orElseThrow());
        assertEquals(
                new CrateReward.Purse(60), CrateReward.parse("worek-60min", 600).orElseThrow());
        assertEquals(
                new CrateReward.Boost(Boosts.Kind.ZASIEG, 150, 600),
                CrateReward.parse("mnoznik-zasiegu-x1.5", 600).orElseThrow());
        assertTrue(CrateReward.parse("mnoznik-zasiegu-x2-30", 600).isEmpty());
    }

    @Test
    void cratesMirrorTheRankingWingAndLeaveTunnelOpen() {
        List<CrateSpots.Spot> spots = CrateSpots.all();
        assertEquals(3, spots.size());
        assertEquals("diamentowa", spots.get(1).crate());
        assertEquals(CrateAnimation.SLAM, RollPlan.TICKS);
        for (int i = 0; i < 3; i++) {
            assertEquals(CrateSpots.ORDER.get(i), spots.get(i).crate());
            assertTrue(spots.get(i).ground().x() > Layout.PLATFORM_MIN_X);
            assertTrue(spots.get(i).ground().x() < Layout.FIELD_MIN_X);
        }
        assertEquals(
                2 * Layout.SPAWN.x(),
                spots.get(1).ground().x() + PlazaArc.MIDDLE.at(1, 0, 0, 0).x());
    }
}
