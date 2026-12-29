package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.lowisko.Theft.Point;
import pl.mchosting.server.lowisko.Theft.Shield;

class TheftTest {

    private static final long NOW = 1_000_000;
    private static final long TODAY = 20_000;

    /** Far from every island. */
    private static final double X = -130;

    private static final double Z = -170;

    /** No event is called, and Lewiatan is not there. */
    private static final long QUIET = Tide.STAYS + 60;

    private final UUID ala = UUID.randomUUID();
    private final UUID olek = UUID.randomUUID();
    private final UUID iga = UUID.randomUUID();
    private final Journal alas = journal(Island.FIORD);
    private final Journal oleks = journal(Island.FIORD);
    private final Outlaws outlaws = new Outlaws();

    private static Journal journal(Island known) {
        Journal journal = new Journal();
        for (Island island : List.of(Island.ZATOKA, Island.FIORD, Island.WULKAN, Island.MIASTO)) {
            journal.sights.add(island.id());
            if (island == known) {
                break;
            }
        }
        return journal;
    }

    private static Catch fish(Rarity rarity, int share) {
        Species species = Species.of(Island.FIORD, rarity).getFirst();
        return new Catch(species.id(), species.island, rarity, 900, share, Optional.empty(), false, false);
    }

    private Optional<Shield> shield(long now) {
        return outlaws.shield(ala, alas, olek, oleks, now, TODAY);
    }

    // ---------------------------------------------------------------- where

    @Test
    void onlyFarFromEveryIsland() {
        assertTrue(Theft.wild(X, Z, QUIET, Optional.empty()), "deep");
        for (Island island : Island.values()) {
            assertFalse(Theft.wild(island.x, island.z, QUIET, Optional.empty()), island.name());
        }
        // The stops around the edge of the map lie far out, and yet nobody loses a fish at their piers.
        assertEquals(
                Island.values().length + Archipelago.STOPS.size(), Sea.docks(0).size());
        for (Isle.Dock dock : Sea.docks(0)) {
            assertFalse(Theft.wild(dock.boatX(), dock.boatZ(), QUIET, Optional.empty()), "pier " + dock);
        }
        assertFalse(Theft.wild(Lagoon.middle(0), 40, QUIET, Optional.empty()), "settlement");
    }

    @Test
    void neverWhereEverybodyIsCalledTo() {
        Almanac.Entry here = new Almanac.Entry(1, Occasion.WIR, new Almanac.Spot(Island.PORT, (int) X, (int) Z));
        Almanac.Entry far = new Almanac.Entry(1, Occasion.WIR, new Almanac.Spot(Island.PORT, (int) X + 120, (int) Z));

        assertFalse(Theft.wild(X + Almanac.REACH, Z, QUIET, Optional.of(here)));
        assertTrue(Theft.wild(X, Z, QUIET, Optional.of(far)));
    }

    @Test
    void theWatersOfLewiatanArePeacefulWhileItIsThere() {
        double x = Sea.ABYSS_X;
        double z = Sea.ABYSS_Z;
        long comes = 7L * Tide.EVERY;

        assertTrue(Theft.wild(x, z, comes - Tide.CALL - 1, Optional.empty()));
        assertFalse(Theft.wild(x, z, comes - Tide.CALL, Optional.empty()), "everybody is told to sail there");
        assertFalse(Theft.wild(x, z, comes, Optional.empty()));
        assertFalse(Theft.wild(x, z, comes + Tide.STAYS - 1, Optional.empty()));
        assertTrue(Theft.wild(x, z, comes + Tide.STAYS, Optional.empty()));
        assertTrue(Theft.wild(X, Z, comes, Optional.empty()), "it is only about its own waters");
    }

    // ---------------------------------------------------------------- the float

    @Test
    void aFloatHitsWhomeverItPasses() {
        Point feet = new Point(10, 64, 0);

        assertTrue(Theft.hits(new Point(9, 65, 0), new Point(10.5, 65, 0), feet), "straight at them");
        assertTrue(
                Theft.hits(new Point(8, 65, 0.8), new Point(12, 65, 0.8), feet),
                "right past the shoulder, in one tick");
        assertFalse(Theft.hits(new Point(8, 65, 1.6), new Point(12, 65, 1.6), feet), "too far beside them");
        assertFalse(Theft.hits(new Point(8, 67, 0), new Point(12, 67, 0), feet), "over their head");
        assertFalse(Theft.hits(new Point(8, 63, 0), new Point(12, 63, 0), feet), "under them");
        assertFalse(Theft.hits(new Point(2, 65, 0), new Point(8, 65, 0), feet), "not there yet");
        assertTrue(Theft.hits(feet, feet, feet), "a float that does not move");
    }

    // ---------------------------------------------------------------- whose fish

    @Test
    void whoKnowsTheFjordCanStealAndBeRobbed() {
        oleks.net.add(fish(Rarity.ZWYKLA, 300));

        assertEquals(Optional.empty(), shield(NOW));
    }

    @Test
    void beginnersAreSafeAndCannotSteal() {
        Journal newcomer = journal(Island.ZATOKA);
        newcomer.net.add(fish(Rarity.ZWYKLA, 300));
        oleks.net.add(fish(Rarity.ZWYKLA, 300));

        assertEquals(Optional.of(Shield.NEW), outlaws.shield(ala, alas, iga, newcomer, NOW, TODAY));
        assertEquals(Optional.of(Shield.EARLY), outlaws.shield(iga, newcomer, olek, oleks, NOW, TODAY));
    }

    @Test
    void whatIsKeptNeverFallsOut() {
        Catch plain = fish(Rarity.RZADKA, 300);
        oleks.net.add(fish(Rarity.LEGENDARNA, 500));
        oleks.net.add(fish(Rarity.ZWYKLA, 300).star(true));
        oleks.net.add(fish(Rarity.ZWYKLA, 200).ordered(true));

        assertEquals(Optional.of(Shield.EMPTY), shield(NOW));
        assertTrue(Theft.falls(oleks, new Random(1)).isEmpty());

        oleks.net.add(plain);
        assertEquals(Optional.empty(), shield(NOW));
        assertEquals(Optional.of(plain), Theft.falls(oleks, new Random(1)));
        assertEquals(3, oleks.net.size(), "all others are still there");
    }

    @Test
    void anyOfTheOthersMayFallOut() {
        Set<Integer> seen = new HashSet<>();
        for (int seed = 0; seed < 200; seed++) {
            Journal owner = journal(Island.FIORD);
            for (int share = 0; share < 6; share++) {
                owner.net.add(fish(Rarity.ZWYKLA, share));
            }
            seen.add(Theft.falls(owner, new Random(seed)).orElseThrow().share());
            assertEquals(5, owner.net.size());
        }

        assertEquals(Set.of(0, 1, 2, 3, 4, 5), seen);
    }

    // ---------------------------------------------------------------- how often

    @Test
    void atMostOneFishInAQuarterOfAnHour() {
        oleks.net.add(fish(Rarity.ZWYKLA, 300));
        assertTrue(outlaws.pulled(iga, olek, NOW));

        assertEquals(Optional.of(Shield.PEACE), shield(NOW + 1));
        assertEquals(Theft.PEACE - 60, outlaws.peace(olek, NOW + 60));
        assertEquals(Optional.of(Shield.PEACE), shield(NOW + Theft.PEACE - 1));
        assertEquals(Optional.empty(), shield(NOW + Theft.PEACE));
    }

    @Test
    void theSameTwoOnlyOnceInAnHour() {
        oleks.net.add(fish(Rarity.ZWYKLA, 300));
        outlaws.pulled(ala, olek, NOW);

        assertEquals(Optional.of(Shield.AGAIN), shield(NOW + Theft.PEACE));
        assertEquals(Theft.AGAIN - Theft.PEACE, outlaws.again(ala, olek, NOW + Theft.PEACE));
        assertEquals(0, outlaws.again(olek, ala, NOW), "the other way round it is something else");
        assertEquals(Optional.empty(), shield(NOW + Theft.AGAIN));
    }

    @Test
    void aBlackFlagFliesForTenMinutes() {
        assertTrue(outlaws.pulled(ala, olek, NOW));

        assertEquals(Theft.FLAG, outlaws.flag(ala, NOW));
        assertEquals(0, outlaws.flag(olek, NOW));
        assertEquals(1, outlaws.flag(ala, NOW + Theft.FLAG - 1));
        assertEquals(0, outlaws.flag(ala, NOW + Theft.FLAG));
    }

    @Test
    void whoeverHasABlackFlagIsHardlySafe() {
        alas.net.add(fish(Rarity.ZWYKLA, 300));
        outlaws.pulled(iga, ala, NOW);
        outlaws.pulled(ala, olek, NOW + 60);

        assertEquals(Theft.TRUCE - 60, outlaws.peace(ala, NOW + 60), "with the theft the long peace is over");
        assertEquals(
                Optional.empty(), outlaws.shield(olek, oleks, ala, alas, NOW + Theft.TRUCE, TODAY), "taking it back");
        assertFalse(outlaws.pulled(olek, ala, NOW + Theft.TRUCE), "that is no theft");
        assertEquals(0, outlaws.flag(olek, NOW + Theft.TRUCE), "so no flag for it");
    }

    @Test
    void whatComesFromOthersCountsForTheDay() {
        oleks.net.add(fish(Rarity.ZWYKLA, 300));
        alas.allowance.add(TODAY, Allowance.most(alas.farthest()), alas.farthest());

        assertEquals(Optional.of(Shield.ENOUGH), shield(NOW));
        assertEquals(Optional.empty(), outlaws.shield(ala, alas, olek, oleks, NOW, TODAY + 1), "tomorrow");
    }

    @Test
    void whatIsOverIsForgotten() {
        outlaws.pulled(ala, olek, NOW);
        outlaws.tidy(NOW + Theft.AGAIN - 1);
        assertFalse(outlaws.calm());

        outlaws.tidy(NOW + Theft.AGAIN);
        assertTrue(outlaws.calm());
    }

    // ---------------------------------------------------------------- what it is worth

    @Test
    void aStolenFishIsWorthHalf() {
        Catch plain = new Catch("sandacz", Island.FIORD, Rarity.RZADKA, 900, 300, Optional.empty(), true, true);
        Catch stolen = Theft.stolen(plain);

        assertEquals(plain.value() / 2, stolen.value(), 1);
        assertFalse(stolen.first() || stolen.best(), "nobody but its first owner has caught it");
        assertEquals(stolen, Theft.stolen(stolen), "and not less the second time");
        assertEquals(100, Theft.stolen(plain.paid(200)).pays());
        assertEquals(Theft.HALF, Theft.stolen(plain.paid(110)).pays() - 5);
    }

    @Test
    void itDoesNotCountAsCaught() {
        Catch fish = fish(Rarity.RZADKA, 300);
        Journal.Haul haul = alas.plunder(Theft.stolen(fish));

        assertFalse(haul.lost());
        assertEquals(List.of(haul.fish()), alas.net);
        assertEquals(0, alas.caught);
        assertEquals(0, alas.album.count());
    }

    @Test
    void withoutRoomTheCheapestSwimsAway() {
        while (!alas.full()) {
            alas.net.add(fish(Rarity.ZWYKLA, 100));
        }
        int room = alas.net.size();

        Journal.Haul dear = alas.plunder(Theft.stolen(fish(Rarity.EPICKA, 900)));
        assertFalse(dear.lost());
        assertEquals(Rarity.ZWYKLA, dear.gone().orElseThrow().rarity());
        assertEquals(room, alas.net.size());

        Journal.Haul cheap = alas.plunder(Theft.stolen(fish(Rarity.ZWYKLA, 0)));
        assertTrue(cheap.lost());
        assertEquals(room, alas.net.size());
    }

    @Test
    void itIsStillWorthHalfAfterTheGameWasSaved() {
        alas.plunder(Theft.stolen(fish(Rarity.RZADKA, 300)));
        Journal.Read read = Journal.read(alas.write());

        assertEquals(0, read.repaired());
        assertEquals(alas.net, read.journal().net);
        assertEquals(Theft.HALF, read.journal().net.getFirst().pays());
    }

    @Test
    void whoGetsTheirOwnFishBackHasItAsItWas() {
        String kind = Species.of(Island.FIORD, Rarity.RZADKA).getFirst().id();
        Catch fish = new Catch(kind, Island.FIORD, Rarity.RZADKA, 900, 300, Optional.empty(), true, true).paid(150);
        oleks.net.add(fish);
        Catch gone = Theft.falls(oleks, new Random(1)).orElseThrow();
        oleks.back(gone);

        assertEquals(List.of(fish), oleks.net);

        oleks.net.clear();
        Catch heavier = new Catch(kind, Island.FIORD, Rarity.RZADKA, 1500, 600, Optional.empty(), false, true);
        oleks.net.add(heavier);
        oleks.back(gone);
        assertEquals(List.of(heavier, gone.beaten()), oleks.net, "it is the heaviest no more");
    }

    // ---------------------------------------------------------------- the race for it

    @Test
    void theFishSwimsForFifteenSeconds() {
        Booty booty = new Booty(ala, olek, fish(Rarity.ZWYKLA, 300), X, Z, 1000);

        assertFalse(booty.swims(1000), "it still flies");
        assertTrue(booty.swims(1000 + Booty.FLIES));
        assertEquals(15, booty.seconds(1000 + Booty.FLIES));
        assertEquals(15, booty.seconds(1000), "nobody loses time while it flies");
        assertEquals(1, booty.seconds(1000 + Booty.FLIES + Booty.SWIMS - 1));
        assertTrue(booty.swims(1000 + Booty.FLIES + Booty.SWIMS - 1));
        assertFalse(booty.swims(1000 + Booty.FLIES + Booty.SWIMS));
        assertTrue(booty.gone(1000 + Booty.FLIES + Booty.SWIMS));
    }

    @Test
    void theOwnerHasAMomentBeforeTheThief() {
        Booty booty = new Booty(ala, olek, fish(Rarity.ZWYKLA, 300), X, Z, 1000);

        assertTrue(booty.tangled(ala, 1000 + Booty.TANGLE - 1));
        assertFalse(booty.tangled(ala, 1000 + Booty.TANGLE));
        assertFalse(booty.tangled(olek, 1000));
        assertTrue(booty.about(ala) && booty.about(olek), "both have it on their screens");
        assertFalse(booty.about(UUID.randomUUID()), "and nobody else");
        assertTrue(booty.near(X + 2, Z - 1));
        assertFalse(booty.near(X + 2, Z - 2));
    }

    // ---------------------------------------------------------------- the flag

    @Test
    void theBlackFlagFliesInsteadOfTheOneOfTheCrew() {
        Journal journal = new Journal();
        journal.banner = Optional.of(Banner.first(new Random(3)));
        Dress before = Dress.of(journal, Boat.TRATWA);
        journal.black = true;

        assertEquals(
                Optional.of(Dress.Flag.BLACK), Dress.of(journal, Boat.TRATWA).flag());
        assertTrue(Dress.Flag.BLACK.sign() > Emblem.values().length, "no crew can have it");
        journal.black = false;
        assertEquals(before, Dress.of(journal, Boat.TRATWA));
    }
}
