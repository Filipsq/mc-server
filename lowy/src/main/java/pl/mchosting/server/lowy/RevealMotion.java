package pl.mchosting.server.lowy;

/** One cue for each rarity followed by the final reveal. */
final class RevealMotion {
    private RevealMotion() {}

    private static final Rarity[] TIERS = Rarity.values();

    static int beat(int index) {
        int count = Math.min(index + 1, 17);
        return count * (49 - count) / 2 + Math.max(0, index - 16) * 8;
    }

    // Film inserts play between throws. Dice themselves still accelerate.
    static int scene(int tier) {
        return switch (TIERS[tier]) {
            case LEGENDARNY -> 12;
            case RELIKTOWY -> 30;
            case MITYCZNY -> 18;
            case BOSKI -> 24;
            case KOSMICZNY -> 20;
            case WIECZNY -> 18;
            default -> 0;
        };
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
