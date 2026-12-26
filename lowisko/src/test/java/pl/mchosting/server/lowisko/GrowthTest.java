package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** How long a usual player needs for every boat; the tables go to {@code build/rozwoj/rozwoj.txt}. */
final class GrowthTest {

    private static final int PLAYERS = 60;

    /** The first evening: the boat after a quarter of an hour, the second island in the first half hour. */
    @Test
    void theFirstHalfHourAlreadyBringsABoatAndASecondIsland() {
        List<GrowthSim.Run> runs = GrowthSim.runs(PLAYERS, GrowthSim.USUAL, GrowthSim.Prices2.GAME, 1);
        near(runs, "LODZ", 7, 15);
        near(runs, "ZATOKA", 8, 25);
        // Also for somebody who plays badly.
        near(GrowthSim.runs(PLAYERS, GrowthSim.CLUMSY, GrowthSim.Prices2.GAME, 1), "ZATOKA", 8, 30);
    }

    /** The recommended prices lead through all five islands in about seven hours. */
    @Test
    void theRecommendedPricesOpenAnIslandWhenTheyShould() throws IOException {
        List<GrowthSim.Run> runs = GrowthSim.runs(PLAYERS, GrowthSim.USUAL, GrowthSim.Prices2.BETTER, 10);
        near(runs, "LODZ", 7, 15);
        near(runs, "ZATOKA", 8, 25);
        near(runs, "KUTER", 75, 110);
        near(runs, "PAROWIEC", 180, 235);
        near(runs, "FREGATA", 370, 450);

        StringBuilder out = new StringBuilder();
        for (GrowthSim.Hands hands : List.of(GrowthSim.USUAL, GrowthSim.CLUMSY, GrowthSim.SKILLED)) {
            out.append(GrowthSim.table(hands, GrowthSim.Prices2.GAME, PLAYERS));
            out.append(GrowthSim.table(hands, GrowthSim.Prices2.BETTER, PLAYERS));
        }
        Files.createDirectories(Path.of("build/rozwoj"));
        Files.writeString(Path.of("build/rozwoj/rozwoj.txt"), out);
    }

    private static void near(List<GrowthSim.Run> runs, String what, int least, int most) {
        double minutes = GrowthSim.middle(runs, what);
        assertTrue(minutes >= least && minutes <= most, what + " after " + Math.round(minutes) + " minutes");
    }
}
