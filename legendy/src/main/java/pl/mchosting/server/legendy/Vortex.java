package pl.mchosting.server.legendy;

/**
 * The whirl inside a portal: rings of spiral arms, one behind another, each deeper and smaller than the one before, as
 * if they stood along a tunnel far longer than the gate is thick. They flow into the depth without end: a ring that
 * reaches the light at the end starts again at the rim, where the stones of the gate hide it. No Bukkit here; the
 * pictures are drawn by {@code resourcepack/legendy_portal.py}, which has to use the same {@link #SHRINK} and
 * {@link #WIND}.
 */
final class Vortex {
    static final int RINGS = 8;
    /** Every ring is this much smaller than the one before it. */
    static final double SHRINK = .74;
    /** How fast the arms wind: radians of turn per unit of the logarithm of the radius. */
    static final double WIND = 1.5;
    /** Radius of a ring at the rim, in blocks: just hidden behind the stones. */
    static final double RIM = 2.22;
    /** Depth of the first ring and of the far end behind the front of the gate, in blocks. */
    static final double MOUTH = .1, END = 1.3;
    /** Frames in which a ring takes the place of the next one. */
    static final int PACE = 5;
    /** Frames from the rim to the end. */
    static final int LIFE = RINGS * PACE;
    /** Radians the whole whirl turns in one frame. */
    static final double SPIN = .05;

    /**
     * One ring in one frame.
     *
     * @param radius in blocks
     * @param depth blocks behind the front of the gate
     * @param turn radians, anticlockwise
     * @param place 0 at the rim to {@link #RINGS} - 1 at the end
     * @param fresh true in the frame it starts again at the rim: it has to jump there, not glide
     */
    record Ring(double radius, double depth, double turn, int place, boolean fresh) {}

    private Vortex() {}

    static Ring ring(int i, int age) {
        int step = Math.floorMod(age + i * PACE, LIFE);
        double along = (double) step / PACE;
        double size = Math.pow(SHRINK, along);
        return new Ring(
                RIM * size,
                MOUTH + (END - MOUTH) * (1 - size),
                // The arms of a smaller ring go on where those of the bigger one end.
                WIND * Math.log(size) + age * SPIN,
                step / PACE,
                step == 0);
    }

    /** The colour of a ring: bright at the rim, dark in the depth, and lit again by the light at the end. */
    static int shade(int tint, int place) {
        double light = switch (place) {
            case 0 -> 1;
            case 1 -> .86;
            case 2 -> .7;
            case 3 -> .56;
            case 4 -> .46;
            case 5 -> .5;
            case 6 -> .7;
            default -> 1;
        };
        // Deeper means a fuller colour, not just less light.
        double full = Math.min(place, 5) * .09;
        int r = tint >> 16 & 255, g = tint >> 8 & 255, b = tint & 255, most = Math.max(r, Math.max(g, b));
        return channel(r, most, light, full) << 16 | channel(g, most, light, full) << 8 | channel(b, most, light, full);
    }

    private static int channel(int value, int most, double light, double full) {
        return (int) Math.round(Math.clamp((value - (most - value) * full) * light, 0, 255));
    }
}
