package pl.mchosting.server.legendy.vfx;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Pictures that face the viewer and stay bright however they are rolled.
 *
 * <p>The game lights an item model by the direction its faces point. The pictures of the effects are built to count as
 * facing up, which is full light, but that holds only until they are rolled by some 50 degrees: half of the sparks that
 * fly apart around a hit would be dark. For the pictures listed in {@code walka/obroty.txt} (written by {@code
 * resourcepack/legendy_companion_attacks.py turned}) the resource pack has models with the picture already turned by a
 * quarter, a half and three quarters. The stage shows the one closest to how the picture is rolled and rolls it only by
 * what is left. Shapes drawn lying down are in the list too: as pictures that stand they are as bright as the others.
 */
public final class Turned {
    /** What stands for a picture that is not in the list: it is shown as it is. */
    public static final int PLAIN = -1;

    /** Up to so many degrees from upright a picture keeps nearly all its light. */
    private static final double BRIGHT = 58;

    /** Shapes with turned models, and whether they are drawn lying down. */
    private static final Map<String, Boolean> BOOK = new HashMap<>();

    static {
        try (InputStream in = Turned.class.getResourceAsStream("/walka/obroty.txt")) {
            if (in == null) throw new IllegalStateException("Missing walka/obroty.txt");
            BufferedReader lines = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line = lines.readLine(); line != null; line = lines.readLine()) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] f = line.trim().split("\\s+");
                BOOK.put(f[0], f.length > 1);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Turned() {}

    /** Whether the copies of a layer are shown with turned pictures. */
    public static boolean has(Layer layer) {
        if (!layer.face() || layer.isParticle() || !BOOK.containsKey(layer.model())) return false;
        double[] pivot = layer.pivot();
        if (pivot[0] != 0 || pivot[1] != 0 || pivot[2] != 0) return false;
        return layer.pitch() == 0 || flat(layer) && layer.pitch() == 90;
    }

    /** Whether the shape of a layer is drawn lying down. */
    static boolean flat(Layer layer) {
        return BOOK.get(layer.model());
    }

    /** Whether a picture rolled by {@code degrees} is bright when its model has it turned by {@code quarter} quarters. */
    public static boolean bright(double degrees, int quarter) {
        double left = Math.abs(degrees - 90 * quarter) % 360;
        return Math.min(left, 360 - left) <= BRIGHT;
    }

    /** The quarter turn closest to a picture that is rolled by {@code degrees}. */
    public static int quarter(double degrees) {
        return Math.floorMod((int) Math.round(degrees / 90), 4);
    }

    /** The model with the picture of a layer turned by {@code quarter} quarters, or its own one ({@link #PLAIN}). */
    public static String model(Layer layer, int quarter) {
        return quarter == PLAIN || quarter == 0 && !flat(layer)
                ? layer.model()
                : "obrot" + quarter + "_" + layer.model();
    }

    /** Every model the list promises, without the fade steps. */
    public static Set<String> models() {
        Set<String> models = new java.util.TreeSet<>();
        for (var shape : BOOK.entrySet())
            for (int quarter = shape.getValue() ? 0 : 1; quarter < 4; quarter++)
                models.add("obrot" + quarter + "_" + shape.getKey());
        return models;
    }
}
