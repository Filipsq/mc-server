package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class EconomyTest {

    private static final Optional<Mutation> PLAIN = Optional.empty();

    /** What the klaser pays in the port for the first ordinary fish of a common kind. */
    private static final long NEW = Klaser.pays(Rarity.ZWYKLA, Version.ZWYKLA, Island.PORT);

    private static Catch land(Journal journal, String species, double kilograms) {
        return journal.land(Island.PORT, species, Rarity.ZWYKLA, kilograms, 300, PLAIN)
                .fish();
    }

    @Test
    void aFishIsWorthMoreWhenItIsHeavierRarerMutatedOrFromALaterIsland() {
        assertEquals(5, Prices.value(Island.PORT, Rarity.ZWYKLA, 0, PLAIN));
        assertEquals(10, Prices.value(Island.PORT, Rarity.ZWYKLA, 334, PLAIN));
        assertEquals(17, Prices.value(Island.PORT, Rarity.ZWYKLA, 800, PLAIN));
        assertEquals(1530, Prices.value(Island.PORT, Rarity.MITYCZNA, 800, PLAIN));
        assertEquals(59, Prices.value(Island.ZATOKA, Rarity.ZWYKLA, 800, PLAIN));
        assertEquals(425, Prices.value(Island.PORT, Rarity.ZWYKLA, 800, Optional.of(Mutation.WIDMOWA)));
        // The very big ones bring something on top.
        assertEquals(184, Prices.value(Island.PORT, Rarity.EPICKA, Prices.BIG - 1, PLAIN));
        assertEquals(259, Prices.value(Island.PORT, Rarity.EPICKA, Prices.BIG, PLAIN));
        assertEquals(28, Prices.value(Island.PORT, Rarity.ZWYKLA, 1000, PLAIN));
        // Rounded down, but a fish is never worth nothing; a share outside 0 to 1000 changes nothing.
        assertEquals(
                Prices.value(Island.PORT, Rarity.NIEZWYKLA, 0, PLAIN),
                Prices.value(Island.PORT, Rarity.NIEZWYKLA, -50, PLAIN));
        assertEquals(
                Prices.value(Island.PORT, Rarity.NIEZWYKLA, 1000, PLAIN),
                Prices.value(Island.PORT, Rarity.NIEZWYKLA, 5000, PLAIN));
        for (Rarity rarity : Rarity.values()) {
            assertTrue(Prices.value(Island.PORT, rarity, 0, PLAIN) >= 1);
        }
    }

    @Test
    void pricesStayFlat() {
        double all = 0;
        double rarest = 0;
        for (Rarity rarity : Rarity.values()) {
            double part = rarity.weight * Prices.base(rarity);
            all += part;
            rarest += rarity.ordinal() >= Rarity.LEGENDARNA.ordinal() ? part : 0;
        }
        assertTrue(rarest / all < 0.2, "legendary and mythic fish bring " + rarest / all);
    }

    @Test
    void luckOfAPlayerNeverMoreThanDoublesRareFishAndChancesAlwaysAddUp() {
        for (int luck = 0; luck <= Luck.TOP; luck++) {
            int sum = 0;
            for (Rarity rarity : Rarity.values()) {
                assertTrue(Luck.chance(rarity, luck) > 0);
                sum += Luck.chance(rarity, luck);
            }
            assertEquals(Luck.ALL, sum);
        }
        for (Rarity rarity : List.of(Rarity.RZADKA, Rarity.EPICKA, Rarity.LEGENDARNA, Rarity.MITYCZNA)) {
            assertEquals(rarity.weight * 100, Luck.chance(rarity, 0));
            assertEquals(2 * Luck.chance(rarity, 0), Luck.chance(rarity, Luck.MOST));
            // Only the best place of the sea does more.
            assertEquals(4 * Luck.chance(rarity, 0), Luck.chance(rarity, Luck.TOP));
            assertEquals(Luck.chance(rarity, Luck.TOP), Luck.chance(rarity, 5000));
        }
        assertEquals(Luck.chance(Rarity.NIEZWYKLA, 0), Luck.chance(Rarity.NIEZWYKLA, Luck.MOST));
        assertEquals(Luck.MOST, Luck.of(Rod.LEWIATANA, Lure.CHLEB, 40, true, 15));
        assertEquals(Rod.LEWIATANA.luck + 2 * Luck.PAGE + Luck.BAIT, Luck.of(Rod.LEWIATANA, Lure.CHLEB, 2, true, 0));
        assertEquals(0, Luck.of(Rod.PATYK, Lure.CHLEB, 0, false, 0));
    }

    @Test
    void fishBiteAsOftenAsLuckSays() {
        Random random = new Random(7);
        Map<Rarity, Integer> bites = new EnumMap<>(Rarity.class);
        int all = 400_000;
        for (int i = 0; i < all; i++) bites.merge(Luck.roll(random, 50, 0), 1, Integer::sum);
        assertEquals(0.27, bites.get(Rarity.NIEZWYKLA) / (double) all, 0.005);
        assertEquals(0.18, bites.get(Rarity.RZADKA) / (double) all, 0.005);
        assertEquals(0.015, bites.get(Rarity.LEGENDARNA) / (double) all, 0.001);
        assertEquals(0.003, bites.get(Rarity.MITYCZNA) / (double) all, 0.0006);
    }

    @Test
    void aMythicFishComesByTheNineHundredthCatchOnItsIsland() {
        Journal journal = new Journal();
        Random random = new Random(2);
        for (int i = 0; i < Luck.PITY - 1; i++) land(journal, "plotka", 0.5);
        assertEquals(Rarity.MITYCZNA, journal.bite(Island.PORT, random));
        // A lost fight does not use it up, and the other island counts for itself.
        assertEquals(Rarity.MITYCZNA, journal.bite(Island.PORT, random));
        assertEquals(0, journal.dry.getOrDefault(Island.ZATOKA, 0));
        journal.land(Island.PORT, "plaszczka", Rarity.MITYCZNA, 100, 100, PLAIN);
        assertEquals(0, journal.dry.get(Island.PORT));
    }

    @Test
    void rodsOfALaterIslandAreBetterAndEveryRodForSaleHasAPrice() {
        Set<Power> powers = EnumSet.noneOf(Power.class);
        for (Rod rod : Rod.values()) {
            assertTrue(rod.power == Power.BRAK || powers.add(rod.power), rod.label + " has the power of another rod");
            for (Rod other : Rod.values()) {
                if (rod.price > 0 && other.price > 0 && rod.island.ordinal() < other.island.ordinal()) {
                    assertTrue(rod.price < other.price, rod.label + " costs more than " + other.label);
                    assertTrue(rod.carries <= other.carries, rod.label + " carries more than " + other.label);
                    assertTrue(rod.speed + rod.luck < other.speed + other.luck, rod.label + " beats " + other.label);
                }
            }
        }
        assertEquals(66, Rod.LEWIATANA.wait(190));
        assertEquals(0.4, Rod.WIELORYBNIKA.field(FightLevel.SREDNI.field), 1e-9);
    }

    @Test
    void aFishTooHeavyForTheRodIsLandedSmallerAndNeverLost() {
        Random random = new Random(5);
        for (Species species : Species.values()) {
            for (Rod rod : Rod.values()) {
                for (int i = 0; i < 200; i++) {
                    Fish bitten = Fish.of(species, PLAIN, random);
                    Fish landed = rod.land(bitten);
                    assertEquals(species, landed.species());
                    assertTrue(landed.kilograms() <= bitten.kilograms());
                    assertTrue(landed.kilograms() >= species.lightest, species.label);
                    assertTrue(landed.kilograms() <= Math.max(rod.carries, species.lightest), species.label);
                    assertTrue(landed.share() >= 0 && landed.share() <= 1);
                    assertEquals(rod.strains(bitten), landed.kilograms() < bitten.kilograms());
                }
            }
        }
    }

    @Test
    void sellAllLeavesFishWithAStar() {
        Journal journal = new Journal();
        Catch first = land(journal, "leszcz", 0.5);
        Catch other = land(journal, "plotka", 0.9);
        Catch golden = journal.land(Island.PORT, "okon", Rarity.ZWYKLA, 1, 300, Optional.of(Mutation.ZLOTA))
                .fish();
        Catch rare = journal.land(Island.PORT, "smok", Rarity.LEGENDARNA, 1, 300, PLAIN)
                .fish();
        // Mutations and the rarest fish get one from the game, all others from the player.
        assertEquals(
                List.of(false, false, true, true), List.of(first.star(), other.star(), golden.star(), rare.star()));
        Shop.star(journal, first);
        Shop.star(journal, golden);
        journal.purse = Purse.EMPTY;
        long worth = other.value() + golden.value();
        assertEquals(worth, Shop.worth(journal));
        assertEquals(new Shop.Receipt(2, worth, 2), Shop.sellAll(journal));
        assertEquals(worth, journal.purse.shells());
        assertEquals(new Shop.Receipt(0, 0, 2), Shop.sellAll(journal));
        // One the player picked is sold, star or not.
        assertEquals(first.value(), Shop.sell(journal, 0));
        assertEquals(3, journal.sold);
        assertEquals(List.of(rare), journal.net);
        // Sold fish stay in the album with their record.
        assertEquals(900, journal.album.page(Island.PORT).get("plotka"));
    }

    @Test
    void aBeatenRecordIsAnOrdinaryFishAgain() {
        Journal journal = new Journal();
        land(journal, "plotka", 0.5);
        Shop.sell(journal, 0);
        assertTrue(land(journal, "plotka", 0.7).best());
        assertFalse(land(journal, "plotka", 0.6).best());
        assertTrue(land(journal, "plotka", 0.9).best());
        assertEquals(1, journal.net.stream().filter(Catch::best).count());
        // Its star stays.
        Shop.star(journal, journal.net.getLast());
        land(journal, "plotka", 1.1);
        assertEquals(3, Shop.sellAll(journal).sold());
        assertEquals(900, journal.net.getFirst().grams());
        assertFalse(journal.net.getFirst().best());
    }

    @Test
    void withoutRoomTheCheapestFishSwimsAwayAndOneWithAStarOnlyWhenAllHaveOne() {
        Journal journal = new Journal();
        assertEquals(Bag.TORBA.fish + Boat.TRATWA.hold, journal.room());
        for (int i = 0; i < journal.room(); i++) {
            assertFalse(journal.full());
            assertTrue(land(journal, "plotka", 0.5).value() > 5);
        }
        assertTrue(journal.full());
        long shells = journal.purse.shells();
        // A dearer one takes the place of a cheaper one.
        Journal.Haul better = journal.land(Island.PORT, "okon", Rarity.RZADKA, 1, 300, PLAIN);
        assertFalse(better.lost());
        assertEquals("plotka", better.gone().orElseThrow().species());
        assertTrue(journal.net.contains(better.fish()));
        // One that is worth less than all others swims away itself, but the album has seen it.
        Journal.Haul worse = journal.land(Island.PORT, "sum", Rarity.ZWYKLA, 1, 0, PLAIN);
        assertTrue(worse.lost());
        assertTrue(journal.album.page(Island.PORT).containsKey("sum"));
        assertEquals(journal.room(), journal.net.size());
        // Nothing is sold here: for that one has to sail to the fisherman.
        assertEquals(0, journal.sold);
        assertEquals(
                shells + 2 * NEW + Klaser.pays(Rarity.RZADKA, Version.ZWYKLA, Island.PORT) - NEW,
                journal.purse.shells());
        for (Catch fish : List.copyOf(journal.net)) {
            if (!fish.star()) {
                Shop.star(journal, fish);
            }
        }
        assertTrue(land(journal, "plotka", 0.6).value() > 0);
        assertTrue(journal.net.stream().allMatch(Catch::star));
        Journal.Haul mythic = journal.land(Island.PORT, "smok", Rarity.MITYCZNA, 100, 100, PLAIN);
        assertTrue(mythic.gone().orElseThrow().star());
        assertTrue(journal.net.contains(mythic.fish()));
    }

    @Test
    void theShopTakesShellsOnlyForWhatItGives() {
        Journal journal = new Journal();
        assertEquals(Shop.Answer.POOR, Shop.buy(journal, Rod.PORTOWA));
        assertEquals(Shop.Answer.NOT_SOLD, Shop.buy(journal, Rod.BAMBUSOWA));
        assertEquals(Shop.Answer.OWNED, Shop.buy(journal, Rod.PATYK));
        journal.purse = new Purse(Rod.PORTOWA.price + Boat.LODZ.price + Upgrade.NAPED.price(1) + 7);
        assertEquals(Shop.Answer.DONE, Shop.buy(journal, Rod.PORTOWA));
        assertEquals(Shop.Answer.OWNED, Shop.buy(journal, Rod.PORTOWA));
        assertEquals(Rod.PORTOWA, journal.rod);
        assertEquals(Shop.Answer.DONE, Shop.buy(journal, Boat.LODZ));
        assertEquals(Shop.Answer.OWNED, Shop.buy(journal, Boat.LODZ));
        assertEquals(Boat.LODZ, journal.boat);
        assertEquals(Shop.Answer.NOT_SOLD, Shop.buy(journal, Boat.WIDMO));
        assertEquals(Shop.Answer.DONE, Shop.buy(journal, Upgrade.NAPED));
        assertEquals(1, journal.level(Upgrade.NAPED));
        assertEquals(Shop.Answer.POOR, Shop.buy(journal, Upgrade.NAPED));
        assertEquals(7, journal.purse.shells());
        journal.upgrades.put(Upgrade.NAPED, Upgrade.NAPED.most());
        assertEquals(Shop.Answer.NOT_SOLD, Shop.buy(journal, Upgrade.NAPED));
        // A worse rod bought later does not leave the hand empty of the better one.
        Shop.give(journal, Rod.BAMBUSOWA);
        assertEquals(Rod.PORTOWA, journal.rod);
    }

    @Test
    void baitIsBoughtStepByStepAndEveryStepIsBetter() {
        Journal journal = new Journal();
        assertEquals(Lure.CHLEB, journal.lure);
        assertEquals(Shop.Answer.OWNED, Shop.buy(journal, Lure.CHLEB));
        assertEquals(Shop.Answer.NOT_SOLD, Shop.buy(journal, Lure.SER));
        assertEquals(Shop.Answer.POOR, Shop.buy(journal, Lure.ROBAK));
        int wait = journal.wait(100);
        Lure before = Lure.CHLEB;
        for (Lure lure = Lure.ROBAK; ; lure = lure.next().get()) {
            assertTrue(lure.price > before.price * 2, lure.label);
            assertTrue(lure.speed > before.speed && lure.luck > before.luck && lure.heft > before.heft, lure.label);
            journal.purse = new Purse(lure.price + 3);
            assertEquals(Shop.Answer.DONE, Shop.buy(journal, lure));
            assertEquals(3, journal.purse.shells());
            assertEquals(lure.luck, journal.luck());
            assertEquals(lure, Journal.read(journal.write()).journal().lure);
            before = lure;
            if (lure.next().isEmpty()) break;
        }
        assertTrue(Lure.ROBAK.price < 1000 && before.price > 100_000);
        assertTrue(journal.wait(100) < wait);
        assertEquals(Luck.MOST, Luck.of(Rod.TECZOWA, before, 6, true, 15));
    }

    @Test
    void heavyFishAreLikelierWithBetterBait() {
        double[] middle = new double[Lure.values().length];
        for (Lure lure : Lure.values()) {
            Random random = new Random(4);
            for (int i = 0; i < 20_000; i++) {
                middle[lure.ordinal()] +=
                        Fish.of(Species.DORSZ, PLAIN, lure.heft, random).share() / 20_000;
            }
            if (lure != Lure.CHLEB) assertTrue(middle[lure.ordinal()] > middle[lure.ordinal() - 1]);
        }
        assertEquals(0.31, middle[0], 0.02);
        assertTrue(middle[5] < 0.45);
    }

    @Test
    void thePurseNeverGoesBelowZeroOrOverTheTop() {
        assertEquals(Optional.empty(), new Purse(5).minus(6));
        assertEquals(Optional.empty(), new Purse(5).minus(-1));
        assertEquals(5, new Purse(5).plus(-100).shells());
        assertEquals(0, new Purse(-5).shells());
        assertEquals(Purse.MOST, new Purse(Purse.MOST).plus(Long.MAX_VALUE).shells());
    }

    @Test
    void theFirstTasksGiveTheFirstRodAndNothingIsGivenTwice() {
        Journal journal = new Journal();
        assertTrue(Tasks.settle(journal).isEmpty());
        for (int i = 0; i < 3; i++) land(journal, "ryba" + i, 0.5);
        assertEquals(
                List.of(Tasks.First.POLOW.label),
                Tasks.settle(journal).stream().map(Tasks.Prize::what).toList());
        assertEquals(20 + 3 * NEW, journal.purse.shells());
        Shop.sellAll(journal);
        long before = journal.purse.shells();
        assertEquals(1, Tasks.settle(journal).size());
        assertEquals(before + 30, journal.purse.shells());
        // The first good fish brings the first groundbait.
        assertEquals(Optional.of(Tasks.First.MORZE), Tasks.next(journal));
        journal.offshore++;
        assertEquals(
                List.of(0, Tasks.GIFT),
                Tasks.settle(journal).stream().map(Tasks.Prize::portions).toList());
        assertEquals(Tasks.GIFT, journal.pantry.left(Groundbait.OKRUSZKI));
        assertTrue(journal.pantry.ready());
        journal.pantry.take();
        assertEquals(1, Tasks.settle(journal).size());
        assertEquals(before + 30 + 40 + 60, journal.purse.shells());
        for (int i = 3; i < 7; i++) land(journal, "ryba" + i, 0.5);
        List<Tasks.Prize> prizes = Tasks.settle(journal);
        assertEquals(Optional.of(Rod.BAMBUSOWA), prizes.getFirst().rod());
        assertEquals(Rod.BAMBUSOWA, journal.rod);
        assertTrue(Tasks.settle(journal).isEmpty());
        assertEquals(Optional.empty(), Tasks.next(journal));
        assertEquals(Tasks.First.values().length, journal.tasks);
    }

    @Test
    void theFishermanPaysForEveryTwentyFiveFishAndThePageInSteps() {
        Journal journal = new Journal();
        journal.tasks = Tasks.First.values().length;
        long shells = 0;
        int luck = 0;
        int titles = 0;
        int orders = 0;
        for (int i = 0; i < Island.SPECIES; i++) {
            land(journal, "ryba" + i, 0.5);
            for (Tasks.Prize prize : Tasks.settle(journal)) {
                shells += prize.shells();
                luck += prize.luck();
                titles += prize.title() ? 1 : 0;
                orders += prize.what().startsWith("Zlecenie") ? 1 : 0;
            }
            assertEquals(i + 1 >= 23 ? Luck.PAGE : 0, journal.luck());
        }
        assertEquals(150 + 300, shells);
        assertEquals(Luck.PAGE, luck);
        assertEquals(1, titles);
        land(journal, "ryba0", 0.4);
        assertEquals(1, Tasks.settle(journal).size());
        assertEquals(1, journal.orders);
        assertEquals(0, orders);
        assertEquals(450 + Tasks.ORDER_PAYS + Island.SPECIES * NEW, journal.purse.shells());
        assertEquals(525, PageReward.PIETNASCIE.shells(Island.ZATOKA));
    }

    @Test
    void theFirstFishOfEveryMutationIsRewardedOnce() {
        Journal journal = new Journal();
        journal.tasks = Tasks.First.values().length;
        journal.land(Island.PORT, "plotka", Rarity.ZWYKLA, 0.5, 300, Optional.of(Mutation.LODOWA));
        journal.land(Island.PORT, "okon", Rarity.ZWYKLA, 0.5, 300, Optional.of(Mutation.LODOWA));
        List<Tasks.Prize> prizes = Tasks.settle(journal);
        assertEquals(1, prizes.size());
        assertEquals(Tasks.ODDITY_PAYS * Mutation.LODOWA.worth, prizes.get(0).shells());
        assertTrue(Tasks.settle(journal).isEmpty());
    }

    @Test
    void freshBaitWaitsThreeDaysAndIsNeverTakenAway() {
        Journal journal = new Journal();
        assertEquals(Bait.A_DAY, Bait.refresh(journal, 100));
        assertEquals(0, Bait.refresh(journal, 100));
        assertEquals(Luck.BAIT, journal.luck());
        journal.bite(Island.PORT, new Random(1));
        assertEquals(Bait.A_DAY - 1, journal.bait);
        // A clock set back gives nothing, the next day gives one day, a long break gives three and no more.
        assertEquals(0, Bait.refresh(journal, 90));
        assertEquals(Bait.A_DAY, Bait.refresh(journal, 101));
        journal.bait = 0;
        assertEquals(Bait.MOST, Bait.refresh(journal, 150));
        assertEquals(0, Bait.refresh(journal, 151));
        assertEquals(Bait.MOST, journal.bait);
    }
}
