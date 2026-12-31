package pl.mchosting.server.lowisko;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How a boat goes down, see {@link Peril}: something big leaps past its bow, the wave lifts it and lays it on its side, and it sinks
 * with the stern first until the eyes of everybody aboard are under the water. Only numbers; {@link Vessel} shows the boat, and
 * {@link Drowning} everything around it.
 */
final class Sinking {

    /** Ticks from the leap until the wave comes. */
    static final int CRASH = 24;

    /** Ticks until it gets dark. */
    static final int DARK = 60;

    /** Ticks until nobody sees anything any more, and everybody can be brought away. */
    static final int GONE = 72;

    /** Eyes over the seat, and how far they are below the water in the end, in blocks. */
    static final double EYES = 1.1;

    private static final double BELOW = 1.3;

    /** Blocks the wave lifts it. */
    private static final double WAVE = 0.7;

    /** Degrees that a boat of no length would lie on its side and lift its bow; a long one less. */
    private static final double SIDE = 62;

    private static final double NOSE = 38;

    /** How deep it goes, in blocks, and how it lies there, in degrees. */
    private final double deep;

    private final double side;
    private final double nose;
    private int tick;

    private Sinking(double deep, double side, double nose, int tick) {
        this.deep = deep;
        this.side = side;
        this.nose = nose;
        this.tick = tick;
    }

    /** For a boat that floats. */
    static Sinking none() {
        return new Sinking(0, 0, 0, -1);
    }

    /** @param right whether it falls to its right side */
    static Sinking of(BoatLook look, boolean right) {
        double calm = 1 / (1 + look.length() * 0.09);
        double side = (right ? 1 : -1) * SIDE * calm;
        double nose = NOSE * calm;
        Quaternionf lies = turned(new Quaternionf(), nose, side);
        double highest = look.seats().stream()
                .mapToDouble(seat -> lies.transform(new Vector3f(seat)).y)
                .max()
                .orElseThrow();
        return new Sinking(highest + EYES + BELOW, side, nose, 0);
    }

    /** The turn of a boat that lies like this, as {@link Vessel} draws it. */
    static Quaternionf turned(Quaternionf heading, double nose, double side) {
        return heading.rotateX((float) -Math.toRadians(nose)).rotateZ((float) Math.toRadians(side));
    }

    /** Whether it is going down. */
    boolean on() {
        return tick >= 0;
    }

    /** One tick farther. */
    void tick() {
        tick++;
    }

    /** Ticks since the beginning. */
    int age() {
        return tick;
    }

    /** Blocks over its place on the water; less than 0 below. */
    double height() {
        if (tick < CRASH) {
            return 0;
        }
        double part = part();
        return WAVE * Math.sin(Math.PI * Math.min(1, part * 3.2))
                - deep * Site.smooth(Math.clamp(part * 1.12 - 0.12, 0, 1));
    }

    /** Degrees it lies on its side, to the right more than 0. */
    double side() {
        return tick < CRASH ? 0 : side * Site.smooth(Math.min(1, part() * 1.7));
    }

    /** Degrees the bow points up. */
    double nose() {
        return tick < CRASH ? 0 : nose * Site.smooth(Math.min(1, part() * 1.3));
    }

    /** The way from the wave to the end, from 0 to 1. */
    private double part() {
        return Math.min(1, (tick - CRASH) / (double) (GONE - CRASH));
    }
}
