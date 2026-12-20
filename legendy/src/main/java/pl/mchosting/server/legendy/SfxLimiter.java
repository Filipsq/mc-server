package pl.mchosting.server.legendy;

/**
 * Keeps one listener's fight from turning into noise. It remembers how much sound that player was sent in the last
 * quarter of a second and, when a new sound arrives, decides: play it, play it quieter, or drop it. What survives
 * is decided by priority: the listener's own attacks, then accents (critical hits, kills, ultimates), then other
 * players' attacks, then companions.
 */
final class SfxLimiter {
    enum Priority {
        /** The listener's own attack: never dropped, only turned down in a very loud moment. */
        OWN(6.0, Double.MAX_VALUE, 0.6),
        ACCENT(4.0, 6.5, 0.6),
        OTHER(2.5, 4.5, 0.5),
        COMPANION(1.2, 2.4, 0.5);

        /** Below this much recent sound the new one plays in full. */
        final double full;
        /** Below this it plays quieter; at or above it is dropped. */
        final double ducked;
        /** Loudness of a ducked sound. */
        final double duck;

        Priority(double full, double ducked, double duck) {
            this.full = full;
            this.ducked = ducked;
            this.duck = duck;
        }
    }

    /** Ticks a sound counts as "still playing": most combat sounds are that short. */
    static final int WINDOW = 5;
    /** Hard cap on sounds sent to one player within the window; only their own attacks may go over it. */
    static final int MOST = 14;

    private final double[] load = new double[WINDOW];
    private final int[] count = new int[WINDOW];
    private final int[] stamp = new int[WINDOW];

    SfxLimiter() {
        java.util.Arrays.fill(stamp, Integer.MIN_VALUE);
    }

    /**
     * Asks to play a sound of loudness {@code volume} at {@code tick}.
     *
     * @return what to multiply the volume by: 1 to play, less than 1 to play quieter, 0 to drop
     */
    double admit(int tick, Priority priority, double volume) {
        double recent = 0;
        int sounds = 0;
        for (int i = 0; i < WINDOW; i++) {
            if (tick - stamp[i] < WINDOW && tick >= stamp[i]) {
                recent += load[i];
                sounds += count[i];
            }
        }
        if (sounds >= MOST && priority != Priority.OWN) return 0;
        double gain = recent < priority.full ? 1 : recent < priority.ducked ? priority.duck : 0;
        if (gain == 0) return 0;
        int slot = Math.floorMod(tick, WINDOW);
        if (stamp[slot] != tick) {
            stamp[slot] = tick;
            load[slot] = 0;
            count[slot] = 0;
        }
        load[slot] += volume * gain;
        count[slot]++;
        return gain;
    }
}
