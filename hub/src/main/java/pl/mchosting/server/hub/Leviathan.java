package pl.mchosting.server.hub;

import java.util.function.ToDoubleFunction;

/**
 * The sea monster of the fishing game, coiled around its boathouse: the head lies on the roof with an
 * open mouth, the neck comes up from behind, one coil and the tail rise out of the lagoon. It has the
 * colours of the Leviathan players meet in the game. All places are in the axes of the entrance:
 * x of a {@link Vec} is u, z is d.
 */
final class Leviathan {

    /** Where the lower jaw begins, above the ridge of the boathouse. */
    static final int CHIN = 14;

    private static final String GOLD = "gold_block";
    private static final String OLD_GOLD = "raw_gold_block";
    private static final String DEEP = "dark_prismarine";
    private static final String GLOWING = "sea_lantern";
    private static final String FIN = "stripped_warped_hyphae[axis=y]";
    private static final String TOOTH = "smooth_quartz";
    private static final String EYE = "diamond_block";
    private static final String BLACK = "black_concrete";

    private final Frame l;

    private Leviathan(Frame l) {
        this.l = l;
    }

    static void build(Frame l) {
        Leviathan monster = new Leviathan(l);
        monster.neck();
        monster.coil();
        monster.tail();
        monster.head();
    }

    // ---- body -------------------------------------------------------------

    /** A bent piece of the body. The belly looks to {@code inside}, the golden spines stand on the other side. */
    private record Bend(Vec a, Vec b, Vec c, Vec d, double thick, double thin, Vec inside) {

        private static final int STEPS = 80;

        Vec at(double t) {
            return Vec.onCurve(a, b, c, d, t);
        }

        double radius(double t) {
            return thick + (thin - thick) * t;
        }

        Vec along(double t) {
            Vec p = at(Math.max(0, t - .01));
            Vec q = at(Math.min(1, t + .01));
            return unit(minus(q, p));
        }

        /** The way the spines point at {@code t}. */
        Vec up(double t) {
            Vec out = minus(at(t), inside);
            Vec along = along(t);
            double share = dot(out, along);
            return unit(new Vec(out.x() - along.x() * share, out.h() - along.h() * share, out.z() - along.z() * share));
        }

        double length() {
            double sum = 0;
            for (int i = 1; i <= STEPS; i++) {
                Vec step = minus(at(i / (double) STEPS), at((i - 1) / (double) STEPS));
                sum += Math.sqrt(dot(step, step));
            }
            return sum;
        }

        /** The place on the curve nearest to a point. */
        double nearest(Vec point) {
            double best = 0;
            double distance = Double.MAX_VALUE;
            for (int i = 0; i <= STEPS; i++) {
                Vec off = minus(point, at(i / (double) STEPS));
                double now = dot(off, off);
                if (now < distance) {
                    distance = now;
                    best = i / (double) STEPS;
                }
            }
            return best;
        }

        private double edge(ToDoubleFunction<Vec> axis, boolean low) {
            double most = thick + 1;
            double from = Math.min(
                    Math.min(axis.applyAsDouble(a), axis.applyAsDouble(b)),
                    Math.min(axis.applyAsDouble(c), axis.applyAsDouble(d)));
            double to = Math.max(
                    Math.max(axis.applyAsDouble(a), axis.applyAsDouble(b)),
                    Math.max(axis.applyAsDouble(c), axis.applyAsDouble(d)));
            return low ? from - most : to + most;
        }
    }

    private static Vec minus(Vec a, Vec b) {
        return new Vec(a.x() - b.x(), a.h() - b.h(), a.z() - b.z());
    }

    private static double dot(Vec a, Vec b) {
        return a.x() * b.x() + a.h() * b.h() + a.z() * b.z();
    }

    private static Vec unit(Vec v) {
        double length = Math.max(1e-6, Math.sqrt(dot(v, v)));
        return new Vec(v.x() / length, v.h() / length, v.z() / length);
    }

    /** From behind the head over the edge of the island and into the rock. */
    private void neck() {
        body(new Bend(
                new Vec(0, CHIN + 8, 6),
                new Vec(0, CHIN + 13, 14),
                new Vec(0, 9, 18),
                new Vec(0, -9, 14),
                4.6,
                4.7,
                new Vec(0, 6, 0)));
    }

    /** One coil of the body beside the boathouse, like an arch in the water. */
    private void coil() {
        body(new Bend(
                new Vec(-9, -3, 7),
                new Vec(-8, 14, 7),
                new Vec(-19.5, 14, 4),
                new Vec(-18, -3, 3),
                2.5,
                2.3,
                new Vec(-13.5, -2, 5)));
    }

    private void tail() {
        int middle = 15;
        int foot = 7;
        int d = 4;
        body(new Bend(
                new Vec(10.5, -3, d + 2),
                new Vec(10, 4, d + 2),
                new Vec(middle + 1, 3, d + 1),
                new Vec(middle, foot + 1, d),
                2.1,
                .9,
                new Vec(middle, 2, d - 14)));
        for (int u = -7; u <= 7; u++) {
            for (int h = 0; h <= 10; h++) {
                double side = Math.abs(u);
                double low = side * .8 - .6;
                double high = side < 1 ? 1.2 : 2.6 + side * .95 - Math.max(0, side - 5) * .4;
                if (h < low || h > high) {
                    continue;
                }
                boolean ray = side > .5 && Math.abs(h - side * 1.15 - .4) < .55 || h > high - 1 && side > 5.5;
                l.set(middle + u, foot + h, d, ray ? GOLD : FIN);
            }
        }
    }

    /** One bent piece with its scales, belly, lights and spines. */
    private void body(Bend bend) {
        double length = bend.length();
        for (int u = floor(bend.edge(Vec::x, true)); u <= bend.edge(Vec::x, false); u++) {
            for (int h = floor(bend.edge(Vec::h, true)); h <= bend.edge(Vec::h, false); h++) {
                for (int d = floor(bend.edge(Vec::z, true)); d <= bend.edge(Vec::z, false); d++) {
                    Vec point = new Vec(u, h, d);
                    double t = bend.nearest(point);
                    Vec off = minus(point, bend.at(t));
                    double radius = bend.radius(t);
                    if (h >= -2 && Math.sqrt(dot(off, off)) <= radius) {
                        l.set(u, h, d, scales(dot(off, bend.up(t)) / radius, t * length, u, h, d));
                    }
                }
            }
        }
        for (double s = 1.5; s < length; s += 4) {
            spine(bend, s / length);
        }
    }

    private static int floor(double value) {
        return (int) Math.floor(value);
    }

    /** The skin at a place: {@code v} is 1 on the back and -1 on the belly, {@code s} the way along the body. */
    private static String scales(double v, double s, int u, int h, int d) {
        if (v < -.42) {
            return floor(s / 1.5) % 2 == 0 ? "smooth_sandstone" : "end_stone_bricks";
        }
        if (v > .1 && v < .5 && Math.floorMod(floor(s), 7) < 2) {
            return GLOWING;
        }
        if (v > .58) {
            return DEEP;
        }
        return Math.floorMod(floor(s / 2) + floor((v + 1) * 3), 2) == 0
                ? "cyan_concrete"
                : v < 0 ? "stripped_warped_hyphae[axis=y]" : "warped_wart_block";
    }

    /** A golden spine: two blocks long at its foot, one at its tip. */
    private void spine(Bend bend, double t) {
        Vec foot = bend.at(t);
        Vec up = bend.up(t);
        Vec along = bend.along(t);
        double radius = bend.radius(t);
        double high = radius * .75;
        for (double k = 0; k <= high; k += .5) {
            for (double s = k > high * .5 ? 0 : -1; s <= 0; s += .5) {
                double out = radius + .5 + k;
                Vec p = foot.plus(
                        up.x() * out + along.x() * s, up.h() * out + along.h() * s, up.z() * out + along.z() * s);
                if (p.h() >= 0) {
                    l.set(round(p.x()), round(p.h()), round(p.z()), GOLD);
                }
            }
        }
    }

    private static int round(double value) {
        return (int) Math.round(value);
    }

    // ---- head -------------------------------------------------------------

    private static double ball(double u, double h, double d, double ru, double rh, double rd) {
        return Shapes.square(u / ru) + Shapes.square(h / rh) + Shapes.square(d / rd);
    }

    private static boolean skull(int u, int y, int d) {
        return ball(u, y - 8, d - 3, 7, 5.6, 5.4) <= 1 || ball(u - 4.8, y - 5, d - 1.5, 2.6, 3, 3.6) <= 1;
    }

    private static boolean snout(int u, int y, int d) {
        return y >= 5 && ball(u, y - 6.1, d + 3, 4, 2.3, 5.2) <= 1;
    }

    /** The lower jaw hangs open: the further to the front, the lower. */
    private static boolean jaw(int u, int y, int d) {
        double hangs = Math.max(0, -d - 1) * .1;
        return y <= 1 - Math.round(hangs) && ball(u, y - .5 + hangs, d + 1.5, 4.5, 1.7, 6) <= 1;
    }

    private void head() {
        for (int u = -8; u <= 8; u++) {
            for (int y = -3; y <= 14; y++) {
                for (int d = -9; d <= 9; d++) {
                    String block = headBlock(Math.abs(u), y, d);
                    if (block != null) {
                        l.set(u, CHIN + y, d, block);
                    }
                }
            }
        }
        teeth();
        for (int side : new int[] {-1, 1}) {
            eye(side);
            l.set(side * 2, CHIN + 7, -7, DEEP);
            frill(side);
            horn(side);
        }
        for (int k = 0; k < 3; k++) {
            int d = 1 + k * 3;
            l.box(0, CHIN + 13, d, 0, CHIN + 15 - k / 2, d + 1, GOLD);
            l.set(0, CHIN + 16 - k / 2, d + 1, GOLD);
        }
    }

    /** What the head has at a place; {@code u} is the distance from its middle. Null for nothing. */
    private static String headBlock(int u, int y, int d) {
        if (jaw(u, y, d)) {
            boolean top = !jaw(u, y + 1, d);
            boolean rim = !jaw(u + 1, y, d) || !jaw(u, y, d - 1);
            if (top) {
                return rim ? FIN : u <= 1 ? "pink_terracotta" : "red_terracotta";
            }
            return y >= 0 ? "cyan_concrete" : "smooth_sandstone";
        }
        if (snout(u, y, d)) {
            if (y == 5) {
                boolean rim = !snout(u + 1, y, d) || !snout(u, y, d - 1);
                return rim ? FIN : "red_terracotta";
            }
            return y >= 8 ? DEEP : "cyan_concrete";
        }
        if (!skull(u, y, d)) {
            return null;
        }
        if (u <= 4 && y >= 2 && y <= 4 && d < 3) {
            return d < 1 ? null : BLACK;
        }
        if (y >= 11 || y >= 9 && u <= 2) {
            return DEEP;
        }
        return Math.floorMod(floor((d + 20) / 2.0) + floor((y + u) / 2.0), 3) == 0
                ? "warped_wart_block"
                : "cyan_concrete";
    }

    /** Teeth along both lips, those of the lower jaw between those of the upper one. */
    private void teeth() {
        for (int u = -5; u <= 5; u++) {
            for (int d = -9; d <= -1; d++) {
                int side = Math.abs(u);
                boolean lip = snout(side, 5, d) && (!snout(side + 1, 5, d) || !snout(side, 5, d - 1));
                if (lip && Math.floorMod(side + d, 2) == 0) {
                    l.set(u, CHIN + 4, d, TOOTH);
                }
                for (int y = -1; y <= 1; y++) {
                    boolean rim =
                            jaw(side, y, d) && !jaw(side, y + 1, d) && (!jaw(side + 1, y, d) || !jaw(side, y, d - 1));
                    if (rim && Math.floorMod(side + d, 2) == 1) {
                        l.set(u, CHIN + y + 1, d, TOOTH);
                    }
                }
            }
        }
    }

    /** A round eye that looks at the bait in front of the mouth, under an angry brow. */
    private void eye(int side) {
        for (int u = 2; u <= 8; u++) {
            for (int y = 5; y <= 13; y++) {
                double reach = Math.hypot(u - 5, y - 9);
                double brow = y - 10.5 - (u - 4) * .34;
                if (brow >= 0 && brow < 1.4) {
                    l.box(side * u, CHIN + y, -4, side * u, CHIN + y, 1, DEEP);
                } else if (brow < 0 && reach <= 3.2) {
                    l.set(side * u, CHIN + y, -3, reach > 2.5 ? DEEP : eyeball(u, y));
                    l.box(side * u, CHIN + y, -2, side * u, CHIN + y, 1, DEEP);
                }
            }
        }
    }

    /** The pupil is a black slit with a white spark in it. */
    private static String eyeball(int u, int y) {
        if (u == 4 && y == 10) {
            return "white_concrete";
        }
        return u >= 4 && u <= 5 && y >= 8 && y <= 10 ? BLACK : EYE;
    }

    /** The fan of skin behind a cheek: four golden rays with skin between them. */
    private void frill(int side) {
        double[] rays = {-28, 2, 32, 60};
        for (int u = 5; u <= 15; u++) {
            for (int y = 0; y <= 16; y++) {
                double a = u - 5.5;
                double b = y - 6.5;
                double reach = Math.hypot(a, b);
                double angle = Math.toDegrees(Math.atan2(b, a));
                if (angle < rays[0] - 6 || angle > rays[3] + 6) {
                    continue;
                }
                double nearest = 90;
                for (double ray : rays) {
                    nearest = Math.min(nearest, Math.abs(angle - ray));
                }
                double off = reach * Math.sin(Math.toRadians(nearest));
                if (off < .5 && reach < 8.2) {
                    l.set(side * u, CHIN + y, 5, reach > 3 ? GOLD : FIN);
                } else if (reach < 7.6 - nearest * .13) {
                    l.set(side * u, CHIN + y, 5, FIN);
                }
            }
        }
    }

    private void horn(int side) {
        Vec a = new Vec(side * 4.6, CHIN + 12.4, 2);
        Vec b = new Vec(side * 9.5, CHIN + 13.5, 2);
        Vec c = new Vec(side * 13.5, CHIN + 15.5, 1);
        Vec d = new Vec(side * 10.5, CHIN + 21, -1);
        for (int i = 0; i <= 60; i++) {
            double t = i / 60.0;
            double radius = 1.7 - t * 1.1;
            Shapes.ellipsoid(
                    l, Vec.onCurve(a, b, c, d, t), radius, radius, radius, floor(t * 7) % 2 == 0 ? GOLD : OLD_GOLD);
        }
    }
}
