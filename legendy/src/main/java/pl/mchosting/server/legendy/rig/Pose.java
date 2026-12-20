package pl.mchosting.server.legendy.rig;

/**
 * Where every piece of a model is at one moment. Angles are in radians, distances in blocks of the unscaled model.
 * The model looks towards +z: a positive pitch leans forward, a positive roll tips towards -x, a positive yaw
 * turns the face towards +x. A limb turns around its joint; an arm hanging down swings forward with a negative
 * {@code rx} and away from the body with {@code rz} of its side's sign.
 */
public final class Pose {
    private static final int LIMBS = Limb.values().length;

    /** The whole model: shift, turn around the feet, and stretch. */
    public float x, y, z, pitch, yaw, roll;

    public float sx = 1, sy = 1, sz = 1;

    public final float[] rx = new float[LIMBS], ry = new float[LIMBS], rz = new float[LIMBS];
    public final float[] ox = new float[LIMBS], oy = new float[LIMBS], oz = new float[LIMBS];
    public final float[] scale = new float[LIMBS];

    public Pose() {
        java.util.Arrays.fill(scale, 1);
    }

    /** Turns one limb around its joint. */
    public Pose turn(Limb limb, float rx, float ry, float rz) {
        int i = limb.ordinal();
        this.rx[i] = rx;
        this.ry[i] = ry;
        this.rz[i] = rz;
        return this;
    }

    /** Turns both arms (or both legs) the same way; the sideways angle is mirrored. */
    public Pose both(Limb right, Limb left, float rx, float rz) {
        turn(right, rx, 0, rz);
        return turn(left, rx, 0, -rz);
    }

    /** The pose {@code t} of the way from this one to {@code to}. */
    public Pose mix(Pose to, float t) {
        Pose out = new Pose();
        out.x = lerp(x, to.x, t);
        out.y = lerp(y, to.y, t);
        out.z = lerp(z, to.z, t);
        out.pitch = lerp(pitch, to.pitch, t);
        out.yaw = lerp(yaw, to.yaw, t);
        out.roll = lerp(roll, to.roll, t);
        out.sx = lerp(sx, to.sx, t);
        out.sy = lerp(sy, to.sy, t);
        out.sz = lerp(sz, to.sz, t);
        for (int i = 0; i < LIMBS; i++) {
            out.rx[i] = lerp(rx[i], to.rx[i], t);
            out.ry[i] = lerp(ry[i], to.ry[i], t);
            out.rz[i] = lerp(rz[i], to.rz[i], t);
            out.ox[i] = lerp(ox[i], to.ox[i], t);
            out.oy[i] = lerp(oy[i], to.oy[i], t);
            out.oz[i] = lerp(oz[i], to.oz[i], t);
            out.scale[i] = lerp(scale[i], to.scale[i], t);
        }
        return out;
    }

    /** Multiplies the size of the whole model. */
    public Pose grow(float factor) {
        sx *= factor;
        sy *= factor;
        sz *= factor;
        return this;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
