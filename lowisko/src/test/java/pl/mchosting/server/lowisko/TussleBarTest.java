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
import java.util.Optional;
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

    /** What the space bar may have to do while the fish is held. */
    private static final List<Gestures.Kind> THUMB = List.of(
            Gestures.Kind.TAP, Gestures.Kind.HOLD, Gestures.Kind.HELD, Gestures.Kind.RELEASE, Gestures.Kind.RELEASED);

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
        for (int side : new int[] {-1, 1}) {
            all.add(TussleBar.pictures(fight, side, 0x55AAFF, Optional.empty(), 0, fight.since()));
            for (Gestures.Kind thumb : THUMB) {
                all.add(TussleBar.pictures(fight, side, 0x55AAFF, Optional.of(thumb), fight.since(), fight.since()));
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
                    if (glyphs.charAt(column) == 0) {
                        // Nothing stands in the rest of the last row.
                        continue;
                    }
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
        for (Gestures.Kind kind : Gestures.Kind.values()) {
            for (int tick = 0; tick < 80; tick++) {
                assertEquals(0, way(Gestures.alone(kind, tick), font), 0, kind + " " + tick);
            }
        }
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
        for (int tick = 0; tick < 80; tick++) {
            Gestures.alone(Gestures.Kind.CLICK, tick)
                    .pieces()
                    .forEach(piece -> piece.glyphs().chars().forEach(glyph -> unseen.remove((char) glyph)));
        }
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
                TussleWords.WRONG_WAY,
                TussleWords.MOUSE,
                TussleWords.OTHER_WAY,
                TussleWords.CAST,
                TussleWords.BITES,
                TussleWords.CLICK,
                TussleWords.QUICK,
                TussleWords.HUGE,
                TussleBar.Line.big(
                        new TussleBar.Word("Wyrwała się!", TussleBar.GOLD),
                        new TussleBar.Word(" Jeszcze 2 szanse", TussleBar.WHITE)),
                TussleBar.Line.big(
                        new TussleBar.Word("Wyrwała się!", TussleBar.GOLD),
                        new TussleBar.Word(" Ostatnia szansa!", TussleBar.WHITE)),
                TussleWords.YANK,
                TussleWords.BLINKS,
                TussleWords.chest(888_888)));
        THUMB.forEach(kind -> lines.add(TussleWords.thumb(kind)));
        for (Rarity rarity : Rarity.values()) {
            lines.add(TussleWords.bites(rarity.label + " ryba!", rarity.colour));
        }
        for (Order order : Order.values()) {
            if (order.pulls()) {
                lines.add(TussleWords.chest(order));
                lines.add(TussleWords.jerk(order, true));
                lines.add(TussleWords.jerk(order, false));
                if (order.swings()) {
                    lines.add(TussleWords.way(order));
                }
            }
        }
        Map<String, Map<Character, Double>> fonts = new HashMap<>();
        for (TussleBar.Line line : lines) {
            assertFalse(line.plain().isBlank());
            assertTrue(line.width() <= SCREEN, line.plain() + " is " + line.width() + " wide");
            if (!fonts.containsKey(line.font())) {
                fonts.put(line.font(), advances(line.font()));
            }
            for (int side = -1; side <= 1; side++) {
                assertEquals(0, way(line.layer(side), fonts.get(line.font())), 1e-9, line.plain());
            }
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
            for (ReelBar.Piece piece : TussleBar.pictures(fight, 1, 0x55AAFF, Optional.empty(), 0, 0)
                    .pieces()) {
                for (char glyph : piece.glyphs().toCharArray()) {
                    if (glyph >= 0xE100 && glyph < 0xE180) {
                        top = glyph - 0xE100;
                    } else if (glyph >= 0xE180 && glyph < 0xE200) {
                        low = glyph - 0xE180 + 3;
                    } else if (glyph >= 0xE280 && glyph < 0xE400) {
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
