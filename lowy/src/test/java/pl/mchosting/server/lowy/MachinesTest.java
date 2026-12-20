package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

class MachinesTest {

    private static final Specimen COW = new Specimen(Species.KROWA, Size.DUZY, Finish.ZLOTY);

    private static Hunter hunterWith(long money, Specimen... animals) {
        Hunter hunter = Hunter.of(money, 0, 0, Weapon.LUK_MYSLIWEGO, TargetTier.SLOMA, PenUpgrade.BASE_SLOTS);
        for (Specimen animal : animals) {
            hunter.addCatch(animal);
        }
        return hunter;
    }

    @Test
    void mixerChancesAddUpToAHundred() {
        int total = 0;
        for (Mixer.Outcome outcome : Mixer.Outcome.values()) {
            total += outcome.percent();
        }
        assertEquals(100, total);
    }

    @Test
    void worseOutcomeEarnsLessAndBetterEarnsMore() {
        List<Specimen> inputs = List.of(COW, COW, COW);
        BigInteger total = Mixer.total(inputs);
        Random random = new Random(7);
        for (int i = 0; i < 200; i++) {
            assertTrue(Mixer.make(inputs, Mixer.Outcome.GORZEJ, random).income().compareTo(total) < 0);
            assertTrue(Mixer.make(inputs, Mixer.Outcome.LEPIEJ, random).income().compareTo(total) > 0);
            assertTrue(
                    Mixer.make(inputs, Mixer.Outcome.JACKPOT, random).income().compareTo(total) > 0);
            assertEquals(
                    Species.KROWA,
                    Mixer.make(inputs, Mixer.Outcome.PODOBNIE, random).species());
        }
    }

    @Test
    void mixingTakesTheAnimalsAndTheFeeAndGivesOne() {
        Hunter hunter = hunterWith(1_000_000, COW, COW, COW, COW);
        List<Long> ids =
                hunter.animalsInOrder().stream().limit(3).map(OwnedAnimal::id).toList();
        BigInteger fee = Mixer.fee(List.of(COW, COW, COW));

        Optional<Mixer.Result> result = hunter.mix(ids, new Random(1));

        assertTrue(result.isPresent());
        assertEquals(2, hunter.animals().size());
        assertEquals(BigInteger.valueOf(1_000_000).subtract(fee), hunter.money());
    }

    @Test
    void mixerNeedsAtLeastThreeAnimalsAndTheFee() {
        Hunter two = hunterWith(1_000_000, COW, COW);
        List<Long> ids = two.animalsInOrder().stream().map(OwnedAnimal::id).toList();
        assertEquals(Hunter.MixState.WRONG_COUNT, two.canMix(ids));
        assertTrue(two.mix(ids, new Random(1)).isEmpty());
        assertEquals(2, two.animals().size());

        Hunter poor = hunterWith(0, COW, COW, COW);
        assertEquals(
                Hunter.MixState.TOO_POOR,
                poor.canMix(poor.animalsInOrder().stream().map(OwnedAnimal::id).toList()));
    }

    @Test
    void scaleShowsLossesLeftAndGainsRight() {
        assertEquals(0, Mixer.scaleStep(0.3));
        assertEquals(3, Mixer.scaleStep(1.0));
        assertEquals(6, Mixer.scaleStep(2.1));
        assertEquals(Mixer.SCALE.length - 1, Mixer.scaleStep(9.0));
        assertEquals("2× więcej", MachineMenus.compared(2.0));
        assertEquals("2× mniej", MachineMenus.compared(0.5));
        assertEquals("prawie tyle samo", MachineMenus.compared(1.0));
    }

    @Test
    void forgeLiftsTheCoatByOneStepAndStopsAtTheBest() {
        assertEquals(Finish.RUBINOWY, Forge.upgraded(COW).orElseThrow().finish());
        Finish best = Finish.values()[Finish.values().length - 1];
        assertTrue(
                Forge.upgraded(new Specimen(Species.KROWA, Size.ZWYKLY, best)).isEmpty());
        assertEquals(25, Forge.Prices.DEFAULT.of(Finish.ZLOTY));
        assertEquals(75, Forge.Prices.DEFAULT.of(Finish.SZMARAGDOWY));
        assertEquals(200, Forge.Prices.DEFAULT.of(Finish.DIAMENTOWY));
    }

    @Test
    void forgeForCoinsTakesTheCoinsEvenWhenItFails() {
        Hunter hunter = hunterWith(0, COW);
        long id = hunter.animals().get(0).id();
        assertEquals(Hunter.ForgeTry.TOO_POOR, hunter.forgeWithCoins(id, new Random(1)));

        BigInteger price = Forge.coinPrice(Forge.upgraded(COW).orElseThrow());
        boolean upgraded = false;
        boolean failed = false;
        Random random = new Random(3);
        for (int i = 0; i < 40 && !(upgraded && failed); i++) {
            Hunter rich = hunterWith(0, COW);
            rich.addMoney(price);
            Hunter.ForgeTry result = rich.forgeWithCoins(rich.animals().get(0).id(), random);
            assertEquals(BigInteger.ZERO, rich.money());
            Finish coat = rich.animals().get(0).specimen().finish();
            if (result == Hunter.ForgeTry.UPGRADED) {
                upgraded = true;
                assertEquals(Finish.RUBINOWY, coat);
            } else {
                failed = true;
                assertEquals(Hunter.ForgeTry.FAILED, result);
                assertEquals(Finish.ZLOTY, coat);
            }
        }
        assertTrue(upgraded && failed);
    }

    @Test
    void nurseryKeepsTheAnimalAndGrowsItOnlyAfterTheWholeStay() {
        Hunter hunter = hunterWith(0, COW);
        long id = hunter.animals().get(0).id();
        assertEquals(Hunter.NurseryLeave.LEFT, hunter.leaveInNursery(id, Nursery.Stay.OSIEM, 1_000));
        assertEquals(0, hunter.animals().size());
        assertEquals(1, hunter.nursery().size());

        // The save keeps the guest.
        Hunter loaded = HunterCodec.decode(HunterCodec.encode(hunter));
        assertEquals(hunter.nursery(), loaded.nursery());

        // Early: the same animal.
        Hunter early = HunterCodec.decode(HunterCodec.encode(hunter));
        assertEquals(COW, early.pickUpFromNursery(0, 2_000, new Random(1)).orElseThrow());

        // After eight hours it always grows.
        long later = 1_000 + Nursery.Stay.OSIEM.millis();
        Specimen grown = loaded.pickUpFromNursery(0, later, new Random(1)).orElseThrow();
        assertEquals(Size.WIELKI, grown.size());
        assertEquals(1, loaded.animals().size());
        assertTrue(loaded.nursery().isEmpty());
    }

    @Test
    void nurseryHasOnePlaceAndRefusesTheBiggestSize() {
        Size biggest = Size.values()[Size.values().length - 1];
        Hunter hunter = hunterWith(0, COW, COW, new Specimen(Species.KROWA, biggest, Finish.ZWYKLY));
        List<OwnedAnimal> animals = hunter.animalsInOrder();
        assertEquals(
                Hunter.NurseryLeave.TOO_BIG,
                hunter.leaveInNursery(animals.get(2).id(), Nursery.Stay.GODZINA, 0));
        assertEquals(
                Hunter.NurseryLeave.LEFT, hunter.leaveInNursery(animals.get(0).id(), Nursery.Stay.GODZINA, 0));
        assertEquals(
                Hunter.NurseryLeave.FULL, hunter.leaveInNursery(animals.get(1).id(), Nursery.Stay.GODZINA, 0));
    }

    @Test
    void machinesStandInTheWallsOfTheirZones() {
        for (Machine.Place place : Machine.allPlaces()) {
            assertEquals(Optional.of(place.zone()), Layout.zoneAt(0, place.centerZ()));
            assertFalse(place.openFor(Zone.LAKA));
            assertTrue(place.openFor(place.zone()));
            assertEquals(Math.abs(place.wallX()), Layout.FIELD_MAX_X + 1);
        }
        for (Machine machine : Machine.values()) {
            assertEquals(2, machine.places().size());
        }
        assertFalse(Machine.blocks().isEmpty());
    }
}
