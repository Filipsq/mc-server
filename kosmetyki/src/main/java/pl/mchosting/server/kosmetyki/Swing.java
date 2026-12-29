package pl.mchosting.server.kosmetyki;

/**
 * The swing of an arm, counted like the players' games count it: they are told when it starts, and everything after that
 * goes by the clock, so the server knows where the arm is without asking. Plain logic.
 */
final class Swing {

    /** A swing without haste or fatigue takes this many ticks. */
    static final int TICKS = 6;

    /** Which arm swings, null for none. */
    private Boolean right;

    private boolean strikes;
    private int duration;
    private int ticks;
    private float now;

    /**
     * An arm swings, unless the last swing has only just begun: the games let that one go on.
     *
     * @param right whether it is the right arm
     * @param strikes whether the arm strikes; with some things in the hand only the body turns
     * @param duration of the whole swing in ticks
     * @return whether it does
     */
    boolean start(boolean right, boolean strikes, int duration) {
        if (this.right != null && ticks > 0 && ticks <= this.duration / 2) {
            return false;
        }
        this.right = right;
        this.strikes = strikes;
        this.duration = duration;
        ticks = 0;
        return true;
    }

    /** One tick later. */
    void tick() {
        if (right == null) {
            now = 0;
            return;
        }
        now = duration > 0 ? Math.min((float) ticks / duration, 1) : 0;
        if (ticks++ > duration) {
            right = null;
            now = 0;
        }
    }

    boolean going() {
        return right != null;
    }

    /** Whether it is the right arm that swings. */
    boolean right() {
        return right != null && right;
    }

    boolean strikes() {
        return strikes;
    }

    /** How much of the swing is over after this many ticks more, from 0 (it starts, or there is none) to 1. */
    float over(double ahead) {
        if (right == null || duration <= 0) {
            return 0;
        }
        double then = now + ahead / duration;
        return then > 1 ? 0 : (float) then;
    }
}
