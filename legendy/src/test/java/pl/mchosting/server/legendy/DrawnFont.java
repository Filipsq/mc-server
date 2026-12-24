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

/** A font of pictures ({@link Pictures}) as the game reads it from the resource pack. */
final class DrawnFont {
    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting");
    private static final int WINDOW = 176;

    /** The characters of every sheet, one string for each height it is there for. */
    private final Map<String, List<String>> sheets = new HashMap<>();
    /** How far a character moves the pen. */
    private final Map<Integer, Integer> advances = new HashMap<>();

    /** Skips the test when the pack is not next to the module. */
    DrawnFont(String name) throws IOException {
        Path file = PACK.resolve("font").resolve(name + ".json");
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
            // The empty places at the end of the last row have the character 0, which the game skips.
            sheets.computeIfAbsent(path.substring(path.lastIndexOf('/') + 1), sheet -> new ArrayList<>())
                    .add(String.join("", rows).replace("\0", ""));
            int height = provider.get("height").getAsInt();
            assertTrue(provider.get("ascent").getAsInt() <= height, path);
            int wide = image.getWidth() / rows.getFirst().length(), high = image.getHeight() / rows.size();
            assertTrue(wide <= 256 && high <= 256, path + " is too large for the game");
            for (int row = 0; row < rows.size(); row++)
                for (int column = 0; column < rows.get(row).length(); column++) {
                    char c = rows.get(row).charAt(column);
                    int used = used(image.getSubimage(column * wide, row * high, wide, high));
                    if (c != 0) put(c, (int) (.5 + used * (double) height / high) + 1);
                }
        }
    }

    private void put(int character, int advance) {
        assertNull(advances.put(character, advance), "used twice: U+" + Integer.toHexString(character));
    }

    /** The game measures a picture up to its last column that is not fully transparent. */
    private static int used(BufferedImage cell) {
        for (int x = cell.getWidth() - 1; x >= 0; x--)
            for (int y = 0; y < cell.getHeight(); y++) if (cell.getRGB(x, y) >>> 24 != 0) return x + 1;
        return 0;
    }

    /** How far these characters move the pen. */
    int width(String line) {
        int pen = 0;
        for (int glyph : line.codePoints().toArray()) {
            assertTrue(advances.containsKey(glyph), "missing U+" + Integer.toHexString(glyph));
            pen += advances.get(glyph);
        }
        return pen;
    }

    /** The font has exactly these sheets, where and as wide as the code thinks. */
    <S extends Enum<S> & Pictures.Sheet> void holds(S[] all) {
        for (S sheet : all) {
            Pictures pictures = sheet.pictures();
            List<String> heights = sheets.get(sheet.name().toLowerCase(Locale.ROOT) + ".png");
            assertNotNull(heights, "no pictures for " + sheet);
            assertEquals(pictures.heights(), heights.size(), sheet + ": heights");
            assertTrue(pictures.left() + pictures.width() <= WINDOW, sheet + " is outside the window");
            for (int height = 0; height < pictures.heights(); height++) {
                String chars = heights.get(height);
                assertEquals(pictures.rows() * pictures.parts(), chars.length(), sheet + ": pictures");
                for (int row = 0; row < pictures.rows(); row++) {
                    assertEquals(pictures.code(row, height), chars.charAt(row * pictures.parts()), sheet + " " + row);
                    assertEquals(pictures.width() + 1, width(pictures.chars(row, height)), sheet + " " + row);
                }
            }
        }
        assertEquals(all.length, sheets.size(), "sheets the code does not know: " + sheets.keySet());
    }

    /** The pen stands right behind a number of these digits. */
    void counts(SquadArt.Digits digits) {
        for (String value : List.of("0", "7", "210", "+42", "−15", "999 999", "1/2", "12345678", "9"))
            assertEquals(digits.width(value), width(digits.chars(value, 0)), digits + " " + value);
    }
}
