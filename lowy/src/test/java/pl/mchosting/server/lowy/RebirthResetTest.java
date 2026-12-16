package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RebirthResetTest {

    private static final Specimen COW = new Specimen(Species.KROWA, Size.WIELKI, Finish.ZLOTY);

    @Test
    void rebirthTakesEveryAnimalAndThePenSizeButKeepsTheBook() {
        Hunter hunter = Hunter.of(
                5_000,
                Rebirth.FIRST_ZONE.requiredRange(),
                3,
                Weapon.LUK_MYSLIWEGO,
                TargetTier.SLOMA,
                PenUpgrade.maxSlots());
        hunter.addCatch(COW);
        hunter.addCatch(new Specimen(Species.SWINIA, Size.ZWYKLY, Finish.ZWYKLY));
        hunter.toggleTeam(hunter.animalsInOrder().get(1).id());

        assertTrue(hunter.rebirth());

        assertEquals(0, hunter.animals().size());
        assertEquals(0, hunter.team().size());
        assertEquals(PenUpgrade.BASE_SLOTS, hunter.slots());
        assertEquals(0, hunter.money().longValueExact());
        assertEquals(0, hunter.range());
        assertEquals(1, hunter.rebirths());
        assertEquals(1, hunter.rebirthPoints());
        assertTrue(hunter.book().caughtIn(COW.species().zone()) > 0);
    }
}
