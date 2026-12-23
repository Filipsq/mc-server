package pl.mchosting.server.legendy;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How the eyes look at the hatching stage: straight ahead and a little down. A place in the picture is given by how
 * far it is from the middle, to the right and up, one block ahead; how far something is counts along the look. Pure.
 *
 * @param steps how far down it looks. The game tells a client directions in 256 steps of a full turn, so the view
 *     sticks to them; otherwise the stage would stand askew by a part of one
 */
record StageView(int steps) {
    static final float STEP = 360f / 256;

    /**
     * The game lights a surface by where it looks and only one that looks up this far (radians) is fully lit from any
     * side. Glows are flat pictures that face the eyes, so they lie back that far.
     */
    static final float LEAN = (float) Math.toRadians(38);

    float down() {
        return (float) Math.toRadians(steps * STEP);
    }

    /** The place on the stage that is seen at ({@code x}, {@code y}), {@code far} blocks away. */
    Vector3f point(float x, float y, float far) {
        return new Vector3f(x * far, y * far, -far).rotateX(-down());
    }

    /** Where in the picture a place on the stage is: across, up and how far away. */
    Vector3f seen(Vector3f place) {
        Vector3f v = new Vector3f(place).rotateX(down());
        return new Vector3f(v.x / -v.z, v.y / -v.z, -v.z);
    }

    /** Turns something to the eyes. */
    Quaternionf facing() {
        return new Quaternionf().rotateX(-down());
    }

    /** Something flat that faces the eyes, for text and plates; {@code size} is in blocks. */
    StagePose card(float x, float y, float far, float size) {
        return StagePose.of(point(x, y, far), facing(), size);
    }

    /**
     * A glow that fills the picture {@code wide} to each side of ({@code x}, {@code y}) and {@code high} up and down.
     * It lies back, and is stretched so that a round one still looks round.
     *
     * @param shape half the height of the model for half a width of one block
     * @param spin how far it is turned around its middle, radians
     */
    StagePose glow(float x, float y, float far, float wide, float high, float shape, float spin) {
        wide = Math.max(StagePose.SPECK, wide);
        high = Math.max(StagePose.SPECK, high);
        float back = LEAN - down(), cos = (float) Math.cos(back), sin = (float) Math.sin(back);
        // Where the upper and the lower end of the picture meet the leaning plane.
        float top = far * high / (cos - (y + high) * sin), bottom = -far * high / (cos - (y - high) * sin);
        float middle = (top + bottom) / 2, half = (top - bottom) / 2;
        float depth = far + middle * sin, up = (far * y + middle * cos) / depth - y;
        float across = depth * wide * (float) Math.sqrt(Math.max(.01f, 1 - up * up / (high * high)));
        Vector3f at = new Vector3f(far * x + middle * sin * x, far * y + middle * cos, -depth).rotateX(-down());
        return new StagePose(
                at,
                new Quaternionf().rotateX(-LEAN),
                new Vector3f(Math.max(StagePose.SPECK, across), Math.max(StagePose.SPECK, half / shape), 1),
                new Quaternionf().rotateZ(spin));
    }

    /** A light with a bright middle: it is that middle that is seen at the place. */
    StagePose shine(float x, float y, float far, float radius) {
        float back = LEAN - down();
        return StagePose.of(
                point(x, y, far), new Quaternionf().rotateX(-LEAN), far * radius / (float) Math.sqrt(Math.cos(back)));
    }

    /** The same as large to each side as up and down. */
    StagePose glow(float x, float y, float far, float radius, float spin) {
        return glow(x, y, far, radius, radius, 1, spin);
    }
}
