package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

class CatchRollTest {

    @Test
    void luckScalesWithDistanceAndClampsNegativeDistance() {
        assertEquals(1.0, CatchRoll.luck(Weapon.LUK_MYSLIWEGO, 0, 0), 1e-9);
        assertEquals(2.0, CatchRoll.luck(Weapon.LUK_MYSLIWEGO, 0, 60), 1e-9);
        assertEquals(1.0, CatchRoll.luck(Weapon.LUK_MYSLIWEGO, 0, -25), 1e-9);
    }

    @Test
    void chanceBoundsAndRollExtremes() {
        assertEquals(0.0, CatchRoll.chance(0, 10), 1e-9);
        assertEquals(1.0, CatchRoll.chance(10_000, 500), 1e-9);

        RandomGenerator random = new SplittableRandom(1);
        for (int i = 0; i < 1_000; i++) {
            Specimen plain = CatchRoll.roll(Species.KURCZAK, 0, random);
            assertEquals(Size.ZWYKLY, plain.size());
            assertEquals(Finish.ZWYKLY, plain.finish());

            Specimen maxed = CatchRoll.roll(Species.KURCZAK, 1_000_000, random);
            assertEquals(Size.KOLOSALNY, maxed.size());
            assertEquals(Finish.TECZOWY, maxed.finish());
        }
    }

    @Test
    void specimenIncomeSellValueDisplayNameAndRarity() {
        Specimen greatGoldenCow = new Specimen(Species.KROWA, Size.WIELKI, Finish.ZLOTY);
        assertEquals(60, greatGoldenCow.income());
        assertEquals(1_800, greatGoldenCow.sellValue());
        assertEquals("Wielka Złota Krowa", greatGoldenCow.displayName());
        assertEquals(Rarity.EPICKI, greatGoldenCow.rarity());
        assertFalse(greatGoldenCow.rarity().isAnnounced());

        assertEquals("Duży Lis", new Specimen(Species.LIS, Size.DUZY, Finish.ZWYKLY).displayName());
        assertEquals("Kurczak", new Specimen(Species.KURCZAK, Size.ZWYKLY, Finish.ZWYKLY).displayName());

        assertTrue(new Specimen(Species.KURCZAK, Size.OLBRZYMI, Finish.ZLOTY)
                .rarity()
                .isAnnounced());
        assertFalse(new Specimen(Species.LIS, Size.DUZY, Finish.ZLOTY).rarity().isAnnounced());
    }
}
