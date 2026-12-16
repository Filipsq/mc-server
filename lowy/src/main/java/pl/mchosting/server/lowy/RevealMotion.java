package pl.mchosting.server.lowy;

/** One cue for each rarity followed by the final reveal. */
final class RevealMotion {
    private RevealMotion() {}

    static int beat(int index) {
        int count = Math.min(index + 1, 17);
        return count * (37 - count) / 2 + Math.max(0, index - 16) * 2;
    }

    static float pitch(int step) {
        return Math.min(2f, .68f + step * .08f);
    }

    static double growth(int step) {
        return 1 + 0.155 * step;
    }

    static double ease(double t) {
        t = Math.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
