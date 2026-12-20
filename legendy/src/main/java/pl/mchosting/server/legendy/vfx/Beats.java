package pl.mchosting.server.legendy.vfx;

import pl.mchosting.server.legendy.combat.Move;

/**
 * The tick plan of one attack, counted from the tick the move starts: wind-up until {@code move}, the swing until
 * {@code contact}, hits until {@code lastHit}, then leftover energy from {@code fade} to {@code end}.
 *
 * <p>Everything is derived from the move's own numbers, so an effect can never drift away from the tick the damage
 * is applied. For projectiles {@code contact} is the tick the projectile leaves; it hits when it arrives.
 */
public record Beats(int move, int contact, int lastHit, int fade, int end, boolean flies) {
    /** Wind-up length the prepare layers of the effect book are drawn for. */
    public static final int NOMINAL_PREPARE = 6;
    /** Fade length the fade layers of the effect book are drawn for. */
    public static final int NOMINAL_FADE = 8;
    /** A wind-up shorter than this cannot be seen, so its prepare layers are skipped. */
    public static final int MIN_PREPARE = 2;
    /** Ticks the hit itself stays on screen before the leftover energy starts to fade. */
    public static final int IMPACT = 2;

    private static final int SHORTEST_FADE = 4, LONGEST_FADE = 12;

    /** The names of the five beats, in order. */
    public enum Phase {
        PREPARE,
        MOVE,
        CONTACT,
        IMPACT,
        FADE,
        DONE
    }

    public static Beats of(Move move) {
        int contact = move.impactAt(0);
        int last = move.impactAt(move.hits() - 1);
        int fade = last + IMPACT;
        return new Beats(move.windup(), contact, last, fade, fade + fadeLength(move), move.shape() == Move.Shape.SHOT);
    }

    /**
     * The plan of a hit effect that starts on the tick the damage is applied: no wind-up, contact at once, and a
     * fade as long as the weapon's recovery.
     */
    public static Beats onHit(Move move) {
        return new Beats(0, 0, 0, IMPACT, IMPACT + fadeLength(move), false);
    }

    /** Light weapons recover fast and leave a short trace; heavy ones glow for longer. */
    private static int fadeLength(Move move) {
        return Math.clamp(move.recovery(), SHORTEST_FADE, LONGEST_FADE);
    }

    public int fadeLength() {
        return end - fade;
    }

    /** Which beat a tick of the attack belongs to. */
    public Phase at(int tick) {
        if (tick < move) return Phase.PREPARE;
        if (tick < contact) return Phase.MOVE;
        if (tick == contact) return Phase.CONTACT;
        if (tick < fade) return Phase.IMPACT;
        return tick < end ? Phase.FADE : Phase.DONE;
    }

    /** First tick of a beat. */
    public int start(Beat beat) {
        return switch (beat) {
            case PREPARE -> 0;
            case MOVE -> move;
            case CONTACT -> contact;
            case FADE -> fade;
        };
    }
}
