package pl.mchosting.server.legendy;

import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Transformations of block displays given by the middle of the block instead of its corner. Turn and size are passed
 * on apart, not as one matrix: clients blend them apart too, and splitting a matrix of a flat, turned block has more
 * than one answer, so such a block would tumble between two frames.
 */
final class Solid {
    private Solid() {}

    static Transformation at(float x, float y, float z, Quaternionf turn, float w, float h, float d) {
        Vector3f corner = new Vector3f(-w / 2, -h / 2, -d / 2).rotate(turn).add(x, y, z);
        return new Transformation(corner, new Quaternionf(turn), new Vector3f(w, h, d), new Quaternionf());
    }
}
