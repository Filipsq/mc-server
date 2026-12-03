package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class HunterTest {

    @Test
    void freshHunterDefaults() {
        Hunter hunter = Hunter.fresh();
        assertEquals(0, hunter.money());
        assertEquals(0, hunter.range());
        assertEquals(Weapon.LUK_MYSLIWEGO, hunter.weapon());
        assertEquals(TargetTier.SLOMA, hunter.target());
        assertEquals(8, hunter.slots());
        assertEquals(Zone.LAKA, hunter.farthestZone());
    }

    @Test
    void addCatchPlacesStoresThenSellsAndEarnsPenIncome() {
        Hunter hunter = Hunter.fresh();
        Specimen chicken = new Specimen(Species.KURCZAK, Size.ZWYKLY, Finish.ZWYKLY);
        Specimen cow = new Specimen(Species.KROWA, Size.ZWYKLY, Finish.ZWYKLY);

        for (int i = 0; i < 8; i++) {
            assertEquals(Hunter.CatchOutcome.PLACED, hunter.addCatch(chicken));
        }
        assertEquals(Hunter.CatchOutcome.STORED, hunter.addCatch(cow));
        assertEquals(8, hunter.incomePerSecond());

        hunter.earnSecond();
        assertEquals(8, hunter.money());

        for (int i = 9; i < Hunter.MAX_ANIMALS; i++) {
            assertEquals(Hunter.CatchOutcome.STORED, hunter.addCatch(chicken));
        }
        long moneyBeforeOverflow = hunter.money();
        assertEquals(Hunter.CatchOutcome.SOLD, hunter.addCatch(cow));
        assertEquals(moneyBeforeOverflow + cow.sellValue(), hunter.money());
    }

    @Test
    void trainRespectsCooldown() {
        Hunter hunter = Hunter.fresh();
        assertTrue(hunter.train(1_000));
        assertEquals(TargetTier.SLOMA.rangePerHit(), hunter.range());

        assertFalse(hunter.train(1_000 + Hunter.TRAIN_COOLDOWN_MILLIS - 1));
        assertEquals(TargetTier.SLOMA.rangePerHit(), hunter.range());

        assertTrue(hunter.train(1_000 + Hunter.TRAIN_COOLDOWN_MILLIS));
        assertEquals(2 * TargetTier.SLOMA.rangePerHit(), hunter.range());
    }

    @Test
    void purchasesCheckCoinsAndMaxOut() {
        Hunter hunter = Hunter.fresh();
        assertEquals(Hunter.Purchase.TOO_POOR, hunter.buyNextWeapon());
        assertEquals(0, hunter.money());

        hunter.addMoney(Weapon.LUK_CISOWY.price());
        assertEquals(Hunter.Purchase.BOUGHT, hunter.buyNextWeapon());
        assertEquals(Weapon.LUK_CISOWY, hunter.weapon());
        assertEquals(0, hunter.money());

        hunter.addMoney(Long.MAX_VALUE / 2);
        while (hunter.weapon().next().isPresent()) {
            assertEquals(Hunter.Purchase.BOUGHT, hunter.buyNextWeapon());
        }
        assertEquals(Hunter.Purchase.MAXED, hunter.buyNextWeapon());

        Hunter targets = Hunter.fresh();
        assertEquals(Hunter.Purchase.TOO_POOR, targets.buyNextTarget());
        targets.addMoney(Long.MAX_VALUE / 2);
        while (targets.target().next().isPresent()) {
            assertEquals(Hunter.Purchase.BOUGHT, targets.buyNextTarget());
        }
        assertEquals(Hunter.Purchase.MAXED, targets.buyNextTarget());

        Hunter pens = Hunter.fresh();
        assertEquals(Hunter.Purchase.TOO_POOR, pens.buySlots());
        pens.addMoney(Long.MAX_VALUE / 2);
        for (int expected : List.of(10, 12, 14, 16)) {
            assertEquals(Hunter.Purchase.BOUGHT, pens.buySlots());
            assertEquals(expected, pens.slots());
        }
        assertEquals(Hunter.Purchase.MAXED, pens.buySlots());
    }

    @Test
    void togglePlaceBestSellAndZoneUnlock() {
        Hunter hunter = Hunter.fresh();
        Specimen chicken = new Specimen(Species.KURCZAK, Size.ZWYKLY, Finish.ZWYKLY);
        Specimen cow = new Specimen(Species.KROWA, Size.ZWYKLY, Finish.ZWYKLY);

        for (int i = 0; i < 8; i++) {
            hunter.addCatch(chicken);
        }
        hunter.addCatch(cow);
        OwnedAnimal storedCow =
                hunter.animals().stream().filter(a -> !a.placed()).findFirst().orElseThrow();

        assertEquals(Hunter.Toggle.NO_SLOT, hunter.toggle(storedCow.id()));
        assertEquals(Hunter.Toggle.MISSING, hunter.toggle(9999));

        OwnedAnimal placedChicken = hunter.animals().stream()
                .filter(OwnedAnimal::placed)
                .findFirst()
                .orElseThrow();
        assertEquals(Hunter.Toggle.REMOVED, hunter.toggle(placedChicken.id()));
        assertEquals(Hunter.Toggle.PLACED, hunter.toggle(storedCow.id()));

        hunter.addCatch(cow);
        hunter.placeBest();
        assertEquals(
                2,
                hunter.placed().stream()
                        .filter(s -> s.species() == Species.KROWA)
                        .count());

        assertEquals(-1, hunter.sell(9999));
        long soldOne = hunter.sell(storedCow.id());
        assertEquals(cow.sellValue(), soldOne);

        long expectedUnplaced = hunter.animals().stream()
                .filter(a -> !a.placed())
                .mapToLong(a -> a.specimen().sellValue())
                .sum();
        long moneyBeforeUnplaced = hunter.money();
        assertEquals(expectedUnplaced, hunter.sellUnplaced());
        assertEquals(moneyBeforeUnplaced + expectedUnplaced, hunter.money());
        assertTrue(hunter.animals().stream().allMatch(OwnedAnimal::placed));

        hunter.addRange(Zone.SAWANNA.requiredRange());
        assertEquals(Zone.SAWANNA, hunter.farthestZone());
    }
}
