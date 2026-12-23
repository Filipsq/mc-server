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
import org.joml.Quaternionf;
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
    enum Axis {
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
    record Move(Axis axis, float rest, float walk, float speed, float phase, float middle) {}

    /**
     * One bone: its parent's index (-1 for the body), what it is, the side it is on, its joint in the display and
     * whether it has a model of its own.
     *
     * @param who of a pair the first (1) or the second (2) this bone belongs to, 0 when it is of both or of one alone;
     *     the table writes it in front of the name, {@code 2:head}
     */
    record Bone(
            String name,
            int who,
            CompanionGait.Part kind,
            int side,
            int parent,
            Vector3f joint,
            boolean shown,
            Move[] moves) {}

    /** What an attack adds to the moves the bones make by themselves. */
    interface Strain {
        /** Turns bone {@code index} further than {@code turn}, which is where its own moves have turned it. */
        void turn(int index, Quaternionf turn);

        /** How much larger it is than by itself. */
        float size(int index);

        /** How far it goes from its place, in blocks at scale 1 along the axes of its parent. */
        Vector3f shift(int index);
    }

    /** What the moves of a bone make of it at a moment: its joint, its turn and its size. */
    private record Step(Vector3f place, Quaternionf turn, float size) {}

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
        CompanionGait.Part kind = word[2].equals("body") || !shown
                ? CompanionGait.Part.BODY
                : CompanionGait.Part.valueOf(word[2].toUpperCase(Locale.ROOT));
        int side = Integer.parseInt(word[3]), who = word[0].charAt(1) == ':' ? word[0].charAt(0) - '0' : 0;
        String name = who == 0 ? word[0] : word[0].substring(2);
        bones.add(new Bone(name, who, kind, side, parent, joint, shown, moves));
        // The body is the display the others are placed by, not a part.
        if (!shown || parent < 0) return;
        names.add(name);
        parts.add(kind);
        sides.add(side);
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
        return pose(seconds, strides, walking, 0);
    }

    /** The same with its head turned by {@code glance} degrees to the right. */
    Matrix4f[] pose(double seconds, double strides, float walking, float glance) {
        Matrix4f[] placed = new Matrix4f[bones.size()], out = new Matrix4f[parts.size()];
        int part = 0;
        for (int i = 0; i < placed.length; i++) {
            Bone bone = bones.get(i);
            placed[i] = bone.parent < 0 ? new Matrix4f() : new Matrix4f(placed[bone.parent]);
            boolean looks = glance != 0 && bone.kind == CompanionGait.Part.HEAD && !head(bone.parent);
            if (looks) turn(placed[i], bone, glance);
            if (bone.moves.length > 0) move(placed[i], bone, seconds, strides, walking);
            if (bone.shown && bone.parent >= 0) out[part++] = placed[i];
        }
        return out;
    }

    /**
     * Where every part is in the middle of an attack, seen from the entity: {@code body} is where the attack has the
     * body, {@code turned} how it is turned and {@code sized} how large it is along each axis.
     */
    Matrix4f[] pose(
            double seconds,
            double strides,
            float walking,
            Matrix4f body,
            Quaternionf turned,
            Vector3f sized,
            Strain strain) {
        int count = bones.size(), part = 0;
        Vector3f[] places = new Vector3f[count];
        Quaternionf[] turns = new Quaternionf[count];
        float[] sizes = new float[count];
        Matrix4f[] out = new Matrix4f[parts.size()];
        for (int i = 0; i < count; i++) {
            Bone bone = bones.get(i);
            if (bone.parent < 0) {
                places[i] = body.transformPosition(new Vector3f(bone.joint));
                turns[i] = turned;
                sizes[i] = 1;
                continue;
            }
            Step step = step(bone, seconds, strides, walking);
            strain.turn(i, step.turn);
            step.place.add(strain.shift(i));
            int from = bone.parent;
            places[i] = turns[from]
                    .transform(step.place.sub(bones.get(from).joint).mul(sized).mul(sizes[from]))
                    .add(places[from]);
            turns[i] = new Quaternionf(turns[from]).mul(step.turn);
            sizes[i] = sizes[from] * step.size * strain.size(i);
            // A size that differs between the axes comes first, or the client could not take the pose apart.
            if (bone.shown)
                out[part++] = new Matrix4f()
                        .translate(places[i])
                        .rotate(turns[i])
                        .scale(sized)
                        .scale(sizes[i])
                        .translate(-bone.joint.x, -bone.joint.y, -bone.joint.z);
        }
        return out;
    }

    /** All bones, parents first. */
    List<Bone> all() {
        return bones;
    }

    /** Whether a bone is part of a head already, which turns with the first of its bones. */
    private boolean head(int index) {
        for (int i = index; i >= 0; i = bones.get(i).parent)
            if (bones.get(i).kind == CompanionGait.Part.HEAD) return true;
        return false;
    }

    private static void turn(Matrix4f at, Bone bone, float glance) {
        at.translate(bone.joint)
                .rotateY((float) Math.toRadians(-glance))
                .translate(-bone.joint.x, -bone.joint.y, -bone.joint.z);
    }

    private static void move(Matrix4f at, Bone bone, double seconds, double strides, float walking) {
        Step step = step(bone, seconds, strides, walking);
        at.translate(step.place)
                .rotate(step.turn)
                .scale(step.size)
                .translate(-bone.joint.x, -bone.joint.y, -bone.joint.z);
    }

    private static Step step(Bone bone, double seconds, double strides, float walking) {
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
        Quaternionf turn = new Quaternionf()
                .rotateZ((float) Math.toRadians(-z))
                .rotateY((float) Math.toRadians(y))
                .rotateX((float) Math.toRadians(-x));
        return new Step(place, turn, size);
    }
}
