package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/** The dishes of the tavern: who gets which orders, which fish go into them and what they bring. */
final class TavernTest {

    private static final long TODAY = 20_814;

    private final Random random = new Random(7);

    /** Somebody who has done the first tasks and knows these islands besides the port. */
    private static Journal player(Island... islands) {
        Journal journal = new Journal();
        journal.schooling.course().finish();
        journal.tasks = Tasks.First.values().length;
        Shop.give(journal, Tasks.FIRST_ROD);
        journal.sights.add(Island.PORT.id());
        for (Island island : islands) {
            journal.sights.add(island.id());
        }
        journal.bag = Bag.values()[Bag.values().length - 1];
        return journal;
    }

    private static Catch fish(Species species, int share, Optional<Mutation> mutation) {
        return new Catch(species.id(), species.island, species.rarity, 1000, share, mutation, false, false);
    }

    private static Catch fish(Species species) {
        return fish(species, 200, Optional.empty());
    }

    /** The first day after {@code from} on which the player has the wanted dish at a place. */
    private static long day(Journal journal, int place, Dish.Want want, long from) {
        long day = from;
        while (!Tavern.refresh(journal, day)
                || journal.tavern.orders().get(place).dish().want != want) {
            day++;
        }
        return day;
    }

    private static List<Species> alike(Species species) {
        return Species.of(species.island, species.rarity).stream()
                .filter(other -> other != species)
                .toList();
    }

    // ---- the orders of a day

    @Test
    void theCookWaitsUntilTheFirstTasksAreDone() {
        Journal journal = new Journal();
        assertFalse(Tavern.refresh(journal, TODAY));
        assertTrue(journal.tavern.orders().isEmpty());
        journal.tasks = Tasks.First.values().length;
        assertFalse(Tavern.refresh(journal, TODAY), "the first dish is part of the lesson");
        journal.schooling.course().finish();
        assertTrue(Tavern.refresh(journal, TODAY));
        assertEquals(3, journal.tavern.open());
    }

    /** One easy soup of any fish of the port, and with the next day the three dishes everybody has. */
    @Test
    void whoStillLearnsCooksOneSoupFirst() {
        Journal journal = new Journal();
        journal.net.add(fish(Species.OKON));
        journal.net.add(fish(Species.REKIN).star(true));
        Tavern.first(journal);
        Tavern.first(journal);
        assertEquals(1, journal.tavern.orders().size());
        assertTrue(journal.net.getFirst().ordered(), "sell all leaves it for the cook");
        assertEquals(1, Tavern.plan(journal).getFirst().size(), "the fish with the star is not for him");
        assertTrue(Tavern.give(journal, 0, random).isEmpty());
        for (Species species : List.of(Species.MAKRELA, Species.KONIK, Species.FLADRA, Species.DORSZ)) {
            journal.net.add(fish(species));
        }
        assertTrue(Tavern.ready(journal));
        assertTrue(Tavern.give(journal, 0, random).isPresent());
        assertEquals(1, journal.net.size());
        assertEquals(1, journal.tavern.dishes());
        assertEquals(1, journal.tavern.stamps());
        Tavern.first(journal);
        assertEquals(0, journal.tavern.open(), "only one of them");
        journal.tasks = Tasks.First.values().length;
        assertTrue(Tavern.refresh(journal, TODAY));
        assertEquals(3, journal.tavern.open());
    }

    /** Somebody can have the fish before the cook asks for them: "sell all" must not take them then. */
    @Test
    void fishThatWereOnBoardBeforeTheOrdersWaitForTheCookToo() {
        Journal journal = player();
        for (int i = 0; i < 5; i++) {
            Species.of(Island.PORT).forEach(species -> journal.net.add(fish(species)));
        }
        assertTrue(Tavern.refresh(journal, TODAY));
        List<Catch> kept = Tavern.plan(journal).stream().flatMap(List::stream).toList();
        assertFalse(kept.isEmpty());
        assertTrue(kept.stream().allMatch(Catch::ordered));
        assertEquals(kept.size(), journal.net.stream().filter(Catch::ordered).count(), "and no others");
    }

    @Test
    void everyDayHasItsOwnOrdersAndTheClockCannotBringThemBack() {
        Journal journal = player();
        assertTrue(Tavern.refresh(journal, TODAY));
        List<Tavern.Order> first = journal.tavern.orders();
        assertFalse(Tavern.refresh(journal, TODAY), "only once a day");
        assertFalse(Tavern.refresh(journal, TODAY - 5));
        assertEquals(first, journal.tavern.orders());
        assertTrue(Tavern.refresh(journal, TODAY + 1));
        assertNotEquals(first, journal.tavern.orders());
    }

    @Test
    void friendsWhoKnowTheSameIslandsHaveTheSameOrders() {
        Journal one = player(Island.ZATOKA);
        Journal other = player(Island.ZATOKA);
        other.purse = new Purse(123_456);
        Tavern.refresh(one, TODAY);
        Tavern.refresh(other, TODAY);
        assertEquals(one.tavern.orders(), other.tavern.orders());
    }

    /** Over some months every dish is cooked and every island but the farthest has its turn. */
    @Test
    void allDishesAndAllOldIslandsHaveTheirTurn() {
        Journal journal = player(Island.ZATOKA, Island.FIORD, Island.WULKAN);
        Set<Dish> dishes = EnumSet.noneOf(Dish.class);
        Set<Species> species = new HashSet<>();
        Map<Island, Integer> islands = new TreeMap<>();
        for (int day = 0; day < 365; day++) {
            assertTrue(Tavern.refresh(journal, TODAY + day));
            List<Tavern.Order> orders = journal.tavern.orders();
            assertEquals(3, orders.size());
            orders.forEach(order -> dishes.add(order.dish()));
            assertEquals(Dish.Want.WYSPA, orders.get(0).dish().want);
            assertEquals(orders.get(0).island(), orders.get(1).species().island, "one trip is enough for both");
            assertTrue(orders.get(1).species().rarity.compareTo(Rarity.NIEZWYKLA) <= 0);
            species.add(orders.get(1).species());
            islands.merge(orders.get(0).island(), 1, Integer::sum);
        }
        assertEquals(EnumSet.allOf(Dish.class), dishes);
        assertEquals(Set.of(Island.PORT, Island.ZATOKA, Island.FIORD), islands.keySet());
        islands.values().forEach(days -> assertTrue(days > 80, islands.toString()));
        assertTrue(species.size() > 40, species.size() + " kinds");
    }

    @Test
    void whoKnowsOnlyThePortFishesThere() {
        Journal journal = player();
        for (int day = 0; day < 40; day++) {
            Tavern.refresh(journal, TODAY + day);
            assertEquals(Island.PORT, journal.tavern.orders().getFirst().island());
        }
    }

    // ---- which fish go into a dish

    @Test
    void aFishOnlyGoesIntoOneDish() {
        Journal journal = player();
        day(journal, 2, Dish.Want.RZADKIE, TODAY);
        Species wanted = journal.tavern.orders().get(1).species();
        int count = journal.tavern.orders().get(1).count();
        for (int i = 0; i < count; i++) journal.net.add(fish(wanted));
        for (int i = 0; i < 3; i++) journal.net.add(fish(Species.KONIK));
        journal.net.add(fish(alike(wanted).getFirst()));
        List<List<Catch>> plan = Tavern.plan(journal);
        assertEquals(1, plan.get(0).size(), "the others are for the harder dishes");
        assertEquals(count, plan.get(1).size());
        assertEquals(3, plan.get(2).size());
    }

    @Test
    void theCookNeverTakesAFishWithAStar() {
        Journal journal = player();
        day(journal, 2, Dish.Want.WIELKA, TODAY);
        journal.net.add(fish(Species.PLASZCZKA, 950, Optional.empty()));
        journal.net.add(fish(Species.KARP));
        journal.net.add(fish(Species.SLEDZ).star(true));
        assertTrue(
                Tavern.plan(journal).stream().allMatch(List::isEmpty),
                Tavern.plan(journal).toString());
    }

    /** One with a mutation always has a star; the dish that asks for one takes the cheapest. */
    @Test
    void aDishWithAMutationTakesTheCheapestOne() {
        Journal journal = player();
        day(journal, 2, Dish.Want.MUTACJA, TODAY);
        journal.net.add(fish(Species.MIECZNIK, 500, Optional.of(Mutation.WIDMOWA)));
        journal.net.add(fish(Species.SLEDZ, 500, Optional.of(Mutation.BLYSZCZACA)));
        journal.net.add(fish(Species.SUM, 500, Optional.of(Mutation.ZLOTA)));
        assertEquals(List.of(journal.net.get(1)), Tavern.plan(journal).get(2));
    }

    @Test
    void whatADishLacksStaysOnBoardWhenAllIsSold() {
        Journal journal = player();
        day(journal, 2, Dish.Want.MUTACJA, TODAY);
        Species wanted = journal.tavern.orders().get(1).species();
        int count = journal.tavern.orders().get(1).count();
        for (int i = 0; i < 12; i++) {
            journal.land(Island.PORT, Fish.of(wanted, Optional.empty(), random));
        }
        int kept = 5 + count;
        assertEquals(kept, journal.net.stream().filter(fish -> fish.ordered()).count());
        Shop.Receipt receipt = Shop.sellAll(journal);
        assertEquals(12 - kept, receipt.sold());
        assertEquals(kept, receipt.kept());
        assertEquals(0, Shop.worth(journal));
        // A click sets one free, and the next one keeps it for the player.
        Catch one = journal.net.getFirst();
        Shop.star(journal, one);
        assertFalse(journal.net.getFirst().stays());
        Shop.star(journal, journal.net.getFirst());
        assertTrue(journal.net.getFirst().star());
        assertFalse(journal.net.getFirst().ordered());
    }

    /** The player hears of a fish for the cook when a dish has waited for it, and never of one too many. */
    @Test
    void aLandedFishBringsADishCloserUntilItIsWhole() {
        Journal journal = player();
        day(journal, 2, Dish.Want.WIELKA, TODAY);
        Species wanted = journal.tavern.orders().get(1).species();
        int count = journal.tavern.orders().get(1).count();
        for (int i = 0; i < 9; i++) {
            Journal.Haul haul = journal.land(Island.PORT, new Fish(wanted, wanted.lightest, Optional.empty()));
            OptionalInt closer = Tavern.closer(journal, haul.fish());
            assertEquals(
                    i < count ? OptionalInt.of(1) : i < count + 5 ? OptionalInt.of(0) : OptionalInt.empty(), closer);
            assertEquals(i >= count - 1, Tavern.ready(journal));
        }
    }

    /** With nothing on board nothing is ready, and neither is what was served. */
    @Test
    void anEmptyBoardIsNotReady() {
        Journal journal = player();
        assertFalse(Tavern.ready(journal));
        Tavern.refresh(journal, TODAY);
        assertFalse(Tavern.ready(journal));
        feast(journal);
        assertEquals(0, journal.tavern.open());
        assertFalse(Tavern.ready(journal));
    }

    @Test
    void nothingIsKeptForTheOrdersOfYesterday() {
        Journal journal = player(Island.ZATOKA, Island.FIORD);
        Tavern.refresh(journal, TODAY);
        Species wanted = journal.tavern.orders().get(1).species();
        journal.land(Island.PORT, Fish.of(wanted, Optional.empty(), random));
        assertTrue(journal.net.getFirst().ordered());
        for (int day = 1; day < 20; day++) {
            Tavern.refresh(journal, TODAY + day);
            Catch fish = journal.net.getFirst();
            assertTrue(!fish.ordered() || journal.tavern.orders().stream().anyMatch(order -> order.fits(fish)));
        }
        assertFalse(journal.net.getFirst().ordered());
    }

    @Test
    void theAquariumTakesAFishFromTheCook() {
        Journal journal = player();
        Tavern.refresh(journal, TODAY);
        journal.home.stage = Stage.MOST;
        journal.land(Island.PORT, Fish.of(journal.tavern.orders().get(1).species(), Optional.empty(), random));
        assertTrue(Aquarium.put(journal, journal.net.getFirst()));
        assertFalse(journal.home.fish.getFirst().ordered());
    }

    // ---- what a dish brings

    @Test
    void aDishBringsThePriceOfItsFishATipAndAStamp() {
        Journal journal = player(Island.ZATOKA);
        Tavern.refresh(journal, TODAY);
        Tavern.Order order = journal.tavern.orders().getFirst();
        assertEquals(Optional.empty(), Tavern.give(journal, 0, random), "nothing on board");
        Species small = Species.of(order.island()).getFirst();
        for (int i = 0; i < order.count(); i++) {
            assertEquals(Optional.empty(), Tavern.give(journal, 0, random));
            journal.net.add(fish(small));
        }
        long price = order.count() * Shop.pays(journal, journal.net.getFirst());
        long tip = Track.ZATOKA.prize * order.dish().want.tip / 100;
        assertEquals(price + tip, Tavern.pays(journal, order, journal.net));
        Tavern.Served served = Tavern.give(journal, 0, random).orElseThrow();
        assertEquals(price, served.price());
        assertEquals(tip, served.tip());
        assertEquals(price + tip, journal.purse.shells());
        assertEquals(order.count(), journal.sold);
        assertTrue(journal.net.isEmpty());
        assertEquals(1, journal.tavern.stamps());
        assertEquals(1, journal.tavern.dishes());
        assertEquals(2, journal.tavern.open());
        for (int i = 0; i < order.count(); i++) journal.net.add(fish(small));
        assertEquals(Optional.empty(), Tavern.give(journal, 0, random), "every dish is served once a day");
    }

    /** Gives fish for all dishes of a day. */
    private void feast(Journal journal) {
        for (int i = 0; i < 3; i++) {
            Tavern.Order order = journal.tavern.orders().get(i);
            for (int k = 0; k < order.count(); k++) {
                journal.net.add(
                        switch (order.dish().want) {
                            case WYSPA -> fish(Species.of(order.island()).getFirst());
                            case GATUNEK -> fish(order.species());
                            case RZADKIE -> fish(Species.KONIK);
                            case EPICKA -> fish(Species.MIECZNIK);
                            case WIELKA -> fish(Species.SLEDZ, 950, Optional.empty());
                            case MUTACJA -> fish(Species.SLEDZ, 100, Optional.of(Mutation.LODOWA));
                        });
            }
            assertTrue(Tavern.give(journal, i, random).isPresent(), order.toString());
        }
        journal.net.clear();
    }

    @Test
    void threeFullDaysAreATreasureMap() {
        Journal journal = player();
        for (int day = 0; day < 3; day++) {
            assertTrue(journal.hoard.maps.isEmpty());
            Tavern.refresh(journal, TODAY + day);
            feast(journal);
        }
        assertEquals(1, journal.hoard.maps.size());
        assertEquals(0, journal.tavern.stamps());
        assertEquals(9, journal.tavern.dishes());
    }

    @Test
    void aFullCardWaitsForRoomForTheMap() {
        Journal journal = player();
        while (!journal.hoard.full()) Loot.map(journal, random);
        for (int day = 0; day < 4; day++) {
            Tavern.refresh(journal, TODAY + day);
            feast(journal);
        }
        assertEquals(12, journal.tavern.stamps());
        assertEquals(Optional.empty(), Tavern.map(journal, random));
        journal.hoard.maps.removeFirst();
        assertTrue(Tavern.map(journal, random).isPresent());
        assertEquals(3, journal.tavern.stamps());
        assertEquals(Optional.empty(), Tavern.map(journal, random));
    }

    // ---- how much of it there is

    /** Bites until everything for one dish is on board. */
    private int bites(Journal journal, int place) {
        Tavern.Order order = journal.tavern.orders().get(place);
        Island waters = order.island() == null ? journal.farthest() : order.island();
        Knack knack = new Knack();
        journal.net.clear();
        int bites = 0;
        while (Tavern.plan(journal).get(place).size() < order.count()) {
            if (journal.full()) {
                Shop.sellAll(journal);
            }
            journal.land(waters, knack.bite(waters, journal, random).fish());
            bites++;
        }
        return bites;
    }

    /** No dish takes for ever: five to thirty bites on average, for somebody without any luck. */
    @Test
    void everyDishIsAFewMinutesOfFishing() {
        for (Dish.Want want : Dish.Want.values()) {
            int place = want == Dish.Want.WYSPA ? 0 : want == Dish.Want.GATUNEK ? 1 : 2;
            double all = 0;
            for (int i = 0; i < 300; i++) {
                Journal journal = player();
                day(journal, place, want, TODAY + i);
                all += bites(journal, place);
            }
            double average = all / 300;
            assertTrue(average >= 5 && average <= 30, want + ": " + average + " bites");
        }
    }

    /** All tips of a day are less than ten minutes of fishing at the farthest island, and more than five. */
    @Test
    void theTipsAreABonusAndNoShortCut() {
        for (Island island : Island.values()) {
            Journal journal = player(island);
            for (int day = 0; day < 30; day++) {
                Tavern.refresh(journal, TODAY + day);
                long tips = journal.tavern.orders().stream()
                        .mapToLong(order -> Tavern.tip(journal, order))
                        .sum();
                assertTrue(tips < Track.of(island).prize && tips > Track.of(island).prize / 2, island + ": " + tips);
            }
        }
    }

    /** Whoever is asked for a fish gets it sooner, and nothing else about the bites changes. */
    @Test
    void theWantedFishBitesMoreOftenButNoRarerOnes() {
        Journal journal = player();
        long day = TODAY;
        do {
            Tavern.refresh(journal, ++day);
        } while (journal.tavern.orders().get(1).species().rarity != Rarity.NIEZWYKLA);
        Species wanted = journal.tavern.orders().get(1).species();
        Map<Rarity, Integer> before = new TreeMap<>();
        Map<Rarity, Integer> after = new TreeMap<>();
        int came = 0;
        for (int i = 0; i < 60_000; i++) {
            Fish fish = Fish.roll(Island.PORT, Luck.roll(random, 0, 0), random);
            Fish now = Tavern.lures(journal, fish, random);
            assertEquals(fish.share(), now.share(), 1e-9);
            assertEquals(fish.mutation(), now.mutation());
            before.merge(fish.species().rarity, 1, Integer::sum);
            after.merge(now.species().rarity, 1, Integer::sum);
            came += now.species() == wanted ? 1 : 0;
        }
        assertEquals(before, after);
        double share = came / (double) after.get(Rarity.NIEZWYKLA);
        assertEquals(1 / 6.0 + 5 / 6.0 / Tavern.HELP, share, 0.02);
        journal.net.add(fish(wanted));
        for (int i = 0; i < 1000; i++) {
            Fish fish = Fish.roll(Island.PORT, Rarity.NIEZWYKLA, random);
            assertEquals(fish, Tavern.lures(journal, fish, random), "it is on board already");
        }
    }

    // ---- saved and read

    @Test
    void theOrdersAndTheStampsAreSaved() {
        Journal journal = player(Island.ZATOKA, Island.FIORD);
        for (int day = 0; day < 2; day++) {
            Tavern.refresh(journal, TODAY + day);
            feast(journal);
        }
        Tavern.refresh(journal, TODAY + 2);
        Species wanted = journal.tavern.orders().get(1).species();
        journal.land(Island.PORT, Fish.of(wanted, Optional.empty(), random));
        Journal.Read read = Journal.read(journal.write());
        assertFalse(read.damaged());
        assertEquals(journal.tavern.orders(), read.journal().tavern.orders());
        assertEquals(6, read.journal().tavern.stamps());
        assertEquals(6, read.journal().tavern.dishes());
        assertEquals(journal.net, read.journal().net);
        assertTrue(read.journal().net.getFirst().ordered());
        assertFalse(Tavern.refresh(read.journal(), TODAY + 2), "the day is known");
    }

    @Test
    void anOldJournalHasNoTavernYet() {
        Journal journal = player();
        String text = journal.write().replaceFirst(",\"tavern\":\\{[^}]*}", "");
        assertFalse(text.contains("tavern"));
        Journal.Read read = Journal.read(text);
        assertFalse(read.damaged());
        assertTrue(Tavern.refresh(read.journal(), TODAY));
    }

    @Test
    void aBrokenOrderIsLeftOut() {
        Journal journal = player();
        Tavern.refresh(journal, TODAY);
        String text = journal.write();
        String dish = journal.tavern.orders().get(1).dish().name().toLowerCase(java.util.Locale.ROOT);
        for (String broken : List.of("\"dish\":\"x\"", "\"dish\":\"zupa\"", "\"dish\":7")) {
            Journal.Read read = Journal.read(text.replace("\"dish\":\"" + dish + "\"", broken));
            assertTrue(read.damaged(), broken);
            assertEquals(2, read.journal().tavern.orders().size(), broken);
        }
    }
}
