package pl.mchosting.server.lowy;

/**
 * Where the blocks stand around a rolled catch, and how they jump. They leave the hunter's side open, so the animal
 * and the dice are never covered.
 */
final class RollRing {
    /** At most this many blocks. */
    static final int BLOCKS = 12;

    /** Blocks there from the start; every new rarity brings one more. */
    private static final int FIRST_BLOCKS = 6;

    /** The part of the circle left open for the view, to each side of the hunter. */
    private static final double OPEN = Math.toRadians(38);

    /** Ticks a block needs to jump out of the ground. */
    static final int RISE_TICKS = 9;

    private RollRing() {}

    static int blocks(int step) {
        return Math.min(BLOCKS, FIRST_BLOCKS + step);
    }

    /**
     * The direction of block {@code index}, in radians from the hunter's side. Filled from the sides to the back,
     * left and right in turns, so a half empty ring looks even too.
     */
    static double angle(int index) {
        double part = index / 2 / (BLOCKS / 2 - 1.0);
        double angle = OPEN + (Math.PI - OPEN) * (.12 + .8 * part);
        return index % 2 == 0 ? angle : -angle;
    }

    /** From 0 (in the ground) to 1 (out), a little over 1 on the way, {@code since} ticks after its start. */
    static double rise(int since) {
        if (since <= 0) return 0;
        if (since >= RISE_TICKS) return 1;
        double t = since / (double) RISE_TICKS;
        return RevealMotion.ease(t) + .35 * Math.sin(Math.PI * t);
    }

    /** The jump after a lucky throw runs around the ring from the hunter's side to the back. */
    static double wave(int since, double angle, double height) {
        int delay = (int) Math.round(Math.abs(angle) / Math.PI * 6);
        return RevealMotion.hop(since - delay, height, 9);
    }

    /** Big hops one after another: a rare catch is worth it. */
    static double cheer(int since, int index) {
        return RevealMotion.hop((since + index * 3) % 12, .75, 10);
    }
}
