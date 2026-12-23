package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class HunterClassesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 23);
    private static final YearMonth DECEMBER = YearMonth.of(2026, 12);

    /** A hunter with a cow in the pen who wears a class of this level. */
    private static Hunter wearing(HunterClass kind, int level) {
        Hunter hunter = Hunter.fresh();
        hunter.addCatch(new Specimen(Species.KROWA, Size.WIELKI, Finish.ZLOTY));
        for (int i = 0; i < level; i++) {
            assertTrue(hunter.classes().raise(kind));
        }
        return hunter;
    }

    @Test
    void theFirstClassIsPutOnAtOnceAndTheNextOneByChoice() {
        HunterClasses classes = new HunterClasses();
        assertEquals(HunterClasses.Change.MISSING, classes.wear(HunterClass.BOGACZ, TODAY));
        classes.raise(HunterClass.BOGACZ);
        assertEquals(Optional.of(HunterClass.BOGACZ), classes.worn());
        assertEquals(15, classes.percent(HunterClass.BOGACZ));

        classes.raise(HunterClass.KUPIEC);
        assertEquals(Optional.of(HunterClass.BOGACZ), classes.worn());
        assertEquals(0, classes.percent(HunterClass.KUPIEC));
        assertEquals(HunterClasses.Change.DONE, classes.wear(HunterClass.KUPIEC, TODAY));
        assertEquals(15, classes.percent(HunterClass.KUPIEC));
        assertEquals(0, classes.percent(HunterClass.BOGACZ));
    }

    @Test
    void theClassChangesOnceADay() {
        HunterClasses classes = new HunterClasses();
        classes.raise(HunterClass.BOGACZ);
        classes.raise(HunterClass.STRZELEC);
        assertEquals(HunterClasses.Change.DONE, classes.wear(HunterClass.STRZELEC, TODAY));
        assertEquals(HunterClasses.Change.WORN, classes.wear(HunterClass.STRZELEC, TODAY));
        assertEquals(HunterClasses.Change.TOMORROW, classes.wear(HunterClass.BOGACZ, TODAY));
        // A higher level is no reason to change again, a new class is.
        classes.raise(HunterClass.BOGACZ);
        assertEquals(HunterClasses.Change.TOMORROW, classes.wear(HunterClass.BOGACZ, TODAY));
        classes.raise(HunterClass.SZCZESCIARZ);
        assertEquals(HunterClasses.Change.DONE, classes.wear(HunterClass.SZCZESCIARZ, TODAY));
        assertEquals(HunterClasses.Change.TOMORROW, classes.wear(HunterClass.BOGACZ, TODAY));
        assertEquals(HunterClasses.Change.DONE, classes.wear(HunterClass.BOGACZ, TODAY.plusDays(1)));
    }

    @ParameterizedTest
    @EnumSource(HunterClass.class)
    void threeLevelsEachBetterThanTheOneBefore(HunterClass kind) {
        HunterClasses classes = new HunterClasses();
        int last = 0;
        for (int level = 1; level <= HunterClass.MAX_LEVEL; level++) {
            assertTrue(classes.raise(kind));
            assertTrue(classes.percent(kind) > last);
            last = classes.percent(kind);
        }
        assertFalse(classes.raise(kind));
        assertEquals(last, classes.percent(kind));
    }

    @Test
    void everyClassMakesItsOwnThingBetter() {
        Hunter plain = wearing(HunterClass.BOGACZ, 0);
        assertEquals(
                plain.incomePerSecond()
                        .multiply(BigInteger.valueOf(150))
                        .divide(BigInteger.valueOf(100))
                        .longValueExact(),
                wearing(HunterClass.BOGACZ, 3).incomePerSecond().longValueExact(),
                1);
        assertEquals(2 * plain.rangePerHit(), wearing(HunterClass.STRZELEC, 3).rangePerHit());
        assertEquals(2 * plain.luck(), wearing(HunterClass.SZCZESCIARZ, 3).luck(), 1e-9);

        Hunter merchant = wearing(HunterClass.KUPIEC, 3);
        assertEquals(plain.incomePerSecond(), merchant.incomePerSecond());
        merchant.addMoney(500 + 2500);
        assertEquals(Hunter.Purchase.BOUGHT, merchant.buyNextWeapon());
        assertEquals(Hunter.Purchase.BOUGHT, merchant.buyUpgrade(Upgrade.SZCZESCIE));
        assertEquals(0, merchant.money().longValueExact());
        // Only weapons and upgrades: targets cost as much as for everybody.
        merchant.addMoney(399);
        assertEquals(Hunter.Purchase.TOO_POOR, merchant.buyNextTarget());
    }

    @ParameterizedTest
    @CsvSource({"1000, 0, 1000", "1000, 15, 850", "1001, 15, 851", "1, 50, 1", "3, 50, 2"})
    void lowerPricesAreRoundedUp(long price, int percent, long paid) {
        assertEquals(BigInteger.valueOf(paid), HunterClass.discounted(BigInteger.valueOf(price), percent));
    }

    @Test
    void whatTheClassEarnsDoesNotCountInTheMonthlyRace() {
        Hunter plain = wearing(HunterClass.BOGACZ, 0);
        Hunter rich = wearing(HunterClass.BOGACZ, 3);
        plain.raceIn(DECEMBER);
        rich.raceIn(DECEMBER);
        plain.earnSecond();
        rich.earnSecond();
        assertTrue(rich.money().compareTo(plain.money()) > 0);
        assertEquals(plain.race().earnedIn(DECEMBER), rich.race().earnedIn(DECEMBER));
    }

    @Test
    void classesAreSavedAndStayAfterARebirth() {
        Hunter hunter = wearing(HunterClass.KUPIEC, 2);
        hunter.classes().raise(HunterClass.SZCZESCIARZ);
        hunter.classes().wear(HunterClass.SZCZESCIARZ, TODAY);
        hunter.addRange(Rebirth.FIRST_ZONE.requiredRange());
        assertTrue(hunter.rebirth());

        HunterClasses loaded = HunterCodec.decode(HunterCodec.encode(hunter)).classes();
        assertEquals(2, loaded.level(HunterClass.KUPIEC));
        assertEquals(1, loaded.level(HunterClass.SZCZESCIARZ));
        assertEquals(Optional.of(HunterClass.SZCZESCIARZ), loaded.worn());
        assertFalse(loaded.canChange(TODAY));
        assertTrue(loaded.canChange(TODAY.plusDays(1)));
    }

    @Test
    void brokenOrOldSavesHaveNoClass() {
        HunterClasses old = HunterCodec.decode(Map.of()).classes();
        assertTrue(old.worn().isEmpty());
        assertTrue(old.canChange(TODAY));

        HunterClasses broken = HunterCodec.decode(
                        Map.of("classes", "BOGACZ:9,RYCERZ:1,KUPIEC:x", "class", "KUPIEC", "classChanged", "wczoraj"))
                .classes();
        assertEquals(HunterClass.MAX_LEVEL, broken.level(HunterClass.BOGACZ));
        assertEquals(0, broken.level(HunterClass.KUPIEC));
        assertTrue(broken.worn().isEmpty());
        assertTrue(broken.canChange(TODAY));
    }

    @Test
    void pricesComeFromTheShopFile() {
        assertEquals(List.of(100L, 300L, 900L), ShopConfig.parse(Map.of()).classPrices());
        ShopConfig changed = ShopConfig.parse(Map.of("klasy/poziom-2", 250, "klasy/poziom-3", -1));
        assertEquals(List.of(100L, 250L, 900L), changed.classPrices());
        assertEquals(1, changed.problems().size());
    }

    @Test
    void theHalvesOfTheCardsDoNotShareASlot() {
        List<Integer> slots = new java.util.ArrayList<>();
        for (HunterClass kind : HunterClass.values()) {
            for (boolean right : new boolean[] {false, true}) {
                for (int slot : ClassesScreen.half(kind, right)) {
                    slots.add(slot);
                }
            }
        }
        assertEquals(32, slots.stream().distinct().count());
        assertTrue(slots.stream().allMatch(slot -> slot >= 9 && slot < 45 && slot % 9 != 4));
    }
}
