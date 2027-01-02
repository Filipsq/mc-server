package pl.mchosting.server.legendy;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Shell colours of the eggs, for the shards of the hatch animation. They come from {@code jajka/kolory.properties}
 * (written by the egg model generator: egg id = up to three hex colours); an egg without an entry, or a missing
 * file, falls back to its region's colour in three shades.
 */
final class HatcheryColors {
    static final String RESOURCE = "/jajka/kolory.properties";
    private static final int[][] LOADED = new int[UltimateEgg.ID][];

    /** Reads the colours file from the plugin jar; call once when the plugin starts. */
    static void load() {
        try (InputStream in = HatcheryColors.class.getResourceAsStream(RESOURCE)) {
            if (in == null) return;
            Properties file = new Properties();
            file.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String key : file.stringPropertyNames()) {
                int egg = id(key);
                int[] colors = parse(file.getProperty(key));
                if (egg >= 0 && egg < LOADED.length && colors.length > 0) LOADED[egg] = colors;
            }
        } catch (IOException | RuntimeException error) {
            Logger.getLogger("Legendy").log(Level.WARNING, "Could not read " + RESOURCE, error);
        }
    }

    /** The egg id of a key such as "23" or "egg23"; -1 when the key has no number. */
    static int id(String key) {
        String digits = key.replaceAll("\\D", "");
        if (digits.isEmpty() || digits.length() > 4) return -1;
        return Integer.parseInt(digits);
    }

    /** Up to three colours of a value such as "#aabbcc, ddeeff 112233"; anything that is not a colour is skipped. */
    static int[] parse(String value) {
        List<Integer> found = new ArrayList<>();
        if (value != null)
            for (String part : value.split("[^0-9a-fA-F]+"))
                if (part.length() == 6 && found.size() < 3) found.add(Integer.parseInt(part, 16));
        return found.stream().mapToInt(Integer::intValue).toArray();
    }

    /** The shard colours of an egg: its own, else three shades of its region's colour. */
    static int[] of(int egg) {
        int[] own = egg >= 0 && egg < HatcheryInfo.EGGS ? LOADED[Atlas.look(egg)] : null;
        return own != null ? own.clone() : shades(HatcheryInfo.REGION_COLOR[HatcheryLayout.region(egg)]);
    }

    /** A colour, a lighter and a darker shade of it. */
    static int[] shades(int rgb) {
        return new int[] {rgb, mix(rgb, 0xFFFFFF, .45), mix(rgb, 0x000000, .35)};
    }

    static int mix(int a, int b, double t) {
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int x = a >> shift & 0xFF, y = b >> shift & 0xFF;
            out |= (int) Math.round(x + (y - x) * t) << shift;
        }
        return out;
    }

    private HatcheryColors() {}
}
