package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RarityAndUpgradeTest {

    @Test
    void adjectivesForSeveralAnimals() {
        assertEquals("Wielkie", Text.plural(Size.WIELKI.adjective(true)));
        assertEquals("Olbrzymie", Text.plural(Size.OLBRZYMI.adjective(true)));
        assertEquals("Złote", Text.plural(Finish.ZLOTY.adjective(true)));
        assertEquals("Otchłanne", Text.plural(Finish.PUSTKOWY.adjective(true)));
    }

    @Test
    void rarityThresholdsAndAnnouncements() {
        assertEquals(Rarity.POSPOLITY, Rarity.of(1));
        assertEquals(Rarity.RZADKI, Rarity.of(10));
        assertEquals(Rarity.RZADKI, Rarity.of(99));
        assertEquals(Rarity.LEGENDARNY, Rarity.of(10_000));
        assertEquals(Rarity.KOSMICZNY, Rarity.of(100_000_000));

        for (Rarity rarity : Rarity.values()) {
            assertEquals(rarity.compareTo(Rarity.LEGENDARNY) >= 0, rarity.isAnnounced(), rarity.name());
        }
    }

    @Test
    void specimenOddsAndRarityCombineSizeAndFinish() {
        Specimen plain = new Specimen(Species.KURCZAK, Size.ZWYKLY, Finish.ZWYKLY);
        assertEquals(1, plain.odds());
        assertEquals(Rarity.POSPOLITY, plain.rarity());

        Specimen rare = new Specimen(Species.KROWA, Size.DUZY, Finish.SREBRNY);
        assertEquals(40, rare.odds());
        assertEquals(Rarity.RZADKI, rare.rarity());

        Specimen cosmic = new Specimen(Species.SHULKER, Size.KOLOSALNY, Finish.TECZOWY);
        assertEquals(2_000_000_000L, cosmic.odds());
        assertEquals(Rarity.KOSMICZNY, cosmic.rarity());
    }

    @Test
    void upgradePricesBoundsAndSpyglassSight() {
        assertEquals(BigInteger.valueOf(1_500), Upgrade.LUNETA.price(1));
        assertEquals(BigInteger.valueOf(150_000), Upgrade.LUNETA.price(2));
        assertEquals(BigInteger.valueOf(5_000), Upgrade.SZCZESCIE.price(1));
        assertEquals(BigInteger.valueOf(40_000), Upgrade.SZCZESCIE.price(2));
        assertEquals(BigInteger.valueOf(3_000), Upgrade.CIECIWA.price(1));
        assertEquals(BigInteger.valueOf(30_000), Upgrade.CIECIWA.price(2));

        for (Upgrade upgrade : Upgrade.values()) {
            assertThrows(IllegalArgumentException.class, () -> upgrade.price(0));
            assertThrows(IllegalArgumentException.class, () -> upgrade.price(upgrade.maxLevel() + 1));
        }

        assertEquals(70, Upgrade.sight(0, true));
        assertEquals(190, Upgrade.sight(2, true));
        assertEquals(70, Upgrade.sight(3, false));
    }

    @Test
    void hunterBuyUpgradeScalesLuckAndArrowSpeed() {
        Hunter hunter = Hunter.fresh();
        assertEquals(Hunter.Purchase.TOO_POOR, hunter.buyUpgrade(Upgrade.SZCZESCIE));
        assertEquals(0, hunter.level(Upgrade.SZCZESCIE));

        hunter.addMoney(Upgrade.SZCZESCIE.price(1));
        assertEquals(Hunter.Purchase.BOUGHT, hunter.buyUpgrade(Upgrade.SZCZESCIE));
        assertEquals(1, hunter.level(Upgrade.SZCZESCIE));
        assertEquals(0, hunter.money().longValueExact());
        assertEquals(1.2, hunter.luck(), 1e-9);

        hunter.addMoney(Upgrade.SZCZESCIE.price(2));
        assertEquals(Hunter.Purchase.BOUGHT, hunter.buyUpgrade(Upgrade.SZCZESCIE));
        assertEquals(1.4, hunter.luck(), 1e-9);

        hunter.addMoney(Upgrade.CIECIWA.price(1).add(Upgrade.CIECIWA.price(2)));
        assertEquals(Hunter.Purchase.BOUGHT, hunter.buyUpgrade(Upgrade.CIECIWA));
        assertEquals(1.1, hunter.arrowSpeed(), 1e-9);
        assertEquals(Hunter.Purchase.BOUGHT, hunter.buyUpgrade(Upgrade.CIECIWA));
        assertEquals(1.2, hunter.arrowSpeed(), 1e-9);

        Hunter maxed = Hunter.fresh();
        maxed.addMoney(1_000_000_000_000_000L);
        for (int i = 0; i < Upgrade.LUNETA.maxLevel(); i++) {
            assertEquals(Hunter.Purchase.BOUGHT, maxed.buyUpgrade(Upgrade.LUNETA));
        }
        assertEquals(Hunter.Purchase.MAXED, maxed.buyUpgrade(Upgrade.LUNETA));
    }

    @Test
    void codecSavesUpgradesAndFallsBackOnUnknownWeapon() {
        Hunter hunter = Hunter.fresh();
        hunter.addMoney(1_000_000);
        hunter.buyUpgrade(Upgrade.LUNETA);
        hunter.buyUpgrade(Upgrade.SZCZESCIE);
        hunter.buyUpgrade(Upgrade.CIECIWA);

        Map<String, String> encoded = HunterCodec.encode(hunter);
        Hunter decoded = HunterCodec.decode(encoded);
        assertEquals(encoded, HunterCodec.encode(decoded));
        assertEquals(1, decoded.level(Upgrade.LUNETA));
        assertEquals(1, decoded.level(Upgrade.SZCZESCIE));
        assertEquals(1, decoded.level(Upgrade.CIECIWA));

        Hunter legacy = HunterCodec.decode(Map.of("weapon", "STARY_NIEZNANY_LUK"));
        assertEquals(Weapon.LUK_MYSLIWEGO, legacy.weapon());
    }

    @Test
    void moneyNiceRoundsToTwoSignificantDigits() {
        assertEquals(1_200_000, Money.nice(1_234_567));
        assertEquals(130, Money.nice(128));
        assertEquals(99, Money.nice(99));
        assertEquals(Long.MAX_VALUE, Money.nice((double) Long.MAX_VALUE));
        assertFalse(Money.format(Money.nice(1_234_567)).isEmpty());
        assertTrue(Money.nice(1_234_567) % 100_000 == 0);
    }
}
