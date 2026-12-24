package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.GuildArt.Bar;
import pl.mchosting.server.legendy.GuildArt.Sheet;

/** The pictures of the guild windows are in the resource pack where {@link GuildArt} looks for them. */
final class GuildFontTest {
    @Test
    void theFontHoldsTheSheets() throws IOException {
        new DrawnFont("legendy_gildia").holds(Sheet.values());
    }

    @Test
    void everyListOfPicturesHasOneForEachOfItsNames() {
        assertEquals(rows(Sheet.NOBODY), GuildArt.Nobody.values().length);
        assertEquals(rows(Sheet.BUTTON), GuildArt.RowButton.values().length);
        assertEquals(rows(Sheet.TAB), Chronicle.Filter.values().length);
        assertEquals(rows(Sheet.EVENT), Chronicle.Type.values().length);
        assertEquals(rows(Sheet.MEDAL), GuildArt.MEDALS.length);
        assertEquals(rows(Sheet.BRANCH), GuildTree.BRANCHES);
        assertEquals(rows(Sheet.BONUS), GuildTree.BRANCHES);
        assertEquals(rows(Sheet.GOAL), GuildArt.Goal.values().length);
        assertEquals(rows(Sheet.BUY), GuildArt.Buy.values().length);
        // Every sum, everything there is, and a sum to type in.
        assertEquals(rows(Sheet.AMOUNT_OFF), GuildMoneyScreens.AMOUNTS.length + 2);
        assertEquals(rows(Sheet.ACT), GuildArt.Act.values().length);
        assertEquals(rows(Sheet.QUESTION), GuildArt.Ask.values().length);
        assertEquals(rows(Sheet.YES), GuildArt.Ask.values().length);
        assertEquals(rows(Sheet.RAID), GuildArt.Raid.values().length);
    }

    @Test
    void aListHasAPictureForEveryRow() {
        assertEquals(GuildPeopleScreens.ROWS, Sheet.MINE.pictures().heights());
        assertEquals(GuildPeopleScreens.ROWS - 1, Sheet.LINE.pictures().heights());
        assertEquals(GuildPeopleScreens.ROWS, Sheet.BUTTON.pictures().heights());
        assertEquals(GuildMoneyScreens.ROWS, GuildPeopleScreens.ROWS);
        assertEquals(GuildChronicleScreen.ROWS, Sheet.EVENT.pictures().heights());
        assertEquals(Bar.values().length, Sheet.FILL.pictures().heights());
    }

    @Test
    void everyUpgradeHasItsOwnPlaceInTheTree() {
        Set<Integer> slots = new HashSet<>();
        for (int upgrade = 0; upgrade < GuildTree.SIZE; upgrade++) {
            assertTrue(slots.add(GuildArt.slot(upgrade)), GuildTree.label(upgrade));
            // The last row of the window belongs to its buttons.
            assertTrue(GuildArt.slot(upgrade) < 45);
        }
        // What is needed first stands lower.
        for (int[] edge : GuildTree.EDGES) assertTrue(GuildArt.row(edge[0]) > GuildArt.row(edge[1]));
    }

    @Test
    void aBarIsFullOnlyWhenAllIsThere() {
        assertEquals(0, Bar.fill(0, 60_000, 62));
        assertEquals(1, Bar.fill(1, 60_000, 62), "the first point shows");
        assertEquals(31, Bar.fill(30_000, 60_000, 62));
        assertEquals(61, Bar.fill(59_999, 60_000, 62), "not full yet");
        assertEquals(62, Bar.fill(60_000, 60_000, 62));
        assertEquals(62, Bar.fill(Long.MAX_VALUE, 60_000, 62));
        assertEquals(0, Bar.fill(5, 0, 62));
    }

    private static int rows(Sheet sheet) {
        return sheet.pictures().rows();
    }
}
