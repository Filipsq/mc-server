package pl.mchosting.server.legendy.vfx;

/** Animation curves: how a value travels from 0 to 1 over the life of a layer. */
public enum Easing {
    LINEAR,
    /** Fast start, soft landing: slashes and bursts. */
    OUT,
    /** Slow start, fast end: things that fall or get sucked in. */
    IN,
    /** Overshoots a little and settles: pops and impacts. */
    BACK;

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
        };
    }

    /** Keyframes the client needs to follow the curve: a straight line needs one, curves a few. */
    public int segments() {
        return this == LINEAR ? 1 : 3;
    }
}
