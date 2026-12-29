package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

final class KnackTest {

    private static Journal with(Rod rod) {
        Journal journal = new Journal();
        journal.rod = rod;
        return journal;
    }

    private static Catch fish(Rarity rarity) {
        return new Catch("x", Island.PORT, rarity, 100, 500, Optional.empty(), false, false);
    }

    @Test
    void theCloverAndTheDepthsPromiseARareFishInTime() {
        Random random = new Random(1);
        Journal clover = with(Rod.SZCZESCIARZA);
        Knack knack = new Knack();
        for (int i = 1; i <= 700; i++) {
            Knack.Bite bite = knack.bite(Island.PORT, clover, random);
            if (i % Knack.CLOVER == 0) assertTrue(bite.fish().species().rarity.compareTo(Rarity.RZADKA) >= 0);
        }
        Journal deep = with(Rod.LEWIATANA);
        Knack depth = new Knack();
        for (int i = 1; i <= 700; i++) {
            Knack.Bite bite = depth.bite(Island.PORT, deep, random);
            if (i % Knack.DEPTH == 0) assertTrue(bite.fish().species().rarity.compareTo(Rarity.EPICKA) >= 0);
        }
    }

    @Test
    void mutationsComeAsOftenAsTheWordsSay() {
        int[] seen = new int[Power.values().length];
        int ghosts = 0;
        int fish = 60_000;
        for (Rod rod : new Rod[] {Rod.PATYK, Rod.KORALOWA, Rod.TECZOWA, Rod.WIDMOWA}) {
            Random random = new Random(3);
            Journal journal = with(rod);
            Knack knack = new Knack();
            for (int i = 0; i < fish; i++) {
                Optional<Mutation> mutation =
                        knack.bite(Island.PORT, journal, random).fish().mutation();
                if (mutation.isPresent()) seen[rod.power.ordinal()]++;
                if (rod == Rod.WIDMOWA && mutation.equals(Optional.of(Mutation.WIDMOWA))) ghosts++;
            }
        }
        double usual = seen[Power.BRAK.ordinal()] / (double) fish;
        assertEquals(2, seen[Power.KORAL.ordinal()] / (double) fish / usual, 0.2);
        assertTrue(seen[Power.TECZA.ordinal()] / (double) fish > 1.0 / Knack.RAINBOW);
        assertEquals(0.033, ghosts / (double) fish, 0.003);
    }

    @Test
    void everyThirdBiteHangsOnBothHooks() {
        Random random = new Random(4);
        Journal journal = with(Rod.PODWOJNA);
        Knack knack = new Knack();
        for (int i = 1; i <= 50; i++) {
            assertEquals(
                    i % Knack.TWINS == 0,
                    knack.bite(Island.PORT, journal, random).second().isPresent());
        }
    }

    @Test
    void theMagnetFindsAChestNowAndThen() {
        Random random = new Random(5);
        Journal journal = with(Rod.MAGNETYCZNA);
        Knack knack = new Knack();
        int chests = 0;
        for (int i = 0; i < 8000; i++) {
            long shells = knack.bite(Island.FIORD, journal, random).chest();
            if (shells > 0) {
                chests++;
                assertTrue(shells >= 480 && shells <= 1600, "shells " + shells);
            }
        }
        assertEquals(1000, chests, 120);
    }

    @Test
    void theStormGrowsWithEveryFishAndThriceAsFastWithAPerfectOne() {
        Knack knack = new Knack();
        Catch fish = fish(Rarity.ZWYKLA);
        knack.caught(Power.ZAR, fish, true);
        assertTrue(knack.caught(Power.BURZA, fish, false).words().contains("1 z 9"), "another rod does not feed it");
        assertTrue(knack.caught(Power.BURZA, fish, true).words().contains("4 z 9"));
        assertFalse(knack.storm(Power.BURZA));
        assertTrue(
                knack.caught(Power.BURZA, fish, false).words().contains("5 z 9"),
                "one that was not perfect spoils nothing");
        knack.caught(Power.BURZA, fish, true);
        assertFalse(knack.storm(Power.BURZA));
        assertEquals("", knack.caught(Power.BURZA, fish, true).words(), "the lightning speaks for itself");
        assertTrue(knack.storm(Power.BURZA));
        Knack.Bite next = knack.bite(Island.PORT, with(Rod.BURZOWA), new Random(7));
        assertTrue(next.fish().species().rarity.compareTo(Rarity.EPICKA) >= 0);
        assertFalse(knack.storm(Power.BURZA), "it strikes once");
    }

    /** What is going to bite is already on its way as a shadow, and it can still turn back. */
    @Test
    void aFishThatTurnsBackDoesNotCount() {
        Random random = new Random(7);
        Journal clover = with(Rod.SZCZESCIARZA);
        Knack knack = new Knack();
        for (int i = 1; i <= 40 * Knack.CLOVER; i++) {
            Knack.Count before = knack.count();
            knack.bite(Island.PORT, clover, random);
            knack.back(before);
            Knack.Bite bite = knack.bite(Island.PORT, clover, random);
            if (i % Knack.CLOVER == 0) assertTrue(bite.fish().species().rarity.compareTo(Rarity.RZADKA) >= 0);
        }
        Journal thunder = with(Rod.BURZOWA);
        for (int i = 0; i < 40; i++) {
            Knack storm = new Knack();
            for (int won = 0; won < 3; won++) storm.caught(Power.BURZA, fish(Rarity.ZWYKLA), true);
            assertTrue(storm.storm(Power.BURZA));
            Knack.Count before = storm.count();
            storm.bite(Island.PORT, thunder, random);
            storm.back(before);
            Knack.Bite promised = storm.bite(Island.PORT, thunder, random);
            assertTrue(promised.fish().species().rarity.compareTo(Rarity.EPICKA) >= 0, "the storm still owes it");
        }
    }

    @Test
    void whatIsPaidOnTop() {
        Knack knack = new Knack();
        Catch fish = fish(Rarity.EPICKA);
        assertEquals(fish.value(), knack.caught(Power.TROJZAB, fish, true).shells());
        assertEquals(fish.value() / 2, knack.caught(Power.TROJZAB, fish, false).shells());
        assertEquals(Knack.PEARL, knack.caught(Power.PERLA, fish, true).shells());
        assertEquals(0, knack.caught(Power.PERLA, fish, false).shells());
        assertEquals(
                fish.value() * Knack.FRIED / 100,
                knack.caught(Power.ZAR, fish, false).shells());
        assertEquals(0, knack.caught(Power.BRAK, fish, true).shells());
    }

    @Test
    void theSirenCallsOnceAfterEveryFish() {
        Knack knack = new Knack();
        assertFalse(knack.calls(Power.SPIEW));
        knack.caught(Power.SPIEW, fish(Rarity.ZWYKLA), false);
        assertTrue(knack.calls(Power.SPIEW));
        assertFalse(knack.calls(Power.SPIEW));
    }

    @Test
    void treasuresFromTheSeaBedComeAsOftenAsTheWordsSay() {
        for (int level = 1; level <= Skill.SKARBY.most(); level++) {
            Journal journal = with(Rod.PATYK);
            journal.skills.put(Skill.SKARBY, level);
            Knack knack = new Knack();
            Random random = new Random(12);
            int chests = 0;
            for (int i = 0; i < 40_000; i++) {
                Knack.Bite bite = knack.bite(Island.ZATOKA, journal, random);
                if (bite.chest() > 0) {
                    chests++;
                    assertFalse(Knack.sign(Power.BRAK, bite).isEmpty());
                }
            }
            assertEquals(Skill.SKARBY.value(level), 40_000.0 / chests, 6);
        }
    }

    @Test
    void aShoalComesAfterPerfectFightsAndNeverInsideAnother() {
        Journal journal = with(Rod.PATYK);
        Random random = new Random(13);
        Knack knack = new Knack();
        for (int i = 0; i < 200; i++) assertFalse(knack.gathers(journal, true, random));
        journal.skills.put(Skill.LAWICA, 1);
        for (int i = 0; i < 200; i++) assertFalse(knack.gathers(journal, false, random));
        int shoals = 0;
        for (int i = 0; i < 6000; i++) {
            if (!knack.gathers(journal, true, random)) {
                assertEquals(0, knack.swarm());
                continue;
            }
            shoals++;
            for (int left = Knack.SWARM; left > 0; left--) {
                assertEquals(left, knack.swarm());
                if (left > 1) assertFalse(knack.gathers(journal, true, random));
            }
            assertEquals(0, knack.swarm());
        }
        assertEquals(6000.0 / Knack.SHOAL, shoals, 120);
    }

    @Test
    void theTitanPullsOutHeavierFish() {
        double[] sum = new double[2];
        for (int i = 0; i < 2; i++) {
            Random random = new Random(9);
            Journal journal = with(i == 0 ? Rod.PATYK : Rod.TYTANA);
            Knack knack = new Knack();
            for (int j = 0; j < 4000; j++) {
                sum[i] += knack.bite(Island.PORT, journal, random).fish().share();
            }
        }
        assertTrue(sum[1] > sum[0] * 1.3, sum[0] + " " + sum[1]);
    }

    @Test
    void everyPowerThatTurnsUpAtABiteHasItsWords() {
        for (Rod rod : Rod.values()) {
            Journal journal = with(rod);
            Knack knack = new Knack();
            Random random = new Random(11);
            for (int i = 0; i < 3000; i++) {
                Knack.Bite bite = knack.bite(Island.PORT, journal, random);
                if (bite.sign()) {
                    assertFalse(Knack.sign(rod.power, bite).isEmpty(), rod.label);
                    Texts.text(Knack.sign(rod.power, bite));
                }
            }
        }
    }

    @Test
    void everyRodHasItsTwoLooksInThePack() {
        Path pack = Path.of("..", "resourcepack", "pack", "assets", "mchosting");
        for (Rod rod : Rod.values()) {
            assertTrue(Files.exists(pack.resolve("items/lowisko/wedka_" + rod.id() + ".json")), rod.label);
            assertTrue(Files.exists(pack.resolve("models/item/lowisko/wedka_" + rod.id() + ".json")), rod.label);
            assertTrue(Files.exists(pack.resolve("models/item/lowisko/wedka_" + rod.id() + "_rzut.json")), rod.label);
        }
    }

    @Test
    void shellsAreCountedInGoodPolish() {
        assertEquals("1 muszelka", Texts.shells(1));
        assertEquals("3 muszelki", Texts.shells(3));
        assertEquals("12 muszelek", Texts.shells(12));
        assertEquals("28 muszelek", Texts.shells(28));
        assertEquals("1 202 muszelki", Texts.shells(1202));
    }
}
