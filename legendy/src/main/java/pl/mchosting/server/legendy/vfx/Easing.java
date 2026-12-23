package pl.mchosting.server.legendy.vfx;

/** Animation curves: how a value travels from 0 to 1 over the life of a layer. */
public enum Easing {
    LINEAR,
    /** Fast start, soft landing: slashes and bursts. */
    OUT,
    /** Slow start, fast end: things that fall or get sucked in. */
    IN,
    /** Overshoots a little and settles: pops and impacts. */
    BACK,
    /** Jumps up, stays, and sinks back to where it began: slabs of ground thrown up by a blow. */
    HEAVE,
    /** Draws back a little first, hangs, then comes down faster and faster: the blow of a heavy weapon. */
    SWING,
    /** Slow start and soft landing: a body that shifts its weight. */
    SMOOTH,
    /** Stays where it was and is there at once at the end: a blink. */
    SNAP;

    public double at(double t) {
        t = Math.clamp(t, 0, 1);
        return switch (this) {
            case LINEAR -> t;
            case OUT -> 1 - (1 - t) * (1 - t) * (1 - t);
            case IN -> t * t * t;
            case BACK -> {
                double c = 1.70158, u = t - 1;
                yield 1 + (c + 1) * u * u * u + c * u * u;
            }
            case HEAVE -> {
                if (t < 0.25) yield BACK.at(t / 0.25);
                double s = Math.max(0, (t - 0.6) / 0.4);
                yield 1 - s * s * (3 - 2 * s);
            }
            case SWING -> {
                double c = 1.70158;
                yield t * t * ((c + 1) * t - c);
            }
            case SMOOTH -> t * t * (3 - 2 * t);
            case SNAP -> t < 1 ? 0 : 1;
        };
    }

    /** Keyframes the client needs to follow the curve: a straight line needs one, curves a few. */
    public int segments() {
        return switch (this) {
            case LINEAR, SNAP -> 1;
            case HEAVE -> 8;
            case SWING -> 6;
            default -> 3;
        };
    }
}
