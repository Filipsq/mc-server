package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    /** The screen of a small window is 427 pixels wide, and what stands below the sign is drawn twice as big. */
    private static final double SCREEN = 427 / 2.0 - 12;

    /** What is still to come of a ring. */
    private static final Set<Integer> DIM = Set.of(0x33436E, 0x8F6D1E);

    /** Pictures in a font that are bigger are not drawn at all. */
    private static final int MOST = 256;

    /** Every moment of many fights of every kind. */
    private static void everyMoment(Consumer<Tussle> look) {
        Random random = new Random(4);
        for (Temper temper : Temper.values()) {
            for (int tough = 0; tough < 4; tough++) {
                for (int i = 0; i < 12; i++) {
                    Tussle fight = new Tussle(
                            tough,
                            temper,
                            FightLevel.SREDNI,
                            Grip.of(FightLevel.SREDNI.field),
                            i % 3 == 0 ? Power.MROZ : Power.BRAK,
                            i % 2 == 0,
                            false,
                            i % 4 == 0,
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

    private static int width(List<ReelBar.Piece> pieces) {
        return pieces.stream()
                .flatMapToInt(piece -> piece.glyphs().chars())
                .map(glyph -> TussleBar.advance((char) glyph))
                .sum();
    }

    /** What the game moves the pen after each character of a font. */
    private static Map<Character, Integer> advances(String font) throws IOException {
        Map<Character, Integer> found = new HashMap<>();
        JsonObject file = JsonParser.parseString(Files.readString(PACK.resolve("font/" + font + ".json")))
                .getAsJsonObject();
        for (JsonElement each : file.getAsJsonArray("providers")) {
            JsonObject provider = each.getAsJsonObject();
            if (provider.get("type").getAsString().equals("space")) {
                provider.getAsJsonObject("advances")
                        .entrySet()
                        .forEach(space -> found.put(
                                space.getKey().charAt(0), space.getValue().getAsInt()));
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
            double scale = provider.get("height").getAsDouble() / high;
            for (int row = 0; row < down; row++) {
                String glyphs = rows.getAsJsonArray().get(row).getAsString();
                for (int column = 0; column < across; column++) {
                    found.put(
                            glyphs.charAt(column),
                            (int) (0.5 + full(picture, column * wide, row * high, wide, high) * scale) + 1);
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

    @Test
    void everyPictureIsInThePackAndAsWideAsTheCodeThinks() throws IOException {
        Map<Character, Integer> font = advances("lowisko_hol");
        everyMoment(fight -> {
            for (List<ReelBar.Piece> pieces : List.of(TussleBar.sign(fight, 0), TussleBar.bar(fight))) {
                for (ReelBar.Piece piece : pieces) {
                    for (char glyph : piece.glyphs().toCharArray()) {
                        assertTrue(font.containsKey(glyph), "not in the font: " + Integer.toHexString(glyph));
                        assertEquals(font.get(glyph), TussleBar.advance(glyph), Integer.toHexString(glyph));
                    }
                }
            }
        });
    }

    /** The game writes both in the middle, so that they would jump if their width changed. */
    @Test
    void theSignAndTheBarNeverMove() {
        everyMoment(fight -> {
            int sign = width(TussleBar.sign(fight, 0));
            assertTrue(sign == 0 || sign == TussleBar.BOX, "sign " + sign);
            assertEquals(TussleBar.BAR, width(TussleBar.bar(fight)));
        });
    }

    /** The mouse beside a new order goes where the arrow points, and the sign still stays where it is. */
    @Test
    void aMouseShowsTheWayOfAnOrderThatIsNew() throws IOException {
        Map<Character, Integer> font = advances("lowisko_hol");
        Set<Order> shown = EnumSet.noneOf(Order.class);
        Random random = new Random(4);
        for (int i = 0; i < 60; i++) {
            Tussle fight = new Tussle(
                    0,
                    Temper.values()[i % 5],
                    FightLevel.SREDNI,
                    Grip.of(FightLevel.SREDNI.field),
                    Power.BRAK,
                    false,
                    true,
                    false,
                    Set.of(),
                    random);
            TussleSim hands = new TussleSim(TussleSim.USUAL, random);
            while (fight.state() == Tussle.State.FIGHTING) {
                hands.step(fight);
                boolean mouse = false;
                for (int now = 0; now < 40; now++) {
                    List<ReelBar.Piece> sign = TussleBar.sign(fight, now);
                    assertTrue(width(sign) == 0 || width(sign) == TussleBar.BOX);
                    for (ReelBar.Piece piece : sign) {
                        for (char glyph : piece.glyphs().toCharArray()) {
                            assertEquals(font.get(glyph), TussleBar.advance(glyph), Integer.toHexString(glyph));
                            mouse |= glyph >= 0xE10B && glyph <= 0xE10F;
                        }
                    }
                }
                boolean learns = fight.phase() == Tussle.Phase.ASKS
                        && fight.stands()
                        && fight.order().swings();
                assertEquals(learns, mouse);
                if (learns) {
                    shown.add(fight.order());
                }
            }
        }
        assertEquals(EnumSet.of(Order.LEFT, Order.RIGHT, Order.UP, Order.DOWN), shown);
    }

    @Test
    void theRingFillsWithTheLine() {
        Tussle fight = fight(Temper.SILACZ, 1);
        while (fight.phase() != Tussle.Phase.ASKS || fight.order() != Order.HOLD) {
            fight.tick(answer(fight));
        }
        int before = 0;
        for (int i = 0; i < Tussle.FULL / 2; i++) {
            fight.tick(new Tussle.Hand(0, 0, true, false, false, 0));
            int lit = TussleBar.sign(fight, 0).stream()
                    .filter(piece -> !DIM.contains(piece.colour()))
                    .mapToInt(piece -> (int) piece.glyphs()
                            .chars()
                            .filter(glyph -> glyph >= 0xE120 && glyph < 0xE150)
                            .count())
                    .sum();
            assertTrue(lit >= before, "the ring went back from " + before + " to " + lit);
            before = lit;
        }
        assertTrue(before >= TussleBar.SEGMENTS / 3, "only " + before + " lit");
    }

    private static Tussle fight(Temper temper, int tough) {
        return new Tussle(
                tough,
                temper,
                FightLevel.SREDNI,
                Grip.of(FightLevel.SREDNI.field),
                Power.BRAK,
                false,
                false,
                false,
                new Random(3));
    }

    /** The right answer to what is asked now. */
    private static Tussle.Hand answer(Tussle fight) {
        Order order = fight.order();
        return new Tussle.Hand(order.x * 9, order.y * 9, false, fight.ring() < 0.05, true, 0);
    }

    @Test
    void everyLineBelowTheSignFitsTheScreenAndCanBeWritten() throws IOException {
        List<TussleBar.Line> lines = new ArrayList<>(List.of(
                TussleWords.PERFECT,
                TussleWords.GOOD,
                TussleWords.MISSED,
                TussleWords.GONE,
                TussleWords.PULLED,
                TussleWords.chest(888_888)));
        for (Order order : Order.values()) {
            for (boolean fresh : new boolean[] {true, false}) {
                lines.add(TussleWords.order(order, order.x != 0, false, fresh));
                lines.add(TussleWords.order(order, false, true, fresh));
                lines.add(TussleWords.order(order, false, false, fresh));
            }
            lines.add(TussleWords.learn(order));
        }
        lines.add(TussleWords.KEYS);
        for (TussleBar.Line line : lines) {
            assertTrue(line.width() <= SCREEN, line.plain() + " is " + line.width() + " wide");
            Map<Character, Integer> letters = advances("lowisko_slowa/" + line.font());
            for (ReelBar.Piece piece : line.pieces()) {
                for (char glyph : piece.glyphs().toCharArray()) {
                    assertTrue(
                            letters.containsKey(glyph),
                            line.plain() + ": not in the font " + Integer.toHexString(glyph));
                }
            }
        }
    }
}
