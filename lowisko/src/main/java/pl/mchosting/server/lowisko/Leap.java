package pl.mchosting.server.lowisko;

/**
 * The leap of a small fast boat, see {@link Trait#SKOK}: up, far ahead and down in one arc, and after a rest once more.
 * Leaping all the time is about as fast as the fastest boat of all, but not faster.
 */
final class Leap {

    /** Ticks in the air. */
    static final int AIR = 30;

    /** Ticks from the beginning of one leap to the next. */
    static final int REST = 100;

    /** Blocks at the top of the arc. */
    static final double HIGH = 3.5;

    /** How many times faster than its engine the boat goes in the air, and what is left of it after the splash. */
    static final double FAST = 1.6;

    private static final double SPLASH = 0.7;

    /** The first ticks, in which it gets that fast, and how much of the way there every one of them takes it. */
    private static final int KICK = 5;

    private static final double KICKS = 0.45;

    /** Degrees the bow points up on the way up, and down on the way down. */
    private static final double NOSE = 18;

    /** Ticks since the last one began. */
    private int age = REST;

    /**
     * For every tick.
     *
     * @param pressed the space bar went down
     * @return true when a leap begins now
     */
    boolean tick(boolean pressed) {
        age = Math.min(REST, age + 1);
        if (!pressed || age < REST) {
            return false;
        }
        age = 0;
        return true;
    }

    boolean flies() {
        return age < AIR;
    }

    /** At the beginning it is thrown ahead until it is as fast as it may be here. */
    void kick(Hull hull, double fastest) {
        if (age < KICK) {
            hull.push(Math.max(0, fastest - hull.ahead()) * KICKS);
        }
    }

    /** In the air nothing slows it down, whatever the captain presses. */
    Hull.Helm helm(Hull.Helm wish) {
        return flies() ? wish.on() : wish;
    }

    /** The water takes the speed away again. */
    void splash(Hull hull) {
        hull.push(hull.ahead() * (SPLASH - 1));
    }

    /** Whether it touched the water in this tick. */
    boolean lands() {
        return age == AIR;
    }

    /** Blocks over the water. */
    double height() {
        double way = (double) age / AIR;
        return flies() ? HIGH * 4 * way * (1 - way) : 0;
    }

    /** Degrees the bow points up. */
    double nose() {
        return flies() ? NOSE * Math.sin(2 * Math.PI * age / AIR) : 0;
    }

    /** Seconds until the next one. */
    int rest() {
        return Math.ceilDiv(REST - age, 20);
    }
}
