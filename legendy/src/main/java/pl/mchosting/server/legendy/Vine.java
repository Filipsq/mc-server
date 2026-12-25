package pl.mchosting.server.legendy;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * One of the two vines of the mother of spores, with the toadstool at its end that she strikes with. It has no joints: it
 * is a curve from her shoulder to its fist, and whatever she does with it only bends that curve. {@link MatronMotion}
 * says how, {@link MatronProps} draws it. Pure logic without Bukkit.
 */
final class Vine {
    /** How many links it is drawn with. */
    static final int LINKS = 11;
    /** Half its thickness where it lies on the floor. */
    private static final float THICK = .5f;
    /** From the end of the vine to the middle of the fist. */
    private static final float NECK = 1.5f;
    /** How finely the curve is measured before the links are laid along it. */
    private static final int FINE = 48;
    /** How far the fist swings out round her cap when it comes down from above it, and how far up. */
    private static final double OUT = 4.6, OVER = 1.8;

    /**
     * How it is held, in blocks seen from her: to her right side, up, ahead.
     *
     * @param fist the middle of the fist
     * @param way where the fist looks
     * @param near what the curve is pulled to on its way from the shoulder
     * @param far what it is pulled to on its way to the fist
     */
    record Pose(Vector3f fist, Vector3f way, Vector3f near, Vector3f far) {
        Pose towards(Pose to, double t) {
            float k = (float) t;
            Vector3f turned = new Vector3f(way).lerp(to.way, k);
            // Exactly the other way round: over its back.
            if (turned.length() < .05f) turned.set(0, 1, 0);
            return new Pose(
                    new Vector3f(fist).lerp(to.fist, k),
                    turned.normalize(),
                    new Vector3f(near).lerp(to.near, k),
                    new Vector3f(far).lerp(to.far, k));
        }

        Pose moved(double x, double y, double z) {
            Vector3f by = new Vector3f((float) x, (float) y, (float) z);
            return new Pose(new Vector3f(fist).add(by), way, near, new Vector3f(far).fma(.5f, by));
        }
    }

    /** 1 for the one at her right side, -1 for the other. */
    final int side;

    private Pose shown, left;
    /** The part of what she does it is in, and the tick in which that began. */
    private int part = Integer.MIN_VALUE, began;

    /** The middle of every link in blocks from the middle of the arena, how it is turned, and how long it is. */
    final Vector3f[] at = new Vector3f[LINKS];

    final Quaternionf[] turn = new Quaternionf[LINKS];
    final float[] length = new float[LINKS];
    /** The same for the fist. */
    final Vector3f fist = new Vector3f();

    final Quaternionf fistTurn = new Quaternionf();
    /** How much of it has grown, 0 to 1. */
    float grown = 1;

    Vine(int side, Pose first) {
        this.side = side;
        shown = first;
    }

    private boolean begins(int next, int now) {
        if (next == part) return false;
        part = next;
        began = now;
        left = shown;
        return true;
    }

    /**
     * Leads it from how it was held last into another pose.
     *
     * @param next any number that no neighbouring part has
     * @param ticks how long it takes to get there
     */
    void hold(int next, int now, double ticks, Pose to) {
        begins(next, now);
        shown = now - began >= ticks ? to : left.towards(to, DuelMotion.soft((now - began) / ticks));
    }

    /** The fist comes down, faster and faster, and does not go through her cap; after so many ticks it is there. */
    void strikes(int next, int now, int ticks, Pose to) {
        begins(next, now);
        double k = DuelMotion.drop((now - began) / (double) ticks), arc = 4 * k * (1 - k);
        shown = left.towards(to, k).moved(side * OUT * arc, OVER * arc, 0);
    }

    /**
     * Lays the links along the curve.
     *
     * @param shoulder where it comes out of her, seen from her
     * @param body how she is turned, and how high over the floor she is
     * @param size how large she is
     */
    void solve(Vector3f shoulder, Quaternionf body, float high, float size) {
        Vector3f end = new Vector3f(shown.fist).fma(-NECK, shown.way), last = shoulder;
        Vector3f[] fine = new Vector3f[FINE + 1];
        float[] far = new float[FINE + 1];
        for (int i = 0; i <= FINE; i++) {
            fine[i] = curve(shoulder, shown.near, shown.far, end, i / (float) FINE);
            far[i] = i == 0 ? 0 : far[i - 1] + fine[i].distance(last);
            last = fine[i];
        }
        Vector3f from = grows(shoulder, shoulder);
        Vector3f way = new Vector3f(0, 0, 1);
        Quaternionf turned = new Quaternionf();
        int k = 1;
        for (int i = 0; i < LINKS; i++) {
            float goal = far[FINE] * (i + 1) / LINKS;
            while (k < FINE && far[k] < goal) k++;
            float part = far[k] - far[k - 1] < 1e-5f ? 1 : (goal - far[k - 1]) / (far[k] - far[k - 1]);
            Vector3f to = grows(shoulder, new Vector3f(fine[k - 1]).lerp(fine[k], part));
            Vector3f along = new Vector3f(to).sub(from);
            length[i] = along.length() * size;
            if (along.length() > 1e-4f) {
                // Every link is turned as little as can be from the one before it, so the vine is not wrung.
                along.normalize();
                turned = new Quaternionf().rotationTo(way, along).mul(turned);
                way = along;
            }
            at[i] = put(new Vector3f(from).lerp(to, .5f), body, high, size);
            turn[i] = new Quaternionf(body).mul(turned);
            from = to;
        }
        fist.set(put(grows(shoulder, shown.fist), body, high, size));
        fistTurn.set(new Quaternionf(body)
                .mul(new Quaternionf().rotationTo(way, shown.way))
                .mul(turned));
    }

    /** How large a link is drawn across: the vine gets thinner towards the fist. */
    float wide(int link) {
        return (2.1f - .06f * link) * grown;
    }

    private Vector3f grows(Vector3f shoulder, Vector3f to) {
        Vector3f out = new Vector3f(shoulder).lerp(to, grown);
        out.y = Math.max(out.y, THICK);
        return out;
    }

    private static Vector3f put(Vector3f at, Quaternionf body, float high, float size) {
        return body.transform(at).mul(size).add(0, high, 0);
    }

    private static Vector3f curve(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float t) {
        float u = 1 - t;
        return new Vector3f(a)
                .mul(u * u * u)
                .fma(3 * u * u * t, b)
                .fma(3 * u * t * t, c)
                .fma(t * t * t, d);
    }
}
