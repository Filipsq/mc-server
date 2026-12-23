package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The pictures of the tutorial: every one is in the resource pack and as wide as the code thinks. */
final class TutorialFontTest {
    private static Map<Integer, Integer> advances;

    @BeforeAll
    static void font() throws IOException {
        advances = HudFontTest.advances("legendy_samouczek");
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
    void theSentenceStandsInTheMiddleOfItsPlate() {
        for (int step = 1; step <= TutorialStep.COUNT + 1; step++)
            for (int words = 0; words <= TutorialCue.WIDEST; words++) {
                assertEquals(0, width(TutorialArt.plate(words, step)), "step " + step + ", " + words + " pixels");
                int plate = TutorialArt.plate(words);
                assertTrue(plate >= TutorialArt.LEAST && plate >= words + 20 && (plate - words) % 2 == 0);
            }
    }

    @Test
    void theArrowOverTheHotbarDoesNotMoveTheWords() {
        for (int slot = 0; slot < 9; slot++)
            for (int now = 0; now < 12; now += 6) assertEquals(0, width(TutorialArt.hotbarChars(slot, now)));
    }

    @Test
    void picturesOverTheWindowsAreAsWideAsTheirButtons() {
        for (TutorialArt.Spot spot : TutorialArt.Spot.values())
            assertEquals(spot.width() + 1, width(spot.chars()), spot.toString());
        assertEquals(33, width(TutorialArt.CHEVRON));
    }
}
