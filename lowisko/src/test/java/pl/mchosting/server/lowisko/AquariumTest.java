package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** What fish earn in the aquarium, how they get in and out, and how a house is bought and saved. */
final class AquariumTest {

    private static final long HOUR = 3600;

    private static Catch fish(String species, Rarity rarity, Island island) {
        return new Catch(species, island, rarity, 1000, 300, Optional.empty(), false, false);
    }

    private static Journal with(int stage, Rarity... net) {
        Journal journal = new Journal();
        journal.schooling.course().finish();
        journal.home.stage = stage;
        for (int i = 0; i < net.length; i++) {
            journal.net.add(fish("ryba" + i, net[i], Island.PORT));
        }
        return journal;
    }

    @Test
    void rarerFishFromFartherIslandsEarnMore() {
        for (Island island : Island.values()) {
            for (int i = 1; i < Rarity.values().length; i++) {
                assertTrue(Aquarium.rate(fish("a", Rarity.values()[i], island))
                        > Aquarium.rate(fish("a", Rarity.values()[i - 1], island)));
            }
        }
        for (int i = 1; i < Island.values().length; i++) {
            assertTrue(Aquarium.rate(fish("a", Rarity.RZADKA, Island.values()[i]))
                    > Aquarium.rate(fish("a", Rarity.RZADKA, Island.values()[i - 1])));
        }
        int before = Aquarium.rate(fish("a", Rarity.RZADKA, Island.PORT));
        for (Mutation mutation : Mutation.values()) {
            int now = Aquarium.rate(
                    new Catch("a", Island.PORT, Rarity.RZADKA, 1000, 300, Optional.of(mutation), false, false));
            assertTrue(now > before, mutation.label);
            before = now;
        }
    }

    @Test
    void theOwnerIsPaidEverySecondAndNothingIsLostBetween() {
        Journal journal = with(1, Rarity.ZWYKLA);
        Aquarium.put(journal, journal.net.getFirst());
        Aquarium.earn(journal, 1000);
        assertEquals(0, journal.purse.shells(), "the first time only sets the clock");
        for (int second = 1001; second <= 1100; second++) {
            Aquarium.earn(journal, second);
        }
        assertEquals(10, journal.purse.shells());
        // A clock that was set back takes nothing away and pays nothing twice.
        Aquarium.earn(journal, 500);
        assertEquals(10, journal.purse.shells());
    }

    @Test
    void awayTheHouseCollectsOnlyForItsTime() {
        Journal journal = with(1, Rarity.MITYCZNA);
        Aquarium.put(journal, journal.net.getFirst());
        Aquarium.earn(journal, 1000);
        assertEquals(0.8 * HOUR / 2, Aquarium.collect(journal, 1000 + HOUR / 2), 1);
        assertEquals(0.8 * HOUR, Aquarium.collect(journal, 1000 + 50 * HOUR), 1);
        assertEquals(0, Aquarium.collect(journal, 1000 + 50 * HOUR));
        assertEquals(0, Aquarium.collect(with(0), 1000));
    }

    @Test
    void theHouseHoldsAsManyFishAsItsStageAllows() {
        Journal journal = with(1, Rarity.ZWYKLA, Rarity.ZWYKLA, Rarity.ZWYKLA, Rarity.ZWYKLA);
        for (Catch fish : List.copyOf(journal.net)) {
            Aquarium.put(journal, fish);
        }
        assertEquals(3, journal.home.fish.size());
        assertEquals(1, journal.net.size());
        assertFalse(Aquarium.put(with(0, Rarity.ZWYKLA), fish("ryba0", Rarity.ZWYKLA, Island.PORT)));
    }

    @Test
    void aFullNetTakesNoFishBack() {
        Journal journal = with(1, Rarity.ZWYKLA);
        Catch fish = journal.net.getFirst();
        Aquarium.put(journal, fish);
        while (!journal.full()) {
            journal.net.add(fish("inna", Rarity.ZWYKLA, Island.PORT));
        }
        assertFalse(Aquarium.take(journal, fish));
        journal.net.removeLast();
        assertTrue(Aquarium.take(journal, fish));
        assertTrue(journal.home.fish.isEmpty());
    }

    @Test
    void theBestFishAreChosenAndNoneIsLost() {
        Journal journal = with(
                1, Rarity.ZWYKLA, Rarity.EPICKA, Rarity.ZWYKLA, Rarity.LEGENDARNA, Rarity.RZADKA, Rarity.NIEZWYKLA);
        Aquarium.put(journal, journal.net.getFirst());
        assertTrue(Aquarium.best(journal));
        assertEquals(
                List.of(Rarity.LEGENDARNA, Rarity.EPICKA, Rarity.RZADKA),
                journal.home.fish.stream().map(Catch::rarity).toList());
        assertEquals(3, journal.net.size());
        assertFalse(Aquarium.best(journal), "nothing to do the second time");
        // Two fish that are alike in everything are still two.
        Journal twins = with(1);
        twins.net.addAll(java.util.Collections.nCopies(1, fish("a", Rarity.ZWYKLA, Island.PORT)));
        twins.net.add(fish("a", Rarity.ZWYKLA, Island.PORT));
        Aquarium.best(twins);
        assertEquals(2, twins.home.fish.size());
        assertTrue(twins.net.isEmpty());
    }

    @Test
    void aRecordBeatenMeanwhileIsNoRecordAnyMore() {
        Journal journal = with(1);
        Catch old = new Catch("sum", Island.PORT, Rarity.RZADKA, 1000, 300, Optional.empty(), true, true);
        journal.home.fish.add(old);
        journal.net.add(new Catch("sum", Island.PORT, Rarity.RZADKA, 2000, 600, Optional.empty(), false, true));
        Aquarium.take(journal, old);
        assertFalse(journal.net.getLast().best());
        assertTrue(journal.net.getLast().first());
    }

    @Test
    void stagesAreBoughtOneAfterTheOther() {
        Journal journal = with(0);
        assertEquals(Shop.Answer.POOR, Aquarium.build(journal));
        for (Stage stage : Stage.values()) {
            journal.purse = new Purse(stage.price);
            assertEquals(Shop.Answer.DONE, Aquarium.build(journal));
            assertEquals(stage.number(), journal.home.stage);
            assertEquals(0, journal.purse.shells());
        }
        journal.purse = new Purse(Purse.MOST);
        assertEquals(Shop.Answer.NOT_SOLD, Aquarium.build(journal));
        assertEquals(Purse.MOST, journal.purse.shells());
    }

    @Test
    void everyStageIsAnnouncedOnce() {
        Journal journal = with(0);
        journal.purse = new Purse(Stage.SZOPA.price - 1);
        assertTrue(Aquarium.news(journal).isEmpty());
        journal.purse = new Purse(Stage.SZOPA.price);
        assertEquals(Optional.of(Stage.SZOPA), Aquarium.news(journal));
        assertTrue(Aquarium.news(journal).isEmpty());
        journal.purse = new Purse(Purse.MOST);
        Aquarium.build(journal);
        assertEquals(Optional.of(Stage.CHATA), Aquarium.news(journal));
    }

    @Test
    void aStageNeverHoldsLessThanTheOneBefore() {
        for (int i = 2; i <= Stage.MOST; i++) {
            Stage before = Stage.of(i - 1);
            Stage stage = Stage.of(i);
            assertTrue(stage.price > before.price && stage.fish > before.fish);
            assertTrue(stage.minutes > before.minutes && stage.relics > before.relics);
        }
        assertEquals(Relic.values().length, Stage.PALAC.relics, "the palace has a place for every treasure");
    }

    @Test
    void aHouseIsSavedAndRead() {
        Journal journal = with(5, Rarity.EPICKA, Rarity.ZWYKLA);
        Aquarium.best(journal);
        journal.home.seen = 1_800_000_000;
        journal.home.rest = 321;
        journal.home.told = 6;
        Journal.Read read = Journal.read(journal.write());
        Home home = read.journal().home;
        assertEquals(0, read.repaired());
        assertEquals(journal.home.fish, home.fish);
        assertEquals(List.of(5, 321, 6), List.of(home.stage, home.rest, home.told));
        assertEquals(1_800_000_000, home.seen);
    }

    @Test
    void aDamagedHouseLosesOnlyWhatCannotBeRead() {
        Journal.Parts in = new Journal.Parts(
                JsonParser.parseString("{\"stage\":2,\"seen\":\"x\",\"rest\":5000,\"fish\":[7,{\"species\":\"sum\"}]}")
                        .getAsJsonObject());
        Home home = Home.read(in);
        assertEquals(2, home.stage);
        assertTrue(home.fish.isEmpty());
        assertEquals(0, home.seen + home.rest);
        assertEquals(4, in.repaired);
    }

    @Test
    void whoOnlyLeavesTheGameOnIsPaidLikeSomebodyWhoIsAway() {
        // A player, asleep: the game counts every second, but nobody has touched a key since second 1000.
        Journal journal = with(1, Rarity.MITYCZNA);
        Aquarium.put(journal, journal.net.getFirst());
        Aquarium.earn(journal, 1000);
        for (int second = 1001; second <= 1000 + 8 * HOUR; second++) {
            Aquarium.earn(journal, second, second - 1000);
        }
        assertEquals(0.8 * HOUR, journal.purse.shells(), 1, "eight hours pay as much as the hour that a shed collects");
        // The first step pays again, and only from now on.
        long before = journal.purse.shells();
        for (int second = 1; second <= 100; second++) {
            Aquarium.earn(journal, 1000 + 8 * HOUR + second, 0);
        }
        assertEquals(80, journal.purse.shells() - before, 1);
    }
}
