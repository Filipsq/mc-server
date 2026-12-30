package pl.mchosting.server.lowisko;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Little films above the middle of the screen that show what a hand has to do: the mouse goes to the left again and again, a finger
 * clicks a key or stays on it (Fiq 2026-12-30: "że ona też idzie jakby w lewo, pokazuje nam (…) animacja kliknięcia albo animacja
 * przytrzymania"). They are pictures of the font {@code mchosting:lowisko_hol}, drawn by resourcepack/lowisko_gesty.py; that also
 * writes gesty.json, which says what is seen in every tick of a film.
 */
final class Gestures {

    /** What the hand does. */
    enum Kind {
        /** The mouse moves. */
        SWING_LEFT,
        SWING_RIGHT,
        SWING_UP,
        SWING_DOWN,
        /** Its right button is clicked. */
        CLICK,
        /** The space bar goes down and stays there. */
        HOLD,
        /** It is down, and that is right. */
        HELD,
        /** It has to come up. */
        RELEASE,
        /** It is up, and that is right. */
        RELEASED,
        /** One quick press of it. */
        TAP;

        private final String film = name().toLowerCase(Locale.ROOT);

        /** The mouse on its way for an order of a fight. */
        static Kind of(Order order) {
            return switch (order) {
                case SWING_LEFT -> SWING_LEFT;
                case SWING_RIGHT -> SWING_RIGHT;
                case SWING_UP -> SWING_UP;
                case SWING_DOWN -> SWING_DOWN;
                default -> throw new IllegalArgumentException(order + " is not for the mouse");
            };
        }
    }

    /**
     * One film that begins anew at its end.
     *
     * @param left where it begins, to the right of its middle
     * @param wide pixels of the screen
     * @param ticks the picture for each of them
     */
    private record Film(int left, int wide, String ticks) {}

    private static final Map<String, Film> FILMS = new HashMap<>();

    /** How wide each picture is. */
    private static final Map<Character, Integer> WIDE = new HashMap<>();

    static {
        try (var file = new InputStreamReader(
                Objects.requireNonNull(Gestures.class.getResourceAsStream("/gesty.json")), StandardCharsets.UTF_8)) {
            for (Map.Entry<String, JsonElement> each :
                    JsonParser.parseReader(file).getAsJsonObject().entrySet()) {
                JsonObject in = each.getValue().getAsJsonObject();
                Film film = new Film(
                        in.get("left").getAsInt(),
                        in.get("wide").getAsInt(),
                        in.get("ticks").getAsString());
                FILMS.put(each.getKey(), film);
                film.ticks.chars().forEach(glyph -> WIDE.put((char) glyph, film.wide));
            }
        } catch (IOException impossible) {
            throw new UncheckedIOException(impossible);
        }
    }

    private Gestures() {}

    /** One picture of a film with nothing around it, for {@link Prompt}. */
    static TussleBar.Layer alone(Kind kind, int tick) {
        TussleBar.Pen pen = new TussleBar.Pen();
        put(pen, kind, tick);
        return new TussleBar.Layer(TussleBar.FONT, pen.all());
    }

    /** One picture of a film, in the middle of the screen. */
    static void put(TussleBar.Pen pen, Kind kind, int tick) {
        put(pen, kind.film, 0, tick, TussleBar.WHITE);
    }

    /** A finger clicks one of the four keys of a jerk, which has its middle there. */
    static void tap(TussleBar.Pen pen, Order key, int middle, int tick) {
        put(pen, "tap_" + key.label.toLowerCase(Locale.ROOT), middle, tick, TussleBar.WHITE);
    }

    /** The mouse has done it, or has not: it stands at the end of its way, and the ring around it has a colour. */
    static void swung(TussleBar.Pen pen, Order order, int colour) {
        String ring = order.x != 0 ? "ring_side" : "ring_height";
        put(pen, Kind.of(order).film + "_end", 0, 0, TussleBar.WHITE);
        put(pen, ring, 0, 0, colour);
    }

    private static void put(TussleBar.Pen pen, String name, int middle, int tick, int colour) {
        Film film = FILMS.get(name);
        pen.put(middle + film.left, film.ticks.charAt(tick % film.ticks.length()), colour);
    }

    /** Pixels from the left to the right edge of a picture, or 0 if it is none of these. */
    static int wide(char glyph) {
        return WIDE.getOrDefault(glyph, 0);
    }
}
