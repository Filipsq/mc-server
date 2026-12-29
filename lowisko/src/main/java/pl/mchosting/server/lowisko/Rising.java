package pl.mchosting.server.lowisko;

/**
 * How a boat comes when its owner puts it into the water: up from below, the top of the mast first. The hull leaps a little over its
 * place, dips and lies still. Only numbers; {@link Vessel} shows them.
 */
final class Rising {

    /** Blocks it leaps over its place on the water, and degrees its bow points up on the way. */
    private static final double OVER = 0.35;

    private static final double NOSE = 10;

    /** The part of the time until it is at its highest. */
    private static final double UP = 0.68;

    /** So deep the hull is just about to come out of the water. */
    private static final double SKIN = 0.9;

    private final double deep;
    private final int lasts;
    private int tick;

    private Rising(double deep, int lasts) {
        this.deep = deep;
        this.lasts = lasts;
    }

    /** @param height blocks from the water to the top of the boat: at first nothing of it may look out */
    static Rising of(double height) {
        double deep = height + 0.6;
        return new Rising(deep, (int) Math.round(22 + 2.2 * deep));
    }

    /** For a boat that is there already. */
    static Rising done() {
        return new Rising(0, 0);
    }

    /** Whether it is still on its way. */
    boolean on() {
        return tick < lasts;
    }

    /**
     * One tick farther.
     *
     * @return whether the hull breaks through the top of the water right now
     */
    boolean tick() {
        double before = height();
        tick++;
        return before < -SKIN && height() >= -SKIN;
    }

    /** Blocks over its place on the water; less than 0 below. */
    double height() {
        if (!on()) {
            return 0;
        }
        double part = tick / (double) lasts;
        if (part < UP) {
            return -deep + (deep + OVER) * Site.smooth(part / UP);
        }
        double rest = (part - UP) / (1 - UP);
        return OVER * Math.cos(rest * Math.PI * 1.5) * (1 - rest);
    }

    /** Degrees the bow points up. */
    double nose() {
        if (!on()) {
            return 0;
        }
        double part = tick / (double) lasts;
        return NOSE * Math.cos(part * Math.PI * 1.25) * (1 - part);
    }

    /** Ticks since the first bubble. */
    int age() {
        return tick;
    }

    /** Ticks from the first bubble until it lies still. */
    int lasts() {
        return lasts;
    }
}
