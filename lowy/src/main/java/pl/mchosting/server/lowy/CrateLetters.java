package pl.mchosting.server.lowy;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * How wide the letters of the window of the crates are. {@code resourcepack/lowy_skrzynki_gui.py} makes the letters and
 * writes the widths into {@code skrzynie/litery.txt}, for every size of letters, in quarters of a pixel. Pure.
 */
final class CrateLetters {

    private static final String FILE = "/skrzynie/litery.txt";
    private static final Map<String, Map<Integer, Integer>> SIZES = read();

    private CrateLetters() {}

    private static Map<String, Map<Integer, Integer>> read() {
        Map<String, Map<Integer, Integer>> sizes = new HashMap<>();
        try (InputStream file = CrateLetters.class.getResourceAsStream(FILE);
                BufferedReader lines = new BufferedReader(new InputStreamReader(file, StandardCharsets.UTF_8))) {
            for (String line = lines.readLine(); line != null; line = lines.readLine()) {
                String[] parts = line.split(" ");
                if (parts[0].startsWith("#")) {
                    continue;
                }
                Map<Integer, Integer> widths = new HashMap<>();
                for (int i = 1; i + 1 < parts.length; i += 2) {
                    widths.put(Integer.parseInt(parts[i], 16), Integer.parseInt(parts[i + 1]));
                }
                sizes.put(parts[0], widths);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return sizes;
    }

    /** The width of a letter in quarters of a pixel, 0 for one that the size does not have. */
    static int width(String size, int letter) {
        return SIZES.get(size).getOrDefault(letter, 0);
    }

    static int width(String size, String text) {
        return text.codePoints().map(letter -> width(size, letter)).sum();
    }

    /** As much of the beginning of a text as fits, without letters that the size does not have. */
    static String fitting(String size, String text, int room) {
        StringBuilder out = new StringBuilder();
        int wide = 0;
        for (int letter : text.codePoints().toArray()) {
            int width = width(size, letter);
            if (wide + width > room) {
                break;
            }
            if (width > 0) {
                out.appendCodePoint(letter);
                wide += width;
            }
        }
        return out.toString();
    }
}
