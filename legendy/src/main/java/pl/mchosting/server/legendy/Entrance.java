package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.Wilds.Cave;
import pl.mchosting.server.legendy.Wilds.Shape;

/**
 * How one enemy comes into a room (Fiq 2026-12-22: "customowe wyjścia dla mobów spod ziemi, spod piasku, z jaskiń"):
 * it digs itself out of the ground, runs out of a cave or leaps down from the cliffs. Tells where it stands in every
 * frame until it is in; what the body does meanwhile is up to {@link Puppet}, the flying dirt to {@link Breach}.
 * Places are offsets from the middle of the room, x east and z south. No Bukkit here.
 */
final class Entrance {
    enum Way {
        BURROW,
        CAVE,
        LEAP
    }

    /** Frames of climbing out of the ground, and of a leap from the cliffs. */
    static final int CLIMB = 5, FLIGHT = 4;
    /** Frames the ground trembles before anything shows. */
    static final int TREMBLE = 3;
    /** Blocks per frame of a run out of a cave, and where on the open ground it ends. */
    private static final double RUN = 1.5, OUT = 3;

    private static final double DROP = 8;

    /** The ways of every region, by groups of three enemies: B from the ground, C out of a cave, L off the cliffs. */
    private static final String[] HABITS = {
        "BCLCB", // goblins jump out of the trees, the rest dig and run
        "BBCB", // the desert hides nearly everything under the sand
        "BCLC", "BCBC", "BBCB", "BCBL", "LCBL", // the grove attacks from above
        "CBCB", // moles and crystal spiders
        "LLCL", // the storm dives from the sky
        "BLBC"
    };

    final Way way;
    /** Frame the enemy starts to move, and the frame it is in. */
    final int start, end;

    private final double fromX, fromZ, toX, toZ;
    private final double drop;

    private Entrance(Way way, int start, int frames, double fromX, double fromZ, double toX, double toZ, double drop) {
        this.way = way;
        this.start = start;
        this.end = start + frames;
        this.fromX = fromX;
        this.fromZ = fromZ;
        this.toX = toX;
        this.toZ = toZ;
        this.drop = drop;
    }

    /** The way the i-th enemy of a wave comes in; three neighbours always come together. */
    static Way way(int region, int wave, int i) {
        String habits = HABITS[region];
        return switch (habits.charAt((i / 3 + wave) % habits.length())) {
            case 'C' -> Way.CAVE;
            case 'L' -> Way.LEAP;
            default -> Way.BURROW;
        };
    }

    static Entrance burrow(double x, double z, int start) {
        return new Entrance(Way.BURROW, start, CLIMB, x, z, x, z, 0);
    }

    /** Runs out of a cave: {@code order} is the enemy's place in the line. */
    static Entrance cave(Cave cave, int order, int start) {
        double in = Math.min(cave.length() + 1, 6 + 1.6 * order), side = (order % 3 - 1) * 1.1;
        double spread = (order % 3 - 1) * 2.2;
        return new Entrance(
                Way.CAVE,
                start,
                (int) Math.ceil((in + OUT) / RUN),
                cave.axisX(in) + side * cave.dz(),
                cave.axisZ(in) + side * cave.dx(),
                cave.axisX(-OUT) + spread * cave.dz(),
                cave.axisZ(-OUT) + spread * cave.dx(),
                0);
    }

    /** Leaps off the cliffs at this angle (0 east, a quarter turn north) and lands just inside the ring. */
    static Entrance leap(Shape shape, double angle, int region, int start) {
        double dx = Math.cos(angle), dz = -Math.sin(angle), r = 6;
        while (shape.edge(dx * r, dz * r) < -2.5) r += .25;
        // Those of the storm come from much higher up.
        return new Entrance(
                Way.LEAP, start, FLIGHT, dx * (r + 6), dz * (r + 6), dx * r, dz * r, region == 8 ? 2 * DROP : DROP);
    }

    boolean done(int now) {
        return now >= end;
    }

    /** Whether nothing of the enemy shows yet, so it cannot be aimed at. */
    boolean hidden(int now) {
        return way == Way.BURROW ? now < start + 1 : now < start;
    }

    /** Whether the ground should tremble over it. */
    boolean trembles(int now) {
        return way == Way.BURROW && now < start + 1;
    }

    private double part(int now) {
        return Math.clamp((double) (now - start) / (end - start), 0, 1);
    }

    double x(int now) {
        return fromX + (toX - fromX) * part(now);
    }

    double z(int now) {
        return fromZ + (toZ - fromZ) * part(now);
    }

    /** Height above the ground: a leap rises a little and then falls faster and faster. */
    double y(int now) {
        double t = part(now);
        return drop * (1 - t * t) + 1.6 * Math.sin(Math.PI * t) * (drop > 0 ? 1 : 0);
    }
}
