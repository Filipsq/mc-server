package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ShopPricesTest {

    @ParameterizedTest
    @CsvSource({
        "LUK_MYSLIWEGO, 0",
        "LUK_CISOWY, 1000",
        "KUSZA_TRAPERSKA, 10000",
        "LUK_ELFI, 100000",
        "KUSZA_STRAZNIKA, 1000000",
        "LUK_PLOMIENI, 10000000",
        "KUSZA_BURZY, 100000000",
        "LUK_MROZU, 1000000000",
        "LUK_DUSZ, 10000000000",
        "KUSZA_ENDU, 100000000000",
        "LUK_SMOKA, 1000000000000",
        "LUK_GWIAZD, 10000000000000",
        "PISTOLET, 100000000000000",
        "REWOLWER, 1000000000000000",
        "KARABIN, 10000000000000000",
        "SNAJPERKA, 100000000000000000",
        "STRZELBA_BURZY, 200000000000000000",
        "LUK_FENIKSA, 400000000000000000",
        "KUSZA_OTCHLANI, 800000000000000000",
        "DZIALO_GWIEZDNE, 1600000000000000000",
        "TROJZAB_GLEBIN, 3200000000000000000",
        "TROJZAB_SZTORMU, 6400000000000000000"
    })
    void weaponPrices(Weapon weapon, long price) {
        assertEquals(BigInteger.valueOf(price), weapon.price());
    }

    @Test
    void eachWeaponIsLuckierAndNoSlowerThanTheOneBefore() {
        Weapon[] weapons = Weapon.values();
        for (int i = 1; i < weapons.length; i++) {
            assertTrue(weapons[i].luck() > weapons[i - 1].luck(), weapons[i].name());
            assertTrue(weapons[i].speed() >= weapons[i - 1].speed(), weapons[i].name());
        }
    }

    @ParameterizedTest
    @CsvSource({
        "SLOMA, 0",
        "DREWNO, 400",
        "KAMIEN, 2500",
        "MIEDZ, 15000",
        "ZELAZO, 95000",
        "ZLOTO, 590000",
        "LAPIS, 3700000",
        "SZMARAGD, 23000000",
        "DIAMENT, 140000000",
        "AMETYST, 870000000",
        "NETHERYT, 5400000000",
        "OBSYDIAN, 34000000000",
        "PURPUR, 210000000000",
        "GWIEZDNA, 1300000000000",
        "KRYSZTAL, 8000000000000",
        "ZORZA, 50000000000000",
        "PUSTKA, 310000000000000",
        "KOSMICZNA, 1900000000000000"
    })
    void targetPrices(TargetTier target, long price) {
        assertEquals(BigInteger.valueOf(price), target.price());
    }

    @ParameterizedTest
    @CsvSource({"SLOMA, 2", "DREWNO, 5", "KAMIEN, 13", "KOSMICZNA, 21000000"})
    void targetRangePerHit(TargetTier target, long range) {
        assertEquals(range, target.rangePerHit());
    }

    @Test
    void eachTargetGivesMoreRangeThanTheOneBefore() {
        TargetTier[] targets = TargetTier.values();
        for (int i = 1; i < targets.length; i++) {
            assertTrue(targets[i].rangePerHit() > targets[i - 1].rangePerHit(), targets[i].name());
        }
    }

    @ParameterizedTest
    @CsvSource({"1, 1500", "2, 150000", "3, 15000000", "4, 1500000000", "5, 150000000000"})
    void spyglassUpgradePrices(int level, long price) {
        assertEquals(BigInteger.valueOf(price), Upgrade.LUNETA.price(level));
    }

    @ParameterizedTest
    @CsvSource({
        "1, 5000",
        "2, 40000",
        "3, 320000",
        "4, 2560000",
        "5, 20480000",
        "6, 163840000",
        "7, 1310720000",
        "8, 10485760000",
        "9, 83886080000",
        "10, 671088640000"
    })
    void luckUpgradePrices(int level, long price) {
        assertEquals(BigInteger.valueOf(price), Upgrade.SZCZESCIE.price(level));
    }

    @ParameterizedTest
    @CsvSource({"1, 3000", "2, 30000", "3, 300000", "4, 3000000", "5, 30000000", "6, 300000000"})
    void stringUpgradePrices(int level, long price) {
        assertEquals(BigInteger.valueOf(price), Upgrade.CIECIWA.price(level));
    }

    @Test
    void upgradePriceOutsideItsLevelsIsRejected() {
        for (Upgrade upgrade : Upgrade.values()) {
            assertThrows(IllegalArgumentException.class, () -> upgrade.price(0));
            assertThrows(IllegalArgumentException.class, () -> upgrade.price(upgrade.maxLevel() + 1));
        }
    }

    @Test
    void penUpgradesInOrder() {
        assertEquals(10, PenUpgrade.ALL.getFirst().slots());
        assertEquals(BigInteger.valueOf(100000), PenUpgrade.ALL.getFirst().price());
        assertEquals(42, PenUpgrade.maxSlots());
        assertEquals(10, PenUpgrade.after(8).orElseThrow().slots());
        assertTrue(PenUpgrade.after(42).isEmpty());
        assertFalse(PenUpgrade.upperFloor(24));
        assertTrue(PenUpgrade.upperFloor(30));
        assertEquals("30 (Poziom 2)", PenUpgrade.describe(30));
    }

    @ParameterizedTest
    @CsvSource({
        "10, 100000",
        "12, 50000000",
        "14, 20000000000",
        "16, 5000000000000",
        "20, 2000000000000000",
        "24, 50000000000000000",
        "30, 500000000000000000",
        "36, 3000000000000000000",
        "42, 9000000000000000000"
    })
    void penUpgradePrices(int slots, long price) {
        PenUpgrade upgrade = PenUpgrade.ALL.stream()
                .filter(candidate -> candidate.slots() == slots)
                .findFirst()
                .orElseThrow();
        assertEquals(BigInteger.valueOf(price), upgrade.price());
    }

    @Test
    void buyingInTheShopTakesCoins() {
        Hunter hunter = Hunter.fresh();
        hunter.addMoney(1000);
        assertEquals(Hunter.Purchase.BOUGHT, hunter.buyNextWeapon());
        assertEquals(Weapon.LUK_CISOWY, hunter.weapon());
        assertEquals(0, hunter.money().longValueExact());
        assertEquals(Hunter.Purchase.TOO_POOR, hunter.buyNextWeapon());
        assertEquals(0, hunter.money().longValueExact());

        hunter.addMoney(400);
        assertEquals(Hunter.Purchase.BOUGHT, hunter.buyNextTarget());
        assertEquals(TargetTier.DREWNO, hunter.target());

        hunter.addMoney(100000);
        assertEquals(Hunter.Purchase.BOUGHT, hunter.buySlots());
        assertEquals(10, hunter.slots());

        hunter.addMoney(1500);
        assertEquals(Hunter.Purchase.BOUGHT, hunter.buyUpgrade(Upgrade.LUNETA));
        assertEquals(1, hunter.level(Upgrade.LUNETA));
    }

    @ParameterizedTest
    @CsvSource({"0, 500", "10, 500", "16, 500", "17, 510", "100, 3000"})
    void jumpPriceIsThirtySecondsOfIncomeButAtLeastFiveHundred(long income, long price) {
        assertEquals(
                price, Travel.jumpPrice(java.math.BigInteger.valueOf(income)).longValueExact());
    }

    @Test
    void jumpNeedsEnoughCoins() {
        Hunter hunter = Hunter.fresh();
        hunter.addMoney(499);
        assertEquals(Hunter.Purchase.TOO_POOR, hunter.buyJump(500));
        hunter.addMoney(1);
        assertEquals(Hunter.Purchase.BOUGHT, hunter.buyJump(500));
        assertEquals(0, hunter.money().longValueExact());
    }
}
