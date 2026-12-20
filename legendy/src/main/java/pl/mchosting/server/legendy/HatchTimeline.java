package pl.mchosting.server.legendy;

/**
 * The hatch animation as numbers: which of the four phases a tick belongs to and how the egg copy stands at that
 * tick. Several eggs opened at once share activation and tension and then burst one after another. Pure, no Bukkit;
 * the animation samples it every {@link #STEP} ticks and lets the client interpolate in between.
 */
final class HatchTimeline {
    enum Phase {
        /** The egg rises gently, light in the region's colour. */
        ACTIVATION,
        /** It rocks left and right, harder and harder; the first cracks show. */
        TENSION,
        /** A flash, the shell flies apart. */
        CRACK,
        /** The companion stands there with its name and rarity. */
        PRESENTATION,
        DONE
    }

    /** Ticks between two samples (one frame of the lobby loop). */
    static final int STEP = 5;
    /** Length of the phases in ticks; one egg takes 5.75 s in all. */
    static final int ACTIVATION = 20, TENSION = 45, CRACK = 10, PRESENTATION = 40;
    /** Ticks between the bursts of two eggs opened together. */
    static final int STAGGER = 5;
    /** How high the egg floats above its start, in blocks. */
    static final double LIFT = .3;
    /** Rocking angle at the start and at the end of the tension, in degrees. */
    static final double ROCK_FROM = 4, ROCK_TO = 24;
    /** Cracks drawn on the shell at the end of the tension. */
    static final int CRACKS = 3;

    /**
     * The egg copy at one tick. {@code roll} in radians (positive: to the left), {@code scale} relative to the egg's
     * size, {@code light} 0..15, {@code cracks} dark slivers on the shell, {@code shell}: the egg is still there,
     * {@code companion}: the hatched companion is shown, {@code grow}: its size from 0 to 1 while it pops up.
     */
    record Pose(
            Phase phase,
            double lift,
            double roll,
            double scale,
            int light,
            int cracks,
            boolean shell,
            boolean companion,
            double grow) {}

    final int count;

    HatchTimeline(int count) {
        this.count = Math.max(1, count);
    }

    /** Tick at which egg {@code index} bursts. */
    int crackAt(int index) {
        return ACTIVATION + TENSION + index * STAGGER;
    }

    /** Tick at which the companion of egg {@code index} appears. */
    int revealAt(int index) {
        return crackAt(index) + CRACK;
    }

    /** First tick after the whole show. */
    int end() {
        return revealAt(count - 1) + PRESENTATION;
    }

    /** Where a player who skips (Shift) lands: right before the first burst; never backwards. */
    int skip(int tick) {
        return Math.max(tick, crackAt(0) - STEP);
    }

    Phase phase(int tick, int index) {
        if (tick >= end()) return Phase.DONE;
        if (tick >= revealAt(index)) return Phase.PRESENTATION;
        if (tick >= crackAt(index)) return Phase.CRACK;
        return tick < ACTIVATION ? Phase.ACTIVATION : Phase.TENSION;
    }

    Pose pose(int tick, int index) {
        Phase phase = phase(tick, index);
        switch (phase) {
            case ACTIVATION -> {
                double p = Math.clamp(tick / (double) ACTIVATION, 0, 1);
                double eased = p * p * (3 - 2 * p);
                return new Pose(
                        phase, LIFT * eased, 0, .6 + .4 * Math.min(1, p * 2), 6 + (int) (5 * p), 0, true, false, 0);
            }
            case TENSION -> {
                // Eggs that wait for their turn keep rocking at full strength.
                double p = Math.clamp((tick - ACTIVATION) / (double) TENSION, 0, 1);
                double amplitude = Math.toRadians(ROCK_FROM + (ROCK_TO - ROCK_FROM) * p);
                boolean left = (tick / STEP + index) % 2 == 0;
                int cracks = p < .3 ? 0 : p < .55 ? 1 : p < .8 ? 2 : CRACKS;
                return new Pose(
                        phase,
                        LIFT + .05 * p,
                        left ? amplitude : -amplitude,
                        1 + .08 * p,
                        11 + (int) (4 * p),
                        cracks,
                        true,
                        false,
                        0);
            }
            case CRACK -> {
                return new Pose(phase, LIFT + .05, 0, 1.08, 15, CRACKS, false, false, 0);
            }
            default -> {
                int since = tick - revealAt(index);
                double grow = phase == Phase.DONE ? 1 : since < STEP ? 1.15 : 1;
                return new Pose(phase, LIFT + .05, 0, 1, 15, 0, false, true, grow);
            }
        }
    }

    /** True when a new crack shows on egg {@code index} at this tick (the crack sound plays then). */
    boolean cracks(int tick, int index) {
        return tick >= STEP
                && pose(tick, index).cracks() > pose(tick - STEP, index).cracks();
    }
}
