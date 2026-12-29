package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Where animals turn up, which fish they want, how long they wait, and how hardly ever one of the sea comes. */
final class StrayTest {

    private static final UUID ANNA = new UUID(1, 1);
    private static final UUID OLEK = new UUID(2, 2);
    private static final UUID STRANGER = new UUID(3, 3);

    private static Journal journal(Boat boat, Island... known) {
        Journal journal = new Journal();
        journal.boats.add(boat);
        journal.boat = boat;
        for (Island island : known) {
            journal.sights.add(island.id());
        }
        return journal;
    }

    private static Stray kitten(long seed) {
        Haunt haunt = Haunt.of(Island.PORT).get(Math.floorMod(seed, 8));
        return new Stray(Animal.KOTEK, haunt.x() + 0.5, haunt.y(), haunt.z() + 0.5, 0, seed);
    }

    private static Stray dog(long seed) {
        return new Stray(Animal.PIESEK, 150, Vessel.WATER, 60, 0, seed);
    }

    private static Fish fish(Species species) {
        return Fish.of(species, Optional.empty(), 0.4);
    }

    // ---- where they sit

    @Test
    void everyPlaceCanBeReachedOnFootFromAPier() {
        List<String> wrong = new ArrayList<>();
        Map<Island, Set<HarbourTest.Stand>> reach = new EnumMap<>(Island.class);
        for (Isle.Dock dock : Sea.docks()) {
            reach.computeIfAbsent(dock.island(), key -> new HashSet<>())
                    .addAll(HarbourTest.reach(dock.x(), dock.y(), dock.z()));
        }
        for (Haunt haunt : Haunt.ALL) {
            Set<HarbourTest.Stand> ground = reach.get(haunt.island());
            assertTrue(
                    ground.contains(new HarbourTest.Stand(haunt.x(), haunt.z(), haunt.y())),
                    haunt + " cannot be reached");
            int flat = 0;
            for (int i = 0; i < 9; i++) {
                int x = haunt.x() - 1 + i % 3, z = haunt.z() - 1 + i / 3;
                flat += ground.contains(new HarbourTest.Stand(x, z, haunt.y())) ? 1 : 0;
                for (int up = 0; up < 3; up++) {
                    if (!HarbourTest.free(x, haunt.y() + up, z)) {
                        wrong.add(haunt + " is not free");
                    }
                }
            }
            if (flat < 8) {
                wrong.add(haunt + " is not flat");
            }
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    void nobodyWorksOrDigsWhereTheySit() {
        for (Island island : Island.values()) {
            assertEquals(8, Haunt.of(island).size(), island.label);
        }
        for (Haunt haunt : Haunt.ALL) {
            assertSame(haunt.island(), Sea.zone(haunt.x(), haunt.z()));
            assertFalse(Sea.open(haunt.x(), haunt.z()));
            for (Isle.Stand stand : Sea.stands()) {
                assertTrue(haunt.away(stand.x(), stand.z()) > 7, haunt + " " + stand.role());
            }
            for (Isle.Dock dock : Sea.docks()) {
                assertTrue(haunt.away(dock.x(), dock.z()) > 10, haunt + " is on a pier");
            }
            for (Spot spot : Spot.ALL) {
                assertTrue(spot.away(haunt.x() + 0.5, haunt.z() + 0.5) > 3.5, haunt + " " + spot.id());
            }
            for (Haunt other : Haunt.ALL) {
                assertTrue(other == haunt || haunt.away(other.x() + 0.5, other.z() + 0.5) > 8, haunt + " " + other);
            }
        }
    }

    // ---- what they want

    @Test
    void aBeginnerIsAskedForOrdinaryFishOfThePort() {
        Set<Species> asked = EnumSet.noneOf(Species.class);
        for (long seed = 0; seed < 400; seed++) {
            Species wish = kitten(seed * 7919).ask(ANNA, new Journal(), 0);
            assertSame(Island.PORT, wish.island);
            assertTrue(wish.rarity.compareTo(Rarity.NIEZWYKLA) <= 0, wish.label);
            asked.add(wish);
        }
        assertEquals(15, asked.size(), "all of the common ones");
    }

    @Test
    void whoHasBeenFartherSailsForIt() {
        Set<Island> waters = EnumSet.noneOf(Island.class);
        for (long seed = 0; seed < 300; seed++) {
            Journal captain = journal(Boat.FREGATA, Island.values());
            waters.add(kitten(seed * 7919).ask(ANNA, captain, 0).island);
            // With a raft nobody can sail to the ice, whoever has taken them there.
            Journal guest = journal(Boat.TRATWA, Island.ZATOKA, Island.FIORD);
            assertNotSame(Island.FIORD, kitten(seed * 7919).ask(ANNA, guest, 0).island);
        }
        assertEquals(EnumSet.allOf(Island.class), waters);
        // But who is on the island itself can fish from its shore.
        Set<Island> there = EnumSet.noneOf(Island.class);
        Haunt ice = Haunt.of(Island.FIORD).getFirst();
        for (long seed = 0; seed < 100; seed++) {
            Stray seal = new Stray(Animal.FOKA, ice.x(), ice.y(), ice.z(), 0, seed * 7919);
            there.add(seal.ask(ANNA, journal(Boat.TRATWA, Island.FIORD), 0).island);
        }
        assertTrue(there.contains(Island.FIORD));
    }

    @Test
    void friendsWhoKnowTheSameWatersAreAskedForTheSame() {
        for (long seed = 0; seed < 50; seed++) {
            Stray kitten = kitten(seed * 7919);
            Species first = kitten.ask(ANNA, journal(Boat.KUTER, Island.ZATOKA, Island.FIORD), 0);
            assertSame(first, kitten.ask(OLEK, journal(Boat.KUTER, Island.ZATOKA, Island.FIORD), 60));
            // It does not change its mind, also when the player finds another island meanwhile.
            assertSame(first, kitten.ask(ANNA, journal(Boat.FREGATA, Island.values()), 100));
        }
    }

    @Test
    void theSeaWantsARareFishThatIsNotOnBoardYet() {
        for (long seed = 0; seed < 200; seed++) {
            Journal journal = new Journal();
            journal.land(Island.PORT, fish(Species.KONIK));
            journal.land(Island.PORT, fish(Species.NAJEZKA));
            assertSame(Species.OSMIORNICA, dog(seed * 7919).ask(ANNA, journal, 0));
        }
    }

    // ---- how long they wait

    @Test
    void theClockStartsWhenSomebodySeesWhatItWants() {
        Stray kitten = kitten(5);
        assertEquals(Stray.ALONE, kitten.left(0));
        assertTrue(kitten.over(Stray.ALONE));
        kitten.ask(ANNA, new Journal(), 500);
        assertEquals(Stray.WAITS, kitten.left(500));
        kitten.ask(ANNA, new Journal(), 900);
        assertEquals(200, kitten.left(900), "looking again does not help");
        kitten.ask(OLEK, new Journal(), 1000);
        assertEquals(Stray.WAITS, kitten.left(1000), "somebody new has as much time as the first one");
        kitten.ask(STRANGER, new Journal(), 1500);
        assertEquals(Stray.MOST - 1500, kitten.left(1500), "but it goes some day");
        assertFalse(kitten.over(Stray.MOST - 1));
        assertTrue(kitten.over(Stray.MOST));
    }

    @Test
    void anAnimalOfTheSeaWaitsForThoseWhoFoundIt() {
        Stray dog = dog(5);
        assertTrue(dog.waits(STRANGER));
        Journal anna = new Journal(), olek = new Journal();
        Species wish = dog.ask(ANNA, anna, 100);
        assertEquals(Stray.WAITS_AT_SEA, dog.left(100));
        assertFalse(dog.waits(STRANGER));
        // Everybody aboard finds it together.
        assertSame(wish, dog.ask(OLEK, olek, 100));
        assertTrue(dog.waits(OLEK));
        dog.forget(ANNA, anna);
        assertFalse(dog.waits(STRANGER));
        dog.forget(OLEK, olek);
        assertTrue(dog.waits(STRANGER), "nobody is left who has found it");
        assertTrue(kitten(5).waits(STRANGER));
    }

    // ---- the meal

    @Test
    void theFishIsKeptForItAndThenItComesAlong() {
        Journal journal = new Journal();
        Stray kitten = kitten(3);
        Species wish = kitten.ask(ANNA, journal, 0);
        assertEquals(Optional.empty(), kitten.feed(ANNA, journal));
        Catch first = journal.land(Island.PORT, fish(wish)).fish();
        assertTrue(first.star(), "nobody may buy it");
        assertFalse(journal.land(Island.PORT, fish(wish)).fish().star(), "one is enough");
        Species other = wish == Species.DORSZ ? Species.LESZCZ : Species.DORSZ;
        assertFalse(journal.land(Island.PORT, fish(other)).fish().star());
        Stray.Meal meal = kitten.feed(ANNA, journal).orElseThrow();
        assertEquals(wish.id(), meal.fish().species());
        assertTrue(meal.first() && meal.aboard());
        assertEquals(1, journal.companions.count(Animal.KOTEK));
        assertEquals(2, journal.net.size());
        assertTrue(journal.net.stream().noneMatch(Catch::star), "and the other one may be sold");
        assertEquals(3, journal.value(Stat.SZCZESCIE));
        // Only once, but others get theirs.
        assertFalse(kitten.waits(ANNA));
        assertEquals(Optional.empty(), kitten.feed(ANNA, journal));
        assertFalse(kitten.over(60));
        Journal olek = new Journal();
        kitten.ask(OLEK, olek, 60);
        olek.land(Island.PORT, fish(wish));
        assertTrue(kitten.feed(OLEK, olek).isPresent());
    }

    @Test
    void whatWasOnBoardBeforeCountsToo() {
        Journal journal = new Journal();
        Species wish = kitten(3).ask(ANNA, new Journal(), 0);
        journal.land(Island.PORT, fish(wish));
        assertFalse(journal.net.getFirst().star());
        Stray kitten = kitten(3);
        kitten.ask(ANNA, journal, 0);
        assertTrue(journal.net.getFirst().star());
        assertTrue(kitten.fish(ANNA, journal).isPresent());
        // It has gone: the fish is one like all others again. A star of the player stays.
        kitten.forget(ANNA, journal);
        assertFalse(journal.net.getFirst().star());
        Shop.star(journal, journal.net.getFirst());
        Stray later = kitten(3);
        later.ask(ANNA, journal, 0);
        later.forget(ANNA, journal);
        assertTrue(journal.net.getFirst().star());
    }

    @Test
    void oneOfTheSeaGoesWithOnePlayer() {
        Journal anna = new Journal(), olek = new Journal();
        Stray dog = dog(9);
        Species wish = dog.ask(ANNA, anna, 0);
        dog.ask(OLEK, olek, 0);
        anna.land(Island.PORT, fish(wish));
        olek.land(Island.PORT, fish(wish));
        assertTrue(dog.feed(OLEK, olek).isPresent());
        assertTrue(dog.over(1));
        assertEquals(0, anna.companions.count(Animal.PIESEK));
        assertEquals(1, olek.companions.count(Animal.PIESEK));
    }

    @Test
    void whoHasNinetyNineGetsNoMore() {
        Journal journal = new Journal();
        for (int i = 0; i < Companions.MOST; i++) {
            journal.companions.add(Animal.KOTEK);
        }
        Stray kitten = kitten(3);
        journal.land(Island.PORT, fish(kitten.ask(ANNA, journal, 0)));
        assertEquals(Optional.empty(), kitten.feed(ANNA, journal));
        assertEquals(1, journal.net.size());
    }

    // ---- the fish comes in time

    /** Bites until the fish an animal waits for is on the hook. */
    private static int bites(Journal journal, Species wish, Reach reach, Random random) {
        Knack knack = new Knack();
        for (int bites = 1; ; bites++) {
            if (knack.bite(wish.island, Grounds.of(reach), journal, random)
                            .fish()
                            .species()
                    == wish) {
                return bites;
            }
        }
    }

    @Test
    void nobodyFishesInVain() {
        Random random = new Random(11);
        for (Reach reach : List.of(Reach.BRZEG, Reach.MORZE)) {
            assertBites(new Journal(), Animal.KOTEK, reach, 24, random);
        }
        // With the best rod common fish are rare, but not this one.
        Journal master = journal(Boat.FREGATA, Island.values());
        Shop.give(master, Rod.LEWIATANA);
        assertBites(master, Animal.KOTEK, Reach.MORZE, 28, random);
        assertBites(new Journal(), Animal.PIESEK, Reach.MORZE, 40, random);
        assertBites(master, Animal.PIESEK, Reach.MORZE, 48, random);
    }

    /** Nineteen of twenty players have the fish after so many bites. */
    private static void assertBites(Journal journal, Animal animal, Reach reach, int most, Random random) {
        int late = 0;
        int rounds = 1500;
        for (int round = 0; round < rounds; round++) {
            Stray stray = animal.rare() ? dog(random.nextLong()) : kitten(random.nextLong());
            Species wish = stray.ask(ANNA, journal, 0);
            late += bites(journal, wish, reach, random) > most ? 1 : 0;
            stray.forget(ANNA, journal);
        }
        assertTrue(late < rounds / 20, animal + " " + reach + " " + journal.rod + ": late " + late + " of " + rounds);
    }

    @Test
    void whatIsOnBoardIsNotLuredAnyMore() {
        Journal journal = new Journal();
        Stray kitten = kitten(3);
        Species wish = kitten.ask(ANNA, journal, 0);
        Fish other = fish(wish == Species.DORSZ ? Species.LESZCZ : Species.DORSZ);
        Random random = new Random(4);
        int asked = 0;
        for (int i = 0; i < 6000; i++) {
            asked += journal.companions
                                    .lures(journal.net, Island.PORT, false, other, random)
                                    .species()
                            == wish
                    ? 1
                    : 0;
        }
        assertEquals(1000, asked, 120);
        assertSame(other, journal.companions.lures(journal.net, Island.ZATOKA, false, other, random));
        Fish good = fish(Species.MIECZNIK);
        journal.land(Island.PORT, fish(wish));
        for (int i = 0; i < 200; i++) {
            assertSame(other, journal.companions.lures(journal.net, Island.PORT, false, other, random));
            assertSame(good, journal.companions.lures(List.of(), Island.PORT, false, good, random));
        }
    }

    // ---- how one of the sea comes

    @Test
    void anAnimalOfTheSeaIsVeryRare() {
        Random random = new Random(5);
        double sum = 0;
        int players = 1500;
        for (int player = 0; player < players; player++) {
            int since = 0;
            while (!Stray.comes(since, random)) {
                since++;
            }
            assertTrue(since >= Stray.REST && since <= Stray.SURE);
            sum += since / 3600.0;
        }
        assertEquals(3, sum / players, 0.25, "hours on the open sea");
    }

    @Test
    void itComesIntoSightOnWaterWhereTheBoatCanSail() {
        Random random = new Random(6);
        int without = 0;
        for (int i = 0; i < 400; i++) {
            Boat boat = Boat.values()[i % Boat.values().length];
            double x, z;
            do {
                x = Sea.WEST + random.nextDouble() * (Sea.EAST - Sea.WEST);
                z = Sea.NORTH + random.nextDouble() * (Sea.SOUTH - Sea.NORTH);
            } while (!Sea.open(x, z) || !boat.sails(Sea.zone(x, z).water));
            Optional<Stray.Place> place = Stray.ahead(x, z, random.nextDouble() * 360, boat, random);
            if (place.isEmpty()) {
                without++;
                continue;
            }
            Stray.Place at = place.get();
            double away = Math.hypot(at.x() - x, at.z() - z);
            assertTrue(away > 88 && away < 132, "away " + away);
            assertTrue(boat.sails(Sea.zone(at.x(), at.z()).water));
            assertTrue(Sea.open(at.x(), at.z()) && Sea.inside(at.x(), at.z()));
            assertTrue(Sea.floor(at.x(), at.z()) < Sea.LEVEL - 4);
        }
        assertTrue(without < 60, "no place for " + without + " of 400");
    }

    @Test
    void everyWatersHaveTheirOwn() {
        Random random = new Random(7);
        Set<Animal> seen = EnumSet.noneOf(Animal.class);
        for (Island island : Island.values()) {
            int own = 0;
            for (int i = 0; i < 1000; i++) {
                Animal animal = Animal.drifting(island, random);
                assertTrue(animal.rare());
                assertTrue(animal.island == null || animal.island == island);
                own += animal.island == island ? 1 : 0;
                seen.add(animal);
            }
            assertEquals(750, own, 60);
            assertFalse(Animal.of(island).rare());
        }
        assertEquals(EnumSet.copyOf(Animal.ofTheSea()), seen);
    }

    @Test
    void itNeverEatsAFishWithAStar() {
        Journal journal = new Journal();
        Species wish = kitten(3).ask(ANNA, new Journal(), 0);
        Catch dear = new Catch(
                        wish.id(), Island.PORT, wish.rarity, 9000, 900, Optional.of(Mutation.values()[0]), false, false)
                .star(true);
        journal.net.add(dear);
        Stray kitten = kitten(3);
        kitten.ask(ANNA, journal, 0);
        assertTrue(kitten.precious(ANNA, journal));
        assertEquals(Optional.empty(), kitten.feed(ANNA, journal));
        assertEquals(List.of(dear), journal.net);
        // It still waits for an ordinary one, and that one it gets.
        assertTrue(journal.land(Island.PORT, fish(wish)).fish().star());
        assertFalse(kitten.precious(ANNA, journal));
        assertFalse(kitten.feed(ANNA, journal).orElseThrow().fish().equals(dear));
        assertEquals(List.of(dear), journal.net);
    }
}
