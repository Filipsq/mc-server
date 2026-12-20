package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WeaponChoiceTest {

    private static Hunter withThirdWeapon() {
        return Hunter.of(1_000_000, 0, 0, Weapon.KUSZA_TRAPERSKA, TargetTier.SLOMA, PenUpgrade.BASE_SLOTS);
    }

    @Test
    void anOlderWeaponIsFreeAndShootsWithItsOwnNumbers() {
        Hunter hunter = withThirdWeapon();
        double bestLuck = hunter.luck();
        var money = hunter.money();
        assertTrue(hunter.useWeapon(Weapon.LUK_MYSLIWEGO));
        assertEquals(Weapon.LUK_MYSLIWEGO, hunter.weapon());
        assertEquals(Weapon.KUSZA_TRAPERSKA, hunter.bestWeapon());
        assertTrue(hunter.luck() < bestLuck);
        assertEquals(Weapon.LUK_MYSLIWEGO.speed(), hunter.arrowSpeed());
        assertEquals(money, hunter.money());
        assertTrue(hunter.useWeapon(Weapon.KUSZA_TRAPERSKA));
        assertEquals(bestLuck, hunter.luck());
    }

    @Test
    void aWeaponNotBoughtYetCannotBeUsed() {
        Hunter hunter = withThirdWeapon();
        assertFalse(hunter.useWeapon(Weapon.LUK_ELFI));
        assertEquals(Weapon.KUSZA_TRAPERSKA, hunter.weapon());
    }

    @Test
    void buyingTheNextWeaponPutsItInTheHand() {
        Hunter hunter = withThirdWeapon();
        hunter.useWeapon(Weapon.LUK_CISOWY);
        assertEquals(Hunter.Purchase.BOUGHT, hunter.buyNextWeapon());
        assertEquals(Weapon.LUK_ELFI, hunter.weapon());
        assertEquals(Weapon.LUK_ELFI, hunter.bestWeapon());
    }

    @Test
    void theChoiceIsSavedAndOldSavesKeepTheBestWeapon() {
        Hunter hunter = withThirdWeapon();
        hunter.useWeapon(Weapon.LUK_CISOWY);
        Map<String, String> saved = new HashMap<>(HunterCodec.encode(hunter));
        assertEquals("KUSZA_TRAPERSKA", saved.get("weapon"));
        Hunter loaded = HunterCodec.decode(saved);
        assertEquals(Weapon.LUK_CISOWY, loaded.weapon());
        assertEquals(Weapon.KUSZA_TRAPERSKA, loaded.bestWeapon());

        saved.remove("weaponUsed");
        assertEquals(Weapon.KUSZA_TRAPERSKA, HunterCodec.decode(saved).weapon());
        // A choice above the best weapon (a save edited by hand) is ignored.
        saved.put("weaponUsed", "LUK_SMOKA");
        assertEquals(Weapon.KUSZA_TRAPERSKA, HunterCodec.decode(saved).weapon());
    }
}
