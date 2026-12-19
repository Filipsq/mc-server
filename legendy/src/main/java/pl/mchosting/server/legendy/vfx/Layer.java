package pl.mchosting.server.legendy.vfx;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One layer of an effect: a glowing model that grows, turns, flies and fades, or a puff of particles.
 *
 * <p>Positions are in the effect's own frame: {@code side} to the right, {@code up}, {@code forward}. Angles are
 * in degrees: yaw turns right, pitch tilts up, roll banks clockwise, spin turns the model around its own
 * vertical axis over its life.
 */
public record Layer(
        String model,
        String particle,
        Tint tint,
        Anchor anchor,
        double side,
        double up,
        double forward,
        double yaw,
        double pitch,
        double roll,
        int start,
        int life,
        double[] from,
        double[] to,
        double spin,
        double travel,
        double rise,
        Easing ease,
        int fade,
        Quality lod,
        boolean sized,
        int copies,
        double ring,
        int count,
        double spread,
        double speed) {

    /** Which colour of the weapon's palette tints the layer. */
    public enum Tint {
        /** White-hot centre. */
        CORE,
        /** The element's main colour. */
        MAIN,
        /** The element's second colour. */
        SECOND,
        /** The colour of the weapon's rarity. */
        RARITY,
        /** Untinted: the texture's own colours. */
        NONE
    }

    /** Where the layer sits. */
    public enum Anchor {
        /** The attacker's feet. */
        ORIGIN,
        /** In front of the attacker's chest, along the view. */
        HAND,
        /** The aimed spot on the ground. */
        TARGET,
        /** High above the aimed spot. */
        SKY,
        /** Rides on a projectile. */
        PATH
    }

    /** Number of fade steps a model has in the resource pack (full, 75%, 50%, 25%). */
    public static final int FADE_STEPS = 4;

    public boolean isParticle() {
        return particle != null;
    }

    public int end() {
        return start + life;
    }

    /** Scale on one axis (0 x, 1 y, 2 z) at {@code t} in 0..1 of the layer's life. */
    public double scale(int axis, double t) {
        double e = ease.at(t);
        return from[axis] + (to[axis] - from[axis]) * e;
    }

    /** Fade step (0 = solid .. {@link #FADE_STEPS} - 1 = faintest) at {@code age} ticks. */
    public int fadeStep(int age) {
        if (fade <= 0 || age < life - fade) return 0;
        return Math.min(FADE_STEPS - 1, 1 + (age - (life - fade)) * (FADE_STEPS - 1) / fade);
    }

    /**
     * Ticks (relative to the layer's start) at which a new target pose is sent to clients; between them the
     * client interpolates. Long spins are cut so no step turns more than 120 degrees, because the client always
     * takes the short way round.
     */
    public List<Integer> keyframes() {
        int parts = Math.max(ease.segments(), (int) Math.ceil(Math.abs(spin) / 120));
        parts = Math.clamp(parts, 1, Math.max(1, life));
        List<Integer> frames = new ArrayList<>();
        for (int i = 0; i < parts; i++) frames.add(i * life / parts);
        return frames;
    }

    /** End of the interpolation that starts at keyframe {@code index}. */
    public int segmentEnd(int index) {
        List<Integer> frames = keyframes();
        return index + 1 < frames.size() ? frames.get(index + 1) : life;
    }

    /** Position of copy {@code index} when the layer repeats on a ring: an angle in degrees. */
    public double copyAngle(int index) {
        return copies <= 1 ? 0 : 360.0 * index / copies;
    }

    @SuppressWarnings("unchecked")
    static Layer parse(Map<String, Object> raw) {
        double[] pos = list(raw.get("pos"), 3, 0);
        double[] rot = list(raw.get("rot"), 3, 0);
        double[] from = {1, 1, 1}, to = {1, 1, 1};
        Object scale = raw.get("scale");
        if (scale instanceof List<?> list && list.size() == 2) {
            from = axis(list.get(0));
            to = axis(list.get(1));
        } else if (scale instanceof Number n) {
            from = to = new double[] {n.doubleValue(), n.doubleValue(), n.doubleValue()};
        }
        double[] ring = list(raw.get("ring"), 2, 0);
        Layer layer = new Layer(
                text(raw, "model", null),
                text(raw, "particle", null),
                Tint.valueOf(text(raw, "tint", "main").toUpperCase(Locale.ROOT)),
                Anchor.valueOf(text(raw, "at", "origin").toUpperCase(Locale.ROOT)),
                pos[0],
                pos[1],
                pos[2],
                rot[0],
                rot[1],
                rot[2],
                (int) number(raw, "start", 0),
                (int) number(raw, "life", 6),
                from,
                to,
                number(raw, "spin", 0),
                number(raw, "travel", 0),
                number(raw, "rise", 0),
                Easing.valueOf(text(raw, "ease", "out").toUpperCase(Locale.ROOT)),
                (int) number(raw, "fade", 2),
                Quality.valueOf(text(raw, "lod", "low").toUpperCase(Locale.ROOT)),
                !Boolean.FALSE.equals(raw.get("sized")),
                Math.max(1, (int) ring[0]),
                ring[1],
                (int) number(raw, "count", 8),
                number(raw, "spread", 0.4),
                number(raw, "speed", 0.05));
        if (layer.model == null && layer.particle == null)
            throw new IllegalArgumentException("A layer needs a model or a particle");
        if (layer.life < 1 || layer.start < 0) throw new IllegalArgumentException("Bad layer timing");
        return layer;
    }

    private static double[] axis(Object value) {
        if (value instanceof Number n) return new double[] {n.doubleValue(), n.doubleValue(), n.doubleValue()};
        return list(value, 3, 1);
    }

    private static double[] list(Object value, int size, double fallback) {
        double[] out = new double[size];
        java.util.Arrays.fill(out, fallback);
        if (value instanceof List<?> list)
            for (int i = 0; i < Math.min(size, list.size()); i++) out[i] = ((Number) list.get(i)).doubleValue();
        return out;
    }

    private static String text(Map<String, Object> raw, String key, String fallback) {
        Object value = raw.get(key);
        return value == null ? fallback : value.toString();
    }

    private static double number(Map<String, Object> raw, String key, double fallback) {
        return raw.get(key) instanceof Number n ? n.doubleValue() : fallback;
    }
}
