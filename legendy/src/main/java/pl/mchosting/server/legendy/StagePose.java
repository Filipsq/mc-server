package pl.mchosting.server.legendy;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Where a thing on the hatching stage is, the way a display takes it: turned by {@code before}, sized, turned by
 * {@code turn} and moved to {@code at}. Seen from the eyes in front of the stage, in blocks: x to the right, y up, z
 * back towards the eyes. Models face the eyes. Pure.
 */
record StagePose(Vector3f at, Quaternionf turn, Vector3f size, Quaternionf before) {
    /** As good as nothing; a size of exactly 0 has no direction, and the game cannot draw it. */
    static final float SPECK = .001f;

    static StagePose of(Vector3f at, Quaternionf turn, float size) {
        return new StagePose(at, turn, new Vector3f(Math.max(SPECK, size)), new Quaternionf());
    }

    static StagePose of(Vector3f at, float size) {
        return of(at, new Quaternionf(), size);
    }

    /** Something out of sight: too small to see, where it will come up. */
    static StagePose none(Vector3f at) {
        return of(at, SPECK);
    }

    /** A matrix that moves, turns and sizes, but does not shear. */
    static StagePose of(Matrix4f matrix) {
        Vector3f size = matrix.getScale(new Vector3f());
        Quaternionf turn = new Quaternionf();
        if (size.get(size.minComponent()) > 1e-4f) matrix.getUnnormalizedRotation(turn);
        return new StagePose(matrix.getTranslation(new Vector3f()), turn, size, new Quaternionf());
    }

    /** The same picture for the eyes from a stage {@code share} times as large and as near. */
    StagePose near(float share) {
        return new StagePose(new Vector3f(at).mul(share), turn, new Vector3f(size).mul(share), before);
    }

    boolean equals(StagePose other, float off) {
        return other != null
                && at.equals(other.at, off)
                && size.equals(other.size, off)
                && turn.equals(other.turn, off)
                && before.equals(other.before, off);
    }
}
