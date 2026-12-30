package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.SidebarPanel;

class PanelTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 26);

    /** Everything the board can say about the water. */
    private final List<String> bites = new ArrayList<>();

    @BeforeEach
    void water() {
        for (Reach reach : Reach.values()) {
            bites.add(Panel.bites(reach, Optional.empty(), 0, false));
            bites.add(Panel.bites(reach, Optional.empty(), 0, true));
            for (Groundbait kind : Groundbait.values()) {
                bites.add(Panel.bites(reach, Optional.of(new Patch(new UUID(0, 1), kind, 0, 0, 4, 0, 9)), 299, true));
            }
        }
    }

    /** Whatever a player has and wherever they are, no line runs over the frame and none is hidden. */
    @Test
    void everyLineFitsTheFrame() throws IOException {
        List<String> written = new ArrayList<>();
        Journal journal = new Journal();
        journal.schooling.course().finish();
        journal.purse = journal.purse.plus(Purse.MOST);
        journal.chart.set(0, Sea.CELLS * Sea.CELLS);
        List<double[]> places = new ArrayList<>(List.of(new double[] {-150, 60}));
        for (Island island : Island.values()) {
            places.add(new double[] {island.x, island.z});
        }
        for (double[] place : places) {
            for (Rod rod : Rod.values()) {
                journal.rod = rod;
                journal.boat = Boat.values()[rod.ordinal() % Boat.values().length];
                List<String> lines = Panel.lines(
                        journal,
                        place[0],
                        place[1],
                        bites.get(rod.ordinal()),
                        Optional.empty(),
                        null,
                        120,
                        TODAY,
                        true);
                assertTrue(lines.size() <= SidebarPanel.MAX_LINES - 4, "room for the shared part");
                for (String line : lines.subList(0, lines.size() - 2)) {
                    assertTrue(SidebarPanel.fits(line), line);
                }
            }
            journal.rod = Rod.PATYK;
            written.addAll(Panel.lines(
                    journal, place[0], place[1], bites.getFirst(), Optional.empty(), null, 120, TODAY, true));
            written.add("");
        }
        Path out = Path.of("build/mapa/tablica.txt");
        Files.createDirectories(out.getParent());
        Files.write(out, written);
    }

    /** After the first tasks the last line of the game tells about the tavern, as long as the cook waits for something. */
    @Test
    void theTavernTakesThePlaceOfTheFirstTasks() {
        Journal journal = new Journal();
        journal.schooling.course().finish();
        journal.tasks = Tasks.First.values().length;
        int without = board(journal, false).size();
        Tavern.refresh(journal, 20_814);
        assertEquals(without + 1, board(journal, false).size());
        assertTrue(tavern(journal).contains("Tawerna "), tavern(journal));
        Species wanted = journal.tavern.orders().get(1).species();
        for (int i = 0; i < 2; i++) {
            journal.net.add(
                    new Catch(wanted.id(), Island.PORT, wanted.rarity, 1000, 100, Optional.empty(), false, false));
        }
        assertTrue(tavern(journal).contains("Do tawerny!"), tavern(journal));
        assertTrue(Tavern.give(journal, 1, new Random(1)).isPresent());
        assertTrue(tavern(journal).contains("Tawerna "), tavern(journal));
    }

    /** The lessons say at the top of the screen what to do now, and the board does not say anything else. */
    @Test
    void whoeverStillLearnsHasOneThingToThinkOf() {
        Journal journal = new Journal();
        int learning = board(journal, false).size();
        Tavern.first(journal);
        assertEquals(1, journal.tavern.open());
        assertEquals(learning, board(journal, false).size());
        assertTrue(board(journal, false).stream().noneMatch(line -> line.contains(" za ")));
        journal.schooling.course().finish();
        assertEquals(learning + 1, board(journal, false).size());
        assertTrue(tavern(journal).contains(Tasks.First.POLOW.brief), tavern(journal));
    }

    /** What the next rod and boat cost, or that it is time to go back for them. */
    @Test
    void theBoardSaysWhatToFishFor() {
        Journal journal = new Journal();
        journal.schooling.course().finish();
        Rod rod = Goals.rod(journal).orElseThrow();
        assertTrue(said(journal, "Wędka za", SidebarPanel.number(rod.price)));
        assertTrue(said(
                journal, "Łódka za", SidebarPanel.number(Goals.boat(journal).orElseThrow().price)));
        while (Shop.worth(journal) < rod.price) {
            journal.net.add(new Catch(
                    Species.PLOTKA.id(),
                    Island.PORT,
                    Species.PLOTKA.rarity,
                    1000,
                    100,
                    Optional.empty(),
                    false,
                    false));
        }
        assertTrue(said(journal, "Wracaj po wędkę!"));
        journal.net.clear();
        journal.purse = journal.purse.plus(rod.price);
        assertTrue(said(journal, "Stać Cię na wędkę!"));
        // An angler who has it is still to be found.
        journal.purse = journal.purse.plus(Purse.MOST);
        for (Rod one : Rod.values()) {
            if (one.island == Island.PORT && one.price > 0) {
                journal.rods.add(one);
            }
        }
        assertTrue(said(journal, "Wędka", "Zatoka"));
        // With everything bought the board tells what is in use.
        journal.rods.addAll(List.of(Rod.values()));
        journal.boats.addAll(List.of(Boat.values()));
        journal.rod = Rod.BAMBUSOWA;
        assertTrue(said(journal, Rod.BAMBUSOWA.label.replace("Wędka ", "")));
        assertTrue(said(journal, journal.boat.label));
    }

    /** Every price and every name of a goal fits the frame. */
    @Test
    void everyGoalFitsTheFrame() {
        for (long shells : new long[] {0, Purse.MOST}) {
            Journal journal = new Journal();
            journal.schooling.course().finish();
            journal.purse = journal.purse.plus(shells);
            for (int i = 0; i < 40; i++) {
                List<String> lines = board(journal, true);
                for (String line : lines.subList(0, lines.size() - 2)) {
                    assertTrue(SidebarPanel.fits(line), line);
                }
                Goals.rod(journal).ifPresent(journal.rods::add);
                Optional<Boat> boat = Goals.boat(journal);
                if (boat.isPresent()) {
                    Purse before = journal.purse;
                    journal.purse = journal.purse.plus(Purse.MOST);
                    if (Keel.next(journal, boat.get()).isEmpty()
                            || Keel.build(journal, boat.get()).orElseThrow()) {
                        journal.boats.add(boat.get());
                    }
                    journal.purse = before;
                }
            }
            assertTrue(Goals.rod(journal).isEmpty() && Goals.boat(journal).isEmpty());
        }
    }

    /** A new point in the tree is not to be missed: it takes the place of the map. */
    @Test
    void thePointsOfTheTreeStandOnTheBoard() {
        Journal journal = new Journal();
        journal.schooling.course().finish();
        assertTrue(said(journal, "Odkryte"));
        journal.practice = Practice.step(1) + Practice.step(2);
        assertTrue(Skills.points(journal) > 0);
        assertTrue(said(journal, "Drzewko:", "" + Skills.points(journal)));
        assertTrue(board(journal, false).stream().noneMatch(line -> line.contains("Odkryte")));
    }

    /** Whether one line has all these words in it. */
    private static boolean said(Journal journal, String... words) {
        return board(journal, false).stream().anyMatch(line -> Stream.of(words).allMatch(line::contains));
    }

    private static List<String> board(Journal journal, boolean pack) {
        return Panel.lines(journal, Island.PORT.x, Island.PORT.z, "", Optional.empty(), null, 12, TODAY, pack);
    }

    /** The last line above the shared part, which fits the frame also with the letters of the pack. */
    private static String tavern(Journal journal) {
        List<String> lines = board(journal, true);
        String line = lines.get(lines.size() - 3);
        assertTrue(SidebarPanel.fits(line), line);
        return board(journal, false).get(lines.size() - 3);
    }

    @Test
    void theBoardWorksWithoutThePack() {
        for (String line : Panel.lines(new Journal(), 0, 0, bites.getLast(), Optional.empty(), null, 1, TODAY, false)) {
            assertTrue(line.chars().noneMatch(c -> c >= 0xE000 && c < 0xF900), line);
        }
    }
}
