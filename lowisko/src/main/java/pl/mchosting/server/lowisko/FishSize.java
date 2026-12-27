package pl.mchosting.server.lowisko;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * How big the model of a fish is, in blocks from its middle: half its length, height and width. Written by
 * resourcepack/lowisko_home.py, which measures the models.
 *
 * @param back how far behind its middle a hand holds it, at the end of its tail
 * @param under how high that place is above its middle; the hand comes from below, so it is mostly less than nothing
 */
record FishSize(double ahead, double up, double aside, double back, double under) {

    /** For a fish that was not measured yet. */
    private static final FishSize USUAL = new FishSize(1, 0.6, 0.5, 0.85, -0.3);

    /** No fish is drawn larger than this, or its pixels would look coarse behind the glass. */
    private static final double MOST = 2.4;

    private static final Map<String, FishSize> ALL = new HashMap<>();

    static {
        var stream =
                Objects.requireNonNull(FishSize.class.getClassLoader().getResourceAsStream("lowisko_rozmiary.txt"));
        try (var in = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                String[] words = line.split(" ");
                if (!line.startsWith("#") && words.length == 6) {
                    ALL.put(
                            words[0],
                            new FishSize(
                                    Double.parseDouble(words[1]) / 16,
                                    Double.parseDouble(words[2]) / 16,
                                    Double.parseDouble(words[3]) / 16,
                                    Double.parseDouble(words[4]) / 16,
                                    Double.parseDouble(words[5]) / 16));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static FishSize of(String species) {
        return ALL.getOrDefault(species, USUAL);
    }

    /** How many times larger or smaller than its model a fish is drawn in a tank: the rarer, the larger. */
    double scale(Tank tank, Rarity rarity) {
        double rare = rarity.ordinal() / (Rarity.values().length - 1.0);
        double length = tank.longest() * (0.5 + 0.55 * rare);
        double tall = tank.high() * (0.2 + 0.16 * rare);
        return Math.min(MOST, Math.min(length / Math.max(ahead, aside) / 2, tall / up));
    }
}
