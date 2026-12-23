package pl.mchosting.server.legendy.act;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * How big a companion is in the game, in blocks. Measured from the models of the resource pack by {@code
 * resourcepack/legendy_companion_sizes.py} and read from {@code pomocnicy/wzrost.txt}.
 *
 * @param height from its feet to the top of its head
 * @param foot where its feet are, counted from its entity (below it, so negative; flyers hang above theirs)
 * @param width from side to side
 * @param length from nose to tail
 */
public record Size(double height, double foot, double width, double length) {
    private static final Map<Integer, Size> BOOK = new HashMap<>();

    static {
        try (InputStream in = Size.class.getResourceAsStream("/pomocnicy/wzrost.txt")) {
            if (in == null) throw new IllegalStateException("Missing pomocnicy/wzrost.txt");
            BufferedReader lines = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line = lines.readLine(); line != null; line = lines.readLine()) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] f = line.trim().split("\\s+");
                BOOK.put(
                        key(Integer.parseInt(f[0]), Integer.parseInt(f[1])),
                        new Size(
                                Double.parseDouble(f[2]),
                                Double.parseDouble(f[3]),
                                Double.parseDouble(f[4]),
                                Double.parseDouble(f[5])));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static int key(int hero, int form) {
        return hero * 3 + form;
    }

    /** The size of a companion with {@code stars} stars; its form changes with every second one. */
    public static Size of(int hero, int stars) {
        Size size = BOOK.get(key(hero, Math.clamp(stars / 2, 0, 2)));
        if (size == null) throw new IllegalArgumentException("No companion " + hero);
        return size;
    }

    /** The same companion shown {@code share} times as big. */
    public Size times(double share) {
        return share == 1 ? this : new Size(height * share, foot * share, width * share, length * share);
    }

    /**
     * The measure of what it does: its leaps and what it throws. It grows with the companion, only slower, so that the
     * smallest still throws something that can be seen and the largest does not fill the hall.
     */
    public double unit() {
        return .55 + .6 * height;
    }
}
