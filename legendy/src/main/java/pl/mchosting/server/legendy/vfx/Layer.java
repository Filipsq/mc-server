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
 *
 * <p>{@code beat} (field {@code on}) names the beat of the attack the layer belongs to (see {@link Beats}); {@code face} makes a flat
 * picture turn towards every viewer ({@code upright} ones, flames and sparks, only to the side: they stay standing on
 * the ground); {@code key} marks a layer that carries combat information and is never
 * hidden; {@code ringTo} lets the copies of a ring fly apart; {@code tumble} turns every copy over itself.
 *
 * <p>For shapes that swing like a weapon or beat like a wing: {@code swing} turns the model in its own plane over
 * the layer's life, around {@code pivot} (a point of the model, in blocks from its centre: the grip of a hammer),
 * and {@code flap} beats it to and fro that far, once every {@code beatTicks}. {@code hop} throws the layer up and
 * lets it fall back, {@code rough} makes every copy of a ring a little different, and {@code every} is how often a
 * {@link Anchor#TRACE}, {@link Anchor#WAKE} or {@link Anchor#LINE} layer is left behind.
 *
 * <p>{@code heading} turns the way {@code travel} goes, in degrees to the right. {@code around} stands the copies of a
 * picture that faces the viewer in a ring on the ground, instead of around the picture on the screen; such a picture
 * has no yaw of its own, so {@code yaw} turns the ring (to keep the view of the attacker free, for example).
 *
 * <p>{@code nth} gives the projectiles of a volley pictures of their own: the layer rides on that one only, counted from
 * 1 at the left; 0 is all of them.
 *
 * <p>{@code home} brings a picture that faces the viewer to the player it belongs to, wherever they are by then: what a
 * weapon takes from an enemy.
 *
 * <p>{@code first} is the angle at which the first copy of a ring stands, so that single pieces can circle together and
 * leave the ring one after another.
 *
 * <p>{@code hit} ties the layer to a later hit of the attack, counted from 0. Such a hit strikes from wherever the
 * attacker stands and looks by then, so the layer goes with them until that hit and stays there from then on.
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
        double speed,
        Beat on,
        boolean face,
        boolean key,
        double ringTo,
        double tumble,
        double swing,
        double[] pivot,
        double flap,
        int beatTicks,
        double hop,
        double rough,
        int every,
        double heading,
        boolean around,
        boolean upright,
        int nth,
        boolean home,
        double first,
        int hit) {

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
        /** Warm gold, whatever the weapon: motes, runes and stars. */
        GOLD,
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
        PATH,
        /** The attacker, wherever they are by now: a shape that rushes along with a dash. */
        SELF,
        /**
         * Left behind on the ground: a new copy is born every {@code every} ticks under the projectile, or under the
         * attacker when the attack fires none, and stays where it fell for its own life.
         */
        TRACE,
        /** The same, but it stays in the air on the way of the projectile. */
        WAKE,
        /**
         * One unbroken line along the way of the projectile, from the layer's own place (the muzzle of a crossbow) to
         * where the projectile ends. Every {@code every} ticks another piece joins it, as long as the way flown since
         * the last one; the model is one block long and lies along that way. In the effect on a struck enemy it is a
         * thread from there to the attacker.
         */
        LINE,
        /**
         * Stretched between the weapon in the hand and the projectile for as long as that flies: the rope of a thrown
         * trident. The copies of a {@code ring} share the length; the model is made like that of a {@link #LINE}.
         */
        CORD
    }

    /** Model name that stands for a piece of the real floor under the layer instead of a shape of the pack. */
    public static final String GROUND = "ground";

    /** Number of fade steps a model has in the resource pack (full, 75%, 50%, 25%). */
    public static final int FADE_STEPS = 4;

    /** Most degrees a model turns between two poses sent to the client, so that it follows an arc and not a chord. */
    private static final double ARC_STEP = 30;

    public boolean isParticle() {
        return particle != null;
    }

    /** A piece of the floor itself (see {@link #GROUND}). */
    public boolean isGround() {
        return GROUND.equals(model);
    }

    /** A layer that lives as long as the projectile and moves with it. */
    public boolean rides() {
        return anchor == Anchor.PATH || anchor == Anchor.CORD;
    }

    /** Whether the layer goes with projectile number {@code lane}, counted from 0, of a volley. */
    public boolean goesWith(int lane) {
        return nth == 0 || nth == lane + 1;
    }

    /** A layer whose copies are left behind on the way of the attack. */
    public boolean isLeft() {
        return anchor == Anchor.TRACE || anchor == Anchor.WAKE || anchor == Anchor.LINE;
    }

    /** One copy left behind by a {@link #isLeft} layer: the same picture, standing where it was dropped. */
    public Layer dropped() {
        return left(side, up, forward, 1);
    }

    /** One piece of a {@link Anchor#LINE}: the model stretched over the {@code length} blocks ahead of its place. */
    public Layer joined(double length) {
        return left(0, 0, length / 2, length);
    }

    /**
     * The same for a line drawn at once, in as many pieces as the layer has copies: they share the {@code length}, so
     * that a picture is repeated along it instead of being pulled out.
     */
    public List<Layer> spanning(double length) {
        List<Layer> pieces = new ArrayList<>();
        for (int i = 0; i < copies; i++) pieces.add(left(0, 0, length * (i + .5) / copies, length / copies, 1));
        return pieces;
    }

    private Layer left(double side, double up, double forward, double length) {
        return left(side, up, forward, length, copies);
    }

    private Layer left(double side, double up, double forward, double length, int copies) {
        return new Layer(
                model,
                particle,
                tint,
                Anchor.ORIGIN,
                side,
                up,
                forward,
                yaw,
                pitch,
                roll,
                0,
                life,
                new double[] {from[0], from[1], from[2] * length},
                new double[] {to[0], to[1], to[2] * length},
                spin,
                travel,
                rise,
                ease,
                fade,
                lod,
                sized,
                copies,
                ring,
                count,
                spread,
                speed,
                Beat.MOVE,
                face,
                key,
                ringTo,
                tumble,
                swing,
                pivot,
                flap,
                beatTicks,
                hop,
                rough,
                0,
                heading,
                around,
                upright,
                nth,
                home,
                first,
                0);
    }

    /**
     * The same layer in blocks, for an effect drawn in units of its own.
     *
     * @param flat blocks in one unit of its size, its ring and its way along the ground
     * @param tall blocks in one unit of its heights
     */
    public Layer inBlocks(double flat, double tall) {
        double[] small = {from[0] * flat, from[1] * flat, from[2] * flat};
        double[] large = {to[0] * flat, to[1] * flat, to[2] * flat};
        return new Layer(
                model,
                particle,
                tint,
                anchor,
                side * flat,
                up * tall,
                forward * flat,
                yaw,
                pitch,
                roll,
                start,
                life,
                small,
                large,
                spin,
                travel * flat,
                rise * tall,
                ease,
                fade,
                lod,
                false,
                copies,
                ring * flat,
                count,
                spread * flat,
                speed,
                on,
                face,
                key,
                ringTo * flat,
                tumble,
                swing,
                pivot,
                flap,
                beatTicks,
                hop * tall,
                rough,
                every,
                heading,
                around,
                upright,
                nth,
                home,
                first,
                hit);
    }

    public int end() {
        return start + life;
    }

    /** Radius of the ring of copies at {@code t} in 0..1 of the layer's life. */
    public double ringAt(double t) {
        return ring + (ringTo - ring) * ease.at(t);
    }

    /**
     * The layer on the clock of a real attack: moved to its beat, and stretched when it belongs to the wind-up
     * or the fade, whose lengths differ from weapon to weapon. A layer that asks to begin before the attack does
     * (a lead-in with a negative start) is shortened so that it still ends on its beat.
     *
     * @return the layer with absolute timing, or null when the plan has no room for it
     */
    public Layer on(Beats plan) {
        double stretch = 1;
        int limit = Integer.MAX_VALUE;
        if (on == Beat.PREPARE) {
            if (plan.move() < Beats.MIN_PREPARE) return null;
            stretch = plan.move() / (double) Beats.NOMINAL_PREPARE;
            limit = plan.move();
        } else if (on == Beat.FADE) stretch = plan.fadeLength() / (double) Beats.NOMINAL_FADE;
        int begin = plan.start(on) + (int) Math.round(start * stretch);
        int length = Math.max(1, (int) Math.round(life * stretch));
        if (begin < 0) {
            length += begin;
            begin = 0;
        }
        length = Math.min(length, limit - begin);
        if (length < 1) return null;
        int fading = fade <= 0 ? 0 : Math.clamp((int) Math.round(fade * stretch), 1, length);
        return timed(begin, length, fading);
    }

    private Layer timed(int begin, int length, int fading) {
        return new Layer(
                model, particle, tint, anchor, side, up, forward, yaw, pitch, roll, begin, length, from, to, spin,
                travel, rise, ease, fading, lod, sized, copies, ring, count, spread, speed, on, face, key, ringTo,
                tumble, swing, pivot, flap, beatTicks, hop, rough, every, heading, around, upright, nth, home, first,
                hit);
    }

    /** Height above the start at {@code t} in 0..1 of the layer's life: the steady rise and the thrown arc. */
    public double lift(double t) {
        double clamped = Math.clamp(t, 0, 1);
        return rise * ease.at(t) + hop * 4 * clamped * (1 - clamped);
    }

    /** How far the layer has turned in its own plane {@code age} ticks after it began, {@code t} of its life. */
    public double turned(double t, double age) {
        return swing * ease.at(t) + (flap == 0 ? 0 : flap * Math.sin(2 * Math.PI * age / beatTicks));
    }

    /** A small repeatable difference of copy {@code index}, -1..1 times {@code rough}; {@code trait} tells which one. */
    public double quirk(int index, int trait) {
        if (rough == 0) return 0;
        int place = (int) Math.round(side * 16) * 13 + (int) Math.round(forward * 16) * 7 + copies * 31 + start;
        int h = (index + 1) * 0x9E3779B1 ^ (trait + 1) * 0x85EBCA6B ^ place * 0xC2B2AE35;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return rough * ((h & 0xFFFF) / 32767.5 - 1);
    }

    /** Share of {@code travel} that goes forward (index 1) or to the right (index 0). */
    private double way(int axis) {
        if (heading == 0) return axis;
        return axis == 0 ? Math.sin(Math.toRadians(heading)) : Math.cos(Math.toRadians(heading));
    }

    /** How far to the right the layer is at {@code t} in 0..1 of its life. */
    public double sideAt(double t) {
        return side + (travel == 0 ? 0 : travel * way(0) * ease.at(t));
    }

    /** How far forward the layer is at {@code t} in 0..1 of its life. */
    public double forwardAt(double t) {
        return forward + (travel == 0 ? 0 : travel * way(1) * ease.at(t));
    }

    /** Share of the way to its player a layer that comes {@link #home} has behind it at {@code t} in 0..1 of its life. */
    public double homeward(double t) {
        return home ? ease.at(t) : 0;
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
     * takes the short way round; swings around a pivot and what circles on a ring are cut finer, because between two
     * poses the client moves in a straight line.
     */
    public List<Integer> keyframes() {
        int parts = Math.max(ease.segments(), (int) Math.ceil(Math.abs(spin) / 120));
        parts = Math.max(parts, (int) Math.ceil(Math.max(Math.abs(swing), circles() ? Math.abs(spin) : 0) / ARC_STEP));
        // A picture that turns on the screen may need another one of its turned models on the way (see Turned).
        if (face) parts = Math.max(parts, (int) Math.ceil((Math.abs(spin) + Math.abs(swing) + Math.abs(tumble)) / 60));
        if (hop != 0) parts = Math.max(parts, 4);
        if (flap != 0) parts = Math.max(parts, (int) Math.ceil(life * 4.0 / beatTicks));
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
        return first + 360.0 * index / copies;
    }

    /** True when the copies stand on a ring; a single one with a radius circles alone. */
    public boolean circles() {
        return copies > 1 || ring != 0 || ringTo != 0;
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
        } else if (scale instanceof List<?> list && list.size() == 3) {
            from = to = axis(scale);
        } else if (scale instanceof Number n) {
            from = to = new double[] {n.doubleValue(), n.doubleValue(), n.doubleValue()};
        } else if (scale != null) {
            throw new IllegalArgumentException(
                    "scale is a number, [x, y, z] or [from, to], where each of the two may be [x, y, z]: " + scale);
        }
        double[] ring = list(raw.get("ring"), 4, Double.NaN);
        if (Double.isNaN(ring[0])) ring[0] = 1;
        if (Double.isNaN(ring[1])) ring[1] = 0;
        if (Double.isNaN(ring[2])) ring[2] = ring[1];
        if (Double.isNaN(ring[3])) ring[3] = 0;
        double[] flap = list(raw.get("flap"), 2, 0);
        boolean upright = "upright".equals(raw.get("face"));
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
                number(raw, "speed", 0.05),
                Beat.valueOf(text(raw, "beat", "move").toUpperCase(Locale.ROOT)),
                Boolean.TRUE.equals(raw.get("face")) || upright,
                Boolean.TRUE.equals(raw.get("key")),
                ring[2],
                number(raw, "tumble", 0),
                number(raw, "swing", 0),
                list(raw.get("pivot"), 3, 0),
                flap[0],
                Math.max(1, (int) flap[1]),
                number(raw, "hop", 0),
                number(raw, "rough", 0),
                (int) number(raw, "every", 0),
                number(raw, "heading", 0),
                Boolean.TRUE.equals(raw.get("around")),
                upright,
                (int) number(raw, "nth", 0),
                Boolean.TRUE.equals(raw.get("home")),
                ring[3],
                (int) number(raw, "hit", 0));
        if (layer.model == null && layer.particle == null)
            throw new IllegalArgumentException("A layer needs a model or a particle");
        if (layer.life < 1) throw new IllegalArgumentException("Bad layer timing");
        if (layer.start < 0 && layer.on != Beat.MOVE && layer.on != Beat.CONTACT)
            throw new IllegalArgumentException("Only move and contact layers may start before their beat");
        if (layer.isParticle() && layer.count > Budget.PER_PUFF)
            throw new IllegalArgumentException("A particle layer may ask for at most " + Budget.PER_PUFF);
        if (layer.isLeft() != (layer.every > 0))
            throw new IllegalArgumentException("A trace, wake or line layer, and only such a layer, needs every");
        if ((layer.anchor == Anchor.LINE || layer.anchor == Anchor.CORD) && layer.sized)
            throw new IllegalArgumentException("A line is as long as its way: it needs sized: false");
        if (layer.nth != 0 && !layer.rides() && !layer.isLeft())
            throw new IllegalArgumentException("Only what flies with a projectile can belong to the nth one");
        if ((layer.around || layer.home) && !layer.face)
            throw new IllegalArgumentException("around and home are for layers with face: true");
        if (layer.flap != 0 && layer.beatTicks < 4)
            throw new IllegalArgumentException("A flap needs its ticks: [30, 10]");
        return layer;
    }

    private static double[] axis(Object value) {
        if (value instanceof Number n) return new double[] {n.doubleValue(), n.doubleValue(), n.doubleValue()};
        return list(value, 3, 1);
    }

    static double[] list(Object value, int size, double fallback) {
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

    static double number(Map<String, Object> raw, String key, double fallback) {
        return raw.get(key) instanceof Number n ? n.doubleValue() : fallback;
    }
}
