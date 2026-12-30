package pl.mchosting.server.lowisko;

/**
 * A button that is held for a while. The game of a player does not say that: it only clicks again and again, a few times in a second,
 * for as long as the button is down. Pure; all times are ticks.
 */
final class Hold {

    /** Without a click for so long the button is up; a bad line between the player and the server is no reason. */
    static final int GAP = 10;

    private final int needs;
    private final int from;
    private int last;

    Hold(int needs, int now) {
        this.needs = needs;
        this.from = now;
        this.last = now;
    }

    void click(int now) {
        last = now;
    }

    boolean released(int now) {
        return now - last > GAP;
    }

    /** Whether there was only one click and no button held after it. */
    boolean brief() {
        return last == from;
    }

    /** How much of the time has passed, from 0 to 1. */
    double done(int now) {
        return Math.clamp((double) (now - from) / needs, 0, 1);
    }

    /** Seconds that are still to wait, rounded up. */
    int seconds(int now) {
        return Math.max(0, Math.ceilDiv(from + needs - now, 20));
    }
}
