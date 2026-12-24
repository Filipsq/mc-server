package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.EnumSet;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.SquadArt.Digits;
import pl.mchosting.server.legendy.SquadArt.Sheet;

/** The pictures of the companion windows are in the resource pack where {@link SquadArt} looks for them. */
final class SquadFontTest {
    private static DrawnFont font;

    @BeforeAll
    static void font() throws IOException {
        font = new DrawnFont("legendy_druzyna");
    }

    @Test
    void theFontHoldsTheSheets() {
        font.holds(Sheet.values());
    }

    @Test
    void thePenStandsRightBehindANumber() {
        EnumSet.complementOf(EnumSet.of(Digits.HITS, Digits.STATE)).forEach(font::counts);
    }

    @Test
    void everyListOfPicturesHasOneForEachOfItsNames() {
        assertTrue(SquadArt.Title.values().length + CompanionBook.ALBUM_PAGES <= rows(Sheet.TITLE));
        assertEquals(rows(Sheet.CARD_BUTTON), SquadArt.Button.values().length);
        assertEquals(rows(Sheet.EMPTY_TOP), SquadArt.Place.values().length);
        assertEquals(rows(Sheet.WIDE), SquadArt.Wide.values().length);
        assertEquals(rows(Sheet.STRIP), SquadArt.Strip.FIRST + SquadArt.Strip.values().length);
        assertEquals(rows(Sheet.CHIP), SquadArt.Strip.FIRST);
        assertEquals(rows(Sheet.BOND), 2 * SynergyView.Bond.ALL.size());
        assertEquals(rows(Sheet.FULL_NAME), Roster.NAMES.length);
        assertEquals(rows(Sheet.RANK), Roster.RANKS.length);
        assertEquals(rows(Sheet.UPGRADE), Roster.MAX_STARS + 1);
        for (int hero = 0; hero < Roster.NAMES.length; hero++) {
            assertTrue(SquadArt.nameRow(hero) < Math.min(rows(Sheet.CARD_NAME), rows(Sheet.TILE_NAME)));
            assertTrue(SquadArt.titleRow(hero) < rows(Sheet.CARD_TITLE));
            assertNotNull(SquadArt.rank(hero));
        }
    }

    private static int rows(Sheet sheet) {
        return sheet.pictures().rows();
    }
}
