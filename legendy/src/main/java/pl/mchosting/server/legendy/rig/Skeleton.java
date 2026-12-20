package pl.mchosting.server.legendy.rig;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The limbs a creature has, the joints they turn around (in blocks from the middle of the unscaled model), how it is
 * built and how tall it stands.
 */
public final class Skeleton {
    private final float[][] joints = new float[Limb.values().length][];
    private Build build = Build.BIPED;
    private float height = 1;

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

    public Build build() {
        return build;
    }

    /** Height of the top of the model above its feet, in blocks before scaling. */
    public float height() {
        return height;
    }

    /**
     * Reads the joint table written by the resource pack generator. One {@code model limb x y z} per line, where model
     * is the enemy id (10 × region + role); {@code model build name} and {@code model height h} describe the whole
     * creature; {@code #} starts a comment.
     *
     * @return the skeleton of every model named in the table
     * @throws IllegalArgumentException when a line cannot be read
     */
    public static Map<Integer, Skeleton> parse(List<String> lines) {
        Map<Integer, Skeleton> out = new HashMap<>();
        for (String raw : lines) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] words = line.split("\\s+");
            if (words.length < 3) throw new IllegalArgumentException("Bad joint line: " + line);
            Skeleton skeleton;
            try {
                skeleton = out.computeIfAbsent(Integer.parseInt(words[0]), id -> new Skeleton());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Bad model id: " + line, e);
            }
            switch (words[1]) {
                case "build" -> {
                    if (words.length != 3) throw new IllegalArgumentException("Bad build line: " + line);
                    skeleton.build = Build.parse(words[2]);
                }
                case "height" -> {
                    if (words.length != 3) throw new IllegalArgumentException("Bad height line: " + line);
                    skeleton.height = Float.parseFloat(words[2]);
                }
                default -> {
                    if (words.length != 5) throw new IllegalArgumentException("Bad joint line: " + line);
                    Limb limb = null;
                    for (Limb candidate : Limb.values()) if (candidate.key().equals(words[1])) limb = candidate;
                    if (limb == null) throw new IllegalArgumentException("Unknown limb: " + line);
                    float[] joint = new float[3];
                    for (int i = 0; i < 3; i++) joint[i] = Float.parseFloat(words[2 + i]);
                    skeleton.joints[limb.ordinal()] = joint;
                }
            }
        }
        return out;
    }
}
