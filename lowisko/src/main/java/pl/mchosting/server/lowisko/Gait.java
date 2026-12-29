package pl.mchosting.server.lowisko;

/**
 * How a common or uncommon fish swims on the bar of {@link Reel}. Every kind has its habit and keeps it, so that a player gets to
 * know it, and the fish of farther islands are quicker. That keeps up with the field, which rods and skills make wider all the time.
 */
enum Gait {
    /** Rests long and swims off calmly. */
    SPOKOJNA(1, 1, 1, 1),
    /** Dashes often, but never far. */
    WIERCIPIETA(1, 0.6, 0.8, 0.75),
    /** Dashes seldom, far and fast. */
    SPRINTERKA(1.25, 1.15, 1.3, 1.1);

    /** How many times quicker the fish of an island are than those of the port, in the order of {@link Island}. */
    private static final double[] TEMPO = {1, 1.15, 1.3, 1.45, 1.6};

    /** No fish on the bar is ever quicker, and none dashes farther. */
    static final double FASTEST = 0.015;

    static final double FARTHEST = 0.64;

    /** Shorter rests than this would not leave time to see the warning. */
    private static final int REST = 10;

    private final double speed;
    private final double rest;
    private final double near;
    private final double far;

    Gait(double speed, double rest, double near, double far) {
        this.speed = speed;
        this.rest = rest;
        this.near = near;
        this.far = far;
    }

    static Gait of(Species species) {
        return values()[species.ordinal() % values().length];
    }

    /** The fight of a fish with this habit in the waters of an island. */
    Rarity.Fight fight(Rarity.Fight calm, Island island) {
        double tempo = TEMPO[island.ordinal()];
        int least = Math.max(REST, (int) Math.round(calm.restMin() * rest / tempo));
        int most = Math.max(least + 6, (int) Math.round(calm.restMax() * rest / tempo));
        return new Rarity.Fight(
                Math.min(FASTEST, calm.speed() * speed * tempo),
                least,
                most,
                calm.dashMin() * near,
                Math.min(FARTHEST, calm.dashMax() * far),
                calm.gain());
    }
}
