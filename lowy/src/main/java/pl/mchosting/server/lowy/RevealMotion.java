package pl.mchosting.server.lowy;

/** One cue for each rarity followed by the final reveal. */
final class RevealMotion {
    private RevealMotion() {}

    /** The first roll that can end in a legendary catch: from here every roll charges up. */
    private static final int FIRST_EPIC = Rarity.LEGENDARNY.ordinal() - 1;

    /**
     * Ticks of the roll number {@code index}: slow at first, quick through the middle rarities,
     * then slower and slower again from the legendary roll on.
     */
    static int interval(int index) {
        return switch (index) {
            case 0 -> 26;
            case 1 -> 22;
            case 2 -> 16;
            case 3 -> 12;
            case 4 -> 10;
            default -> 24 + 2 * Math.min(index - FIRST_EPIC, 10);
        };
    }

    static int beat(int index) {
        int time = 0;
        for (int i = 0; i <= index; i++) time += interval(i);
        return time;
    }

    /** The pause after reaching a legendary or rarer step, so its new aura can be seen. */
    static int scene(int tier) {
        return tier >= Rarity.LEGENDARNY.ordinal() ? 10 : 0;
    }

    /** Ticks at the end of roll {@code index} when the next aura charges up; 0 below legendary. */
    static int charge(int index) {
        return index < FIRST_EPIC ? 0 : 14 + 2 * Math.min(index - FIRST_EPIC, 10);
    }

    /** From 0 (not charging) up to 1 (the moment the new rarity appears) during roll {@code index}. */
    static double charging(int index, int age) {
        int ticks = charge(index);
        int since = age - (cue(index) - ticks);
        return ticks == 0 || since < 0 ? 0 : Math.min(1, (since + 1) / (double) ticks);
    }

    /** A point of the ∞ sign of half-width 1 lying flat: {x, z} for the angle {@code t}. */
    static double[] infinity(double t) {
        double sin = Math.sin(t);
        double scale = 1 / (1 + sin * sin);
        return new double[] {Math.cos(t) * scale, sin * Math.cos(t) * scale};
    }

    /** Point number {@code n} of an evenly covered dome of radius 1: {x, y, z} with y from 0 to 1. */
    static double[] dome(int n) {
        double y = (n * .618034) % 1;
        double ring = Math.sqrt(1 - y * y);
        double angle = n * 2.399963;
        return new double[] {Math.cos(angle) * ring, y, Math.sin(angle) * ring};
    }

    static int cue(int index) {
        int time = beat(index);
        for (int i = 0; i <= index; i++) time += scene(i);
        return time;
    }

    static int start(int index) {
        return index == 0 ? 0 : cue(index - 1) + scene(index);
    }

    static float pitch(int step) {
        return Math.min(2f, .68f + step * .08f);
    }

    static double growth(int step) {
        return 1 + 0.155 * step;
    }

    static float turn(float yaw, float goal, int remaining) {
        double delta = Math.IEEEremainder(goal - yaw, 360);
        return (float) (yaw + delta * (remaining == 0 ? 1 : 2.0 / (remaining + 2)));
    }

    static double release(int ticks) {
        return 1 - ease((ticks - 1) / 8.0);
    }

    static double orbit(int age) {
        return .23 * Math.sin(age * .042) + .055 * Math.sin(age * .076);
    }

    /** Ticks a shock wave runs along the floor after a new rarity. */
    static final int WAVE_TICKS = 12;

    /** Ticks the gems take to fall into the animal after its final rarity is shown. */
    static final int GEM_FALL_TICKS = 10;

    static double waveRadius(int since) {
        return 6 * ease(since / (double) WAVE_TICKS);
    }

    /** How far out the gems circle: 1 until the reveal, then down to 0 as they fall in. */
    static double gemFall(int sinceEnd) {
        return 1 - ease(sinceEnd / (double) GEM_FALL_TICKS);
    }

    static double spiralAngle(int age, int spark) {
        return age * .22 + spark * .45;
    }

    /** From 0 (below the animal) to 1 (above it); each spark climbs and starts again. */
    static double spiralHeight(int age, int spark) {
        return ((age * .03 + spark * .25) % 1 + 1) % 1;
    }

    /** How far the camera swings around a legendary catch, in radians, smoothly both ways. */
    static double swing(int ticks) {
        return .75 * Math.sin(ticks * .025) + .5 * orbit(ticks);
    }

    static double ease(double t) {
        t = Math.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
