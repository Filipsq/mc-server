package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LuckAndRarityTest {

    private static final double EPSILON = 1e-9;

    @ParameterizedTest
    @CsvSource({
        "1, POSPOLITY",
        "9, POSPOLITY",
        "10, RZADKI",
        "100, SUPER_RZADKI",
        "499, SUPER_RZADKI",
        "500, UNIKATOWY",
        "999, UNIKATOWY",
        "50000, RELIKTOWY",
        "10000000, ASTRALNY",
        "5000000000000, PIERWOTNY",
        "1000, EPICKI",
        "10000, LEGENDARNY",
        "100000, MITYCZNY",
        "1000000, BOSKI",
        "100000000, KOSMICZNY",
        "10000000000, WIECZNY"
    })
    void rarityComesFromOdds(long odds, Rarity rarity) {
        assertEquals(rarity, Rarity.of(odds));
    }

    @Test
    void specimenRarityUsesSizeAndFinishOdds() {
        assertEquals(Rarity.RZADKI, new Specimen(Species.LIS, Size.DUZY, Finish.SREBRNY).rarity());
        assertEquals(Rarity.BOSKI, new Specimen(Species.KURCZAK, Size.OLBRZYMI, Finish.DIAMENTOWY).rarity());
    }

    @Test
    void onlyLegendaryAndRarerAreAnnounced() {
        assertFalse(Rarity.EPICKI.isAnnounced());
        assertTrue(Rarity.LEGENDARNY.isAnnounced());
        assertTrue(Rarity.WIECZNY.isAnnounced());
    }

    @ParameterizedTest
    @CsvSource({
        "POSPOLITY, 2",
        "RZADKI, 4",
        "SUPER_RZADKI, 7",
        "EPICKI, 12",
        "LEGENDARNY, 20",
        "MITYCZNY, 30",
        "BOSKI, 45",
        "KOSMICZNY, 65",
        "WIECZNY, 100"
    })
    void helperBonusGrowsWithRarity(Rarity rarity, int percent) {
        assertEquals(percent, Helper.percent(rarity));
    }

    @ParameterizedTest
    @CsvSource({"KURCZAK, SZCZESCIE", "SWINIA, MONETY", "OWCA, ZASIEG", "KROWA, SZCZESCIE"})
    void helperRoleCyclesBySpecies(Species species, Helper helper) {
        assertEquals(helper, Helper.of(species));
    }

    @Test
    void luckComesFromWeaponUpgradeAndDistance() {
        assertEquals(1.0, CatchRoll.luck(Weapon.LUK_MYSLIWEGO, 0), EPSILON);
        assertEquals(2.0, CatchRoll.luck(Weapon.LUK_MYSLIWEGO, 0, 180), EPSILON);
        assertEquals(1.0, CatchRoll.luck(Weapon.LUK_MYSLIWEGO, 0, -50), EPSILON);
        // Łuk elfi: ×3, Moc II (+8%), upgrade level 5 (×2).
        assertEquals(6.48, CatchRoll.luck(Weapon.LUK_ELFI, 5), EPSILON);
        assertEquals(19.44, CatchRoll.luck(Weapon.LUK_ELFI, 5, 360), EPSILON);
    }

    @ParameterizedTest
    @CsvSource({"0.25, 0.25", "1.0, 1.0", "4.0, 2.0", "100.0, 10.0", "-3.0, 0.0"})
    void effectiveLuckGrowsWithSquareRootAboveOne(double luck, double effective) {
        assertEquals(effective, CatchRoll.effective(luck), EPSILON);
    }

    @ParameterizedTest
    @CsvSource({"4.0, 8, 0.25", "1.0, 1000, 0.001", "10000.0, 50, 1.0", "0.0, 5, 0.0"})
    void chanceIsEffectiveLuckOverOddsCappedAtOne(double luck, long odds, double chance) {
        assertEquals(chance, CatchRoll.chance(luck, odds), EPSILON);
    }

    @Test
    void finishRollMatchesCombinedCoatOdds() {
        SplittableRandom random = new SplittableRandom(42);
        int rolls = 100_000;
        int notPlain = 0;
        for (int i = 0; i < rolls; i++) {
            if (CatchRoll.rollFinish(1.0, random) != Finish.ZWYKLY) {
                notPlain++;
            }
        }
        double share = (double) notPlain / rolls;
        double plain = 1;
        for (Finish coat : Finish.values()) {
            if (coat != Finish.ZWYKLY) plain *= 1 - 1.0 / coat.odds();
        }
        assertEquals(1 - plain, share, 0.005);
        assertTrue(share > 0.18 && share < 0.20);
    }

    @Test
    void sizeRollIsRareAboutTwentyFourTimesInAHundred() {
        SplittableRandom random = new SplittableRandom(42);
        int rolls = 100_000;
        int notPlain = 0;
        for (int i = 0; i < rolls; i++) {
            if (CatchRoll.rollSize(1.0, random) != Size.ZWYKLY) {
                notPlain++;
            }
        }
        double share = (double) notPlain / rolls;
        assertTrue(share > 0.228 && share < 0.248, "share " + share);
    }

    @Test
    void highLuckAlwaysRollsASizeBetterThanPlain() {
        SplittableRandom random = new SplittableRandom(42);
        for (int i = 0; i < 100_000; i++) {
            assertTrue(CatchRoll.rollSize(100.0, random) != Size.ZWYKLY);
        }
    }

    @Test
    void noLuckRollsAlwaysAPlainSpecimen() {
        SplittableRandom random = new SplittableRandom(42);
        for (int i = 0; i < 1_000; i++) {
            Specimen specimen = CatchRoll.roll(Species.KROWA, 0.0, random);
            assertEquals(Size.ZWYKLY, specimen.size());
            assertEquals(Finish.ZWYKLY, specimen.finish());
        }
    }
}
