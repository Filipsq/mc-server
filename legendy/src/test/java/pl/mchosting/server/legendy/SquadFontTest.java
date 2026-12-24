package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.SquadArt.Digits;
import pl.mchosting.server.legendy.SquadArt.Sheet;

/**
 * The pictures of the companion windows: the font of the resource pack has them where {@link SquadArt} looks for them,
 * and every one is as wide as the code thinks. Skipped when the pack is not next to the module.
 */
final class SquadFontTest {
    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting");
    private static final int WINDOW = 176;

    /** The rows of characters of every sheet, one list for each height it is there for. */
    private static final Map<String, List<List<String>>> sheets = new HashMap<>();
    /** How far a character moves the pen. */
    private static final Map<Integer, Integer> advances = new HashMap<>();

    @BeforeAll
    static void font() throws IOException {
        Path file = PACK.resolve("font").resolve("legendy_druzyna.json");
        assumeTrue(Files.isRegularFile(file), "resource pack not found next to the module");
        Map<String, BufferedImage> images = new HashMap<>();
        for (var element :
                JsonParser.parseString(Files.readString(file)).getAsJsonObject().getAsJsonArray("providers")) {
            var provider = element.getAsJsonObject();
            if (provider.get("type").getAsString().equals("space")) {
                for (var e : provider.getAsJsonObject("advances").entrySet())
                    put(e.getKey().codePointAt(0), e.getValue().getAsInt());
                continue;
            }
            String path = provider.get("file").getAsString().substring("mchosting:".length());
            BufferedImage image = images.get(path);
            if (image == null)
                images.put(
                        path,
                        image = ImageIO.read(
                                PACK.resolve("textures").resolve(path).toFile()));
            List<String> rows = new ArrayList<>();
            for (var row : provider.getAsJsonArray("chars")) rows.add(row.getAsString());
            sheets.computeIfAbsent(path.substring(path.lastIndexOf('/') + 1), name -> new ArrayList<>())
                    .add(rows);
            int height = provider.get("height").getAsInt();
            assertTrue(provider.get("ascent").getAsInt() <= height, path);
            int wide = image.getWidth() / rows.getFirst().length(), high = image.getHeight() / rows.size();
            assertTrue(wide <= 256 && high <= 256, path + " is too large for the game");
            for (int row = 0; row < rows.size(); row++)
                for (int column = 0; column < rows.get(row).length(); column++) {
                    int used = used(image.getSubimage(column * wide, row * high, wide, high));
                    put(rows.get(row).charAt(column), (int) (.5 + used * (double) height / high) + 1);
                }
        }
    }

    private static void put(int character, int advance) {
        assertNull(advances.put(character, advance), "used twice: U+" + Integer.toHexString(character));
    }

    /** The game measures a picture up to its last column that is not fully transparent. */
    private static int used(BufferedImage cell) {
        for (int x = cell.getWidth() - 1; x >= 0; x--)
            for (int y = 0; y < cell.getHeight(); y++) if (cell.getRGB(x, y) >>> 24 != 0) return x + 1;
        return 0;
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
    void everySheetIsWhereTheCodeLooksForIt() {
        for (Sheet sheet : Sheet.values()) {
            var heights = sheets.get(sheet.name().toLowerCase(Locale.ROOT) + ".png");
            assertNotNull(heights, "no pictures for " + sheet);
            assertEquals(sheet.heights, heights.size(), sheet + ": heights");
            for (int height = 0; height < sheet.heights; height++) {
                List<String> rows = heights.get(height);
                assertEquals(sheet.rows, rows.size(), sheet + ": rows");
                for (int row = 0; row < sheet.rows; row++) {
                    assertEquals(sheet.parts(), rows.get(row).length(), sheet + ": parts");
                    assertEquals(sheet.code(row, height), rows.get(row).charAt(0), sheet + " " + row + " " + height);
                }
            }
        }
        assertEquals(Sheet.values().length, sheets.size(), "sheets the code does not know: " + sheets.keySet());
    }

    @Test
    void everyPictureIsAsWideAsTheCodeThinksAndInsideTheWindow() {
        for (Sheet sheet : Sheet.values()) {
            assertTrue(sheet.left + sheet.width <= WINDOW, sheet.toString());
            for (int height = 0; height < sheet.heights; height++)
                for (int row = 0; row < sheet.rows; row++)
                    assertEquals(sheet.width + 1, width(sheet.chars(row, height)), sheet + " " + row);
        }
    }

    @Test
    void thePenStandsRightBehindANumber() {
        for (Digits digits : Digits.values())
            for (String value : List.of("0", "7", "210", "+42", "−15", "999 999", "1/2", "12345678", "9"))
                assertEquals(digits.width(value), width(digits.chars(value, 0)), digits + " " + value);
    }

    @Test
    void everyListOfPicturesHasOneForEachOfItsNames() {
        assertTrue(SquadArt.Title.values().length + CompanionBook.ALBUM_PAGES <= Sheet.TITLE.rows);
        assertEquals(Sheet.CARD_BUTTON.rows, SquadArt.Button.values().length);
        assertEquals(Sheet.EMPTY_TOP.rows, SquadArt.Place.values().length);
        assertEquals(Sheet.WIDE.rows, SquadArt.Wide.values().length);
        assertEquals(Sheet.STRIP.rows, SquadArt.Strip.FIRST + SquadArt.Strip.values().length);
        assertEquals(Sheet.CHIP.rows, SquadArt.Strip.FIRST);
        assertEquals(Sheet.BOND.rows, 2 * SynergyView.Bond.ALL.size());
        assertEquals(Sheet.FULL_NAME.rows, Roster.NAMES.length);
        assertEquals(Sheet.RANK.rows, Roster.RANKS.length);
        assertEquals(Sheet.UPGRADE.rows, Roster.MAX_STARS + 1);
        for (int hero = 0; hero < Roster.NAMES.length; hero++) {
            assertTrue(SquadArt.nameRow(hero) < Sheet.CARD_NAME.rows && SquadArt.nameRow(hero) < Sheet.TILE_NAME.rows);
            assertTrue(SquadArt.titleRow(hero) < Sheet.CARD_TITLE.rows);
            assertNotNull(SquadArt.rank(hero));
        }
    }
}
