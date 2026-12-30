package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.joml.Matrix3d;
import org.joml.Vector3d;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Whoever steers has to see the water ahead, also when the shipwright has fitted everything there is. */
class HelmTest {

    private static final Path MODELS = Path.of("../resourcepack/pack/assets/mchosting/models/item/lowisko");

    /** The eyes over the seat. */
    private static final double EYES = 1.02;

    /** One box of a model on the boat, in blocks: its middle, half of its size and how it is turned. */
    private record Box(String name, Vector3d middle, Vector3d half, Matrix3d turned) {

        /** Whether a look from a point in a direction meets it before it is so long. */
        boolean hit(Vector3d eye, Vector3d way, double far) {
            Vector3d from = turned.transformTranspose(new Vector3d(eye).sub(middle));
            Vector3d along = turned.transformTranspose(new Vector3d(way));
            double near = 0.05;
            double end = far;
            for (int axis = 0; axis < 3; axis++) {
                double step = Math.abs(along.get(axis)) < 1e-9 ? 1e-9 : along.get(axis);
                double a = (-half.get(axis) - from.get(axis)) / step;
                double b = (half.get(axis) - from.get(axis)) / step;
                near = Math.max(near, Math.min(a, b));
                end = Math.min(end, Math.max(a, b));
            }
            return near <= end;
        }
    }

    @ParameterizedTest
    @EnumSource(Boat.class)
    void theCaptainSeesTheWaterAhead(Boat boat) throws IOException {
        JsonObject row = BoatLook.table("/lodki.json").getAsJsonObject(boat.id());
        List<Box> boxes = boxes(row);
        Vector3d eye =
                vector(row.getAsJsonArray("seats").get(0).getAsJsonArray()).add(0, EYES, 0);
        // The bow of the models looks to the north, and the right side is east.
        for (int aside = -1; aside <= 3; aside++) {
            for (int up = 0; up <= 2; up++) {
                double yaw = Math.toRadians(aside);
                double pitch = Math.toRadians(up);
                Vector3d way = new Vector3d(
                        Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), -Math.cos(yaw) * Math.cos(pitch));
                String where = boat + ", " + aside + " degrees to the right and " + up + " up";
                List<String> before = boxes.stream()
                        .filter(box -> box.hit(eye, way, 100))
                        .map(Box::name)
                        .distinct()
                        .toList();
                assertTrue(before.isEmpty(), where + ": " + before);
            }
        }
    }

    /** How much of the boat is before everybody aboard was found out by lowisko_boats_stands.py: here it is looked at again. */
    @ParameterizedTest
    @EnumSource(Boat.class)
    void everybodyAboardHasThatMuchOfTheBoatBeforeThem(Boat boat) throws IOException {
        JsonObject row = BoatLook.table("/lodki.json").getAsJsonObject(boat.id());
        List<Box> boxes = boxes(row);
        // The wind swings the sails, and here they hang still.
        boolean moves = row.getAsJsonArray("parts").asList().stream()
                .map(part -> part.getAsJsonObject().get("motion").getAsString())
                .anyMatch(motion -> motion.equals("SAIL") || motion.equals("RADAR"));
        JsonArray seats = row.getAsJsonArray("seats");
        for (int seat = 0; seat < seats.size(); seat++) {
            Vector3d eye = vector(seats.get(seat).getAsJsonArray()).add(0, EYES, 0);
            for (int left = 0; left < 360; left += 15) {
                int looks = 0;
                int hidden = 0;
                for (int aside = -9; aside <= 9; aside += 3) {
                    for (int up = -8; up <= 16; up += 4) {
                        double yaw = Math.toRadians(left + aside);
                        double pitch = Math.toRadians(up);
                        Vector3d way = new Vector3d(
                                -Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), -Math.cos(yaw) * Math.cos(pitch));
                        looks++;
                        hidden += boxes.stream().anyMatch(box -> box.hit(eye, way, 3.4)) ? 1 : 0;
                    }
                }
                double seen = (double) hidden / looks;
                double told = BoatLook.of(boat).blocks(seat, Math.toRadians(left));
                String where =
                        boat + ", seat " + seat + ", " + left + " degrees to the left: " + seen + " and not " + told;
                assertTrue(seen <= told + 0.12 && (moves || seen >= told - 0.12), where);
            }
        }
    }

    /** Everything that does not only float beside the boat, with every upgrade as big as it gets. */
    private static List<Box> boxes(JsonObject row) throws IOException {
        List<Box> boxes = new ArrayList<>();
        JsonArray parts = row.getAsJsonArray("parts");
        for (JsonElement part : parts) {
            if (!part.getAsJsonObject().get("motion").getAsString().equals("FOAM")) {
                read(boxes, part.getAsJsonObject().get("model").getAsString(), part.getAsJsonObject());
            }
        }
        Map<String, JsonObject> biggest = new HashMap<>();
        for (JsonElement fitted : row.getAsJsonArray("fitted")) {
            biggest.merge(
                    fitted.getAsJsonObject().get("name").getAsString(),
                    fitted.getAsJsonObject(),
                    (a, b) -> a.get("level").getAsInt() > b.get("level").getAsInt() ? a : b);
        }
        for (JsonObject fitted : biggest.values()) {
            read(boxes, fitted.get("model").getAsString(), parts.get(0).getAsJsonObject());
        }
        return boxes;
    }

    /** A model that hangs at the joint of a part and is as big as that. */
    private static void read(List<Box> boxes, String model, JsonObject part) throws IOException {
        double cube = part.get("scale").getAsDouble() / 16;
        Vector3d joint = vector(part.getAsJsonArray("joint"));
        JsonObject json = JsonParser.parseString(Files.readString(MODELS.resolve(model + ".json")))
                .getAsJsonObject();
        for (JsonElement element : json.getAsJsonArray("elements")) {
            JsonObject box = element.getAsJsonObject();
            Vector3d low = vector(box.getAsJsonArray("from"));
            Vector3d high = vector(box.getAsJsonArray("to"));
            Vector3d middle = new Vector3d(low).add(high).div(2);
            Matrix3d turned = new Matrix3d();
            if (box.has("rotation")) {
                JsonObject rotation = box.getAsJsonObject("rotation");
                turned.rotateZ(angle(rotation, "z"))
                        .rotateY(angle(rotation, "y"))
                        .rotateX(angle(rotation, "x"));
                Vector3d around = vector(rotation.getAsJsonArray("origin"));
                turned.transform(middle.sub(around)).add(around);
            }
            boxes.add(new Box(
                    model,
                    middle.sub(8, 8, 8).mul(cube).add(joint),
                    new Vector3d(high).sub(low).mul(cube / 2),
                    turned));
        }
    }

    /** Turned around an axis, in radians: either all three angles are there, or one axis with its angle. */
    private static double angle(JsonObject rotation, String axis) {
        if (rotation.has("axis")) {
            return rotation.get("axis").getAsString().equals(axis)
                    ? Math.toRadians(rotation.get("angle").getAsDouble())
                    : 0;
        }
        return rotation.has(axis) ? Math.toRadians(rotation.get(axis).getAsDouble()) : 0;
    }

    private static Vector3d vector(JsonArray numbers) {
        return new Vector3d(
                numbers.get(0).getAsDouble(),
                numbers.get(1).getAsDouble(),
                numbers.get(2).getAsDouble());
    }
}
