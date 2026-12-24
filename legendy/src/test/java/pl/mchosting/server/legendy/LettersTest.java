package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.Letters.Sign;
import pl.mchosting.server.legendy.Letters.Size;

/** The letters that change inside the painted windows stand where the code thinks they do. */
final class LettersTest {
    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting");
    private static final List<String> TEXTS = List.of(
            "Zażółć gęślą jaźń",
            "xX_Mateusz123_Xx",
            "WWWWWWWWWWWWWWWW",
            "142\u202F500 " + Sign.POINT,
            Sign.CROWN + " Lider, w Legendach",
            "wygrywa: Koszmar, loch 50 • Astralne Ruiny",
            "i",
            " ",
            "");

    /** The characters of a font and how many thirds of a pixel each moves the pen, as the game reads them. */
    private static Map<Integer, Integer> font(Size size, int top) throws IOException {
        Path file = PACK.resolve("font").resolve(Letters.font(size, top).value() + ".json");
        assertTrue(Files.isRegularFile(file), file.toString());
        Map<Integer, Integer> moves = new HashMap<>();
        for (var element :
                JsonParser.parseString(Files.readString(file)).getAsJsonObject().getAsJsonArray("providers")) {
            JsonObject provider = element.getAsJsonObject();
            if (provider.get("type").getAsString().equals("space")) {
                for (var e : provider.getAsJsonObject("advances").entrySet())
                    moves.put(
                            e.getKey().codePointAt(0),
                            Math.round(3 * e.getValue().getAsFloat()));
                continue;
            }
            assertEquals(13 - top, provider.get("ascent").getAsInt(), file + ": upper edge");
            String path = provider.get("file").getAsString().substring("mchosting:".length());
            BufferedImage image =
                    ImageIO.read(PACK.resolve("textures").resolve(path).toFile());
            List<String> rows = new ArrayList<>();
            for (var row : provider.getAsJsonArray("chars")) rows.add(row.getAsString());
            int wide = image.getWidth() / rows.getFirst().length(), high = image.getHeight() / rows.size();
            double scale = provider.get("height").getAsDouble() / high;
            for (int row = 0; row < rows.size(); row++)
                for (int column = 0; column < rows.get(row).length(); column++) {
                    char c = rows.get(row).charAt(column);
                    if (c == 0) continue;
                    int used = used(image.getSubimage(column * wide, row * high, wide, high));
                    assertNull(moves.put((int) c, 3 * ((int) (.5 + used * scale) + 1)), "used twice: " + c);
                }
        }
        return moves;
    }

    private static int used(BufferedImage cell) {
        for (int x = cell.getWidth() - 1; x >= 0; x--)
            for (int y = 0; y < cell.getHeight(); y++) if (cell.getRGB(x, y) >>> 24 != 0) return x + 1;
        return 0;
    }

    @Test
    void theFontsMoveThePenAsTheCodeCounts() throws IOException {
        assumeTrue(Files.isDirectory(PACK), "resource pack not found next to the module");
        var known = Letters.moves();
        for (Size size : Size.values()) {
            int heights = 0;
            for (int top = 0; top < 133; top++) {
                if (!Letters.at(size, top)) continue;
                heights++;
                var moves = font(size, top);
                for (var letter : known.get(size).entrySet())
                    // The space is counted, never written.
                    if (letter.getKey() != ' ')
                        assertEquals(
                                letter.getValue(),
                                moves.get(letter.getKey()),
                                size + "" + top + ": U+" + Integer.toHexString(letter.getKey()));
            }
            assertTrue(heights > 0, size + " has no font");
        }
    }

    @Test
    void thePenStandsRightBehindAText() {
        for (Size size : Size.values())
            for (String text : TEXTS) {
                int pen = 0;
                for (var run : Letters.runs(size, text))
                    for (int c : run.chars().codePoints().toArray())
                        pen += Letters.moves().get(size).get(c);
                assertEquals(3 * Letters.width(size, text), pen, size + " " + text);
            }
    }

    @Test
    void everyLineOfAWindowHasItsLetters() {
        for (Size size : Size.values()) assertTrue(Letters.at(size, GuildCanvas.title(size)), size + " in the title");
        for (int row = 0; row < 5; row++) {
            assertTrue(Letters.at(Size.S, GuildCanvas.upper(Size.S, row)), "row " + row);
            assertTrue(Letters.at(Size.S, GuildCanvas.lower(row)), "row " + row);
            assertTrue(Letters.at(Size.M, GuildCanvas.upper(Size.M, row)), "row " + row);
            assertTrue(Letters.at(Size.M, GuildCanvas.only(Size.M, row)), "row " + row);
        }
        for (Size size : List.of(Size.S, Size.M))
            assertTrue(Letters.at(size, GuildCanvas.only(size, 5)), size + " beside the doors");
    }

    @Test
    void whatIsTooLongLosesItsEnd() {
        for (Size size : Size.values())
            for (int max = 20; max < 90; max += 7) {
                String shorter = Letters.fit(size, "Bardzo długa nazwa gildii i jeszcze dłuższa", max);
                assertTrue(shorter.endsWith("…"));
                assertTrue(Letters.width(size, shorter) <= max, size + " " + shorter);
            }
        assertEquals("Nika", Letters.fit(Size.M, "Nika", 60));
    }

    @Test
    void anUnknownLetterIsAQuestionMark() {
        assertEquals("a?b c", Letters.printable(Size.S, "a\u4E00b\u202Fc"));
        assertEquals(Letters.width(Size.S, "?"), Letters.width(Size.S, "\u4E00"));
    }

    @Test
    void aSignKeepsItsOwnColours() {
        var runs = Letters.runs(Size.S, "500 " + Sign.POINT + " i");
        assertEquals(
                List.of(false, true, false),
                runs.stream().map(Letters.Run::sign).toList());
        assertEquals(
                List.of("500", Sign.POINT.toString(), "i"),
                runs.stream().map(Letters::letters).toList());
    }
}
