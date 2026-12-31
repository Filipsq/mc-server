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
        List<GrowthSim.Run> runs = GrowthSim.runs(PLAYERS, GrowthSim.USUAL, 1);
        near(runs, "LODZ", 7, 15);
        near(runs, "ZATOKA", 8, 25);
        // Also for somebody who plays badly.
        near(GrowthSim.runs(PLAYERS, GrowthSim.CLUMSY, 1), "ZATOKA", 8, 30);
    }

    /** All five islands take about six hours, although a part of a big boat can be paid long before the last one. */
    @Test
    void thePricesOpenAnIslandWhenTheyShould() throws IOException {
        StringBuilder out = new StringBuilder();
        for (GrowthSim.Hands hands : List.of(GrowthSim.USUAL, GrowthSim.CLUMSY, GrowthSim.SKILLED)) {
            out.append(GrowthSim.table(hands, PLAYERS));
        }
        Files.createDirectories(Path.of("build/rozwoj"));
        Files.writeString(Path.of("build/rozwoj/rozwoj.txt"), out);

        List<GrowthSim.Run> runs = GrowthSim.runs(PLAYERS, GrowthSim.USUAL, 10);
        near(runs, "KUTER", 75, 110);
        near(runs, "PAROWIEC", 165, 220);
        near(runs, "FREGATA", 335, 420);
    }

    /** A boat bought only for fun costs a little time and never saves any: the way through the game stays as long as it is. */
    @Test
    void aBoatForFunIsNoShortCut() {
        List<GrowthSim.Run> usual = GrowthSim.runs(PLAYERS, GrowthSim.USUAL, 10);
        for (Boat fun : List.of(Boat.PONTON, Boat.SMOCZA, Boat.MOTOROWKA, Boat.TRAWLER)) {
            Boat next = fun.price < Boat.KUTER.price
                    ? Boat.KUTER
                    : fun.price < Boat.PAROWIEC.price ? Boat.PAROWIEC : Boat.FREGATA;
            List<GrowthSim.Run> runs = GrowthSim.runs(PLAYERS, GrowthSim.USUAL, 12, fun);
            double before = GrowthSim.middle(usual, next.name());
            double now = GrowthSim.middle(runs, next.name());
            assertTrue(GrowthSim.middle(runs, fun.name()) < now, fun + " comes before " + next);
            assertTrue(now > before * 0.95, fun + ": " + next + " after " + now + " minutes, without it " + before);
        }
    }

    /** The first points of the tree come early, and the last one not before everything else has been seen. */
    @Test
    void theTreeOfSkillsGrowsAsLongAsTheGame() {
        List<GrowthSim.Run> runs = GrowthSim.runs(PLAYERS, GrowthSim.USUAL, 12);
        near(runs, "poziom 5", 7, 17);
        near(runs, "poziom 10", 45, 90);
        near(runs, "całe drzewko", 525, 690);
    }

    /** Better bait is nice to have, but it must not shorten the voyage. */
    @Test
    void baitDoesNotMakeTheWayToTheLastIslandMuchShorter() {
        double with = GrowthSim.middle(GrowthSim.runs(PLAYERS, GrowthSim.USUAL, 10), "MIASTO");
        double without = GrowthSim.middle(GrowthSim.runs(PLAYERS, GrowthSim.USUAL, 10, false), "MIASTO");
        assertTrue(with > without * 0.9 && with < without * 1.05, with + " minutes, without bait " + without);
    }

    private static void near(List<GrowthSim.Run> runs, String what, int least, int most) {
        double minutes = GrowthSim.middle(runs, what);
        assertTrue(minutes >= least && minutes <= most, what + " after " + Math.round(minutes) + " minutes");
    }
}
