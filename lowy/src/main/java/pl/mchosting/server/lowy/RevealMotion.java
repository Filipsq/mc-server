package pl.mchosting.server.lowy;

/**
 * The timing of a roll. One cue for each rarity followed by the final reveal: common catches are over
 * quickly, and the rarer the catch, the longer its result stays on the screen.
 */
final class RevealMotion {
    private RevealMotion() {}

    /** Ticks of each throw of the dice, the first one first. */
    private static final int[] THROWS = {12, 16, 15, 15, 16, 20, 28, 30, 32, 34, 36, 38, 40, 42, 44, 46, 48};

    /** Ticks the result stays, for each rarity. */
    private static final int[] HOLDS = {14, 22, 26, 30, 34, 40, 56, 64, 70, 76, 84, 92, 100, 108, 116, 124, 132};

    /** The first roll that can end in a legendary catch: from here every roll charges up. */
    private static final int FIRST_EPIC = Rarity.LEGENDARNY.ordinal() - 1;

    /** Catches of the same rarity on the same animal that still play the whole animation. */
    static final int FULL_CATCHES = 10;

    /** The shortest a repeated animation gets, as a part of the whole one. */
    static final double MIN_PACE = .5;

    /**
     * The dice leave the hand this many ticks before the blow of the weapon's attack: when it strikes, nothing is in
     * the way yet, and they roll in while its waves run out.
     */
    private static final int BEFORE_BLOW = 2;

    /** Dice thrown faster than this many ticks could not be read. */
    private static final int SHORTEST_THROW = 9;

    private static final int SHORTEST_HOLD = 12;

    /**
     * How fast the roll runs after {@code seen} earlier catches of this rarity on this animal:
     * 1 for the first {@link #FULL_CATCHES}, then a bit faster with each catch, down to
     * {@link #MIN_PACE}. Used as a factor of every time span of the roll.
     */
    static double pace(int seen) {
        return seen < FULL_CATCHES ? 1 : Math.max(MIN_PACE, 1 - .1 * (seen - FULL_CATCHES + 1));
    }

    /** Ticks an attack that strikes hardest at {@code blow} goes on alone before the roll starts. */
    static int lead(int blow) {
        return Math.max(0, blow - BEFORE_BLOW);
    }

    private static int scaled(int ticks, double pace, int least) {
        return Math.max(Math.min(least, ticks), (int) Math.round(ticks * pace));
    }

    /** Ticks of the throw number {@code index}: the rarer the catch can get, the longer it takes. */
    static int interval(int index) {
        return interval(index, 1);
    }

    static int interval(int index, double pace) {
        return scaled(THROWS[Math.min(index, THROWS.length - 1)], pace, SHORTEST_THROW);
    }

    /** Ticks the result of a catch of this rarity stays on the screen. */
    static int hold(Rarity rarity, double pace) {
        return scaled(HOLDS[rarity.ordinal()], pace, SHORTEST_HOLD);
    }

    /** Ticks at the end of throw {@code index} when the next aura charges up; 0 below legendary. */
    static int charge(int index) {
        return charge(index, 1);
    }

    static int charge(int index, double pace) {
        return index < FIRST_EPIC ? 0 : interval(index, pace) / 2;
    }

    /**
     * From 0 (not charging) up to 1 (the moment the dice are read) during throw {@code index}. The
     * same for a lucky and an unlucky throw, so it never gives the result away.
     */
    static double charging(int index, int age) {
        return charging(index, age, 1);
    }

    static double charging(int index, int age, double pace) {
        int ticks = charge(index, pace);
        int since = age - (cue(index, pace) - ticks);
        return ticks == 0 || since < 0 ? 0 : Math.min(1, (since + 1) / (double) ticks);
    }

    /** The tick when the dice of throw {@code index} are read. */
    static int cue(int index) {
        return cue(index, 1);
    }

    static int cue(int index, double pace) {
        int time = 0;
        for (int i = 0; i <= index; i++) time += interval(i, pace);
        return time;
    }

    /** The tick when the dice of throw {@code index} leave the hand. */
    static int start(int index) {
        return start(index, 1);
    }

    static int start(int index, double pace) {
        return index == 0 ? 0 : cue(index - 1, pace);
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

    static float pitch(int step) {
        return Math.min(2f, .68f + step * .08f);
    }

    static double growth(int step) {
        return 1 + 0.155 * step;
    }

    /** How high the animal jumps {@code since} ticks after a lucky throw; the final jump is higher. */
    static double hop(int since, double height, int ticks) {
        return since <= 0 || since >= ticks ? 0 : height * Math.sin(Math.PI * since / ticks);
    }

    /** A knock that dies out quickly: 1 at the hit, almost 0 after ten ticks. */
    static double kick(int since) {
        return since < 0 ? 0 : Math.exp(-since / 3.2);
    }

    /** The odds shown {@code since} ticks into the count up to {@code odds}, {@code ticks} long. */
    static long countUp(long odds, int since, int ticks) {
        return since >= ticks ? odds : Math.max(1, (long) (odds * ease(since / (double) ticks)));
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
