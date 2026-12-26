package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The numbers in {@link ReelBar} are the ones of the pictures in the resource pack. */
final class BarFontTest {

    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting");

    /** What the game moves the pen after each character of the font. */
    private static Map<Character, Integer> advances() throws IOException {
        Map<Character, Integer> found = new HashMap<>();
        JsonObject font = JsonParser.parseString(Files.readString(PACK.resolve("font/lowisko.json")))
                .getAsJsonObject();
        for (JsonElement each : font.getAsJsonArray("providers")) {
            JsonObject provider = each.getAsJsonObject();
            if (provider.get("type").getAsString().equals("space")) {
                provider.getAsJsonObject("advances")
                        .entrySet()
                        .forEach(space -> found.put(
                                space.getKey().charAt(0), space.getValue().getAsInt()));
                continue;
            }
            String file = provider.get("file").getAsString().replace("mchosting:", "textures/");
            var picture = ImageIO.read(PACK.resolve(file).toFile());
            assertEquals(picture.getHeight(), provider.get("height").getAsInt(), file);
            // Every picture is full to its right edge, so the game counts its whole width and one pixel more.
            found.put(provider.getAsJsonArray("chars").get(0).getAsString().charAt(0), picture.getWidth() + 1);
        }
        return found;
    }

    @Test
    void everyPictureOfTheBarIsInThePackAndAsWideAsTheCodeThinks() throws IOException {
        Map<Character, Integer> font = advances();
        for (FightLevel level : FightLevel.values()) {
            Reel reel =
                    new Reel(Rarity.EPICKA.fight, level, Grip.of(level.field), false, true, Power.BRAK, new Random(2));
            for (int i = 0; i < 300; i++) {
                for (ReelBar.Piece piece : ReelBar.draw(reel, 0)) {
                    for (char glyph : piece.glyphs().toCharArray()) {
                        assertTrue(font.containsKey(glyph), "not in the font: " + Integer.toHexString(glyph));
                        assertEquals(font.get(glyph), ReelBar.advance(glyph), Integer.toHexString(glyph));
                    }
                }
                reel.tick(i / 15 % 2 == 0);
            }
        }
    }
}
