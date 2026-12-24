package pl.mchosting.server.legendy;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** How much room a model of the resource pack takes, measured from the corners of its boxes. */
final class ModelRoom {
    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting");
    private static final Map<String, List<Vector3f>> READ = new HashMap<>();

    /** The farthest anything reaches to a side of the place of a display, the lowest and the highest, in blocks. */
    float around, down, up;

    static boolean pack() {
        return Files.isDirectory(PACK);
    }

    /** Adds {@code legendy/<model>} the way an item display with this transformation draws it. */
    ModelRoom add(String model, Matrix4f transformation) {
        for (Vector3f corner : READ.computeIfAbsent(model, ModelRoom::item)) {
            Vector3f at = transformation.transformPosition(new Vector3f(corner));
            around = Math.max(around, (float) Math.hypot(at.x, at.z));
            down = Math.max(down, -at.y);
            up = Math.max(up, at.y);
        }
        return this;
    }

    private static JsonObject read(String file) {
        try {
            return JsonParser.parseString(Files.readString(PACK.resolve(file + ".json")))
                    .getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The corners of every model an item may show. */
    private static List<Vector3f> item(String name) {
        List<Vector3f> out = new ArrayList<>();
        models(read("items/legendy/" + name), out);
        return out;
    }

    private static void models(JsonElement of, List<Vector3f> out) {
        if (of.isJsonArray()) of.getAsJsonArray().forEach(each -> models(each, out));
        if (!of.isJsonObject()) return;
        for (var entry : of.getAsJsonObject().entrySet())
            if (entry.getKey().equals("model") && entry.getValue().isJsonPrimitive())
                out.addAll(corners(entry.getValue().getAsString().replace("mchosting:", "models/")));
            else models(entry.getValue(), out);
    }

    /** The corners of all boxes from the middle of the cube, turned half around like in an item display, in blocks. */
    private static List<Vector3f> corners(String model) {
        JsonObject read = read(model);
        if (!read.has("elements") && read.has("parent")) {
            // A part of a figure keeps its boxes in the parent and only says itself where to hang them.
            JsonObject own = read;
            read = read(own.get("parent").getAsString().replace("mchosting:", "models/"));
            if (own.has("display")) read.add("display", own.get("display"));
        }
        // A part with nothing to show in one of the sets.
        if (!read.has("elements")) return List.of();
        Matrix4f shown = new Matrix4f().rotateY((float) Math.PI);
        JsonObject display = read.getAsJsonObject("display");
        if (display != null && display.has("fixed")) {
            JsonObject fixed = display.getAsJsonObject("fixed");
            if (fixed.has("rotation")) throw new IllegalStateException(model + " is turned in a display");
            if (fixed.has("translation"))
                shown.translate(vector(fixed, "translation").div(16));
            if (fixed.has("scale")) shown.scale(vector(fixed, "scale"));
        }
        List<Vector3f> out = new ArrayList<>();
        for (JsonElement element : read.getAsJsonArray("elements")) {
            JsonObject box = element.getAsJsonObject();
            Vector3f from = vector(box, "from"), to = vector(box, "to");
            Matrix4f turn = turn(box.getAsJsonObject("rotation"));
            for (int corner = 0; corner < 8; corner++) {
                Vector3f at = new Vector3f(
                        (corner & 1) == 0 ? from.x : to.x,
                        (corner & 2) == 0 ? from.y : to.y,
                        (corner & 4) == 0 ? from.z : to.z);
                out.add(shown.transformPosition(
                        turn.transformPosition(at).sub(8, 8, 8).div(16)));
            }
        }
        return out;
    }

    private static Matrix4f turn(JsonObject rotation) {
        Matrix4f turn = new Matrix4f();
        if (rotation == null) return turn;
        Vector3f origin = vector(rotation, "origin");
        Quaternionf by = new Quaternionf();
        boolean rescale = rotation.has("rescale") && rotation.get("rescale").getAsBoolean();
        Vector3f stretch = new Vector3f(1);
        if (rotation.has("axis")) {
            float angle = (float) Math.toRadians(rotation.get("angle").getAsDouble());
            Vector3f axis = switch (rotation.get("axis").getAsString()) {
                case "x" -> new Vector3f(1, 0, 0);
                case "y" -> new Vector3f(0, 1, 0);
                default -> new Vector3f(0, 0, 1);
            };
            by.rotateAxis(angle, axis);
            float wider = 1 / (float) Math.max(Math.abs(Math.cos(angle)), Math.abs(Math.sin(angle)));
            if (rescale) stretch.set(axis.x > 0 ? 1 : wider, axis.y > 0 ? 1 : wider, axis.z > 0 ? 1 : wider);
        } else {
            by.rotateZYX(angle(rotation, "z"), angle(rotation, "y"), angle(rotation, "x"));
            // The most a box can be stretched to fill its cube again.
            if (rescale) stretch.set((float) Math.sqrt(3));
        }
        return turn.translate(origin).rotate(by).scale(stretch).translate(origin.negate(new Vector3f()));
    }

    private static float angle(JsonObject rotation, String axis) {
        return rotation.has(axis) ? (float) Math.toRadians(rotation.get(axis).getAsDouble()) : 0;
    }

    private static Vector3f vector(JsonObject of, String name) {
        JsonArray numbers = of.getAsJsonArray(name);
        return new Vector3f(
                numbers.get(0).getAsFloat(),
                numbers.get(1).getAsFloat(),
                numbers.get(2).getAsFloat());
    }

    @Override
    public String toString() {
        return "%.2f to the side, %.2f down, %.2f up".formatted(around, down, up);
    }
}
