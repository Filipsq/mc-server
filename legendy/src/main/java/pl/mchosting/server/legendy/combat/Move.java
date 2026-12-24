package pl.mchosting.server.legendy.combat;

import java.util.Locale;
import java.util.Map;

/**
 * One attack or skill. Times are in server ticks (20 per second).
 *
 * <p>An attack runs through five phases: windup (the weapon is drawn back), release (the swing or shot starts),
 * impact (damage lands, possibly several times), recovery (the player cannot attack yet) and aftermath (the effect
 * fades; nothing is blocked).
 */
public record Move(
        String name,
        Shape shape,
        StrikePath path,
        Flight flight,
        double range,
        double radius,
        double angle,
        double width,
        double mult,
        int hits,
        int every,
        int windup,
        int recovery,
        int cooldown,
        int cost,
        double knock,
        double pull,
        Status status,
        int statusTicks,
        double lunge,
        double heal,
        int shield,
        double speed,
        int pierce,
        boolean homing,
        int count,
        double spread,
        double explode,
        int hitstop,
        boolean shake,
        String vfx,
        String sfx,
        Move then) {

    /** Where an attack reaches. */
    public enum Shape {
        /** A swing: everything in a cone in front of the player. */
        ARC,
        /** A thrust or ray: everything along a straight line. */
        LINE,
        /** Flying projectiles. */
        SHOT,
        /** The player rushes forward and cuts everything on the way. */
        DASH,
        /** The player appears behind the aimed enemy and strikes around. */
        BLINK,
        /** A circle around the player. */
        NOVA,
        /** A circle around the aimed spot. */
        BLAST,
        /** Lightning that jumps from the aimed enemy to its neighbours. */
        CHAIN,
        /** No hit: shields or heals. */
        GUARD
    }

    /** Ticks between release and the first hit of a melee swing. */
    public static final int REACH = 1;

    /** Tick (counted from the start of the move) of hit number {@code index}; projectiles ignore it. */
    public int impactAt(int index) {
        return windup + REACH + index * every;
    }

    /** Tick at which the player may act again. */
    public int end() {
        return impactAt(Math.max(0, hits - 1)) + recovery;
    }

    /** True when the hits come so fast that a number for each of them would hide the attack: they are added up. */
    public boolean flurry() {
        return hits >= 5 && every <= 5;
    }

    /** How often one hit strikes the same enemy: with every projectile, and once more with one that comes back. */
    int blows() {
        return shape == Shape.SHOT ? count * (flight.returns() ? 2 : 1) : 1;
    }

    /** Total damage multiplier against one enemy that is hit by everything, follow-up attacks included. */
    public double total() {
        return mult * hits * blows() + (then == null ? 0 : then.total());
    }

    /** Ticks the whole attack takes, follow-up attacks included. */
    public int duration() {
        return end() + (then == null ? 0 : then.duration());
    }

    /**
     * Reads a move from its configuration map. Short keys keep the weapon file readable; missing values take
     * defaults that fit the shape.
     */
    @SuppressWarnings("unchecked")
    public static Move parse(Map<String, Object> raw) {
        Shape shape = Shape.valueOf(text(raw, "shape", "arc").toUpperCase(Locale.ROOT));
        String status = text(raw, "status", null);
        Move move = new Move(
                text(raw, "name", "?"),
                shape,
                StrikePath.valueOf(text(raw, "path", "classic").toUpperCase(Locale.ROOT)),
                Flight.valueOf(text(raw, "flight", "straight").toUpperCase(Locale.ROOT)),
                number(raw, "range", shape == Shape.SHOT ? 18 : shape == Shape.NOVA ? 0 : 4),
                number(raw, "radius", shape == Shape.SHOT ? 0.6 : 3),
                number(raw, "angle", 100),
                number(raw, "width", 1.4),
                number(raw, "mult", 1),
                (int) number(raw, "hits", 1),
                (int) number(raw, "every", 3),
                (int) number(raw, "windup", 3),
                (int) number(raw, "recovery", 5),
                (int) number(raw, "cooldown", 0),
                (int) number(raw, "cost", 0),
                number(raw, "knock", 0),
                number(raw, "pull", 0),
                status == null ? null : Status.valueOf(status.toUpperCase(Locale.ROOT)),
                (int) number(raw, "statusTicks", 60),
                number(raw, "lunge", 0),
                number(raw, "heal", 0),
                (int) number(raw, "shield", 0),
                number(raw, "speed", 1.6),
                (int) number(raw, "pierce", 0),
                Boolean.TRUE.equals(raw.get("homing")),
                (int) number(raw, "count", 1),
                number(raw, "spread", 12),
                number(raw, "explode", 0),
                (int) number(raw, "hitstop", 0),
                Boolean.TRUE.equals(raw.get("shake")),
                text(raw, "vfx", "slash_a"),
                text(raw, "sfx", null),
                raw.get("then") instanceof Map<?, ?> next ? parse((Map<String, Object>) next) : null);
        if (shape != Shape.SHOT && move.flight != Flight.STRAIGHT
                || shape == Shape.SHOT && move.path != StrikePath.CLASSIC)
            throw new IllegalArgumentException("Invalid path in move " + move.name);
        if (shape == Shape.SHOT && (move.speed <= 0 || move.range < 1))
            throw new IllegalArgumentException("Invalid projectile in move " + move.name);
        if (move.hits < 1 || move.every < 1 || move.windup < 0 || move.recovery < 0 || move.count < 1)
            throw new IllegalArgumentException("Bad timing in move " + move.name);
        if (move.mult < 0 || move.range < 0 || move.radius < 0)
            throw new IllegalArgumentException("Negative value in move " + move.name);
        return move;
    }

    static String text(Map<String, Object> raw, String key, String fallback) {
        Object value = raw.get(key);
        return value == null ? fallback : value.toString();
    }

    static double number(Map<String, Object> raw, String key, double fallback) {
        Object value = raw.get(key);
        if (value == null) return fallback;
        if (value instanceof Number n) return n.doubleValue();
        throw new IllegalArgumentException(key + " must be a number, got " + value);
    }
}
