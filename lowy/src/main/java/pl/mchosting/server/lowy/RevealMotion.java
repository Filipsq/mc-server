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

    static double ease(double t) {
        t = Math.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
