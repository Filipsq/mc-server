package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Where a thing of a crate's show is, the way a display takes it: turned by {@code before}, sized, turned by {@code turn}
 * and moved to {@code at}. In blocks, from the ground in the middle of the crate, for who stands before it: x to their
 * right, y up, z towards them. Pure.
 */
record CratePose(Vector3f at, Quaternionf turn, Vector3f size, Quaternionf before) {

    /** Flat pictures lean back this far in their models, so that the game lights them fully (lowy_skrzynki_art.py). */
    private static final float LEAN = (float) Math.toRadians(50);

    /** A size of exactly 0 has no direction, and the game cannot draw it. */
    private static final float SPECK = .001f;

    private static final float SAME = 2e-4f;

    CratePose {
        size.set(Math.max(SPECK, size.x), Math.max(SPECK, size.y), Math.max(SPECK, size.z));
    }

    static CratePose of(Vector3f at, Quaternionf turn, Vector3f size) {
        return new CratePose(at, turn, size, new Quaternionf());
    }

    /** For a flat picture: upright, although its model leans. */
    static CratePose flat(Vector3f at, Quaternionf turn, Vector3f size) {
        return new CratePose(at, turn, size, new Quaternionf().rotationX(LEAN));
    }

    /** Whether nobody would see the difference. */
    boolean same(CratePose other) {
        return at.equals(other.at, SAME)
                && size.equals(other.size, SAME)
                && turn.equals(other.turn, SAME)
                && before.equals(other.before, SAME);
    }
}
