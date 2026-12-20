package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

/**
 * Where every part of Aurelion, the guardian dragon of the Colosseum, is at a given moment. No Bukkit here: {@link
 * Aurelion} moves the item displays to these placements.
 *
 * <p>The dragon flies a smooth closed loop of two laps around the outer wall: mostly high and outside the wall,
 * three times a cycle it swoops down over the wall rim (east, west, south) and four times it climbs high above the
 * bastions. The head leads; every body ring sits on the same path a fixed arc length behind the head
 * (follow-the-leader), so the body bends through the turns and the tail follows late. Rings bank into turns.
 *
 * <p>Coordinates are blocks relative to the lobby centre, y up from the plaza floor. Models look at -z in the
 * transformation (see resourcepack/legendy_aurelion.py for the model pivots this class uses).
 */
final class AurelionFlight {
    /** Blocks per tick along the path (9 blocks a second). */
    static final double SPEED = .45;

    static final double BANK = 3, MAX_BANK = .62;
    private static final int SAMPLES = 8192;
    private static final double LOOP = 4 * Math.PI;

    /** Design points of the models (1/16 block at scale 1), mirrored on x for the second side. */
    private static final float[] HINGE = {0, -3.5f, 3}, WHISKER = {5.6f, -.5f, 21}, MANE = {6.5f, 3, -1};

    private static final float[] SHOULDER = {9.5f, -5.5f, 3};
    static final float HEAD_SCALE = 3.3f;
    /** Half of a body ring's spacing in design units: rings are 28 long and overlap by 6. */
    private static final float HALF_RING = 11;

    static final String[] SPINE = {
        "neck", "neck", "neck", "chest", "body_a", "body_b", "body_a", "body_b", "body_a", "body_b", "hips", "body_a",
        "body_b", "tail", "body_b", "tail", "body_b", "tail", "body_b", "tail", "body_b", "tail", "tip"
    };
    static final float[] SCALE = {
        2.0f, 2.12f, 2.24f, 2.4f, 2.42f, 2.42f, 2.4f, 2.36f, 2.3f, 2.22f, 2.12f, 2.0f, 1.88f, 1.74f, 1.6f, 1.46f, 1.32f,
        1.18f, 1.04f, .92f, .8f, .7f, 1.6f
    };
    /** Rings that carry the front and the hind legs. */
    static final int CHEST = 3, HIPS = 10;

    /** Placement order: head, jaw, eyes, whiskers, mane, spine rings, legs. */
    static final int HEAD = 0, JAW = 1, EYES = 2, WHISKER_L = 3, MANE_L = 5, FIRST_RING = 7;

    static final int PARTS = FIRST_RING + SPINE.length + 4;

    /**
     * One part: its model ({@code mchosting:legendy/aurelion/<model>}), where its pivot is and how it is turned and
     * scaled around it.
     */
    record Placement(String model, Vector3d position, Quaternionf rotation, float scale) {}

    private final Skyline sky;
    private final double radius, dipRadius, height, dipHeight;
    private final double[] px = new double[SAMPLES + 1], py = new double[SAMPLES + 1], pz = new double[SAMPLES + 1];
    private final double[] arc = new double[SAMPLES + 1], dip = new double[SAMPLES + 1];
    private final double length;
    /** Arc length from the head's neck joint back to each spine ring's middle. */
    private final double[] offset = new double[SPINE.length];

    AurelionFlight(Skyline sky) {
        this.sky = sky;
        radius = sky.wallRadius() + 20;
        dipRadius = sky.wallRadius() - 2.5;
        height = sky.wallHeight() + 16;
        dipHeight = sky.wallHeight() + 6.5;
        double total = 0;
        for (int i = 0; i <= SAMPLES; i++) {
            double u = LOOP * i / SAMPLES;
            double d = dipAmount(u);
            double r = radius - (radius - dipRadius) * d + 1.2 * Math.sin(9 * u) * (1 - d);
            px[i] = r * Math.cos(u);
            pz[i] = r * Math.sin(u);
            py[i] = height + climb(u) - (height - dipHeight) * d + 1.5 * Math.sin(13 * u + .7) * (1 - .5 * d);
            dip[i] = d;
            if (i > 0) total += Math.sqrt(sq(px[i] - px[i - 1]) + sq(py[i] - py[i - 1]) + sq(pz[i] - pz[i - 1]));
            arc[i] = total;
        }
        length = total;
        double back = (HALF_RING * SCALE[0]) / 16 + .3;
        for (int i = 0; i < SPINE.length; i++) {
            if (i > 0) {
                float front = HALF_RING * SCALE[i - 1];
                float own = i == SPINE.length - 1 ? 19 * SCALE[i] : HALF_RING * SCALE[i];
                back += (front + own) / 16;
            }
            offset[i] = back;
        }
    }

    private static double sq(double v) {
        return v * v;
    }

    /** A smooth bump around {@code centre} that repeats every two laps; {@code sharp} narrows it. */
    private static double bump(double u, double centre, double sharp) {
        return Math.exp(sharp * (Math.cos((u - centre) / 2) - 1));
    }

    /** How far down into a swoop over the wall rim the path is: 0 high outside, 1 lowest over the rim. */
    private static double dipAmount(double u) {
        double d = bump(u, 0, 80) + bump(u, Math.PI, 80) + bump(u, 2.5 * Math.PI, 80);
        return Math.min(1, d);
    }

    /** Extra height of the climbs: over the hatchery twice, over east and west once each. */
    private static double climb(double u) {
        return 18 * bump(u, 1.5 * Math.PI, 18)
                + 12 * bump(u, 2 * Math.PI, 18)
                + 10 * bump(u, 3 * Math.PI, 22)
                + 20 * bump(u, 3.5 * Math.PI, 18);
    }

    /** Length of the whole loop in blocks. */
    double length() {
        return length;
    }

    /** Body length from the snout to the end of the tail tuft, in blocks. */
    double bodyLength() {
        return 24 * HEAD_SCALE / 16 + offset[SPINE.length - 1] + 22 * SCALE[SPINE.length - 1] / 16;
    }

    double offset(int ring) {
        return offset[ring];
    }

    Skyline sky() {
        return sky;
    }

    private int sample(double s) {
        s = wrap(s);
        int lo = 0, hi = SAMPLES;
        while (hi - lo > 1) {
            int mid = (lo + hi) >>> 1;
            if (arc[mid] <= s) lo = mid;
            else hi = mid;
        }
        return lo;
    }

    private double wrap(double s) {
        double w = s % length;
        return w < 0 ? w + length : w;
    }

    /** The point of the path {@code s} blocks along it. */
    Vector3d point(double s) {
        s = wrap(s);
        int i = sample(s);
        double span = arc[i + 1] - arc[i];
        double t = span <= 0 ? 0 : (s - arc[i]) / span;
        return new Vector3d(
                px[i] + (px[i + 1] - px[i]) * t, py[i] + (py[i + 1] - py[i]) * t, pz[i] + (pz[i + 1] - pz[i]) * t);
    }

    /** How deep the path at {@code s} is in a swoop over the wall (0..1). */
    double dip(double s) {
        return dip[sample(s)];
    }

    /** The way the path goes at {@code s}. */
    Vector3d forward(double s) {
        return point(s + 1.2).sub(point(s - 1.2)).normalize();
    }

    /**
     * The turn of a ring at {@code s}: it looks along the path and banks into the turn like a gliding bird, at most
     * {@link #MAX_BANK} radians.
     */
    Quaternionf frame(double s) {
        Vector3d f = forward(s);
        Vector3d ahead = forward(s + 3), behind = forward(s - 3);
        Vector3d turn = ahead.sub(behind).div(6); // curvature vector, points to the inside of the turn
        turn.y = 0;
        double speed = SPEED * 20;
        Vector3d lift = new Vector3d(turn).mul(BANK * speed * speed);
        double tilt = Math.min(Math.tan(MAX_BANK) * 9.8, lift.length());
        if (lift.length() > 1e-9) lift.normalize(tilt);
        Vector3d up = lift.add(0, 9.8, 0);
        return basis(f, up);
    }

    /** The rotation that turns a model looking at -z with +y up to look along {@code f} with {@code up} above. */
    static Quaternionf basis(Vector3d f, Vector3d up) {
        Vector3f z = new Vector3f((float) -f.x, (float) -f.y, (float) -f.z).normalize();
        Vector3f y = new Vector3f((float) up.x, (float) up.y, (float) up.z);
        y.sub(new Vector3f(z).mul(y.dot(z))).normalize();
        Vector3f x = new Vector3f(y).cross(z).normalize();
        return new Matrix3f(x.x, x.y, x.z, y.x, y.y, y.z, z.x, z.y, z.z).getNormalizedRotation(new Quaternionf());
    }

    /** A design point of a model turned by {@code rotation} and scaled: blocks from the model's pivot. */
    static Vector3d local(Quaternionf rotation, float scale, float x, float y, float z) {
        Vector3f v = new Vector3f(-x, y, -z).mul(scale / 16f);
        rotation.transform(v);
        return new Vector3d(v.x, v.y, v.z);
    }

    // ------------------------------------------------------------------------------------------ timing

    /** Ticks between roars and when in that period the roar starts; how long the jaw stays wide open. */
    static final int ROAR_PERIOD = 1300, ROAR_AT = 220, ROAR_LENGTH = 48;

    static final int BREATH_PERIOD = 900, BREATH_AT = 610, BREATH_LENGTH = 60;
    static final int MOUTH_PERIOD = 280, MOUTH_LENGTH = 64;

    private static double window(double t, int period, int at, int span) {
        double p = ((t - at) % period + period) % period;
        if (p >= span) return 0;
        double s = Math.sin(Math.PI * p / span);
        return s * s;
    }

    /** How far the jaw is open (radians): a lazy breath now and then, wide for a roar or the magic breath. */
    static double jaw(double t) {
        return Math.max(
                Math.max(
                        .2 * window(t, MOUTH_PERIOD, 0, MOUTH_LENGTH),
                        .62 * window(t, ROAR_PERIOD, ROAR_AT, ROAR_LENGTH)),
                .42 * window(t, BREATH_PERIOD, BREATH_AT, BREATH_LENGTH));
    }

    /** Whether a roar starts in the ticks after {@code from} up to {@code to}. */
    static boolean roars(long from, long to) {
        return crossed(from, to, ROAR_PERIOD, ROAR_AT + 6);
    }

    /** Whether the magic breath streams from the mouth at tick {@code t}. */
    static boolean breathes(double t) {
        double p = ((t - BREATH_AT) % BREATH_PERIOD + BREATH_PERIOD) % BREATH_PERIOD;
        return p >= 12 && p < BREATH_LENGTH - 8;
    }

    static boolean crossed(long from, long to, int period, int at) {
        if (to <= from) return false;
        long a = Math.floorMod(from - at, period);
        return from + (a == 0 ? period : period - a) <= to;
    }

    /** The eyes close for a moment every few seconds; windows are 6 ticks so a 4-tick update never misses one. */
    static boolean blinks(double t) {
        return (t % 97) < 6 || ((t + 41) % 263) < 6;
    }

    /** Brightness of the eyes (block light 10..15): a slow pulse of the turquoise glow. */
    static int eyeLight(double t) {
        return 10 + (int) Math.round(5 * (.5 + .5 * Math.sin(t * .09)));
    }

    // ------------------------------------------------------------------------------------------ pose

    /** Every part at tick {@code t}; the list has {@link #PARTS} placements in placement order. */
    List<Placement> pose(double t) {
        List<Placement> out = new ArrayList<>(PARTS);
        double s = wrap(t * SPEED);
        Vector3d headAt = point(s);
        Quaternionf frame = frame(s);
        // The head looks into the arena while it swoops over the wall, and nods a little.
        Vector3f toCentre = new Vector3f((float) -headAt.x, 0, (float) -headAt.z);
        new Quaternionf(frame).conjugate().transform(toCentre);
        double look = Math.atan2(-toCentre.x, -toCentre.z);
        look = Math.clamp(look, -.55, .55) * dip(s) * .9;
        Quaternionf head =
                new Quaternionf(frame).rotateY((float) look).rotateX((float) (.06 * Math.sin(t * .05) - .05 * jaw(t)));
        out.add(new Placement("head", headAt, head, HEAD_SCALE));
        float open = (float) jaw(t);
        Quaternionf jaw = new Quaternionf(head).rotateX(-open);
        Vector3d hinge = new Vector3d(headAt)
                .add(local(head, HEAD_SCALE, HINGE[0], HINGE[1], HINGE[2]))
                .sub(local(jaw, HEAD_SCALE, HINGE[0], HINGE[1], HINGE[2]));
        out.add(new Placement("jaw", hinge, jaw, HEAD_SCALE));
        out.add(new Placement(blinks(t) ? "lids" : "eyes", headAt, head, HEAD_SCALE));
        for (int side = 0; side < 2; side++) {
            float m = side == 0 ? 1 : -1;
            float sway = (float) Math.sin(t * .13 + side * 1.7);
            Quaternionf w = new Quaternionf(head)
                    .rotateX(.18f * sway - .1f)
                    .rotateY(m * (.12f * (float) Math.sin(t * .09 + side)))
                    .rotateZ(m * .1f * sway);
            out.add(new Placement(
                    side == 0 ? "whisker_l" : "whisker_r",
                    new Vector3d(headAt).add(local(head, HEAD_SCALE, m * WHISKER[0], WHISKER[1], WHISKER[2])),
                    w,
                    HEAD_SCALE));
        }
        for (int side = 0; side < 2; side++) {
            float m = side == 0 ? 1 : -1;
            float sway = (float) Math.sin(t * .1 + side * 2.1);
            Quaternionf w = new Quaternionf(head).rotateY(m * .1f * sway).rotateX(.06f * sway);
            out.add(new Placement(
                    side == 0 ? "mane_l" : "mane_r",
                    new Vector3d(headAt).add(local(head, HEAD_SCALE, m * MANE[0], MANE[1], MANE[2])),
                    w,
                    HEAD_SCALE));
        }
        Quaternionf[] rings = new Quaternionf[SPINE.length];
        Vector3d[] ringAt = new Vector3d[SPINE.length];
        for (int i = 0; i < SPINE.length; i++) {
            double at = s - offset[i];
            ringAt[i] = point(at);
            rings[i] = frame(at);
            out.add(new Placement(SPINE[i], ringAt[i], rings[i], SCALE[i]));
        }
        for (int pair = 0; pair < 2; pair++) {
            int ring = pair == 0 ? CHEST : HIPS;
            for (int side = 0; side < 2; side++) {
                float m = side == 0 ? 1 : -1;
                // Legs stay tucked under the belly and paddle slowly, the hind pair half a beat later.
                float paddle = (float) (.14 * Math.sin(t * .11 + pair * Math.PI + side * .6));
                Quaternionf leg =
                        new Quaternionf(rings[ring]).rotateX(paddle + .08f).rotateZ(m * .1f);
                out.add(new Placement(
                        "leg_" + (pair == 0 ? "front" : "hind") + (side == 0 ? "_l" : "_r"),
                        new Vector3d(ringAt[ring])
                                .add(local(rings[ring], SCALE[ring], m * SHOULDER[0], SHOULDER[1], SHOULDER[2])),
                        leg,
                        SCALE[ring]));
            }
        }
        return out;
    }
}
