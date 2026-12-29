package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class KlaserTest {

    /** The first step on the first evening, the last one only for the most patient; the table goes to build/rozwoj. */
    @Test
    void theStepsAreSpreadOverTheWholeGame() throws IOException {
        double[] middle = KlaserSim.middle(9, 1500);
        Files.createDirectories(Path.of("build/rozwoj"));
        Files.writeString(Path.of("build/rozwoj/klaser.txt"), KlaserSim.table(middle));
        assertTrue(middle[0] <= 2, "first step after " + middle[0]);
        for (int step = 1; step < middle.length; step++) {
            assertTrue(middle[step] >= middle[step - 1]);
        }
        assertTrue(middle[middle.length - 1] > 150, "last step after " + middle[middle.length - 1]);
    }

    @Test
    void everyVersionOfAFishIsFoundAndPaidOnce() {
        Journal journal = new Journal();
        Random random = new Random(3);
        long shells = 0;
        for (Version version : Version.values()) {
            for (int again = 0; again < 3; again++) {
                journal.land(Island.PORT, Fish.of(Species.KARP, Optional.ofNullable(version.mutation), random));
            }
            shells += Klaser.pays(Rarity.LEGENDARNA, version, Island.PORT);
        }
        assertEquals(EnumSet.allOf(Version.class), journal.album.versions(Species.KARP));
        assertEquals(1, journal.album.count(Page.PORT, Version.ZLOTA));
        assertEquals(5, journal.album.count());
        assertEquals(shells, journal.purse.shells());
        assertEquals(
                List.of(Version.values()),
                journal.klaser.news().stream().map(Klaser.Find::version).toList());
        assertTrue(journal.klaser.news().isEmpty());
    }

    /** A golden fish is not an ordinary one, but a rarer place in the same album. */
    @Test
    void aFishFirstCaughtInAnotherLookStillMissesTheOrdinaryOne() {
        Journal journal = new Journal();
        journal.land(Island.PORT, Fish.of(Species.OKON, Optional.of(Mutation.LODOWA), new Random(1)));
        assertEquals(1, journal.album.species(Island.PORT));
        assertEquals(Set.of(Version.LODOWA), journal.album.versions(Species.OKON));
        assertEquals(0, journal.album.count(Page.PORT, Version.ZWYKLA));
    }

    @Test
    void theStepsPayWhatTheFarthestIslandIsWorthAndTheirLuckStays() {
        Journal journal = new Journal();
        journal.tasks = Tasks.First.values().length;
        journal.sights.add(Island.FIORD.id());
        Random random = new Random(4);
        catchAll(journal, Page.PORT, random);
        List<Tasks.Prize> prizes = Tasks.settle(journal);
        assertEquals(2, journal.klaser.steps);
        assertEquals(3, journal.klaser.luck());
        assertEquals(Optional.of("Zbieracz Ryb"), journal.klaser.title());
        assertEquals(Luck.PAGE + 3, journal.luck());
        assertTrue(prizes.stream()
                .anyMatch(prize -> prize.what().equals("Klaser: 100 wersji")
                        && prize.shells() == Klaser.Step.SETKA.shells(journal)));
        assertEquals(300 * 8, Klaser.Step.SETKA.shells(journal));
        assertTrue(Tasks.settle(journal).isEmpty());
        for (Page page : Page.values()) {
            catchAll(journal, page, random);
        }
        Tasks.settle(journal);
        assertEquals(660, Klaser.ALL);
        assertEquals(Klaser.ALL, journal.album.count());
        assertEquals(Optional.empty(), journal.klaser.next());
        assertEquals(Optional.of("Mistrz Klasera"), journal.klaser.title());
    }

    private static void catchAll(Journal journal, Page page, Random random) {
        for (Species species : Species.of(page)) {
            for (Version version : Version.values()) {
                journal.land(Island.PORT, Fish.of(species, Optional.ofNullable(version.mutation), random));
            }
        }
        journal.net.clear();
    }

    /** Only a kind that is known gets help, the commonest version comes first, and a full set needs none. */
    @Test
    void helpBringsWhatIsMissing() {
        Klaser klaser = new Klaser();
        Album album = new Album();
        Random random = new Random(5);
        Fish mythic = Fish.of(Species.PLASZCZKA, Optional.empty(), random);
        for (int i = 0; i < 100; i++) {
            assertSame(mythic, klaser.helps(mythic, album, random));
        }
        for (Version version : Version.values()) {
            album.add(Page.PORT, "plaszczka", 1000, Optional.ofNullable(version.mutation));
            Set<Optional<Mutation>> seen = new HashSet<>();
            for (int i = 0; i < 200; i++) {
                seen.add(klaser.helps(mythic, album, random).mutation());
            }
            int next = version.ordinal();
            assertEquals(
                    next == Mutation.values().length
                            ? Set.of(Optional.empty())
                            : Set.of(Optional.empty(), Optional.of(Mutation.values()[next])),
                    seen);
        }
    }

    /** Nobody waits for ever: after so many of its kind the next version is certain, and the count survives a restart. */
    @Test
    void theNextVersionComesInTheEnd() {
        Species common = Species.of(Island.PORT, Rarity.ZWYKLA).getFirst();
        Journal journal = new Journal();
        journal.land(Island.PORT, Fish.of(common, Optional.empty(), new Random(1)));
        assertEquals(100, journal.klaser.left(common));
        for (int i = 0; i < 99; i++) {
            journal.land(Island.PORT, Fish.of(common, Optional.empty(), new Random(i)));
        }
        Journal again = Journal.read(journal.write()).journal();
        assertEquals(1, again.klaser.left(common));
        Fish next = again.klaser.helps(Fish.of(common, Optional.empty(), new Random(2)), again.album, new Random(3));
        assertEquals(Optional.of(Mutation.BLYSZCZACA), next.mutation());
        // Also when a version bites that the player has already: the promise is for a new one.
        again.land(Island.PORT, Fish.of(common, Optional.of(Mutation.ZLOTA), new Random(4)));
        for (int i = 0; i < 99; i++) {
            again.land(Island.PORT, Fish.of(common, Optional.empty(), new Random(i)));
        }
        Fish old = Fish.of(common, Optional.of(Mutation.ZLOTA), new Random(5));
        assertEquals(
                Optional.of(Mutation.BLYSZCZACA),
                again.klaser.helps(old, again.album, new Random(3)).mutation());
        again.land(Island.PORT, next);
        assertEquals(100, again.klaser.left(common));
    }
}
