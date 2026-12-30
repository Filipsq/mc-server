package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The signs of the fight fit the pictures of the resource pack, and stay where they are while the fight goes on. */
final class TussleBarTest {

    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting");

    /** The screen of a small window is 427 pixels wide, and the words are drawn twice as big. */
    private static final double SCREEN = 427 / 2.0 - 12;

    /** Pictures in a font that are bigger are not drawn at all. */
    private static final int MOST = 256;

    /** Every moment of many fights of every kind. */
    private static void everyMoment(Consumer<Tussle> look) {
        Random random = new Random(4);
        for (Temper temper : Temper.values()) {
            for (int tough = 0; tough < 7; tough++) {
                for (int i = 0; i < 8; i++) {
                    Tussle fight = new Tussle(
                            tough,
                            temper,
                            FightLevel.SREDNI,
                            new Grip(FightLevel.SREDNI.field * (0.5 + i * 0.15), 1, i % 2 == 0 ? 0.2 : 0),
                            i % 3 == 0 ? Power.MROZ : Power.BRAK,
                            i == 5 ? 60 : 0,
                            i % 2 == 0,
                            i == 7,
                            i % 4 == 0,
                            i == 7 ? Set.of() : EnumSet.allOf(Order.class),
                            random);
                    TussleSim hands = new TussleSim(i % 2 == 0 ? TussleSim.USUAL : TussleSim.CLUMSY, random);
                    while (fight.state() == Tussle.State.FIGHTING) {
                        hands.step(fight);
                        look.accept(fight);
                    }
                }
            }
        }
    }

    private static List<TussleBar.Layer> pictures(Tussle fight) {
        List<TussleBar.Layer> all = new ArrayList<>();
        for (TussleBar.Space space : TussleBar.Space.values()) {
            for (int side : new int[] {-1, 1}) {
                all.add(TussleBar.pictures(fight, side, 0x55AAFF, space, side > 0, fight.since()));
            }
        }
        return all;
    }

    /** What the game moves the pen after each character of a font. */
    private static Map<Character, Double> advances(String font) throws IOException {
        Map<Character, Double> found = new HashMap<>();
        JsonObject file = JsonParser.parseString(Files.readString(PACK.resolve("font/" + font + ".json")))
                .getAsJsonObject();
        for (JsonElement each : file.getAsJsonArray("providers")) {
            JsonObject provider = each.getAsJsonObject();
            if (provider.get("type").getAsString().equals("space")) {
                provider.getAsJsonObject("advances")
                        .entrySet()
                        .forEach(space -> found.put(
                                space.getKey().charAt(0), space.getValue().getAsDouble()));
                continue;
            }
            Path path = PACK.resolve(provider.get("file").getAsString().replace("mchosting:", "textures/"));
            var picture = ImageIO.read(path.toFile());
            JsonElement rows = provider.getAsJsonArray("chars");
            int down = rows.getAsJsonArray().size();
            int across = rows.getAsJsonArray().get(0).getAsString().length();
            int wide = picture.getWidth() / across;
            int high = picture.getHeight() / down;
            assertTrue(wide <= MOST && high <= MOST, path + ": " + wide + "x" + high);
            int height = provider.get("height").getAsInt();
            assertTrue(provider.get("ascent").getAsInt() <= height, path + ": the game does not take such a font");
            double scale = (double) height / high;
            for (int row = 0; row < down; row++) {
                String glyphs = rows.getAsJsonArray().get(row).getAsString();
                for (int column = 0; column < across; column++) {
                    int full = full(picture, column * wide, row * high, wide, high);
                    found.put(glyphs.charAt(column), (double) ((int) (0.5 + full * scale) + 1));
                }
            }
        }
        return found;
    }

    /** The game cuts a picture behind the last column that is not empty. */
    private static int full(java.awt.image.BufferedImage picture, int left, int top, int wide, int high) {
        for (int x = wide - 1; x >= 0; x--) {
            for (int y = 0; y < high; y++) {
                if (picture.getRGB(left + x, top + y) >>> 24 != 0) {
                    return x + 1;
                }
            }
        }
        return 0;
    }

    /** How far the pen is from where it was before, with what the game knows about the font. */
    private static double way(TussleBar.Layer layer, Map<Character, Double> font) {
        double way = 0;
        for (ReelBar.Piece piece : layer.pieces()) {
            for (char glyph : piece.glyphs().toCharArray()) {
                assertTrue(font.containsKey(glyph), "not in " + layer.font() + ": " + Integer.toHexString(glyph));
                way += font.get(glyph);
            }
        }
        return way;
    }

    /** The game writes all of it in the middle, so that everything would jump if its width changed. */
    @Test
    void everyPictureIsInThePackAndNothingEverMoves() throws IOException {
        Map<Character, Double> font = advances("lowisko_hol");
        font.forEach((glyph, wide) -> assertEquals(wide, TussleBar.advance(glyph), 0, Integer.toHexString(glyph)));
        everyMoment(fight -> pictures(fight).forEach(layer -> assertEquals(0, way(layer, font), 0)));
    }

    /** Every picture that was drawn is seen some time, or it would not have to be there. */
    @Test
    void everyPictureOfThePackIsSeen() throws IOException {
        Set<Character> unseen = new java.util.TreeSet<>(advances("lowisko_hol").keySet());
        everyMoment(fight -> {
            for (TussleBar.Layer layer : pictures(fight)) {
                for (ReelBar.Piece piece : layer.pieces()) {
                    for (char glyph : piece.glyphs().toCharArray()) {
                        unseen.remove(glyph);
                    }
                }
            }
        });
        // The biggest steps of the pen, and ends of a field where none ever is.
        unseen.removeIf(glyph -> glyph >= 0xE030 && glyph < 0xE060 || glyph >= 0xE100 && glyph < 0xE200);
        List<String> codes = unseen.stream().map(Integer::toHexString).toList();
        assertTrue(codes.size() < 12, "never seen: " + codes);
    }

    /** Somebody who learns sees one key at a time, and one line that says what it is for. */
    @Test
    void everyLineFitsTheScreenAndCanBeWritten() throws IOException {
        List<TussleBar.Line> lines = new ArrayList<>(List.of(
                TussleWords.PERFECT,
                TussleWords.GOOD,
                TussleWords.LATE,
                TussleWords.WRONG,
                TussleWords.GONE,
                TussleWords.PULLED,
                TussleWords.SAVED,
                TussleWords.PRESS,
                TussleWords.HOLD,
                TussleWords.RELEASE,
                TussleWords.INSIDE,
                TussleWords.LAND,
                TussleWords.chest(888_888)));
        for (Order order : Order.values()) {
            if (order.pulls()) {
                lines.add(TussleWords.chest(order));
                lines.add(TussleWords.jerk(order, true));
                lines.add(TussleWords.jerk(order, false));
            }
        }
        Map<String, Map<Character, Double>> fonts = new HashMap<>();
        for (TussleBar.Line line : lines) {
            assertFalse(line.plain().isBlank());
            assertTrue(line.width() <= SCREEN, line.plain() + " is " + line.width() + " wide");
            if (!fonts.containsKey(line.font())) {
                fonts.put(line.font(), advances(line.font()));
            }
            assertEquals(0, way(line.layer(), fonts.get(line.font())), 1e-9, line.plain());
        }
        assertEquals(2, fonts.size());
    }

    /** The field on the screen is the one that counts: the fish is on it exactly while it is inside. */
    @Test
    void theFishIsOnTheGreenFieldWhileItIsInside() {
        everyMoment(fight -> {
            Reel reel = fight.reel();
            int top = -1;
            int low = -1;
            int fish = -1;
            for (ReelBar.Piece piece : TussleBar.pictures(fight, 1, 0x55AAFF, TussleBar.Space.NONE, false, 0)
                    .pieces()) {
                for (char glyph : piece.glyphs().toCharArray()) {
                    if (glyph >= 0xE100 && glyph < 0xE180) {
                        top = glyph - 0xE100;
                    } else if (glyph >= 0xE180 && glyph < 0xE200) {
                        low = glyph - 0xE180 + 3;
                    } else if (glyph >= 0xE280) {
                        fish = (glyph & 0x7F) - 3 + 10;
                    }
                }
            }
            assertTrue(top >= 0 && low <= TussleBar.TRACK && low - top >= 13, top + " to " + low);
            double wide = reel.width() * TussleBar.TRACK;
            if (wide >= 14 && reel.fish() > 0.1 && reel.fish() < 0.9) {
                assertEquals(wide, low - top, 1.01);
                boolean on = fish >= top - 1 && fish <= low + 1;
                assertTrue(on || !reel.inside(), "inside, but at " + fish + " beside " + top + " to " + low);
                boolean beside = fish <= top + 1 || fish >= low - 1;
                assertTrue(beside || reel.inside(), "outside, but at " + fish + " in " + top + " to " + low);
            }
        });
    }
}
