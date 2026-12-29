package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

final class CrewTest {

    private static final long NOW = 1_798_500_000L;
    private static final long DAY = 86_400;

    private final UUID captain = new UUID(1, 1);
    private final UUID boatswain = new UUID(1, 2);
    private final UUID sailor = new UUID(1, 3);
    private final UUID other = new UUID(1, 4);
    private final Roster roster = new Roster(List.of(), Set.of(), NOW);

    private static Journal rich() {
        Journal journal = new Journal();
        journal.purse = new Purse(10_000);
        journal.boats.add(Boat.LODZ);
        return journal;
    }

    private Crew crew() {
        Crew crew =
                roster.found(UUID.randomUUID(), "Mewy", Banner.first(new Random(3)), captain, "Kapitan", rich(), NOW);
        roster.join(crew, boatswain, "Bosman", new Journal(), NOW + 1);
        roster.join(crew, sailor, "Majtek", new Journal(), NOW + 2);
        crew.promote(boatswain, NOW + 3);
        return crew;
    }

    @Test
    void theLevelsAreThoseOnTheCard() {
        assertEquals(10, Crew.HIGHEST);
        assertEquals(1, Crew.level(0));
        assertEquals(1, Crew.level(249));
        assertEquals(2, Crew.level(250));
        assertEquals(8, Crew.level(13_400));
        assertEquals(10, Crew.level(22_000));
        assertEquals(10, Crew.level(9_000_000));
        for (int level = 1; level <= Crew.HIGHEST; level++) {
            assertEquals(level, Crew.level(Crew.begins(level)));
        }
    }

    /** All steps together cost what was calculated, and every one is dearer than the one before it. */
    @Test
    void everyStepOfAPerkCostsMoreAndComesLater() {
        long all = 0;
        int steps = 0;
        for (Perk perk : Perk.values()) {
            for (int level = 1; level <= perk.most(); level++) {
                all += perk.step(level).price();
                steps++;
                assertFalse(perk.words(level).isBlank());
                if (level > 1) {
                    assertTrue(perk.step(level).price() > perk.step(level - 1).price(), perk.label);
                    assertTrue(perk.step(level).level() > perk.step(level - 1).level(), perk.label);
                    assertNotEquals(perk.amount(level), perk.amount(level - 1), perk.label);
                }
            }
        }
        assertEquals(5_513_000, all);
        assertEquals(26, steps);
        assertEquals(Emblem.values().length, Perk.BANDERA.amount(Perk.BANDERA.most()));
        assertEquals(0, Emblem.RYBA.step());
        assertEquals(1, Emblem.SLONCE.step());
        assertEquals(3, Emblem.BLYSKAWICA.step());
    }

    @Test
    void onlyThoseWhoMayDoSomethingDoIt() {
        Crew crew = crew();
        for (Duty duty : Duty.values()) {
            assertTrue(crew.may(captain, duty));
            assertTrue(crew.may(boatswain, duty));
            assertFalse(crew.may(sailor, duty));
            assertFalse(crew.may(other, duty));
        }
        assertTrue(crew.mayDismiss(captain, boatswain));
        assertTrue(crew.mayDismiss(boatswain, sailor));
        assertFalse(crew.mayDismiss(boatswain, captain));
        assertFalse(crew.mayDismiss(boatswain, boatswain));
        assertFalse(crew.mayDismiss(sailor, boatswain));
        assertFalse(crew.mayDismiss(captain, other));
        crew.turn(Rank.MARYNARZ, Duty.WYRZUCAC);
        crew.promote(boatswain, NOW);
        assertTrue(crew.mayDismiss(sailor, boatswain));
        crew.promote(boatswain, NOW);
        assertFalse(crew.mayDismiss(sailor, boatswain), "a sailor never throws out a boatswain");
        assertFalse(crew.mayLeave(captain), "the captain hands the crew over first");
        crew.hand(sailor, NOW);
        assertTrue(crew.captain(sailor));
        assertEquals(Rank.BOSMAN, crew.member(captain).orElseThrow().rank());
        assertTrue(crew.mayLeave(captain));
    }

    /** The captain has not played for a month: a boatswain who does takes over, or else a sailor. */
    @Test
    void aCrewIsNeverWithoutACaptainWhoPlays() {
        Crew crew = crew();
        long later = NOW + 30 * DAY + 10;
        crew.sees(sailor, "Majtek", later);
        assertEquals(Optional.empty(), crew.succeed(NOW + 29 * DAY));
        crew.sees(boatswain, "Bosman", later - 15 * DAY);
        assertEquals(Optional.of(sailor), crew.succeed(later), "the boatswain is away as well");
        assertEquals(Optional.empty(), crew.succeed(later));
        crew = Crew.found(UUID.randomUUID(), "Kraby", Banner.first(new Random(3)), captain, "a", NOW);
        assertEquals(Optional.empty(), crew.succeed(later), "nobody else is there");
        crew.join(sailor, "b", NOW + 1);
        crew.join(boatswain, "c", NOW + 2);
        crew.promote(boatswain, NOW + 3);
        crew.sees(sailor, "b", later);
        crew.sees(boatswain, "c", later - 13 * DAY);
        assertEquals(Optional.of(boatswain), crew.succeed(later));
        assertEquals(Rank.BOSMAN, crew.member(captain).orElseThrow().rank());
    }

    @Test
    void nobodyChangesTheCrewEveryDay() {
        Crew crew = crew();
        Journal journal = rich();
        roster.leave(crew, sailor, NOW + 100);
        assertTrue(roster.hindersFounding(sailor, journal, NOW + 100).isPresent());
        assertTrue(roster.hindersJoining(sailor, crew, NOW + 100).isEmpty(), "back at once");
        Crew kraby = roster.found(UUID.randomUUID(), "Kraby", Banner.first(new Random(3)), other, "Krab", rich(), NOW);
        assertTrue(roster.hindersJoining(sailor, kraby, NOW + 100).isPresent());
        assertTrue(roster.hindersJoining(sailor, kraby, NOW + 100 + DAY).isEmpty());
        assertTrue(roster.parted(sailor, captain, NOW + 100));
        assertTrue(roster.parted(captain, sailor, NOW + 100));
        assertFalse(roster.parted(captain, sailor, NOW + 100 + DAY));
        // Whoever was thrown out does not wait.
        roster.dismiss(crew, boatswain, NOW + 100);
        assertTrue(roster.hindersJoining(boatswain, kraby, NOW + 100).isEmpty());
        assertTrue(roster.parted(boatswain, captain, NOW + 100));
    }

    @Test
    void aFullCrewTakesNobodyAndAnEndedOneIsNoMore() {
        Crew crew = crew();
        roster.join(crew, other, "Krab", new Journal(), NOW);
        assertTrue(roster.hindersJoining(new UUID(1, 5), crew, NOW).isPresent());
        for (UUID player : List.of(other, sailor, boatswain)) {
            roster.dismiss(crew, player, NOW);
        }
        assertTrue(crew.alone(captain));
        roster.end(crew, captain);
        assertTrue(roster.of(captain).isEmpty());
        assertTrue(roster.hindersJoining(other, crew, NOW).isPresent());
        assertEquals(Optional.empty(), roster.wrong("Mewy", Optional.empty()), "its name is free again");
    }

    @Test
    void whatIsMissingForACrewIsSaid() {
        Journal journal = new Journal();
        assertEquals(
                "Najpierw kup łódkę dla dwóch osób.",
                roster.hindersFounding(other, journal, NOW).orElseThrow());
        journal.boats.add(Boat.LODZ);
        journal.purse = new Purse(1_499);
        assertEquals(
                "Brakuje Ci 1 muszelki.",
                roster.hindersFounding(other, journal, NOW).orElseThrow());
        journal.purse = new Purse(1_500);
        assertTrue(roster.hindersFounding(other, journal, NOW).isEmpty());
        crew();
        assertTrue(roster.wrong("mewy", Optional.empty()).isPresent());
        assertTrue(roster.wrong("m e w y", Optional.empty()).isPresent());
        assertTrue(roster.wrong("mewy", roster.of(captain)).isEmpty(), "their own name in other letters");
    }

    @Test
    void theChestPaysForTheUpgrades() {
        Crew crew = crew();
        assertEquals(Crew.Purchase.LEVEL, crew.check(captain, Perk.SZANTY));
        assertEquals(Crew.Purchase.SHELLS, crew.check(captain, Perk.LADOWNIA));
        crew.give(sailor, 2_500);
        assertEquals(Crew.Purchase.RANK, crew.check(sailor, Perk.LADOWNIA));
        assertFalse(crew.buys(sailor));
        assertTrue(crew.buys(captain));
        assertEquals(Crew.Purchase.DONE, crew.buy(boatswain, Perk.LADOWNIA, NOW));
        assertEquals(500, crew.shells());
        assertEquals(1, crew.perks().level(Perk.LADOWNIA));
        assertEquals(Crew.Purchase.LEVEL, crew.check(captain, Perk.LADOWNIA));
        assertTrue(crew.earns(sailor, 22_000));
        crew.give(sailor, 6_000_000);
        for (Perk perk : Perk.values()) {
            while (crew.next(perk).isPresent()) {
                assertEquals(Crew.Purchase.DONE, crew.buy(captain, perk, NOW));
            }
            assertEquals(Crew.Purchase.FULL, crew.check(captain, perk));
        }
        assertEquals(12, crew.places());
        assertEquals(6_000_000 + 2_500 - 5_513_000, crew.shells());
    }

    /** Four of the upgrades work for somebody alone, the others need two of the crew in one boat. */
    @Test
    void whatWorksOnlyTogetherWorksOnlyTogether() {
        Perks perks = new Perks(Map.of(Perk.LADOWNIA, 2, Perk.WIOSLA, 3, Perk.LINA, 1, Perk.NAUKA, 1, Perk.SZANTY, 2));
        Journal journal = new Journal();
        journal.boat = Boat.LODZ;
        int alone = journal.room();
        journal.perks = perks;
        assertEquals(20, journal.value(Stat.MIEJSCE));
        assertTrue(journal.room() > alone);
        assertEquals(journal.room(), journal.room(journal.companions));
        assertEquals(0, journal.value(Stat.PREDKOSC));
        journal.mates = 1;
        assertEquals(0, journal.value(Stat.PREDKOSC));
        assertEquals(List.of("Zgrane wiosła (razem z załogą)"), perks.sleeping(Stat.PREDKOSC, 1));
        journal.mates = 2;
        assertEquals(20, journal.value(Stat.PREDKOSC));
        assertEquals(10, journal.value(Stat.SILA));
        assertEquals(8, journal.value(Stat.DOSWIADCZENIE));
        assertEquals(5, journal.value(Stat.ZALOGA));
        assertEquals(List.of(), perks.sleeping(Stat.PREDKOSC, 2));
        // Shanties count by those who sing, whoever sits there.
        assertEquals(0, journal.cheer(3, 1));
        assertEquals(10, journal.cheer(3, 2));
        assertEquals(30, journal.cheer(6, 6));
    }

    /** Shanties bring nobody above the limit, and take nothing from those who are above it without them. */
    @Test
    void theLimitOfTheShantiesTakesNothingAway() {
        Journal journal = new Journal();
        journal.boat = Boat.PIRACKI;
        journal.boats.add(Boat.PIRACKI);
        for (Animal animal : Animal.values()) {
            if (animal.gives(Stat.ZALOGA) > 0) {
                journal.companions.add(animal);
            }
        }
        int each = journal.value(Stat.ZALOGA);
        assertTrue(each > 0, "an animal that helps everybody sails along");
        int plain = journal.cheer(6, 0);
        assertEquals(each * 6, plain);
        journal.perks = new Perks(Map.of(Perk.SZANTY, 3));
        for (int people = 2; people <= 12; people++) {
            int without = each * people;
            int with = journal.cheer(people, people);
            assertTrue(with >= without);
            assertTrue(with <= Math.max(50, without));
        }
    }

    @Test
    void theFirstPointsOfADayCountTwice() {
        Dues dues = new Dues();
        assertEquals(200, dues.earns(100, 20_000));
        assertEquals(5, dues.earns(5, 20_000));
        assertEquals(10, dues.earns(5, 20_001));
        assertEquals(195, dues.earns(100, 20_001));
        Dues back = Dues.read(new Journal.Parts(dues.write()));
        assertEquals(5, back.earns(5, 20_001));
    }
}
