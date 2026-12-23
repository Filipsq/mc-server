package pl.mchosting.server.legendy;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * The letters on the hatching stage. They are pictures of the resource pack ({@code resourcepack/legendy_scena.py}),
 * drawn with an outline, so every one is wider than the letter in it; {@link #set} puts what takes the rest back
 * between them. Pure.
 */
final class StageText {
    /** The sizes, by the names of their fonts, and the font with the plates. */
    static final String LARGE = "legendy_scena/duzy",
            MIDDLE = "legendy_scena/sredni",
            SMALL = "legendy_scena/maly",
            NUMBERS = "legendy_scena/liczby",
            PLATES = "legendy_scena/tabliczki";

    /** Pixels of a block of a text display at scale 1. */
    static final float PIXEL = 1 / 40f;

    /** Moves back over what a picture is wider than its letter; in {@link #PLATES}, over the gap after a picture. */
    private static final String BACK = "\uf800";

    /** A plate for a name in the colours of a rank, and its size in pixels. */
    static final int PLATE_WIDTH = 240, PLATE_HEIGHT = 66;

    /** The ends and the middle of a label, each this wide, and its height. */
    private static final int PIECE = 16;

    static final int LABEL_HEIGHT = 34;

    static final String STAR = "\ue040", LINE_LEFT = "\ue041", LINE_RIGHT = "\ue042";

    private static final Map<String, Map<Character, Integer>> WIDTHS = new HashMap<>();

    static {
        try (InputStream in = StageText.class.getResourceAsStream("/jajka/litery.txt")) {
            if (in != null)
                for (String line : new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                        .lines()
                        .toList()) {
                    if (line.isBlank() || line.startsWith("#")) continue;
                    String[] word = line.split(" ");
                    Map<Character, Integer> widths = new HashMap<>();
                    for (int i = 1; i + 1 < word.length; i += 2)
                        widths.put((char) Integer.parseInt(word[i], 16), Integer.parseInt(word[i + 1]));
                    WIDTHS.put("legendy_scena/" + word[0], widths);
                }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** How wide a text is, in pixels. */
    static int width(String font, String text) {
        Map<Character, Integer> widths = WIDTHS.getOrDefault(font, Map.of());
        return text.chars().map(c -> widths.getOrDefault((char) c, 0)).sum();
    }

    /** The text for a display; letters the font has no picture of are left out. */
    static String set(String font, String text) {
        Map<Character, Integer> widths = WIDTHS.getOrDefault(font, Map.of());
        StringBuilder out = new StringBuilder();
        for (char c : text.toCharArray())
            if (widths.containsKey(c)) out.append(c).append(BACK);
        return out.toString();
    }

    static StageProp.Words words(String font, String text, int color) {
        return new StageProp.Words(font, set(font, text), color);
    }

    static StageProp.Words plate(int rank) {
        return new StageProp.Words(PLATES, (char) (0xe000 + rank) + BACK, 0xFFFFFF);
    }

    /** A label in the colour of a rank, wide enough for {@code pixels} of text. */
    static StageProp.Words label(int rank, int pixels) {
        return pieces(0xe010 + 4 * rank, pixels, 0xFFFFFF);
    }

    /** A label that is filled with a colour. */
    static StageProp.Words chip(int pixels, int color) {
        return pieces(0xe044, pixels, color);
    }

    private static StageProp.Words pieces(int first, int pixels, int color) {
        int middle = Math.max(1, (pixels + PIECE - 9) / PIECE);
        return new StageProp.Words(
                PLATES,
                (char) first + BACK + ((char) (first + 1) + BACK).repeat(middle) + (char) (first + 2) + BACK,
                color);
    }

    static StageProp.Words sign(String sign, int color) {
        return new StageProp.Words(PLATES, sign + BACK, color);
    }

    private StageText() {}
}
