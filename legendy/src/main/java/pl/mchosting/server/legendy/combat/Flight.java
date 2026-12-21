package pl.mchosting.server.legendy.combat;

/** Deformations of the centre line in blocks. Each curve meets the crosshair at the aimed distance. */
public enum Flight {
    STRAIGHT,
    CRESCENT,
    EMBERS,
    PHOENIX,
    ICE,
    RETURN,
    ROCK,
    SUN,
    COMET,
    VEE,
    STAR,
    PRISM,
    HELIX,
    PETAL,
    HARPOON,
    PAGE,
    SCRIPT,
    RICOCHET,
    RAIL,
    ROCKET,
    SALVO,
    BLOOD,
    METEOR,
    SPLIT;

    public boolean returns() {
        return this == RETURN || this == HARPOON;
    }

    public Vec reflect(Vec velocity, Vec normal) {
        return velocity.sub(normal.mul(2 * normal.dot(velocity)));
    }

    public double speed(double t) {
        return switch (this) {
            case RAIL, SUN -> .8 + .6 * t;
            case ROCKET, METEOR -> .55 + 1.05 * t;
            case PHOENIX -> 1.2 - .45 * t;
            case ICE -> 1.25 - .55 * t;
            case EMBERS -> .75 + .5 * t;
            default -> 1;
        };
    }

    /** t = 0 at the muzzle, 1 at the focal plane. Outside that interval flight is straight. */
    public Vec offset(Vec dir, double t, int lane, double distance) {
        if (t <= 0 || t >= 1) return new Vec(0, 0, 0);
        Vec side = dir.flat().unit().turn(90);
        Vec up = new Vec(0, 1, 0);
        double arc = 4 * t * (1 - t) * Math.min(1, distance / 10);
        double sign = lane % 2 == 0 ? 1 : -1;
        double a = t * Math.PI * 2;
        return switch (this) {
            case CRESCENT -> side.mul(1.65 * arc);
            case EMBERS -> side.mul(Math.sin(a) * arc * 1.25);
            case PHOENIX -> up.mul(1.7 * arc);
            case ICE -> side.mul(-.9 * arc);
            case ROCK -> up.mul(2.15 * arc);
            case SUN -> up.mul(.52 * arc);
            case COMET -> up.mul(1.1 * arc);
            case VEE -> side.mul((lane - 1) * 1.65 * arc);
            case STAR -> up.mul(sign * arc * .75);
            case PRISM -> side.mul(-1.1 * arc).add(up.mul(.4 * arc));
            case HELIX -> side.mul(Math.cos(a) * sign * arc).add(up.mul(Math.sin(a) * sign * arc * .83));
            case PETAL -> side.mul(arc * Math.sin(a) * 2).add(up.mul(.6 * arc));
            case PAGE -> side.mul(1.25 * arc);
            case SCRIPT -> side.mul(-1.25 * arc);
            case SALVO -> side.mul(sign * .9 * arc).add(up.mul(.8 * arc));
            case BLOOD -> side.mul(-1.55 * arc);
            case METEOR -> up.mul(2.7 * arc);
            case SPLIT -> side.mul(sign * arc * 2.15);
            default -> new Vec(0, 0, 0);
        };
    }
}
