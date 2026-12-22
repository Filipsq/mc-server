package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PenIncomeTest {

    private static final double EPSILON = 1e-9;
    private static final Specimen COW = new Specimen(Species.KROWA, Size.WIELKI, Finish.ZLOTY);
    private static final Specimen PLAIN_PIG = new Specimen(Species.SWINIA, Size.ZWYKLY, Finish.ZWYKLY);

    @Test
    void oneAnimalEarnsEverySecond() {
        Hunter hunter = Hunter.fresh();
        hunter.addCatch(COW);
        assertEquals(60, hunter.incomePerSecond().longValueExact());
        for (int i = 0; i < 60; i++) {
            hunter.earnSecond();
        }
        assertEquals(3600, hunter.money().longValueExact());
    }

    @Test
    void donePageAddsCoinsPercent() {
        Hunter hunter = Hunter.fresh();
        for (Species species : Species.in(Zone.LAKA)) {
            hunter.addCatch(new Specimen(species, Size.ZWYKLY, Finish.ZWYKLY));
        }
        assertEquals(true, hunter.book().pageDone(Zone.LAKA));
        assertEquals(5, hunter.coinsPercent());
        assertEquals(13, hunter.incomePerSecond().longValueExact());
    }

    @Test
    void goldPageAddsLuckPercent() {
        Hunter hunter = Hunter.fresh();
        for (Species species : Species.in(Zone.LAKA)) {
            hunter.addCatch(new Specimen(species, Size.ZWYKLY, Finish.ZLOTY));
        }
        assertEquals(true, hunter.book().goldPageDone(Zone.LAKA));
        assertEquals(5, hunter.luckPercent());
        assertEquals(1.05, hunter.luck(), EPSILON);
    }

    @Test
    void helperInTeamAddsItsBonusAndLeavesThePen() {
        Hunter hunter = Hunter.fresh();
        hunter.addCatch(COW);
        hunter.addCatch(PLAIN_PIG);
        long pigId = hunter.animalsInOrder().get(1).id();

        assertEquals(Hunter.TeamChange.JOINED, hunter.toggleTeam(pigId));
        assertEquals(2, hunter.helperPercent(Helper.MONETY));
        assertEquals(2, hunter.coinsPercent());
        assertEquals(61, hunter.incomePerSecond().longValueExact());
    }

    @Test
    void teamFillsUpToItsSize() {
        Hunter hunter = Hunter.fresh();
        for (int i = 0; i < 4; i++) {
            hunter.addCatch(PLAIN_PIG);
        }
        List<Long> ids = hunter.animalsInOrder().stream().map(OwnedAnimal::id).toList();
        assertEquals(3, hunter.teamSize());
        assertEquals(Hunter.TeamChange.JOINED, hunter.toggleTeam(ids.get(0)));
        assertEquals(Hunter.TeamChange.JOINED, hunter.toggleTeam(ids.get(1)));
        assertEquals(Hunter.TeamChange.JOINED, hunter.toggleTeam(ids.get(2)));
        assertEquals(Hunter.TeamChange.FULL, hunter.toggleTeam(ids.get(3)));
    }

    @ParameterizedTest
    @CsvSource({
        "60, 0, 60",
        "60, 5, 63",
        "60, 100, 120",
        "2, 25, 2",
        "5, 25, 6",
        "9223372036854775807, 50, 9223372036854775807"
    })
    void withPercentRoundsDownAndStopsAtTheLargestLong(long amount, int percent, long expected) {
        assertEquals(expected, Hunter.withPercent(amount, percent));
    }

    @Test
    void rebirthsAddCoinsPercent() {
        Hunter hunter = Hunter.fresh();
        hunter.restoreRebirths(2);
        hunter.addCatch(COW);
        assertEquals(100, hunter.coinsPercent());
        assertEquals(120, hunter.incomePerSecond().longValueExact());
    }

    @Test
    void rebirthsAddRangePercent() {
        Hunter hunter = Hunter.fresh();
        hunter.restoreRebirths(1);
        assertEquals(2, hunter.rangePerHit());

        hunter.addMoney(400);
        assertEquals(Hunter.Purchase.BOUGHT, hunter.buyNextTarget());
        assertEquals(6, hunter.rangePerHit());
    }

    @Test
    void moneyBoostAppliesWhileItLasts() {
        Hunter hunter = Hunter.fresh();
        hunter.addCatch(COW);
        hunter.boosts().add(Boosts.Kind.PIENIADZE, 150, 10);
        for (int i = 0; i < 15; i++) {
            hunter.earnSecond();
        }
        assertEquals(1200, hunter.money().longValueExact());
    }

    @Test
    void weakerBoostWaitsAndNothingIsLost() {
        Hunter hunter = Hunter.fresh();
        hunter.addCatch(COW);
        hunter.boosts().add(Boosts.Kind.PIENIADZE, 150, 10);
        hunter.boosts().add(Boosts.Kind.PIENIADZE, 200, 5);
        for (int i = 0; i < 20; i++) {
            hunter.earnSecond();
        }
        assertEquals(1800, hunter.money().longValueExact());
    }

    @Test
    void rebirthsAndBoostMultiply() {
        Hunter hunter = Hunter.fresh();
        hunter.restoreRebirths(2);
        hunter.addCatch(COW);
        hunter.boosts().add(Boosts.Kind.PIENIADZE, 200, 60);
        assertEquals(240, hunter.incomePerSecond().longValueExact());
    }

    @Test
    void rangeBoostAppliesToTraining() {
        Hunter hunter = Hunter.fresh();
        hunter.boosts().add(Boosts.Kind.ZASIEG, 200, 60);
        assertEquals(4, hunter.rangePerHit());
        assertEquals(4, hunter.train(0, 1));
        assertEquals(4, hunter.range());
        assertEquals(0, hunter.train(599, 1));
        assertEquals(4, hunter.train(600, 1));
        assertEquals(8, hunter.range());
        // The golden field counts three times.
        assertEquals(12, hunter.train(1600, TrainingDrill.GOLD_FACTOR));
        assertEquals(20, hunter.range());
    }

    @Test
    void fullStorageKeepsTheBetterAnimal() {
        Hunter hunter = Hunter.fresh();
        for (int i = 0; i < Hunter.MAX_ANIMALS; i++) {
            hunter.addCatch(PLAIN_PIG);
        }
        // Not better than what the hunter has: the new one is sold.
        assertTrue(hunter.givesWayTo(PLAIN_PIG).isEmpty());
        assertEquals(Hunter.CatchOutcome.SOLD, hunter.addCatch(PLAIN_PIG));
        long before = hunter.money().longValueExact();
        // Better: the weakest animal from the storage is sold, never one from the pen.
        assertFalse(hunter.givesWayTo(COW).orElseThrow().placed());
        assertEquals(Hunter.CatchOutcome.STORED, hunter.addCatch(COW));
        assertEquals(Hunter.MAX_ANIMALS, hunter.animals().size());
        assertEquals(COW, hunter.animals().getFirst().specimen());
        assertEquals(
                before + PLAIN_PIG.sellValue().longValueExact(), hunter.money().longValueExact());
    }

    @Test
    void fullPenGivesWayWhenTheStorageIsEmpty() {
        Hunter hunter = Hunter.fresh();
        for (int i = 0; i < Hunter.MAX_ANIMALS; i++) {
            hunter.addCatch(COW);
        }
        assertTrue(hunter.givesWayTo(PLAIN_PIG).isEmpty());
        assertTrue(hunter.givesWayTo(COW).isEmpty());
    }

    @Test
    void sellingGivesTheAnimalsValue() {
        Hunter hunter = Hunter.fresh();
        hunter.addCatch(COW);
        long id = hunter.animalsInOrder().getFirst().id();
        assertEquals(1800, hunter.sell(id).longValueExact());
        assertEquals(-1, hunter.sell(999).longValueExact());
    }
}
