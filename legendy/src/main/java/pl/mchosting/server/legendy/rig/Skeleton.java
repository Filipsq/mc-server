package pl.mchosting.server.legendy.rig;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The limbs a creature has and the joints they turn around, in blocks from the middle of the unscaled model. */
public final class Skeleton {
    private final float[][] joints = new float[Limb.values().length][];

    public boolean has(Limb limb) {
        return joints[limb.ordinal()] != null;
    }

    /** The joint of a limb as x, y, z; the feet for a limb the creature lacks. */
    public float[] joint(Limb limb) {
        float[] joint = joints[limb.ordinal()];
        return joint != null ? joint : new float[] {0, -.5f, 0};
    }

    /** A creature without legs floats. */
    public boolean legless() {
        return !has(Limb.LEG_R) && !has(Limb.LEG_L);
    }

    /**
     * Reads the joint table written by the resource pack generator: one {@code region limb x y z} per line, {@code #}
     * starts a comment.
     *
     * @return the skeleton of every region named in the table
     * @throws IllegalArgumentException when a line cannot be read
     */
    public static Map<Integer, Skeleton> parse(List<String> lines) {
        Map<Integer, Skeleton> out = new HashMap<>();
        for (String raw : lines) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] words = line.split("\\s+");
            if (words.length != 5) throw new IllegalArgumentException("Bad joint line: " + line);
            Limb limb = null;
            for (Limb candidate : Limb.values()) if (candidate.key().equals(words[1])) limb = candidate;
            if (limb == null) throw new IllegalArgumentException("Unknown limb: " + line);
            float[] joint = new float[3];
            for (int i = 0; i < 3; i++) joint[i] = Float.parseFloat(words[2 + i]);
            out.computeIfAbsent(Integer.parseInt(words[0]), region -> new Skeleton()).joints[limb.ordinal()] = joint;
        }
        return out;
    }
}
