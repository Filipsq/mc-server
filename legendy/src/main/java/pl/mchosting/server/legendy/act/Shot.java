package pl.mchosting.server.legendy.act;

import java.util.Locale;
import java.util.Map;
import pl.mchosting.server.legendy.combat.Vec;
import pl.mchosting.server.legendy.vfx.Easing;

/**
 * The way of one thing a companion throws, calls down or gets back. Pure maths.
 *
 * @param lane its number among everything the attack throws, counted from 0; layers name it with {@code nth} + 1
 * @param start tick it leaves
 * @param end tick it arrives, usually the tick of a hit
 * @param pos where it starts, seen from there: right, up, forward
 * @param aim where it ends, seen from there; its height is NaN when that is the middle of the enemy, however tall
 * @param arc how high it is thrown and {@code curve} how far it swings out to the right, in blocks
 * @param swirl how wide it circles around its way, {@code turns} times
 */
public record Shot(
        int lane,
        int start,
        int end,
        Place from,
        Place to,
        double[] pos,
        double[] aim,
        double arc,
        double curve,
        double swirl,
        double turns,
        Easing ease) {
    /** What the ends of the way are tied to. */
    public enum Place {
        /** The companion: {@code pos} counts from its feet, in heights of its body. */
        BODY,
        /** High above the enemy: {@code pos} is in radii of the hit, its height in blocks above the enemy. */
        SKY,
        /** Under the enemy, in the ground. */
        GROUND,
        /** The enemy itself: right and forward in radii of the hit, up in blocks. */
        TARGET
    }

    private static final double SKY = 9, DEEP = -1.6;

    static Shot parse(Map<String, Object> raw, int lane) {
        Place from = place(raw, "from", Place.BODY), to = place(raw, "to", Place.TARGET);
        double[] swirl = Act.list(raw.get("swirl"), 2, 0);
        double[] pos = Act.list(raw.get("pos"), 3, 0), aim = Act.list(raw.get("aim"), 3, 0);
        if (raw.get("pos") == null)
            pos[1] = switch (from) {
                case BODY -> .55;
                case SKY -> SKY;
                case GROUND -> DEEP;
                case TARGET -> Double.NaN;
            };
        // What comes from a companion flies at the enemy's middle, what falls or grows ends on the ground.
        if (raw.get("aim") == null)
            aim[1] = to == Place.BODY ? .55 : from == Place.BODY || from == Place.TARGET ? Double.NaN : 0;
        Shot shot = new Shot(
                lane,
                (int) Act.number(raw, "t", 0),
                (int) Act.number(raw, "end", 0),
                from,
                to,
                pos,
                aim,
                Act.number(raw, "arc", 0),
                Act.number(raw, "curve", 0),
                swirl[0],
                swirl[1],
                Easing.valueOf(raw.getOrDefault("ease", "linear").toString().toUpperCase(Locale.ROOT)));
        if (shot.start < 0 || shot.end <= shot.start)
            throw new IllegalArgumentException("A shot flies from t to a later end: " + raw);
        return shot;
    }

    private static Place place(Map<String, Object> raw, String key, Place fallback) {
        Object value = raw.get(key);
        return value == null ? fallback : Place.valueOf(value.toString().toUpperCase(Locale.ROOT));
    }

    /** How far on its way it is at a tick of the attack, 0 to 1. */
    public double done(double tick) {
        return Math.clamp((tick - start) / (end - start), 0, 1);
    }

    /**
     * Where it is at {@code t} of its flight.
     *
     * @param out where it left and {@code in} where it arrives, in the world
     * @param right the companion's right hand, flat
     */
    public Vec at(double t, Vec out, Vec in, Vec right) {
        double e = ease.at(t), bend = Math.sin(Math.PI * t);
        double angle = 2 * Math.PI * turns * t;
        double side = curve * bend + swirl * bend * Math.cos(angle);
        double up = arc * 4 * t * (1 - t) + swirl * bend * Math.sin(angle);
        return new Vec(
                out.x() + (in.x() - out.x()) * e + right.x() * side,
                out.y() + (in.y() - out.y()) * e + up,
                out.z() + (in.z() - out.z()) * e + right.z() * side);
    }
}
