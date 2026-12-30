package pl.mchosting.server.lowisko;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;

/**
 * Paints a window: its title is the whole picture, put together from characters of our own font
 * (resourcepack/lowisko_windows.py, which also writes the table this class reads). Places are pixels of the window,
 * counted from its upper left corner. What is painted later lies on top.
 */
final class WindowArt {

    static final int WHITE = 0xFFFFFF;

    /** For a picture that stands for something one cannot click now. */
    private static final int DARK = 0x56616C;

    static final int GOLD = 0xFFC93C;
    static final int SOFT = 0xBFD8E8;
    static final int GREEN = 0x8DF07E;
    static final int RED = 0xFF9A8A;

    /** Three sizes of letters. */
    enum Size {
        S,
        M,
        L;

        private final Map<Integer, Letter> letters = new HashMap<>();
        private final List<Integer> tops = new ArrayList<>();
    }

    /** How far it is to the next letter, where its picture begins, and how far the game moves the pen; in pixels. */
    private record Letter(double natural, double lead, int advance) {}

    /** A part of a picture: its character, where it lies in the picture and how far the game moves the pen. */
    private record Part(int code, double x, int advance) {}

    private static final String FONT = "lowisko_okna";

    /** Where the game starts to write the title of a chest. */
    private static final int START = 8;

    private static final int FORWARD = 0xE000;
    private static final int BACK = 0xE010;
    private static final int QUARTER = 0xE020;

    /** The parts of every picture, by its name and its upper edge. */
    private static final Map<String, List<Part>> PICTURES = new HashMap<>();

    static {
        load();
    }

    private final TextComponent.Builder title = Component.text();
    private double pen = START;

    private static void load() {
        var stream = Objects.requireNonNull(WindowArt.class.getClassLoader().getResourceAsStream(FONT + ".txt"));
        try (var in = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                String[] words = line.split(" ");
                switch (words[0]) {
                    case "picture" -> {
                        List<Part> parts = new ArrayList<>();
                        for (int i = 3; i < words.length; i++) {
                            String[] part = words[i].split(",");
                            parts.add(new Part(
                                    Integer.parseInt(part[0], 16),
                                    Double.parseDouble(part[1]),
                                    Integer.parseInt(part[2])));
                        }
                        PICTURES.put(words[1] + "@" + words[2], parts);
                    }
                    case "letter" ->
                        size(words[1])
                                .letters
                                .put(
                                        Integer.parseInt(words[2], 16),
                                        new Letter(
                                                Double.parseDouble(words[3]),
                                                Double.parseDouble(words[4]),
                                                Integer.parseInt(words[5])));
                    case "tops" -> {
                        for (int i = 2; i < words.length; i++) {
                            size(words[1]).tops.add(Integer.parseInt(words[i]));
                        }
                    }
                    default -> {} // a remark
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Size size(String name) {
        return Size.valueOf(name.toUpperCase(Locale.ROOT));
    }

    /** A picture with its left edge at {@code x}; {@code top} has to be one of the heights it was made for. */
    WindowArt picture(String name, int top, double x) {
        return picture(name, top, x, WHITE);
    }

    /** Two buttons side by side in the last row of the window that turn pages; an arrow is dark where there is no page. */
    WindowArt turns(double x, boolean before, boolean after) {
        return picture("maly", 107, x)
                .picture("w_lewo", 109, x + 2.25, before ? WHITE : DARK)
                .picture("maly", 107, x + 18)
                .picture("w_prawo", 109, x + 20.25, after ? WHITE : DARK);
    }

    /** ", strona 2 z 3" for the small line under a name; nothing where there is only one page. */
    static String page(int page, int last) {
        return last == 0 ? "" : ", strona " + (page + 1) + " z " + (last + 1);
    }

    /** A picture that is tinted: only what is white in it gets the colour itself. */
    WindowArt picture(String name, int top, double x, int colour) {
        List<Part> parts = PICTURES.get(name + "@" + top);
        if (parts == null) {
            throw new IllegalArgumentException("no picture " + name + " at " + top);
        }
        StringBuilder line = new StringBuilder();
        for (Part part : parts) {
            move(line, x + part.x);
            line.appendCodePoint(part.code);
            pen += part.advance;
        }
        write(line, FONT, colour);
        return this;
    }

    /** A bar of any width, put together from pieces; {@code name} without the width of the piece. */
    WindowArt bar(String name, int top, double x, int width, int colour) {
        StringBuilder line = new StringBuilder();
        int done = 0;
        for (int piece = 64; piece > 0; piece /= 2) {
            List<Part> parts = PICTURES.get(name + "_" + piece + "@" + top);
            while (parts != null && width - done >= piece) {
                move(line, x + done);
                line.appendCodePoint(parts.getFirst().code);
                pen += parts.getFirst().advance;
                done += piece;
            }
        }
        write(line, FONT, colour);
        return this;
    }

    /** Words with the upper edge of their capitals at {@code top}. */
    WindowArt text(Size size, int top, double x, String words, int colour) {
        return text(size, top, x, words, 0, colour);
    }

    /** @param closer pixels that every letter moves up to the one before */
    private WindowArt text(Size size, int top, double x, String words, double closer, int colour) {
        if (!size.tops.contains(top)) {
            throw new IllegalArgumentException("no letters " + size + " at " + top);
        }
        StringBuilder line = new StringBuilder();
        letters(line, size, x, words, closer);
        write(line, FONT + "/" + size.name().toLowerCase(Locale.ROOT) + top, colour);
        return this;
    }

    private void letters(StringBuilder line, Size size, double x, String words, double closer) {
        double place = x;
        for (int code : words.codePoints().toArray()) {
            Letter letter = letter(size, code);
            if (letter.advance > 0) {
                move(line, place + letter.lead);
                line.appendCodePoint(size.letters.containsKey(code) ? code : '?');
                pen += letter.advance;
            }
            place += letter.natural - closer;
        }
    }

    /** The characters of words for a font with the same letters somewhere else than in a window, see {@link TussleBar}. */
    static String line(Size size, String words) {
        WindowArt art = new WindowArt();
        art.pen = 0;
        StringBuilder line = new StringBuilder();
        art.letters(line, size, 0, words, 0);
        art.move(line, width(size, words));
        return line.toString();
    }

    /** Characters that only move the pen, to the left when negative. */
    static String step(double pixels) {
        WindowArt art = new WindowArt();
        art.pen = 0;
        StringBuilder line = new StringBuilder();
        art.move(line, pixels);
        return line.toString();
    }

    /** The pen moves by quarters of a pixel. */
    static double rounded(double pixels) {
        return Math.round(pixels * 4) / 4.0;
    }

    WindowArt middle(Size size, int top, double middle, String words, int colour) {
        return text(size, top, middle - width(size, words) / 2, words, colour);
    }

    /** Words in the middle of something narrow: if they need more than {@code most} pixels, the letters stand closer. */
    WindowArt narrow(Size size, int top, double middle, double most, String words, int colour) {
        int gaps = words.codePointCount(0, words.length()) - 1;
        double closer = gaps > 0 ? Math.max(0, width(size, words) - most) / gaps : 0;
        return text(size, top, middle - (width(size, words) - closer * gaps) / 2, words, closer, colour);
    }

    WindowArt right(Size size, int top, double right, String words, int colour) {
        return text(size, top, right - width(size, words), words, colour);
    }

    /** Pixels that words take. */
    static double width(Size size, String words) {
        return words.codePoints()
                .mapToDouble(code -> letter(size, code).natural)
                .sum();
    }

    /** As much of a name as fits into so many pixels. */
    static String cut(Size size, String name, double width) {
        String shorter = name;
        while (width(size, shorter) > width) {
            shorter = shorter.substring(0, shorter.length() - 1);
        }
        return shorter;
    }

    /** Every letter the fonts have. */
    static boolean knows(Size size, int code) {
        return size.letters.containsKey(code);
    }

    private static Letter letter(Size size, int code) {
        return size.letters.getOrDefault(code, size.letters.get((int) '?'));
    }

    /** Words in lines that are at most {@code width} pixels wide. */
    static List<String> lines(Size size, String words, double width) {
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String word : words.split(" ")) {
            String longer = line.isEmpty() ? word : line + " " + word;
            if (width(size, longer) > width && !line.isEmpty()) {
                lines.add(line);
                line = word;
            } else {
                line = longer;
            }
        }
        lines.add(line);
        return lines;
    }

    private void move(StringBuilder line, double to) {
        long quarters = Math.round((to - pen) * 4);
        pen += quarters / 4.0;
        int whole = (int) Math.floorDiv(quarters, 4);
        int rest = Math.floorMod(quarters, 4);
        int first = whole < 0 ? BACK : FORWARD;
        for (int bit = 8; bit >= 0; bit--) {
            for (int left = Math.abs(whole) >> bit & (bit == 8 ? 7 : 1); left > 0; left--) {
                line.appendCodePoint(first + bit);
            }
        }
        if (rest > 0) {
            line.appendCodePoint(QUARTER + rest);
        }
    }

    private void write(StringBuilder line, String font, int colour) {
        title.append(Component.text(line.toString(), TextColor.color(colour))
                .font(Key.key("mchosting", font))
                .shadowColor(ShadowColor.none()));
    }

    Component title() {
        return title.build();
    }
}
