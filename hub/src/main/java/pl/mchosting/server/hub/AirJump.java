package pl.mchosting.server.hub;

/**
 * One player's jump key: two quick presses, the second one in the air, are a leap. One leap per flight, so nobody can
 * stay in the air by pressing on.
 */
final class AirJump {

    /** Longest gap between the two presses. A plain jump takes 12 ticks, so tapping at the landing is not a leap. */
    static final int WINDOW_TICKS = 10;

    /** Tick of the last press that could begin a leap, or -1. */
    private int pressedAt = -1;

    private boolean used;

    /** The jump key went down; true if this press is a leap. */
    boolean press(int tick, boolean onGround) {
        if (onGround) {
            used = false;
        } else if (!used && pressedAt >= 0 && tick - pressedAt <= WINDOW_TICKS) {
            used = true;
            pressedAt = -1;
            return true;
        }
        pressedAt = tick;
        return false;
    }

    /** The player stands on something again. */
    void landed() {
        used = false;
    }
}
