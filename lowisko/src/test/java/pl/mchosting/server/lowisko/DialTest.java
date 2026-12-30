package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

final class DialTest {

    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting");

    /** How far the pen goes with every sign of the font, worked out from the pack as the game does it. */
    private static Map<Character, Double> advances() throws IOException {
        Path font = PACK.resolve("font").resolve(Dial.FONT + ".json");
        assumeTrue(Files.isRegularFile(font), "resource pack not found next to the module");
        Map<Character, Double> all = new HashMap<>();
        for (JsonElement each :
                JsonParser.parseString(Files.readString(font)).getAsJsonObject().getAsJsonArray("providers")) {
            JsonObject provider = each.getAsJsonObject();
            if (provider.get("type").getAsString().equals("space")) {
                provider.getAsJsonObject("advances")
                        .entrySet()
                        .forEach(entry -> all.put(
                                entry.getKey().charAt(0), entry.getValue().getAsDouble()));
                continue;
            }
            String file = provider.get("file").getAsString().substring("mchosting:".length());
            BufferedImage sheet =
                    ImageIO.read(PACK.resolve("textures").resolve(file).toFile());
            var rows = provider.getAsJsonArray("chars");
            int high = sheet.getHeight() / rows.size();
            double size = provider.get("height").getAsDouble() / high;
            for (int y = 0; y < rows.size(); y++) {
                String row = rows.get(y).getAsString();
                int wide = sheet.getWidth() / row.length();
                for (int x = 0; x < row.length(); x++) {
                    int last = wide - 1;
                    while (last >= 0 && empty(sheet, x * wide + last, y * high, high)) {
                        last--;
                    }
                    if (row.charAt(x) != 0) {
                        all.put(row.charAt(x), (double) (int) (0.5 + (last + 1) * size) + 1);
                    }
                }
            }
        }
        return all;
    }

    private static boolean empty(BufferedImage sheet, int x, int top, int high) {
        for (int y = top; y < top + high; y++) {
            if (sheet.getRGB(x, y) >>> 24 != 0) {
                return false;
            }
        }
        return true;
    }

    /** The words of the line stay where they are, whatever stands on the clock, and the clock stays where it is. */
    @Test
    void theClockAndTheWordsDoNotMoveEachOther() throws IOException {
        Map<Character, Double> font = advances();
        for (int words = 0; words < 330; words++) {
            for (int knots : new int[] {0, 1, 2, 9, 12, 24, 45, 99}) {
                double pen = -(words / 2) + words;
                double face = Double.NaN;
                double digits = Double.NaN;
                double end = Double.NaN;
                for (ReelBar.Piece piece : new Dial(knots, 3).behind(words)) {
                    for (char glyph : piece.glyphs().toCharArray()) {
                        assertTrue(font.containsKey(glyph), Integer.toHexString(glyph));
                        if (glyph == '\uE000') {
                            face = pen;
                        } else if (glyph >= '\uE010' && glyph < '\uE01A' && Double.isNaN(digits)) {
                            digits = pen;
                        } else if (glyph >= '\uE020' && glyph < '\uE023') {
                            end = pen + font.get(glyph) - 1;
                        }
                        pen += font.get(glyph);
                    }
                }
                assertEquals(Dial.LEFT, face);
                assertEquals(-(words / 2) + words, pen);
                // The number and its word stand in the middle of their plate, which is 56 wide.
                assertEquals(Dial.LEFT + 33, (digits + end) / 2, 1.5, knots + " knots");
                assertTrue(digits > Dial.LEFT + 5 && end < Dial.LEFT + 61, knots + " knots");
            }
        }
    }

    @Test
    void theHandFollowsTheSpeed() {
        int before = -1;
        for (double fast = 0; fast < 2; fast += 0.01) {
            Dial dial = Dial.of(0.5 * fast, 0.5);
            assertTrue(dial.hand() >= before && dial.hand() < Dial.HANDS, "at " + fast);
            before = dial.hand();
        }
        assertEquals(0, Dial.of(0, 0.5).hand());
        assertEquals(17, Dial.of(0.5, 0.5).hand());
        assertEquals(Dial.HANDS - 1, before);
        assertEquals(Instruments.speed(10), Dial.of(0.5, 0.5).knots());
    }
}
