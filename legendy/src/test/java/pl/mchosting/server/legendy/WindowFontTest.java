package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonElement;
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
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Lays the window characters out the way the game does (font {@code mchosting:legendy_gui} of the resource pack) and
 * checks that the tiles cover the window exactly and that no glyph is larger than the game's 256 pixel sheet.
 * Skipped when the pack is not next to the module.
 */
final class WindowFontTest {
    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting");

    /** One glyph as the game shows it: size in GUI pixels, ascent and the pen's advance. */
    private record Glyph(int width, int height, int ascent, int advance, int pixelsWide, int pixelsHigh) {}

    private static final Map<Integer, Glyph> glyphs = new HashMap<>();
    private static final Map<Integer, Integer> spaces = new HashMap<>();
    /** Top of the first character of every strip of digits, in GUI pixels. */
    private static final Map<Integer, Integer> strips = new HashMap<>();

    @BeforeAll
    static void font() throws IOException {
        Path file = PACK.resolve("font").resolve("legendy_gui.json");
        assumeTrue(Files.isRegularFile(file), "resource pack not found next to the module");
        JsonObject font = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        for (JsonElement element : font.getAsJsonArray("providers")) {
            JsonObject provider = element.getAsJsonObject();
            if (provider.get("type").getAsString().equals("space")) {
                for (var e : provider.getAsJsonObject("advances").entrySet())
                    spaces.put(e.getKey().codePointAt(0), e.getValue().getAsInt());
                continue;
            }
            var rows = provider.getAsJsonArray("chars");
            if (rows.size() != 1 || rows.get(0).getAsString().length() != 1) {
                strips.put(
                        rows.get(0).getAsString().codePointAt(0),
                        13 - provider.get("ascent").getAsInt());
                continue;
            }
            String name = provider.get("file").getAsString();
            BufferedImage image = ImageIO.read(PACK.resolve("textures")
                    .resolve(name.substring(name.indexOf(':') + 1))
                    .toFile());
            int height = provider.get("height").getAsInt();
            double scale = (double) height / image.getHeight();
            // The game measures a glyph up to its last column that is not fully transparent.
            int used = 0;
            for (int x = image.getWidth() - 1; x >= 0 && used == 0; x--)
                for (int y = 0; y < image.getHeight(); y++)
                    if (image.getRGB(x, y) >>> 24 != 0) {
                        used = x + 1;
                        break;
                    }
            glyphs.put(
                    rows.get(0).getAsString().codePointAt(0),
                    new Glyph(
                            (int) Math.round(image.getWidth() * scale),
                            height,
                            provider.get("ascent").getAsInt(),
                            (int) (0.5 + used * scale) + 1,
                            image.getWidth(),
                            image.getHeight()));
        }
    }

    /** Rectangles {x, y, width, height} the characters of {@code text} draw, the pen starting at 0. */
    private static List<int[]> draw(String text) {
        List<int[]> out = new ArrayList<>();
        int pen = 0;
        for (int i = 0; i < text.length(); i++) {
            int c = text.charAt(i);
            if (spaces.containsKey(c)) {
                pen += spaces.get(c);
                continue;
            }
            Glyph glyph = glyphs.get(c);
            assertNotNull(glyph, "the font has no character " + Integer.toHexString(c));
            out.add(new int[] {pen, 13 - glyph.ascent, glyph.width, glyph.height});
            pen += glyph.advance;
        }
        out.add(new int[] {pen});
        return out;
    }

    @Test
    void noGlyphIsLargerThanTheGamesSheet() {
        glyphs.forEach((c, glyph) -> assertTrue(
                glyph.pixelsWide <= 256 && glyph.pixelsHigh <= 256 && glyph.ascent <= glyph.height,
                "glyph " + Integer.toHexString(c) + " is " + glyph.pixelsWide + "x" + glyph.pixelsHigh));
    }

    @Test
    void theSixteenTilesCoverTheWholeWindow() {
        for (int window : new int[] {
            LegendStyle.MENU,
            LegendStyle.TEAM + 4,
            LegendStyle.GUILD,
            MenuArt.window(MenuArt.REVIVAL),
            MenuArt.window(MenuArt.MAP_FIRST + 9)
        }) {
            List<int[]> tiles = draw(LegendStyle.panel(window));
            assertEquals(177, tiles.removeLast()[0], "the pen ends one pixel right of the window");
            assertEquals(16, tiles.size());
            boolean[][] covered = new boolean[176][222];
            for (int[] t : tiles)
                for (int x = t[0]; x < t[0] + t[2]; x++)
                    for (int y = t[1]; y < t[1] + t[3]; y++) {
                        assertFalse(covered[x][y], "two tiles overlap at " + x + "," + y);
                        covered[x][y] = true;
                    }
            for (boolean[] column : covered) for (boolean pixel : column) assertTrue(pixel, "a hole in the window");
        }
    }

    @Test
    void theLinesOfDigitsAreWhereThePackHasThem() {
        for (int line = 0; line < MenuArt.LINE_Y.length; line++) assertEquals(MenuArt.LINE_Y[line], top(line, false));
        for (int line = 0; line < MenuArt.SMALL_Y.length; line++) assertEquals(MenuArt.SMALL_Y[line], top(line, true));
    }

    private static Integer top(int line, boolean small) {
        return strips.get((int) MenuArt.chars("0", line, small).charAt(0));
    }

    @Test
    void wideGlyphsAreWrittenInPartsSideBySide() {
        int[][] wide = {
            {TrialsScreen.LOCKED, TrialsScreen.LOCKED_WIDTH},
            {MenuArt.EGG_READY, MenuArt.EGG_STATUS_WIDTH},
            {MenuArt.HATCH_1, MenuArt.BUTTON_WIDTH},
            {MenuArt.HATCH_4, MenuArt.BUTTON_WIDTH},
            {MenuArt.HATCH_10, MenuArt.BUTTON_WIDTH},
            {MenuArt.AGAIN, MenuArt.BUTTON_WIDTH},
            {MenuArt.DAILY_CLAIM, MenuArt.WIDE_WIDTH},
            {MenuArt.DAILY_DONE, MenuArt.WIDE_WIDTH},
            {MenuArt.ARMOR_FRAME, MenuArt.SLOT_WIDTH},
            {MenuArt.ARMOR_FRAME + 3, MenuArt.SLOT_WIDTH},
            {MenuArt.FRAGMENTS, MenuArt.FRAGMENTS_WIDTH},
            {MenuArt.FRAGMENTS + 3, MenuArt.FRAGMENTS_WIDTH},
            {MenuArt.STAT, MenuArt.STAT_WIDTH},
            {MenuArt.STAT + 17, MenuArt.STAT_WIDTH},
            {MenuArt.CLOVER_ASK, MenuArt.CLOVER_WIDTH},
            {MenuArt.CLOVER_ON, MenuArt.CLOVER_WIDTH},
            {MenuArt.RAINBOW_OPEN, MenuArt.RAINBOW_WIDTH},
            {MenuArt.RAINBOW_CLOSED, MenuArt.RAINBOW_WIDTH},
            {MenuArt.RAINBOW_PIP, MenuArt.RAINBOW_PIP_WIDTH},
            {MenuArt.SHOP_COIN, MenuArt.SHOP_COIN_WIDTH},
            {MenuArt.SHOP_COIN + 1, MenuArt.SHOP_COIN_WIDTH},
            {MenuArt.EGGS_COIN, MenuArt.EGGS_COIN_WIDTH},
            {MenuArt.SHOP_BADGE, MenuArt.SHOP_BADGE_WIDTH},
            {MenuArt.SHOP_BADGE + 1, MenuArt.SHOP_BADGE_WIDTH},
            {MenuArt.POTION_SOLD, MenuArt.PRICE_WIDTH},
            {MenuArt.TALISMAN_MAX, MenuArt.PRICE_WIDTH},
            {MenuArt.EGGS_SOLD, MenuArt.EGGS_SOLD_WIDTH},
            {MenuArt.STEP_DONE, MenuArt.STEP_WIDTH},
            {MenuArt.STEP_NEXT, MenuArt.STEP_WIDTH},
            {MenuArt.BUY_COIN, MenuArt.BUY_COIN_WIDTH},
            {MenuArt.BUY_COIN + 1, MenuArt.BUY_COIN_WIDTH},
            {MenuArt.BUY_GEM, MenuArt.BUY_GEM_WIDTH},
            {MenuArt.BUY_GEM + 1, MenuArt.BUY_GEM_WIDTH},
            {MenuArt.BUY_GEM_LONG, MenuArt.BUY_GEM_WIDTH},
            {MenuArt.BUY_WIDE, MenuArt.BUY_WIDE_WIDTH},
            {MenuArt.BUY_WIDE + 1, MenuArt.BUY_WIDE_WIDTH},
            {MenuArt.CARD_MAX, MenuArt.BUY_WIDE_WIDTH},
            {MenuArt.CARD_SOLD, MenuArt.BUY_WIDE_WIDTH},
            {MenuArt.CARD_BADGE, MenuArt.CARD_BADGE_WIDTH},
            {MenuArt.RISE_ON, MenuArt.RISE_WIDTH},
            {MenuArt.RISE_ASK, MenuArt.RISE_WIDTH},
            {MenuArt.RISE_SOLD, MenuArt.RISE_WIDTH}
        };
        for (int[] w : wide) {
            List<int[]> parts = draw(LegendStyle.wide((char) w[0], w[1]));
            assertEquals(w[1] + 1, parts.removeLast()[0], "the pen ends one pixel right of the glyph");
            assertEquals((w[1] + LegendStyle.PART - 1) / LegendStyle.PART, parts.size());
            int x = 0;
            for (int[] part : parts) {
                assertEquals(x, part[0], "parts follow each other without a gap");
                x += part[2];
            }
            assertEquals(w[1], x);
        }
        assertEquals("\uE2FF", LegendStyle.wide(MenuArt.LOCK, MenuArt.LOCK_WIDTH));
    }
}
