package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The house is a goal for the whole game and its fish help without playing it; the tables go to build/rozwoj/dom.txt. */
final class HomeSimTest {

    private static final int PLAYERS = 30;

    @Test
    void theFishHelpButFishingBringsMore() throws IOException {
        Files.createDirectories(Path.of("build/rozwoj"));
        Files.writeString(
                Path.of("build/rozwoj/dom.txt"),
                HomeSim.table(GrowthSim.USUAL, PLAYERS, 20) + HomeSim.table(GrowthSim.CLUMSY, PLAYERS, 20));
        List<HomeSim> runs = HomeSim.runs(PLAYERS, GrowthSim.USUAL, 20);
        for (int half = 2; half < 40; half++) {
            double share = HomeSim.share(runs, half);
            assertTrue(share >= 5 && share <= 25, "half hour " + half + ": " + share + "%");
        }
    }

    @Test
    void theFirstHouseComesInTheFirstHourAndThePalaceLast() {
        List<HomeSim> runs = HomeSim.runs(PLAYERS, GrowthSim.USUAL, 20);
        double first = HomeSim.paid(runs, 1);
        double last = HomeSim.paid(runs, Stage.MOST);
        assertTrue(first >= 15 && first <= 55, "the first after " + first + " minutes");
        assertTrue(last >= 10 * 60 && last <= 20 * 60, "the last after " + last + " minutes");
    }
}
