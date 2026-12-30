package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/**
 * What lies on the water and swims under it, corner by corner. The game draws no water behind anything translucent that is over it: one
 * looks down to the ground of the sea there. And a fish has to come and go where nobody sees it.
 */
final class AfloatTest {

    private static final Path PACK = Path.of("../resourcepack/pack/assets/mchosting");

    /** One box of a model: its corners in blocks as the game draws them, and whether one sees through it. */
    private record Box(List<Vector3f> corners, boolean glass) {}

    private static final Map<String, List<Box>> MODELS = new HashMap<>();

    private static List<Box> model(String name) {
        return MODELS.computeIfAbsent(name, key -> {
            try {
                JsonObject model = JsonParser.parseString(
                                Files.readString(PACK.resolve("models/item/lowisko/" + key + ".json")))
                        .getAsJsonObject();
                String picture = model.getAsJsonObject("textures")
                        .asMap()
                        .values()
                        .iterator()
                        .next()
                        .getAsString();
                BufferedImage colours = ImageIO.read(PACK.resolve("textures/" + picture.split(":")[1] + ".png")
                        .toFile());
                List<Box> boxes = new ArrayList<>();
                // A golden fish is the same model with another picture.
                String shape =
                        model.has("parent") ? model.get("parent").getAsString().split(":")[1] : "item/lowisko/" + key;
                for (JsonElement element : JsonParser.parseString(
                                Files.readString(PACK.resolve("models/" + shape + ".json")))
                        .getAsJsonObject()
                        .getAsJsonArray("elements")) {
                    boxes.add(box(element.getAsJsonObject(), colours));
                }
                return boxes;
            } catch (IOException wrong) {
                throw new UncheckedIOException(key, wrong);
            }
        });
    }

    private static Vector3f vector(JsonArray numbers) {
        return new Vector3f(
                numbers.get(0).getAsFloat(),
                numbers.get(1).getAsFloat(),
                numbers.get(2).getAsFloat());
    }

    private static Box box(JsonObject element, BufferedImage colours) {
        Vector3f low = vector(element.getAsJsonArray("from"));
        Vector3f high = vector(element.getAsJsonArray("to"));
        List<Vector3f> corners = new ArrayList<>();
        for (int corner = 0; corner < 8; corner++) {
            Vector3f at = new Vector3f(
                    (corner & 1) == 0 ? low.x : high.x,
                    (corner & 2) == 0 ? low.y : high.y,
                    (corner & 4) == 0 ? low.z : high.z);
            if (element.has("rotation")) {
                JsonObject rotation = element.getAsJsonObject("rotation");
                Vector3f origin = vector(rotation.getAsJsonArray("origin"));
                // Around one axis with an angle, or around all three of them.
                Quaternionf turn = new Quaternionf();
                if (rotation.has("axis")) {
                    float angle = (float) Math.toRadians(rotation.get("angle").getAsDouble());
                    switch (rotation.get("axis").getAsString()) {
                        case "x" -> turn.rotateX(angle);
                        case "y" -> turn.rotateY(angle);
                        default -> turn.rotateZ(angle);
                    }
                } else {
                    turn.rotationZYX(
                            (float) Math.toRadians(rotation.get("z").getAsDouble()),
                            (float) Math.toRadians(rotation.get("y").getAsDouble()),
                            (float) Math.toRadians(rotation.get("x").getAsDouble()));
                }
                turn.transform(at.sub(origin)).add(origin);
            }
            // The game draws the model of an item around the middle of its block and turned around by half a circle.
            corners.add(new Vector3f(-(at.x - 8) / 16, (at.y - 8) / 16, -(at.z - 8) / 16));
        }
        boolean glass = false;
        for (JsonElement face : element.getAsJsonObject("faces").asMap().values()) {
            JsonArray uv = face.getAsJsonObject().getAsJsonArray("uv");
            int x = (int) (Math.min(uv.get(0).getAsDouble(), uv.get(2).getAsDouble()) * colours.getWidth() / 16);
            int y = (int) (Math.min(uv.get(1).getAsDouble(), uv.get(3).getAsDouble()) * colours.getHeight() / 16);
            glass |= colours.getRGB(x, y) >>> 24 < 255;
        }
        return new Box(corners, glass);
    }

    /** Where a corner is, in blocks from the middle of the scene at the top of the water. */
    private static Vector3f at(Act.Pose pose, Vector3f corner) {
        return pose.turn().transform(new Vector3f(corner).mul(pose.size())).add(pose.at());
    }

    /** The highest corner of a model over the water. */
    private static double top(Act act, int role, double age) {
        Optional<Act.Pose> pose = act.pose(role, age);
        return pose.isEmpty()
                ? Double.NEGATIVE_INFINITY
                : model(act.roles().get(role).model()).stream()
                        .flatMap(box -> box.corners.stream())
                        .mapToDouble(corner -> at(pose.get(), corner).y)
                        .max()
                        .orElseThrow();
    }

    private static Almanac.Entry entry(Occasion occasion) {
        return LongStream.range(0, 9)
                .mapToObj(Almanac::entry)
                .filter(entry -> entry.occasion() == occasion)
                .findFirst()
                .orElseThrow();
    }

    private static Stream<Act> acts() {
        List<Act> acts = new ArrayList<>();
        for (Occasion occasion : Occasion.values()) {
            acts.add(Act.of(entry(occasion)));
        }
        acts.add(new FlockAct(Flock.at(Island.ZATOKA, 0, 1_814_400_000L)));
        for (Groundbait kind : Groundbait.values()) {
            acts.add(new BaitAct(Patch.of(new UUID(1, 2), kind, Thrower.values()[0], 150, 20, 777)));
        }
        Catch stolen = new Catch("karp", Island.PORT, Rarity.ZWYKLA, 200, 50, Optional.empty(), false, false);
        acts.add(new BootyAct(
                new Booty(new UUID(1, 2), new UUID(3, 4), stolen, 0, 0, 0),
                Fish.of(Species.KARP, Optional.empty(), 1),
                new Vector3f(1, 2, 3)));
        return acts.stream();
    }

    /** Around birds and groundbait the water was gone and one saw the ground of the sea. */
    @Test
    void whateverIsTranslucentLiesUnderTheWater() {
        TreeSet<String> seen = new TreeSet<>();
        acts().forEach(act -> {
            for (int role = 0; role < act.roles().size(); role++) {
                String name = act.roles().get(role).model();
                if (!name.startsWith("krag_")
                        && !name.startsWith("event_krag")
                        && !name.startsWith("event_fala")
                        && !name.startsWith("event_brzeg")
                        && !name.startsWith("event_blask")
                        && !name.startsWith("event_zaslona")
                        && !name.startsWith("event_slup")) {
                    continue;
                }
                for (int age = act instanceof BootyAct ? 0 : 200; age < 9_600; age += 13) {
                    Optional<Act.Pose> pose = act.pose(role, age);
                    if (pose.isEmpty()) {
                        continue;
                    }
                    seen.add(name);
                    for (Box box : model(name)) {
                        for (Vector3f corner : box.corners) {
                            float high = at(pose.get(), corner).y;
                            // High above a boat there is only the sky behind it.
                            assertTrue(!box.glass || high < -0.05 || high > 7, name + " at " + age + ": " + high);
                        }
                    }
                }
            }
        });
        assertTrue(seen.size() >= 18, seen.toString());
    }

    /** Nobody knew how far an event reaches: the floats lie exactly there, and all the way round. */
    @Test
    void theLineOfFloatsLiesWhereAnEventEnds() {
        for (Occasion occasion : Occasion.values()) {
            Act act = Act.of(entry(occasion));
            TreeSet<Double> angles = new TreeSet<>();
            for (int role = 0; role < act.roles().size(); role++) {
                String name = act.roles().get(role).model();
                if (!name.startsWith("event_brzeg")) {
                    continue;
                }
                Act.Pose pose = act.pose(role, 1_000).orElseThrow();
                for (Box box : model(name)) {
                    Vector3f middle = new Vector3f();
                    box.corners.forEach(corner -> middle.add(at(pose, corner)));
                    middle.div(8);
                    assertEquals(Almanac.REACH, Math.hypot(middle.x, middle.z), 0.1, name);
                    assertTrue(middle.y > 0 && middle.y < 0.4, name + " " + middle.y);
                    angles.add(Math.toDegrees(Math.atan2(middle.x, middle.z)));
                }
            }
            assertEquals(occasion.floats(), !angles.isEmpty(), occasion.label);
            double last = occasion.floats() ? angles.last() - 360 : 0;
            for (double angle : angles) {
                assertTrue(angle - last < 12, occasion.label + " has a hole after " + last);
                last = angle;
            }
        }
    }

    /** The little fish shot around like mad whenever their ball became a ribbon, and half of them swam over the water. */
    @Test
    void littleFishSwimCalmlyAndUnderTheWater() {
        acts().forEach(act -> {
            double fastest = 0;
            double highest = Double.NEGATIVE_INFINITY;
            for (int role = 0; role < act.roles().size(); role++) {
                String name = act.roles().get(role).model();
                if (!name.startsWith("event_lawica") && !name.startsWith("ryby_")) {
                    continue;
                }
                Vector3f before = null;
                for (int age = Act.CALL; age <= Act.END; age += 4) {
                    Optional<Act.Pose> pose = act.pose(role, age);
                    if (pose.isPresent() && before != null) {
                        fastest = Math.max(fastest, pose.get().at().distance(before) / 4 * 20);
                    }
                    before = pose.map(Act.Pose::at).orElse(null);
                    highest = Math.max(highest, top(act, role, age));
                }
            }
            String where = act.getClass().getSimpleName();
            assertTrue(fastest < 8, where + ": " + fastest + " blocks in a second");
            assertTrue(highest < 0, where + ": one looks out of the water: " + highest);
        });
    }

    /** The big ones were gone in the middle of the air. */
    @Test
    void aFishThatLeapsComesAndGoesUnderTheWater() {
        List<Act> all = List.of(
                Act.of(entry(Occasion.LAWICA)),
                new FlockAct(Flock.at(Island.ZATOKA, 0, 1_814_400_000L)),
                new FlockAct(Flock.at(Island.FIORD, 1, 1_814_400_000L)),
                new BaitAct(Patch.of(new UUID(1, 2), Groundbait.KULE, Thrower.values()[2], 150, 20, 777)));
        for (Act act : all) {
            int leaps = 0;
            double highest = Double.NEGATIVE_INFINITY;
            for (int role = 0; role < act.roles().size(); role++) {
                String name = act.roles().get(role).model();
                if (Arrays.stream(Species.values()).noneMatch(species -> name.startsWith(species.id() + "_"))) {
                    continue;
                }
                boolean there = false;
                for (int age = 0; age <= 9_600; age++) {
                    boolean now = act.pose(role, age).isPresent();
                    if (now != there) {
                        highest = Math.max(highest, top(act, role, now ? age : age - 1));
                        leaps++;
                    }
                    there = now;
                }
            }
            assertTrue(highest < 0.02, act.getClass().getSimpleName() + ": one comes or goes at " + highest);
            assertTrue(leaps > 20, act.getClass().getSimpleName() + " " + leaps);
        }
    }
}
