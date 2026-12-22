package pl.mchosting.server.legendy;

import org.joml.Matrix4f;
import pl.mchosting.server.legendy.rig.Limb;
import pl.mchosting.server.legendy.rig.Skeleton;

/**
 * Turns a {@link Puppet} pose into the transformations of an enemy's displays: one for the body, one for every limb
 * turned around its joint. Pure math, shared by {@link Pack.Unit} and the offline previews (PuppetFilmTest), so the
 * pictures show exactly what the players get.
 *
 * <p>An item display draws its item turned half a circle around y, so here the front of the model faces -z: a step
 * forward is a step towards -z and a lean forward is a negative turn around x (as the lunge of {@link BossModel}).
 */
final class Posture {
    private Posture() {}

    /**
     * The whole model's transformation: turned and stretched around the feet, scaled to {@code size} blocks per model
     * height, with the feet on the floor.
     *
     * @param lift how far up the model's middle sits, in model heights (a block item is drawn half a block big, so a
     *     creature model needs .5 and a spawner block a quarter)
     */
    static Matrix4f whole(Puppet.Pose p, float size, float lift) {
        return new Matrix4f()
                .translate(p.x() * size, p.y() * size, -p.z() * size)
                .rotateY(p.yaw())
                .rotateX(-p.pitch())
                .rotateZ(p.roll())
                .scale(p.sx(), p.sy(), p.sz())
                .translate(0, size * lift, 0)
                .scale(size);
    }

    /**
     * A limb's transformation: the whole model's, then the limb turned around its joint. The item display draws the
     * model turned half a circle around y, so the joint at model (x, y, z) sits at (-x, y, -z) here and turns around
     * x and z go the other way. Elbows and knees matter only to creatures that have them.
     */
    static Matrix4f limb(Matrix4f whole, Skeleton skeleton, Limb limb, Puppet.Limbs l, Puppet.Bends b) {
        // A forearm or a shin starts from where the limb above it is.
        if (limb.above() != null) whole = limb(whole, skeleton, limb.above(), l, b);
        float[] j = skeleton.joint(limb);
        float pitch, yaw = 0, roll = 0;
        int side = limb.side();
        switch (limb) {
            case HEAD -> {
                pitch = l.headPitch();
                yaw = l.headYaw();
            }
            case ARM_R -> {
                pitch = l.armR();
                roll = l.spreadR();
            }
            case ARM_L -> {
                pitch = l.armL();
                roll = l.spreadL();
            }
            case LEG_R -> pitch = l.legR();
            case LEG_L -> pitch = l.legL();
            case FORE_R -> pitch = -b.elbowR();
            case FORE_L -> pitch = -b.elbowL();
            case SHIN_R -> pitch = b.kneeR();
            case SHIN_L -> pitch = b.kneeL();
            default -> pitch = 0;
        }
        return new Matrix4f(whole)
                .translate(-j[0], j[1], -j[2])
                .rotateY(yaw)
                .rotateX(-pitch)
                .rotateZ(-roll * side)
                .translate(j[0], -j[1], j[2]);
    }
}
