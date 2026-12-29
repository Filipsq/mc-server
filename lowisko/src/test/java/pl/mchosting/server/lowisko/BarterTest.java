package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.lowisko.Barter.Caught;
import pl.mchosting.server.lowisko.Barter.Side;
import pl.mchosting.server.lowisko.Barter.Snag;
import pl.mchosting.server.lowisko.Barter.Tame;
import pl.mchosting.server.lowisko.Barter.Thing;

class BarterTest {

    private static final long TODAY = 20_000;

    private final Journal ala = new Journal();
    private final Journal olek = new Journal();
    private final Barter barter = new Barter(ala, olek, TODAY);

    private static Catch fish(Species species, int share) {
        return new Catch(species.id(), species.island, species.rarity, 500, share, Optional.empty(), true, true);
    }

    private static Catch cheap(int share) {
        return fish(Species.of(Island.PORT, Rarity.ZWYKLA).getFirst(), share);
    }

    private static void rich(Journal journal, long shells) {
        journal.purse = new Purse(shells);
    }

    private static void knows(Journal journal, Island island) {
        journal.sights.add(island.id());
    }

    /** Both say yes as soon as they may, and the time runs out. */
    private boolean done(int from) {
        int now = from + Barter.LOOK;
        assertTrue(barter.agree(barter.one, true, now));
        assertTrue(barter.agree(barter.two, true, now));
        assertFalse(barter.due(now + Barter.CLOCK - 1));
        assertTrue(barter.due(now + Barter.CLOCK));
        return barter.swap(now + Barter.CLOCK);
    }

    @Test
    void anAnimalForShells() {
        ala.companions.add(Animal.PIESEK);
        rich(olek, 8_000);

        assertTrue(barter.lay(barter.one, new Tame(Animal.PIESEK), 0));
        assertTrue(barter.pay(barter.two, 5_000, 0));
        assertTrue(done(0));

        assertFalse(ala.companions.has(Animal.PIESEK));
        assertEquals(5_000, ala.purse.shells());
        assertEquals(1, olek.companions.count(Animal.PIESEK));
        assertEquals(List.of(Animal.PIESEK), olek.companions.aboard(Boat.TRATWA));
        assertEquals(3_000, olek.purse.shells());
    }

    @Test
    void nothingLeavesAnybodyBeforeBothHaveAgreed() {
        ala.companions.add(Animal.KOTEK);
        rich(olek, 900);
        barter.lay(barter.one, new Tame(Animal.KOTEK), 0);
        barter.pay(barter.two, 900, 0);
        barter.agree(barter.one, true, 100);

        assertTrue(barter.seconds(100).isEmpty());
        assertFalse(barter.due(10_000));
        assertTrue(ala.companions.has(Animal.KOTEK));
        assertEquals(900, olek.purse.shells());
    }

    @Test
    void everyChangeTakesBackBothAnswers() {
        ala.companions.add(Animal.PIESEK);
        ala.companions.add(Animal.KOTEK);
        rich(olek, 900);
        barter.lay(barter.one, new Tame(Animal.PIESEK), 0);
        barter.pay(barter.two, 500, 0);
        barter.agree(barter.one, true, 100);
        barter.agree(barter.two, true, 100);
        assertEquals(Optional.of(3), barter.seconds(100));

        // At the last moment there is a kitten instead of the dog.
        barter.take(barter.one, 0, 159);
        barter.lay(barter.one, new Tame(Animal.KOTEK), 159);

        assertFalse(barter.one.agreed());
        assertFalse(barter.two.agreed());
        assertFalse(barter.due(160));
        assertFalse(barter.agree(barter.two, true, 159 + Barter.LOOK - 1), "first they see what is different");
        assertTrue(barter.agree(barter.two, true, 159 + Barter.LOOK));
    }

    @Test
    void oneCanTakeBackTheirYesUntilTheEnd() {
        ala.companions.add(Animal.PIESEK);
        barter.lay(barter.one, new Tame(Animal.PIESEK), 0);
        barter.agree(barter.one, true, 100);
        barter.agree(barter.two, true, 100);

        assertTrue(barter.agree(barter.one, false, 159));
        assertFalse(barter.due(1_000));
    }

    @Test
    void whatIsGoneInTheMeantimeDoesNotChangeHands() {
        Catch herring = cheap(300);
        ala.net.add(herring);
        rich(olek, 100);
        barter.lay(barter.one, new Caught(herring), 0);
        barter.pay(barter.two, 100, 0);
        barter.agree(barter.one, true, 100);
        barter.agree(barter.two, true, 100);
        ala.net.clear();

        assertFalse(barter.swap(160));
        assertEquals(100, olek.purse.shells());
        assertTrue(barter.one.things().isEmpty());
        assertFalse(barter.two.agreed());
    }

    @Test
    void aFishThatIsKeptForSomethingElseByNowIsStillTheSame() {
        Catch herring = cheap(300);
        ala.net.add(herring);
        barter.lay(barter.one, new Caught(herring), 0);
        ala.net.set(0, herring.star(true));

        assertFalse(barter.settle(10));
        assertTrue(done(0));
        assertTrue(ala.net.isEmpty());
        assertEquals(1, olek.net.size());
    }

    @Test
    void nobodyGivesMoreThanTheyHave() {
        ala.companions.add(Animal.KOTEK);
        rich(ala, 50);

        assertTrue(barter.lay(barter.one, new Tame(Animal.KOTEK), 0));
        assertFalse(barter.lay(barter.one, new Tame(Animal.KOTEK), 0));
        assertFalse(barter.lay(barter.one, new Tame(Animal.MIS), 0));
        assertFalse(barter.lay(barter.one, new Caught(cheap(1)), 0));
        barter.pay(barter.one, 1_000, 0);
        assertEquals(50, barter.one.shells());
        barter.pay(barter.one, -1_000, 0);
        assertEquals(0, barter.one.shells());
    }

    @Test
    void oneThatIsStillOnItsWayCannotBeGiven() {
        ala.companions.add(Animal.PIESEK);
        ala.companions.coming = Animal.PIESEK;

        assertFalse(barter.lay(barter.one, new Tame(Animal.PIESEK), 0));
        assertTrue(barter.one.rest().isEmpty());
    }

    @Test
    void thereAreOnlySoManyPlaces() {
        for (int i = 0; i < 10; i++) {
            ala.net.add(cheap(i));
        }
        for (int i = 0; i < Barter.THINGS; i++) {
            assertTrue(barter.lay(barter.one, barter.one.rest().getFirst(), 0));
        }
        assertFalse(barter.lay(barter.one, barter.one.rest().getFirst(), 0));
        assertEquals(2, barter.one.rest().size());
    }

    @Test
    void nothingForNothingIsNoTrade() {
        assertEquals(Optional.of(Snag.NOTHING), barter.problem().map(Barter.Problem::snag));
        assertFalse(barter.agree(barter.one, true, 100));
    }

    @Test
    void fishNeedRoomOnBoard() {
        while (!olek.full()) {
            olek.net.add(cheap(olek.net.size()));
        }
        ala.net.add(cheap(900));
        barter.lay(barter.one, new Caught(ala.net.getFirst()), 0);

        assertEquals(Optional.of(new Barter.Problem(barter.two, Snag.ROOM, 0)), barter.problem());

        // Fish for fish always fits.
        barter.lay(barter.two, new Caught(olek.net.getFirst()), 0);
        assertTrue(barter.problem().isEmpty());
    }

    @Test
    void thePelicanTakesItsRoomAlong() {
        olek.companions.add(Animal.PELIKAN);
        while (!olek.full()) {
            olek.net.add(cheap(olek.net.size()));
        }
        int with = olek.room();
        olek.net.removeLast();
        ala.net.add(cheap(900));
        barter.lay(barter.one, new Caught(ala.net.getFirst()), 0);
        assertTrue(barter.problem().isEmpty());

        barter.lay(barter.two, new Tame(Animal.PELIKAN), 0);
        assertEquals(Optional.of(Snag.ROOM), barter.problem().map(Barter.Problem::snag));
        assertEquals(with, olek.room());
    }

    @Test
    void aRichFriendGivesOnlySoMuchADay() {
        rich(ala, 1_000_000);
        long most = Allowance.most(Island.PORT);
        barter.pay(barter.one, most + 1, 0);
        assertEquals(Optional.of(new Barter.Problem(barter.two, Snag.LIMIT, most)), barter.problem());

        barter.pay(barter.one, -1, 0);
        assertTrue(done(0));
        assertEquals(most, olek.purse.shells());

        Barter again = new Barter(ala, olek, TODAY);
        again.pay(again.one, 1, 0);
        assertEquals(Optional.of(Snag.LIMIT), again.problem().map(Barter.Problem::snag));

        Barter tomorrow = new Barter(ala, olek, TODAY + 1);
        tomorrow.pay(tomorrow.one, most, 0);
        assertTrue(tomorrow.problem().isEmpty());
    }

    @Test
    void aBoatFromAFriendOpensNoBiggerGift() {
        rich(ala, 1_000_000);
        barter.pay(barter.one, Allowance.most(Island.PORT), 0);
        assertTrue(done(0));
        knows(olek, Island.MIASTO);
        assertEquals(0, Journal.read(olek.write()).journal().allowance.left(TODAY, olek.farthest()));
        assertEquals(Allowance.most(Island.MIASTO), olek.allowance.left(TODAY + 1, olek.farthest()));
    }

    @Test
    void whoHasSeenMoreMayGetMore() {
        assertEquals(5_000, Allowance.most(Island.PORT));
        assertEquals(200_000, Allowance.most(Island.MIASTO));

        rich(ala, 1_000_000);
        knows(olek, Island.MIASTO);
        barter.pay(barter.one, 200_000, 0);
        assertTrue(barter.problem().isEmpty());
    }

    @Test
    void aFairPriceForAFishDoesNotCount() {
        knows(ala, Island.PORT);
        Catch rare = fish(Species.of(Island.MIASTO, Rarity.MITYCZNA).getFirst(), 1_000);
        assertTrue(rare.value() > Allowance.most(Island.PORT));
        ala.net.add(rare);
        rich(olek, 10_000_000);
        barter.lay(barter.one, new Caught(rare), 0);
        barter.pay(barter.two, rare.value(), 0);
        assertTrue(done(0));
        assertEquals(Allowance.most(Island.PORT), ala.allowance.left(TODAY, Island.PORT));
    }

    @Test
    void aFishOfSomebodyElseIsNoRecord() {
        Species kind = Species.of(Island.PORT, Rarity.ZWYKLA).getFirst();
        ala.net.add(fish(kind, 700).star(true));
        olek.companions.want(olek.net, kind);
        barter.lay(barter.one, new Caught(ala.net.getFirst()), 0);
        assertTrue(done(0));

        Catch got = olek.net.getFirst();
        assertFalse(got.first());
        assertFalse(got.best());
        assertTrue(got.star(), "an animal waits for it");
        assertEquals(0, olek.caught);
        assertTrue(olek.album.page(kind.page()).isEmpty());

        olek.companions.forget(olek.net, kind);
        assertFalse(olek.net.getFirst().star());
    }

    @Test
    void theDayIsSaved() {
        ala.allowance.add(TODAY, 700, Island.PORT);
        Journal read = Journal.read(ala.write()).journal();
        assertEquals(Allowance.most(Island.PORT) - 700, read.allowance.left(TODAY, Island.PORT));
        assertEquals(
                Allowance.most(Island.PORT) - 700,
                read.allowance.left(TODAY - 1, Island.PORT),
                "a clock that is set back");
        assertEquals(Allowance.most(Island.PORT), read.allowance.left(TODAY + 1, Island.PORT));
    }

    /** Whatever the two do, nothing comes from nowhere and nothing is lost. */
    @Test
    void nothingIsLostAndNothingIsDoubled() {
        Random random = new Random(7);
        List<Species> kinds = Species.of(Island.PORT, Rarity.ZWYKLA);
        int swaps = 0;
        for (int round = 0; round < 400; round++) {
            Journal one = new Journal();
            Journal two = new Journal();
            for (Journal journal : List.of(one, two)) {
                rich(journal, random.nextInt(20_000));
                for (Animal animal : Animal.values()) {
                    for (int i = random.nextInt(4); i > 0; i--) {
                        journal.companions.add(animal);
                    }
                }
                for (int i = random.nextInt(journal.room() + 1); i > 0; i--) {
                    journal.net.add(fish(kinds.get(random.nextInt(kinds.size())), random.nextInt(3) * 100));
                }
            }
            List<String> before = all(one, two);
            Barter wild = new Barter(one, two, TODAY);
            for (int now = 0; now < 3_000; now += 1 + random.nextInt(30)) {
                Side side = random.nextBoolean() ? wild.one : wild.two;
                List<Thing> rest = side.rest();
                switch (random.nextInt(12)) {
                    case 0 -> {
                        if (!rest.isEmpty()) {
                            wild.lay(side, rest.get(random.nextInt(rest.size())), now);
                        }
                    }
                    case 1 -> wild.take(side, random.nextInt(Barter.THINGS), now);
                    case 2 -> wild.pay(side, random.nextInt(4_000) - 2_000, now);
                    case 3 -> wild.agree(side, false, now);
                    default -> wild.agree(side, true, now);
                }
                if (wild.due(now) && wild.swap(now)) {
                    swaps++;
                    break;
                }
            }
            assertEquals(before, all(one, two));
            assertTrue(one.net.size() <= Math.max(one.room(), Journal.MOST));
        }
        assertTrue(swaps > 100);
    }

    private static List<String> all(Journal one, Journal two) {
        List<String> all = new ArrayList<>();
        all.add("shells " + (one.purse.shells() + two.purse.shells()));
        for (Animal animal : Animal.values()) {
            all.add(animal + " " + (one.companions.count(animal) + two.companions.count(animal)));
        }
        List<Catch> fish = new ArrayList<>(one.net);
        fish.addAll(two.net);
        fish.stream()
                .map(caught -> caught.species() + " " + caught.share())
                .sorted(Comparator.naturalOrder())
                .forEach(all::add);
        return all;
    }
}
