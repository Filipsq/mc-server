package pl.mchosting.server.legendy;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A skeleton whose bones hang on one another and never stand still: that of an ultimate companion (Fiq 2026-12-23:
 * "każdemu szkielet") or of the rainbow egg. The model generator (resourcepack/v2/ultimate_build.py) writes the bones
 * with their moves to {@code pomocnicy/kosci.txt} and {@code pomocnicy/jajko.txt}; here they become the places of the
 * models at a moment. Pure math.
 *
 * <p>An item display draws its item turned half a circle around y, so a joint at model (x, y, z) sits at (-x, y, -z)
 * of the display and turns around x and z go the other way, as in {@link CompanionGait}.
 */
final class Bones {
    /** What a move changes: a turn around an axis, a knee that bends one way only, an endless spin, the size, the place. */
    private enum Axis {
        X,
        Y,
        Z,
        K,
        O,
        OZ,
        S,
        DX,
        DY,
        DZ
    }

    /**
     * A wave of a bone around {@code middle}, {@code rest} high when the companion stands and {@code walk} when it
     * walks: degrees, blocks or a part of the size. {@code speed} is in waves a second, 0 for one that goes with the
     * steps of the legs: a wave a stride.
     */
    private record Move(Axis axis, float rest, float walk, float speed, float phase, float middle) {}

    /** One bone: its parent's index (-1 for the body), its joint in the display and whether it has a model of its own. */
    private record Bone(int parent, Vector3f joint, boolean shown, Move[] moves) {}

    final int id, form;
    final boolean flies;
    /** Blocks its legs carry it in one stride. */
    final float stride;
    /** How far the body sticks out to each side and ahead beyond the room an ordinary companion takes, in blocks. */
    final float wide, ahead;

    private final List<Bone> bones = new ArrayList<>();
    private final List<CompanionGait.Part> parts = new ArrayList<>();
    private final List<Integer> sides = new ArrayList<>();
    private final List<String> names = new ArrayList<>();

    private Bones(String[] head) {
        id = Integer.parseInt(head[1]);
        form = Integer.parseInt(head[2]);
        flies = head[3].equals("fly");
        stride = Float.parseFloat(head[4]);
        wide = Float.parseFloat(head[5]);
        ahead = Float.parseFloat(head[6]);
    }

    /** The skeletons of a table; none when the plugin was built without it. */
    static List<Bones> read(String table) {
        List<Bones> out = new ArrayList<>();
        try (InputStream in = Bones.class.getResourceAsStream(table)) {
            if (in == null) return out;
            Map<String, Integer> index = new HashMap<>();
            for (String line : new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .lines()
                    .toList()) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] word = line.trim().split("\\s+");
                if (word[0].equals("rig")) {
                    out.add(new Bones(word));
                    index.clear();
                } else {
                    Bones rig = out.getLast();
                    index.put(word[0], rig.bones.size());
                    rig.add(word, word[1].equals("-") ? -1 : index.get(word[1]));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out;
    }

    private void add(String[] word, int parent) {
        Move[] moves = new Move[(word.length - 7) / 6];
        for (int i = 0; i < moves.length; i++) {
            int at = 7 + 6 * i;
            moves[i] = new Move(
                    Axis.valueOf(word[at].toUpperCase(Locale.ROOT)),
                    Float.parseFloat(word[at + 1]),
                    Float.parseFloat(word[at + 2]),
                    word[at + 3].equals("step") ? 0 : Float.parseFloat(word[at + 3]),
                    Float.parseFloat(word[at + 4]),
                    Float.parseFloat(word[at + 5]));
        }
        boolean shown = !word[2].equals("joint");
        Vector3f joint =
                new Vector3f(-Float.parseFloat(word[4]), Float.parseFloat(word[5]), -Float.parseFloat(word[6]));
        bones.add(new Bone(parent, joint, shown, moves));
        // The body is the display the others are placed by, not a part.
        if (!shown || parent < 0) return;
        names.add(word[0]);
        parts.add(
                word[2].equals("body")
                        ? CompanionGait.Part.BODY
                        : CompanionGait.Part.valueOf(word[2].toUpperCase(Locale.ROOT)));
        sides.add(Integer.parseInt(word[3]));
    }

    /** The parts as the rest of the game sees them, in the order of {@link #pose}. */
    CompanionGait.Rig rig() {
        float[][] joints = new float[parts.size()][];
        int part = 0;
        for (Bone bone : bones)
            if (bone.shown && bone.parent >= 0)
                joints[part++] = new float[] {-bone.joint.x, bone.joint.y, -bone.joint.z};
        return new CompanionGait.Rig(
                flies ? CompanionGait.Kind.FLY : CompanionGait.Kind.WALK,
                parts.toArray(CompanionGait.Part[]::new),
                joints,
                sides.stream().mapToInt(Integer::intValue).toArray(),
                this);
    }

    /** The part called {@code name}, or -1. */
    int part(String name) {
        return names.indexOf(name);
    }

    /**
     * Where every part is, seen from the body: {@code seconds} of its life and {@code strides} of its legs have gone
     * by, {@code walking} is 0 for one that stands and 1 for one that walks.
     */
    Matrix4f[] pose(double seconds, double strides, float walking) {
        Matrix4f[] placed = new Matrix4f[bones.size()], out = new Matrix4f[parts.size()];
        int part = 0;
        for (int i = 0; i < placed.length; i++) {
            Bone bone = bones.get(i);
            placed[i] = bone.parent < 0 ? new Matrix4f() : new Matrix4f(placed[bone.parent]);
            if (bone.moves.length > 0) move(placed[i], bone, seconds, strides, walking);
            if (bone.shown && bone.parent >= 0) out[part++] = placed[i];
        }
        return out;
    }

    private static void move(Matrix4f at, Bone bone, double seconds, double strides, float walking) {
        float x = 0, y = 0, z = 0, size = 1;
        Vector3f place = new Vector3f(bone.joint);
        for (Move m : bone.moves) {
            double turns = (m.speed == 0 ? strides : m.speed * seconds) + m.phase;
            float wave = (m.rest + (m.walk - m.rest) * walking) * (float) Math.sin(2 * Math.PI * turns);
            switch (m.axis) {
                case X -> x += m.middle + wave;
                case Y -> y += m.middle + wave;
                case Z -> z += m.middle + wave;
                case K -> x += m.middle + Math.max(0, wave);
                case O -> y += (float) (360 * (turns % 1));
                case OZ -> z += (float) (360 * (turns % 1));
                case S -> size += m.middle + wave;
                case DX -> place.x -= m.middle + wave;
                case DY -> place.y += m.middle + wave;
                case DZ -> place.z -= m.middle + wave;
            }
        }
        at.translate(place)
                .rotateZ((float) Math.toRadians(-z))
                .rotateY((float) Math.toRadians(y))
                .rotateX((float) Math.toRadians(-x))
                .scale(size)
                .translate(-bone.joint.x, -bone.joint.y, -bone.joint.z);
    }
}
