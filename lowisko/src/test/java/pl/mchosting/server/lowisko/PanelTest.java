package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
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
                List<String> lines =
                        Panel.lines(journal, place[0], place[1], bites.get(rod.ordinal()), null, 120, TODAY, true);
                assertTrue(lines.size() <= SidebarPanel.MAX_LINES - 4, "room for the shared part");
                for (String line : lines.subList(0, lines.size() - 2)) {
                    assertTrue(SidebarPanel.fits(line), line);
                }
            }
            journal.rod = Rod.PATYK;
            written.addAll(Panel.lines(journal, place[0], place[1], bites.getFirst(), null, 120, TODAY, true));
            written.add("");
        }
        Path out = Path.of("build/mapa/tablica.txt");
        Files.createDirectories(out.getParent());
        Files.write(out, written);
    }

    @Test
    void theBoardWorksWithoutThePack() {
        for (String line : Panel.lines(new Journal(), 0, 0, bites.getLast(), null, 1, TODAY, false)) {
            assertTrue(line.chars().noneMatch(c -> c >= 0xE000 && c < 0xF900), line);
        }
    }
}
