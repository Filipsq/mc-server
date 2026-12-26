package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The parts of a big fish and how they bend against each other. The numbers come from resourcepack/lowisko_giants.py, which
 * makes the models and writes wielkie.json with them.
 */
final class GiantRig {

    /**
     * Where a big fish is and what it does with its body. Angles are in radians.
     *
     * @param heading where the nose points: 0 is south, a quarter turn is east
     * @param pitch the nose up
     * @param roll turned over its long axis
     * @param arch how far the body is bent, head and tail down
     * @param swim the beat of the tail
     * @param effort how wide the tail beats; 1 is calm
     */
    record Pose(
            double x,
            double y,
            double z,
            double heading,
            double pitch,
            double roll,
            double arch,
            double swim,
            double effort) {}

    /** A model, in cubes: where its middle is, the joint it turns around and how it swings with the beat. */
    private record Part(
            String name,
            int parent,
            Vector3f at,
            Vector3f pivot,
            Vector3f axis,
            float swing,
            float phase,
            boolean link) {}

    /** Cubes of a model in one block. */
    private static final float CUBES = 16;

    private static final Map<Giant, GiantRig> ALL = read();

    private final List<Part> parts = new ArrayList<>();

    /** How many times bigger than its model the fish is. */
    final float scale;

    /** Blocks from the middle to the nose, the end of the tail, the top of the highest fin and the belly. */
    final double nose;

    final double tail;
    final double top;
    final double bottom;

    private GiantRig(Giant giant, JsonObject in) {
        double from = in.get("nose").getAsDouble();
        double to = in.get("tail").getAsDouble();
        scale = (float) (giant.length * CUBES / (to - from));
        nose = -from * scale / CUBES;
        tail = to * scale / CUBES;
        top = in.get("top").getAsDouble() * scale / CUBES;
        bottom = -in.get("bottom").getAsDouble() * scale / CUBES;
        for (JsonElement each : in.getAsJsonArray("parts")) {
            JsonObject part = each.getAsJsonObject();
            String axis = part.get("axis").getAsString();
            float swing = part.get("swing").getAsFloat();
            // The game turns item models around: what is left and in front in the file is right and behind here.
            parts.add(new Part(
                    part.get("name").getAsString(),
                    part.get("parent").getAsInt(),
                    turned(part.getAsJsonArray("at")),
                    turned(part.getAsJsonArray("pivot")),
                    new Vector3f(axis.equals("x") ? -1 : 0, axis.equals("y") ? 1 : 0, axis.equals("z") ? -1 : 0),
                    swing,
                    part.get("phase").getAsFloat(),
                    axis.equals("x") || axis.equals("y") && swing != 0));
        }
    }

    private static Vector3f turned(JsonArray cubes) {
        return new Vector3f(
                -cubes.get(0).getAsFloat() / CUBES,
                cubes.get(1).getAsFloat() / CUBES,
                -cubes.get(2).getAsFloat() / CUBES);
    }

    private static Map<Giant, GiantRig> read() {
        try (InputStreamReader in = new InputStreamReader(
                Objects.requireNonNull(GiantRig.class.getResourceAsStream("/wielkie.json")), StandardCharsets.UTF_8)) {
            JsonObject all = JsonParser.parseReader(in).getAsJsonObject();
            Map<Giant, GiantRig> rigs = new EnumMap<>(Giant.class);
            for (Giant giant : Giant.values()) {
                rigs.put(giant, new GiantRig(giant, all.getAsJsonObject(giant.id())));
            }
            return rigs;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static GiantRig of(Giant giant) {
        return ALL.get(giant);
    }

    /** The names of the models, as in the resource pack behind {@code wielka_<fish>_}. */
    List<String> names() {
        return parts.stream().map(Part::name).toList();
    }

    /**
     * How every part lies around the middle of the fish.
     *
     * @param raise how far above the place of the entity the middle is
     */
    List<Matrix4f> bend(Pose pose, double raise) {
        return bend(pose, raise, 1);
    }

    /** The same for a fish that is {@code size} times as long. */
    List<Matrix4f> bend(Pose pose, double raise, double size) {
        Matrix4f whole = new Matrix4f()
                .translate(0, (float) raise, 0)
                .rotateY((float) pose.heading())
                .rotateX((float) -pose.pitch())
                .rotateZ((float) pose.roll())
                .scale((float) (scale * size));
        List<Matrix4f> joints = new ArrayList<>();
        List<Matrix4f> shown = new ArrayList<>();
        long links = parts.stream().filter(Part::link).count();
        for (Part part : parts) {
            Matrix4f joint = new Matrix4f(part.parent() < 0 ? whole : joints.get(part.parent()));
            joint.translate(part.pivot());
            if (part.swing() != 0) {
                double beat = Math.sin(pose.swim() + part.phase()) * part.swing() * pose.effort();
                joint.rotate((float) beat, part.axis());
            }
            if (part.link() && part.parent() >= 0) {
                joint.rotateX((float) (-2 * pose.arch() / links));
            } else if (part.link()) {
                joint.rotateX((float) pose.arch());
            }
            joint.translate(new Vector3f(part.pivot()).negate());
            joints.add(joint);
            shown.add(new Matrix4f(joint).translate(part.at()));
        }
        return shown;
    }
}
