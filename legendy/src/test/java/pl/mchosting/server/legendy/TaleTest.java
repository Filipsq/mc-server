package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.SteadyGlide.Pose;

/** A tale has every picture and figure it names, what is written stands in the middle, and the camera flies softly. */
final class TaleTest {
    private static final Path FIGURES = Path.of("..", "core", "src", "main", "resources", "postacie");
    private static Map<Integer, Integer> advances;

    @BeforeAll
    static void font() throws IOException {
        advances = HudFontTest.advances("legendy_opowiesc");
    }

    private static int width(String line) {
        int pen = 0;
        for (int glyph : line.codePoints().toArray()) {
            assertTrue(advances.containsKey(glyph), "missing U+" + Integer.toHexString(glyph));
            pen += advances.get(glyph);
        }
        return pen;
    }

    @Test
    void whatIsWrittenStandsInTheMiddleOfTheScreen() {
        for (Tale tale : Tales.ALL) {
            assertEquals(0, width(TaleFace.topChars(tale)));
            assertEquals(0, width(TaleFace.bossChars(tale)));
            for (int t = 0; t <= tale.end(); t++) {
                assertEquals(0, width(TaleFace.lowChars(tale, t, false)), "tick " + t);
                assertEquals(0, width(TaleFace.lowChars(tale, t, true)), "tick " + t);
            }
        }
    }

    @Test
    void everyFigurePlaysOnceAndLeavesBeforeItsPlanIsOver() throws IOException {
        for (Tale tale : Tales.ALL)
            for (Tale.Role role : tale.roles()) {
                String[] head = Files.readAllLines(FIGURES.resolve(role.figure() + ".txt")).stream()
                        .filter(line -> line.startsWith("figura "))
                        .findFirst()
                        .orElseThrow()
                        .split(" ");
                assertEquals("raz", head[head.length - 1], role.figure());
                assertTrue(role.leaves() - role.plays() <= Integer.parseInt(head[1]), role.figure());
            }
    }

    @Test
    void itGetsDarkOnceAndTheDayIsBackWithTheWanderer() {
        for (Tale tale : Tales.ALL)
            for (long day : new long[] {3000, 13000, 18000}) {
                long before = day;
                for (int t = 0; t < tale.cut(); t++) {
                    long now = tale.time(t, day);
                    assertTrue(now >= before, "tick " + t);
                    before = now;
                }
                assertTrue(before >= 14000);
                assertEquals(day, tale.time(tale.cut(), day));
            }
    }

    @Test
    void theCameraJumpsOnlyInTheDark() {
        for (Tale tale : Tales.ALL)
            for (int t = 1; t <= tale.end(); t++) {
                if (t == tale.cut()) continue;
                Pose a = tale.eye(t - 1), b = tale.eye(t);
                assertTrue(Math.hypot(Math.hypot(b.x() - a.x(), b.z() - a.z()), b.y() - a.y()) < .6, "tick " + t);
                assertTrue(Math.abs(Math.IEEEremainder(b.yaw() - a.yaw(), 360)) < 8, "tick " + t);
                assertTrue(Math.abs(b.pitch() - a.pitch()) < 8, "tick " + t);
            }
    }
}
