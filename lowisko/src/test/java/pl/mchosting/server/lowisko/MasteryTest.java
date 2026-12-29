package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

final class MasteryTest {

    private static Journal with(Rod rod) {
        Journal journal = new Journal();
        journal.rods.add(rod);
        journal.rod = rod;
        return journal;
    }

    private static Fish fish(Rarity rarity, Optional<Mutation> mutation) {
        Species species = Species.of(Island.ZATOKA, rarity).getFirst();
        return new Fish(species, species.heaviest * 1.2, mutation);
    }

    private static Knack.Bite bite(Fish fish, Island market) {
        return Knack.Bite.of(fish, market);
    }

    /** Everything a trial may ask for hangs on the line in turn. */
    private static void master(Journal journal) {
        Island home = journal.rod.island;
        Fish great = fish(Rarity.EPICKA, Optional.of(Mutation.WIDMOWA));
        Knack.Bite pair = new Knack.Bite(great, Optional.of(great), 0, Optional.empty(), true, home);
        Knack.Bite chest = new Knack.Bite(great, Optional.empty(), 100, Optional.empty(), true, home);
        for (int i = 0; i < Mastery.FISH; i++) {
            Mastery.landed(journal, pair, true, true);
            Mastery.landed(journal, chest, true, true);
            Mastery.tired(journal);
        }
    }

    private static Journal again(Journal journal) {
        Journal.Read read = Journal.read(journal.write());
        assertEquals(0, read.repaired());
        return read.journal();
    }

    @Test
    void eighteenRodsHaveThreeTrialsAndEveryOneCanBeDone() {
        assertEquals(18, Mastery.rods().size());
        assertTrue(new Mastery().lines(Rod.PATYK).isEmpty());
        for (Rod rod : Mastery.rods()) {
            Journal journal = with(rod);
            assertEquals(3, journal.mastery.lines(rod).size());
            assertFalse(journal.mastery.mastered(rod));
            master(journal);
            assertTrue(journal.mastery.mastered(rod), rod.label);
            assertEquals(Mastery.pays(rod), journal.purse.shells(), rod.label);
        }
    }

    /** The rainbow rod is painted like those of the port, but nobody gets it before the last island. */
    @Test
    void aRodThatWasGivenPaysLikeThoseOfTheLastIsland() {
        for (Rod rod : List.of(Rod.TYTANA, Rod.LEWIATANA, Rod.TECZOWA)) {
            assertEquals(Mastery.pays(Rod.TROJZAB), Mastery.pays(rod), rod.label);
        }
    }

    @Test
    void onlyFishFromTheOpenSeaOfItsIslandCount() {
        Journal journal = with(Rod.KORALOWA);
        Knack.Bite odd = bite(fish(Rarity.ZWYKLA, Optional.of(Mutation.ZLOTA)), Island.ZATOKA);
        Mastery.landed(journal, odd, false, true);
        Mastery.landed(journal, bite(odd.fish(), Island.PORT), true, true);
        assertEquals(0, journal.mastery.lines(Rod.KORALOWA).getFirst().done());
        Mastery.landed(journal, odd, true, true);
        assertEquals(
                List.of(1, 0, 1),
                journal.mastery.lines(Rod.KORALOWA).stream()
                        .map(Mastery.Line::done)
                        .toList());
        Journal rainbow = with(Rod.TECZOWA);
        for (Island island : Island.values()) Mastery.landed(rainbow, bite(odd.fish(), island), true, false);
        assertEquals(5, rainbow.mastery.lines(Rod.TECZOWA).getFirst().done());
    }

    @Test
    void aChestIsNoFish() {
        Journal journal = with(Rod.MAGNETYCZNA);
        Fish hidden = fish(Rarity.EPICKA, Optional.empty());
        Mastery.landed(
                journal,
                new Knack.Bite(hidden, Optional.empty(), 50, Optional.empty(), true, Island.FIORD),
                true,
                true);
        assertEquals(
                List.of(0, 0, 1),
                journal.mastery.lines(Rod.MAGNETYCZNA).stream()
                        .map(Mastery.Line::done)
                        .toList());
    }

    @Test
    void theShellsComeOnceAndTheTitleWithTheLastRod() {
        Journal journal = new Journal();
        long paid = 0;
        int said = 0;
        for (Rod rod : Mastery.rods()) {
            journal.rods.add(rod);
            journal.rod = rod;
            master(journal);
            paid += Mastery.pays(rod);
            assertEquals(paid, journal.purse.shells());
            master(journal);
            assertEquals(paid, journal.purse.shells());
            assertEquals(++said, journal.mastery.mastered());
        }
        assertTrue(journal.mastery.complete());
    }

    @Test
    void everyTrialIsToldOnceWhenItIsDone() {
        Journal journal = with(Rod.PORTOWA);
        Knack.Bite plain = bite(fish(Rarity.ZWYKLA, Optional.empty()), Island.PORT);
        int steps = 0;
        for (int i = 0; i < 100; i++)
            steps += Mastery.landed(journal, plain, true, true).isPresent() ? 1 : 0;
        assertEquals(2, steps);
        Knack.Bite epic = bite(fish(Rarity.EPICKA, Optional.empty()), Island.PORT);
        assertTrue(Mastery.landed(journal, epic, true, false).isEmpty());
        Mastery.Step last = Mastery.landed(journal, epic, true, false).orElseThrow();
        assertTrue(last.mastered());
        assertEquals(250, last.shells());
        assertFalse(last.all());
        assertTrue(Mastery.landed(journal, epic, true, true).isEmpty());
    }

    @Test
    void goldIsForMasteredRodsAndCanBeTakenOff() {
        Journal journal = with(Rod.LATARNIKA);
        journal.purse = new Purse(1_000_000);
        assertEquals(Shop.Answer.NOT_SOLD, Mastery.gild(journal, Rod.LATARNIKA));
        master(journal);
        journal.purse = new Purse(19_999);
        assertEquals(Shop.Answer.POOR, Mastery.gild(journal, Rod.LATARNIKA));
        journal.purse = new Purse(20_000);
        assertEquals(Shop.Answer.DONE, Mastery.gild(journal, Rod.LATARNIKA));
        assertEquals(0, journal.purse.shells());
        assertEquals(Shop.Answer.OWNED, Mastery.gild(journal, Rod.LATARNIKA));
        assertTrue(journal.mastery.shines(Rod.LATARNIKA));
        journal.mastery.turn(Rod.LATARNIKA);
        assertFalse(journal.mastery.shines(Rod.LATARNIKA));
        Journal read = again(journal);
        assertTrue(read.mastery.gilded(Rod.LATARNIKA));
        assertFalse(read.mastery.shines(Rod.LATARNIKA));
    }

    @Test
    void aFinishedRodToLookAtIsGoldenAndPaysNothing() {
        for (Rod rod : Rod.values()) {
            Journal journal = with(rod);
            long shells = journal.purse.shells();
            journal.mastery.finish(rod);
            assertEquals(Mastery.counts(rod), journal.mastery.mastered(rod), rod.label);
            assertEquals(Mastery.counts(rod), journal.mastery.shines(rod), rod.label);
            assertEquals(shells, journal.purse.shells());
            Journal read = again(journal);
            assertEquals(Mastery.counts(rod), read.mastery.shines(rod), rod.label);
        }
    }

    @Test
    void goldChangesNoNumberOfTheGame() {
        Journal journal = with(Rod.TROJZAB);
        int luck = journal.luck();
        int wait = journal.wait(100);
        master(journal);
        journal.purse = new Purse(Purse.MOST);
        assertEquals(Shop.Answer.DONE, Mastery.gild(journal, Rod.TROJZAB));
        assertEquals(luck, journal.luck());
        assertEquals(wait, journal.wait(100));
    }

    @Test
    void anOldFileBeginsAtZeroAndADamagedOneNeverPaysTwice() {
        Journal old = Journal.read("{\"version\":2,\"rods\":[\"latarnika\"],\"rod\":\"latarnika\"}")
                .journal();
        assertEquals(0, old.mastery.mastered());
        for (String broken : List.of("7", "{\"latarnika\":3}", "{\"latarnika\":{\"fish\":-4,\"paid\":true}}")) {
            Journal.Read read = Journal.read(
                    "{\"version\":2,\"rods\":[\"latarnika\"],\"rod\":\"latarnika\",\"mastery\":" + broken + "}");
            assertTrue(read.damaged());
            Journal journal = read.journal();
            assertEquals(0, journal.purse.shells());
            master(journal);
            assertTrue(journal.mastery.mastered(Rod.LATARNIKA));
            assertEquals(0, journal.purse.shells());
        }
    }

    @Test
    void theWordsFitTheWindow() {
        for (Rod rod : Mastery.rods()) {
            assertTrue(WindowArt.width(WindowArt.Size.S, Mastery.where(rod)) <= 152, Mastery.where(rod));
            for (Mastery.Line line : new Mastery().lines(rod)) {
                double wide = WindowArt.width(WindowArt.Size.S, line.words())
                        + WindowArt.width(WindowArt.Size.S, line.need() + " z " + line.need());
                assertTrue(wide <= 144, line.words());
            }
        }
    }

    @Test
    void everyGoldenRodIsInThePack() {
        Path pack = Path.of("..", "resourcepack", "pack", "assets", "mchosting", "items", "lowisko");
        for (Rod rod : Mastery.rods()) {
            for (String look : List.of("wedka_", "duza_wedka_", "mala_wedka_")) {
                assertTrue(Files.exists(pack.resolve("zlota_" + look + rod.id() + ".json")), look + rod.id());
            }
            for (int part = 0; part < 5; part++) {
                assertTrue(Files.exists(pack.resolve("zlota_wedka_" + rod.id() + "_" + part + ".json")), rod.label);
            }
        }
    }

    @Test
    void anyMessOfBitesKeepsTheCountsInTheirBounds() {
        for (int seed = 0; seed < 30; seed++) {
            Random random = new Random(seed);
            Journal journal = new Journal();
            journal.rods.addAll(List.of(Rod.values()));
            Knack knack = new Knack();
            for (int i = 0; i < 600; i++) {
                if (random.nextInt(40) == 0) journal.rod = Rod.values()[random.nextInt(Rod.values().length)];
                Island island = Island.values()[random.nextInt(5)];
                Mastery.landed(journal, knack.bite(island, journal, random), true, random.nextInt(4) == 0);
            }
            for (Rod rod : Mastery.rods()) {
                for (Mastery.Line line : journal.mastery.lines(rod)) assertTrue(line.done() <= line.need());
            }
            Journal read = again(journal);
            for (Rod rod : Mastery.rods()) assertEquals(journal.mastery.lines(rod), read.mastery.lines(rod));
        }
    }
}
