package pl.mchosting.server.legendy;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.rig.Rig;

/** Where the bones of a boss are, for the tests of how he moves. */
final class RigPoints {
    private RigPoints() {}

    /** A point of a bone in blocks from the middle of his arena. */
    static Vector3f point(
            Rig rig, DuelMotion<?> motion, Rig.Placed[] placed, String bone, double x, double y, double z) {
        Rig.Placed p = placed[rig.index(bone)];
        Vector3f at = p.turn()
                .transform(new Vector3f((float) x, (float) y, (float) z))
                .add(p.at());
        return new Quaternionf()
                .rotateY((float) motion.yaw)
                .rotateX((float) motion.pitch)
                .rotateZ((float) motion.roll)
                .transform(at)
                .mul((float) motion.size * rig.scale() / 16)
                .add((float) motion.x, (float) motion.y, (float) motion.z);
    }
}
