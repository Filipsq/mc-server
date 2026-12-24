package pl.mchosting.server.legendy;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import net.kyori.adventure.key.Key;

/**
 * The letters of names, numbers and sentences that change inside the painted windows ({@code
 * resourcepack/legendy_letters.py}, fonts {@code mchosting:legendy_litery/<size><top>}). They are those of the painted
 * words, in three sizes, each at the heights of the window it is used at.
 *
 * <p>The game moves its pen by whole pixels after a picture, which would leave uneven gaps between small letters. So the
 * fonts have characters that move the pen by thirds of a pixel, and {@link #runs} puts them where they are needed.
 */
final class Letters {
    enum Size {
        S,
        M,
        L;

        private final TreeSet<Integer> tops = new TreeSet<>();
        private final Map<Integer, Glyph> glyphs = new HashMap<>();

        private String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Small pictures in their own colours that stand among the letters. */
    enum Sign {
        /** A point of the guild. */
        POINT,
        CROWN,
        STAR,
        TICK,
        SWORDS;

        private static final int FIRST = 0xE100;
        private final String text = String.valueOf((char) (FIRST + ordinal()));

        private static boolean is(int code) {
            return code >= FIRST && code < FIRST + values().length;
        }

        @Override
        public String toString() {
            return text;
        }
    }

    /**
     * A character: how far it is to the next one (in 64ths of a pixel), how many quarters of a pixel its picture begins
     * before its place, and by how many pixels the game moves the pen.
     */
    private record Glyph(int natural, int lead, int advance) {}

    /** Characters that are written in one colour; those of a {@link Sign} have colours of their own. */
    record Run(String chars, boolean sign) {}

    /** {@code STEP + n} moves the pen by n thirds of a pixel, at most {@link #STEPS} either way. */
    private static final int STEP = 0xE00C, STEPS = 12;

    static {
        load();
    }

    private Letters() {}

    private static void load() {
        var stream = Letters.class.getClassLoader().getResourceAsStream("legendy_litery.txt");
        if (stream == null) throw new IllegalStateException("legendy_litery.txt is not in the plugin");
        Map<String, Size> sizes = new HashMap<>();
        for (Size size : Size.values()) sizes.put(size.key(), size);
        try (var in = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                if (line.startsWith("#")) continue;
                String[] parts = line.split(" ");
                Size size = sizes.get(parts[1]);
                int[] numbers = new int[parts.length - 2];
                for (int i = 0; i < numbers.length; i++) numbers[i] = Integer.parseInt(parts[i + 2]);
                if (parts[0].equals("height")) for (int top : numbers) size.tops.add(top);
                else size.glyphs.put(numbers[0], new Glyph(numbers[1], numbers[2], numbers[3]));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Whether there is a font that puts the upper edge of these letters at {@code top}. */
    static boolean at(Size size, int top) {
        return size.tops.contains(top);
    }

    /** The font that draws {@code size} with the upper edge of its letters at {@code top}, or as close to it as there is. */
    static Key font(Size size, int top) {
        Integer above = size.tops.floor(top), below = size.tops.ceiling(top);
        int there = above == null ? below : below == null || top - above <= below - top ? above : below;
        return Key.key("mchosting", "legendy_litery/" + size.key() + there);
    }

    /** Every kind of space becomes a plain one, and what the fonts do not have a question mark. */
    static String printable(Size size, String text) {
        StringBuilder out = new StringBuilder();
        text.codePoints()
                .forEach(c -> out.appendCodePoint(
                        size.glyphs.containsKey(c)
                                ? c
                                : Character.isSpaceChar(c) || Character.isWhitespace(c) ? ' ' : '?'));
        return out.toString();
    }

    private static int natural(Size size, String printable) {
        return printable.codePoints().map(c -> size.glyphs.get(c).natural).sum();
    }

    /** Pixels that {@code text} takes. */
    static int width(Size size, String text) {
        return (natural(size, printable(size, text)) + 63) / 64;
    }

    /** {@code text}, its end replaced by "…" when it takes more than {@code max} pixels. */
    static String fit(Size size, String text, int max) {
        String value = printable(size, text);
        if (width(size, value) <= max) return value;
        int[] codes = value.codePoints().toArray();
        for (int end = codes.length - 1; end > 0; end--) {
            String shorter = new String(codes, 0, end).stripTrailing() + "…";
            if (width(size, shorter) <= max) return shorter;
        }
        return "…";
    }

    /**
     * The characters that write {@code text}; the pen ends {@link #width} pixels to the right. A letter stands at the third
     * of a pixel that is closest to its place, so that all gaps look the same.
     */
    static List<Run> runs(Size size, String text) {
        String value = printable(size, text);
        List<Run> runs = new ArrayList<>();
        StringBuilder chars = new StringBuilder();
        boolean sign = false;
        int pen = 0, place = 0;
        for (int code : value.codePoints().toArray()) {
            Glyph glyph = size.glyphs.get(code);
            if (code != ' ') {
                if (Sign.is(code) != sign) {
                    if (!chars.isEmpty()) runs.add(new Run(chars.toString(), sign));
                    chars.setLength(0);
                    sign = !sign;
                }
                int third = Math.floorDiv(6 * (place - 16 * glyph.lead) + 64, 128);
                step(chars, third - pen);
                chars.appendCodePoint(code);
                pen = third + 3 * glyph.advance;
            }
            place += glyph.natural;
        }
        step(chars, 3 * width(size, value) - pen);
        if (!chars.isEmpty()) runs.add(new Run(chars.toString(), sign));
        return runs;
    }

    private static void step(StringBuilder chars, int thirds) {
        for (int left = thirds; left != 0; ) {
            int one = Math.clamp(left, -STEPS, STEPS);
            chars.append((char) (STEP + one));
            left -= one;
        }
    }

    /** The font without the characters that only move the pen, for tests: the letters of {@code run}. */
    static String letters(Run run) {
        StringBuilder out = new StringBuilder();
        for (char c : run.chars().toCharArray()) if (c < STEP - STEPS || c > STEP + STEPS) out.append(c);
        return out.toString();
    }

    /** How the font {@code legendy_litery} moves the pen, in thirds of a pixel (for tests). */
    static Map<Size, Map<Integer, Integer>> moves() {
        Map<Size, Map<Integer, Integer>> all = new EnumMap<>(Size.class);
        for (Size size : Size.values()) {
            Map<Integer, Integer> moves = new HashMap<>();
            size.glyphs.forEach((code, glyph) -> moves.put(code, 3 * glyph.advance));
            for (int n = -STEPS; n <= STEPS; n++) moves.put(STEP + n, n);
            all.put(size, moves);
        }
        return all;
    }
}
