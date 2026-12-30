package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Groundbait, what it is thrown with, the bags and what a place of the sea does for a float. */
final class GroundbaitTest {

    private static final int MINUTES = 900;

    /** Those that call fish; one for every island. */
    private static final List<Groundbait> CALLS =
            Arrays.stream(Groundbait.values()).filter(kind -> !kind.calms()).toList();

    /** Whoever uses the kind made for their waters has more shells at the end, but nobody has to. */
    @Test
    void everyKindPaysOffInItsOwnWatersAndNoneIsAMust() throws IOException {
        Files.createDirectories(Path.of("build/rozwoj"));
        Files.writeString(Path.of("build/rozwoj/zaneta.txt"), GroundbaitSim.table(MINUTES / 3));
        for (Groundbait kind : CALLS) {
            Island island = kind.island;
            Thrower tool = GroundbaitSim.TOOLS.get(island.ordinal());
            GroundbaitSim.Rates own = GroundbaitSim.rates(island, kind, tool, MINUTES);
            assertTrue(own.gain() > -3 && own.gain() < 55, kind + " in its waters: " + own.gain() + "%");
            if (island != Island.PORT) {
                Island before = Island.values()[island.ordinal() - 1];
                double early = GroundbaitSim.rates(before, kind, GroundbaitSim.TOOLS.get(before.ordinal()), MINUTES)
                        .gain();
                assertTrue(early < own.gain() - 5, kind + " too early: " + early + "%");
            }
        }
    }

    @Test
    void everyKindAndEveryToolIsBetterThanTheOneBefore() {
        for (int i = 1; i < CALLS.size(); i++) {
            Groundbait before = CALLS.get(i - 1);
            Groundbait kind = CALLS.get(i);
            assertTrue(kind.luck > before.luck && kind.speed >= before.speed && kind.heft >= before.heft, kind.label);
            assertTrue(kind.price > 3 * before.price, kind.label);
        }
        for (int i = 1; i < Thrower.values().length; i++) {
            Thrower before = Thrower.values()[i - 1];
            Thrower tool = Thrower.values()[i];
            assertEquals(Optional.of(tool), before.next());
            assertTrue(tool.reach > before.reach && tool.radius > before.radius && tool.seconds > before.seconds);
            // Every one makes a portion last longer.
            assertTrue(tool.seconds * before.portions > before.seconds * tool.portions, tool.label);
            assertTrue(tool.price > before.price, tool.label);
        }
        for (int i = 1; i < Bag.values().length; i++) {
            Bag before = Bag.values()[i - 1];
            Bag bag = Bag.values()[i];
            assertEquals(Optional.of(bag), before.next());
            assertTrue(bag.fish > before.fish && bag.price > 3 * before.price, bag.label);
        }
        assertEquals(Optional.empty(), Bag.SKRZYNIA.next());
        assertEquals(Optional.empty(), Thrower.LODKA.next());
    }

    @Test
    void onTheWayThroughTheGameEveryBoatHasMoreRoomAndIceMakesMoreOfIt() {
        int before = 0;
        for (Boat boat : List.of(Boat.TRATWA, Boat.LODZ, Boat.KUTER, Boat.PAROWIEC, Boat.FREGATA)) {
            assertTrue(boat.hold > before, boat.label);
            before = boat.hold;
        }
        for (Boat boat : Boat.values()) {
            assertEquals(boat.hold, boat.holds(0));
            for (int level = 1; level <= Upgrade.LADOWNIA.most(); level++) {
                // A hold for three or four fish is too small to grow with every level.
                assertTrue(boat.hold < 5 || boat.holds(level) > boat.holds(level - 1), boat.label + " " + level);
                assertFalse(Upgrade.LADOWNIA.step(level).isEmpty());
            }
            assertEquals(2 * boat.hold, boat.holds(Upgrade.LADOWNIA.most()));
        }
        assertEquals("", Upgrade.LADOWNIA.step(0));
        assertEquals("", Upgrade.NAPED.step(2));
    }

    @Test
    void theShopSellsStepByStep() {
        Journal journal = new Journal();
        assertEquals(Shop.Answer.OWNED, Shop.buy(journal, Bag.TORBA));
        assertEquals(Shop.Answer.NOT_SOLD, Shop.buy(journal, Bag.KOSZ));
        assertEquals(Shop.Answer.POOR, Shop.buy(journal, Bag.WIADRO));
        journal.purse = new Purse(Bag.WIADRO.price + 1);
        assertEquals(Shop.Answer.DONE, Shop.buy(journal, Bag.WIADRO));
        assertEquals(1, journal.purse.shells());
        assertEquals(Bag.WIADRO.fish + Boat.TRATWA.hold, journal.room());
        assertEquals(Shop.Answer.OWNED, Shop.buy(journal, Bag.WIADRO));

        assertEquals(Shop.Answer.OWNED, Shop.buy(journal, Thrower.REKA));
        assertEquals(Shop.Answer.NOT_SOLD, Shop.buy(journal, Thrower.RAKIETA));
        assertEquals(Shop.Answer.POOR, Shop.buy(journal, Thrower.PROCA));
        journal.purse = new Purse(Thrower.PROCA.price);
        assertEquals(Shop.Answer.DONE, Shop.buy(journal, Thrower.PROCA));
        assertEquals(Thrower.PROCA, journal.pantry.thrower);
        assertEquals(0, journal.purse.shells());

        assertEquals(Shop.Answer.POOR, Shop.buy(journal, Groundbait.KULE));
        journal.purse = new Purse(Shop.pack(Groundbait.OKRUSZKI) * 100);
        int packs = 0;
        while (Shop.buy(journal, Groundbait.OKRUSZKI) == Shop.Answer.DONE) packs++;
        assertEquals(Pantry.MOST / Pantry.PACK, packs);
        assertEquals(Shop.Answer.OWNED, Shop.buy(journal, Groundbait.OKRUSZKI));
        assertEquals(Shop.pack(Groundbait.OKRUSZKI) * (100 - packs), journal.purse.shells());
        assertEquals(packs * Pantry.PACK, journal.pantry.left(Groundbait.OKRUSZKI));
    }

    @Test
    void aCircleTakesItsPortionsAndTheBestOtherKindIsNext() {
        Pantry pantry = new Pantry();
        assertTrue(pantry.empty());
        assertFalse(pantry.ready());
        assertFalse(pantry.turn());
        pantry.add(Groundbait.OKRUSZKI, 3);
        pantry.add(Groundbait.MGIELKA, 1);
        pantry.add(Groundbait.KULE, 5);
        assertTrue(pantry.ready());
        // Around and around, but only through what is there.
        assertTrue(pantry.turn());
        assertEquals(Groundbait.MGIELKA, pantry.chosen);
        assertTrue(pantry.turn());
        assertEquals(Groundbait.KULE, pantry.chosen);
        assertTrue(pantry.turn());
        assertEquals(Groundbait.OKRUSZKI, pantry.chosen);
        pantry.turn();
        pantry.take();
        assertEquals(0, pantry.left(Groundbait.MGIELKA));
        assertEquals(Groundbait.KULE, pantry.chosen);
        // The little boat needs more than one.
        pantry.throwers.add(Thrower.LODKA);
        pantry.thrower = Thrower.LODKA;
        pantry.take();
        assertEquals(5 - Thrower.LODKA.portions, pantry.left(Groundbait.KULE));
        pantry.take();
        assertEquals(1, pantry.left(Groundbait.KULE));
        assertFalse(pantry.ready());
        assertEquals(3, pantry.thrown);
        assertEquals(Optional.of(Groundbait.KULE), pantry.best());
        pantry.add(Groundbait.KULE, 1000);
        assertEquals(Pantry.MOST, pantry.left(Groundbait.KULE));
    }

    /** The herbs call nothing: whoever has something else goes on with that when a kind is used up. */
    @Test
    void theHerbsOnlyCalm() {
        Groundbait herbs = Groundbait.MELISA;
        assertTrue(herbs.calms());
        assertEquals(0, herbs.luck + herbs.speed + herbs.heft);
        assertEquals(1, Groundbait.values().length - CALLS.size());
        // Enough of a help to feel it, and never so much that a stick would do.
        assertTrue(herbs.calm > Might.FRIEND && herbs.calm < Rod.PORTOWA.might, herbs.calm + "");
        Pantry pantry = new Pantry();
        pantry.add(herbs, 5);
        assertEquals(Optional.of(herbs), pantry.best());
        pantry.add(Groundbait.KONFETTI, 1);
        assertEquals(Optional.of(Groundbait.KONFETTI), pantry.best());
        pantry.chosen = Groundbait.KONFETTI;
        pantry.take();
        assertEquals(herbs, pantry.chosen);
    }

    @Test
    void aPlaceHelpsOnlyAwayFromTheIslands() {
        Grounds shore = Grounds.of(Reach.BRZEG);
        assertTrue(shore.small());
        assertEquals(shore, shore.with(Groundbait.HALIBUT).flock().heavier(100));
        assertEquals(90, shore.wait(90));
        Grounds sea = Grounds.of(Reach.MORZE);
        assertEquals(new Grounds(Reach.MORZE, 0, 0, 0), sea);
        Grounds best = Grounds.of(Reach.GLEBIA).with(Groundbait.HALIBUT).flock();
        assertEquals(Reach.GLEBIA.luck + Groundbait.HALIBUT.luck + Grounds.FLOCK_LUCK, best.luck());
        assertEquals(Reach.GLEBIA.heft + Groundbait.HALIBUT.heft, best.heft());
        // Two things that hurry a fish never make it come at once.
        assertTrue(best.speed() > Grounds.FLOCK_SPEED && best.speed() < Grounds.FLOCK_SPEED + Groundbait.HALIBUT.speed);
        assertTrue(best.wait(100) < 60 && best.wait(1) == 1);
        // Everything together stays below what the chances are made for.
        assertTrue(Luck.MOST + best.luck() <= Luck.TOP);
    }

    @Test
    void nearAnIslandOnlySmallCheapFishBite() {
        Random random = new Random(3);
        for (Island island : Island.values()) {
            Journal journal = new Journal();
            journal.rod = Rod.LEWIATANA;
            journal.bait = 10;
            Knack knack = new Knack();
            double small = 0;
            double sea = 0;
            for (int i = 0; i < 6_000; i++) {
                Knack.Bite bite = knack.bite(island, Grounds.of(Reach.BRZEG), journal, random);
                assertTrue(bite.fish().species().rarity.compareTo(Rarity.NIEZWYKLA) <= 0);
                assertEquals(island, bite.fish().species().island);
                assertEquals(Optional.empty(), bite.fish().mutation());
                assertTrue(bite.fish().share() <= Fish.SMALL + 1e-9);
                assertTrue(bite.second().isEmpty() && bite.chest() == 0 && !bite.sign());
                small += value(bite.fish(), island);
                sea += value(knack.bite(island, journal, random).fish(), island);
            }
            assertTrue(small < sea * 0.4, island + ": near the shore a fish brings " + small / sea + " of a good one");
            // Fresh bait is not wasted there.
            assertEquals(0, journal.bait);
        }
        Journal journal = new Journal();
        journal.bait = 10;
        journal.bite(Island.PORT, Grounds.of(Reach.BRZEG), random);
        assertEquals(10, journal.bait);
    }

    private static long value(Fish fish, Island island) {
        return Prices.value(island, fish.species().rarity, Prices.share(fish), fish.mutation());
    }

    /** All the words a player reads about groundbait and bags are there and short enough for the windows. */
    @Test
    void thePicturesOfTheWindowsCanBePaintedForEverybody() {
        for (Groundbait kind : Groundbait.values()) {
            assertTrue(WindowArt.lines(WindowArt.Size.S, kind.words, 150).size() <= 3, kind.words);
            Journal journal = new Journal();
            String far = GroundbaitWindow.best(journal, kind);
            journal.sights.add(kind.island.id());
            String near = GroundbaitWindow.best(journal, kind);
            if (kind.calms()) {
                assertEquals("Na duże i wielkie ryby", near);
                assertEquals(near, far);
            } else {
                assertTrue(near.endsWith(kind.island.of), near);
                assertEquals(kind != Groundbait.OKRUSZKI, far.endsWith("dalszej wyspy"), far);
            }
            for (String title : List.of(near, far)) {
                assertTrue(WindowArt.width(WindowArt.Size.M, title) <= 150, title);
            }
        }
        assertTrue(WindowArt.width(WindowArt.Size.S, GroundbaitWindow.HELPS) <= 150);
        for (Thrower tool : Thrower.values()) {
            assertTrue(WindowArt.lines(WindowArt.Size.S, tool.words, 150).size() <= 3, tool.words);
        }
        for (Bag bag : Bag.values()) {
            assertTrue(WindowArt.lines(WindowArt.Size.S, bag.words, 150).size() <= 3, bag.words);
        }
        assertEquals(
                List.of("2:00", "0:09", "7:00"),
                List.of(Groundbaits.clock(120), Groundbaits.clock(9), Groundbaits.clock(420)));
    }
}
