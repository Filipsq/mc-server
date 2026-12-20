package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CharmTest {

    @Test
    void everyEnchantmentDoesSomething() {
        for (Charm charm : Charm.values()) {
            assertTrue(charm.effect() == Charm.Effect.MINECRAFT || charm.percentPerLevel() > 0, charm.name());
        }
    }

    @Test
    void percentAddsUpTheLevels() {
        // Łuk smoka: Moc V (+20% luck), Płomień I (+10% speed), Odrzut II and Naprawa I (+25% range).
        assertEquals(20, Charm.percent(Weapon.LUK_SMOKA, Charm.Effect.LUCK));
        assertEquals(10, Charm.percent(Weapon.LUK_SMOKA, Charm.Effect.SPEED));
        assertEquals(25, Charm.percent(Weapon.LUK_SMOKA, Charm.Effect.RANGE));
        assertEquals(0, Charm.percent(Weapon.LUK_MYSLIWEGO, Charm.Effect.LUCK));
    }

    @Test
    void luckEnchantmentsRaiseTheLuckOfAShot() {
        assertEquals(1.0, CatchRoll.luck(Weapon.LUK_MYSLIWEGO, 0), 1e-9);
        assertEquals(1.4 * 1.04, CatchRoll.luck(Weapon.LUK_CISOWY, 0), 1e-9);
        assertEquals(7000 * 1.3, CatchRoll.luck(Weapon.TROJZAB_SZTORMU, 0), 1e-6);
    }

    @Test
    void describesTheEffect() {
        assertEquals("+20% szczęścia", Charm.MOC.describe(5));
        assertEquals("3 strzały naraz", Charm.WIELOSTRZAL.describe(1));
    }
}
