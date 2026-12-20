package pl.mchosting.server.legendy;

/**
 * The rhythm of one boss attack, in frames (a frame is five ticks): a warning, the hit and a recovery.
 *
 * <ol>
 *   <li>Warning: marks glow on the floor, the boss winds up and a sound announces it; long enough to walk out of the
 *       marked area.
 *   <li>Hit: in the frame {@link #impact} the damage is checked and the effects and sounds go off together.
 *   <li>Recovery: the boss sags and breathes out for a moment, the window to strike back; then it rests (walks after
 *       the party) until the next warning.
 * </ol>
 *
 * The numbers are the ones the fight always had; this record only names them and keeps them together.
 *
 * @param warn frames from the warning to the hit
 * @param recover frames after the hit the boss stays open
 * @param rest frames after the recovery before the next warning
 */
record Tempo(int warn, int recover, int rest) {
    /** The shortest warning any attack gets: 1.25 s, enough to take two steps out of a marked area. */
    static final int LEAST_WARNING = 5;

    static Tempo of(int move, boolean rage, boolean shadow) {
        int warn = move == Hazard.SIGNATURE ? 10 : shadow ? (rage ? 5 : 6) : rage ? 6 : 8;
        int after = shadow ? (rage ? 5 : 8) : rage ? 9 : 15;
        int recover = Math.min(after - 1, rage || shadow ? 3 : 4);
        return new Tempo(warn, recover, after - recover);
    }

    /** The frame the attack that was announced in frame {@code start} hits. */
    int impact(int start) {
        return start + warn;
    }

    /** The frame of the next warning after a hit in frame {@code impact}. */
    int next(int impact) {
        return impact + recover + rest;
    }

    /** How far the boss is wound up in frame {@code now} of an attack announced in {@code start}: 0 to 1. */
    float windup(int start, int now) {
        return Math.clamp((now - start) / (float) warn, 0, 1);
    }

    /** How tired the boss still is in frame {@code now} after a hit in frame {@code impact}: 1 just after, then 0. */
    float fatigue(int impact, int now) {
        int k = now - impact;
        if (k <= 0 || k > recover) return 0;
        return 1 - (k - 1f) / recover;
    }
}
