package pl.mchosting.server.lowisko;

/** The leap of a small fast boat, see {@link Trait#SKOK}: up and down in one arc, and after a rest once more. */
final class Leap {

    /** Ticks in the air. */
    static final int AIR = 18;

    /** Ticks from one leap to the next. */
    static final int REST = 60;

    /** Blocks at the top of the arc. */
    static final double HIGH = 1.5;

    /** The push ahead, as a part of the speed of the boat. */
    static final double PUSH = 0.5;

    /** Degrees the bow points up when it leaves the water, and down when it comes back. */
    private static final double NOSE = 16;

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
        return flies() ? NOSE * Math.cos(Math.PI * age / AIR) : 0;
    }

    /** Seconds until the next one. */
    int rest() {
        return Math.ceilDiv(REST - age, 20);
    }
}
