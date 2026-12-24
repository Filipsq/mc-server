package pl.mchosting.server.kosmetyki;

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

/** The pictures of the shop's font as the game takes them from the resource pack. */
final class PackFont {

    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting");

    /**
     * One character.
     *
     * @param cell how wide its picture is, in pixels of the window
     * @param reach how wide the game takes it for: up to the last column with a pixel that is not clear
     * @param clear whether nothing is drawn in its upper corners and the lower left one (the last pixel only marks the width)
     */
    record Glyph(String file, int cell, int reach, boolean clear) {

        /** How far the game moves on after it. */
        int advance() {
            return reach + 1;
        }
    }

    private PackFont() {}

    static Map<Character, Glyph> read(String name) throws IOException {
        Map<Character, Glyph> glyphs = new HashMap<>();
        JsonObject font = JsonParser.parseString(
                        Files.readString(PACK.resolve("font").resolve(name + ".json")))
                .getAsJsonObject();
        for (JsonElement element : font.getAsJsonArray("providers")) {
            JsonObject provider = element.getAsJsonObject();
            if (!provider.get("type").getAsString().equals("bitmap")) {
                continue;
            }
            String file = provider.get("file").getAsString();
            BufferedImage image = ImageIO.read(PACK.resolve("textures")
                    .resolve(file.substring(file.indexOf(':') + 1))
                    .toFile());
            String characters = provider.getAsJsonArray("chars").get(0).getAsString();
            double scale = provider.get("height").getAsDouble() / image.getHeight();
            int width = image.getWidth() / characters.length();
            for (int i = 0; i < characters.length(); i++) {
                BufferedImage cell = image.getSubimage(i * width, 0, width, image.getHeight());
                boolean clear = clear(cell, 0, 0) && clear(cell, width - 1, 0) && clear(cell, 0, cell.getHeight() - 1);
                Glyph glyph =
                        new Glyph(file, (int) Math.round(width * scale), (int) (0.5 + columns(cell) * scale), clear);
                if (glyphs.put(characters.charAt(i), glyph) != null) {
                    throw new IllegalStateException("a character with two pictures: " + file);
                }
            }
        }
        return glyphs;
    }

    private static int columns(BufferedImage image) {
        for (int x = image.getWidth() - 1; x >= 0; x--) {
            for (int y = 0; y < image.getHeight(); y++) {
                if (!clear(image, x, y)) {
                    return x + 1;
                }
            }
        }
        return 0;
    }

    private static boolean clear(BufferedImage image, int x, int y) {
        return image.getRGB(x, y) >>> 24 == 0;
    }
}
