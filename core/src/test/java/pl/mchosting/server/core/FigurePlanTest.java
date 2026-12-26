package pl.mchosting.server.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class FigurePlanTest {
    private static final Path PLANS = Path.of("src/main/resources/postacie");
    private static final Path MODELS = Path.of("../resourcepack/pack/assets/mchosting");

    /** A quarter turn to the figure's left at half of the beat, and back. */
    private static final String TEXT = """
            # a comment
            figura 40 30 34.5
            czesc glowa
            0 10 0 24 0 0 0 0 1
            20 10 0 24 0 0 0.70710678 0 0.70710678
            czesc kucyk glowa
            0 1 0 24 4 0 0 0 1
            czesc reka_p
            4 8 6 20 -2 0 0 0 1
            30 4 6 10 -2 0 0 0 1
            zdarzenie 12 kucie 1 2 -3
            """;

    private final FigurePlan plan = FigurePlan.read(TEXT.lines());

    @Test
    void readsPartsAndTurnsThemToTheFront() {
        assertEquals(40, plan.beat);
        assertEquals(30, plan.eyes);
        assertEquals(34.5f, plan.top);
        assertFalse(plan.once);
        assertEquals(
                List.of("glowa", "kucyk", "reka_p"),
                plan.parts.stream().map(FigurePlan.Part::name).toList());
        assertTrue(plan.parts.get(1).withHead());
        // The right hand, +x and in front at -z in the file, is at the figure's right (-x) and in front (+z) here.
        near(new Vector3f(-6, 20, 2), plan.parts.get(2).orders().getFirst().at());
        near(new Vector3f(-1, 2, 3), plan.events.getFirst().at());
        assertThrows(IllegalArgumentException.class, () -> FigurePlan.read(Stream.of("figura 40 30 34.5")));
    }

    @Test
    void aPartGoesFromOneOrderToTheNextAndRoundAgain() {
        var hand = plan.parts.get(2);
        assertEquals(15, plan.pose(hand, 8).at().y, 1e-3);
        assertEquals(20, plan.pose(hand, 25).at().y, 1e-3);
        assertEquals(15, plan.pose(hand, 32).at().y, 1e-3);
        assertEquals(10, plan.pose(hand, 40 + 2).at().y, 1e-3);
        assertNull(hand.begins(5));
        assertEquals(8, hand.begins(4).ticks());
        assertEquals(3, plan.rest(hand, 9).ticks());
        assertEquals(1, plan.rest(hand, 25).ticks());
        assertEquals(10, plan.rest(hand, 1).at().y, 1e-3);
    }

    @Test
    void theHeadLooksAtAPlayerAndTakesItsHairAlong() {
        var gaze = new FigureGaze();
        assertTrue(gaze.idle());
        for (int i = 0; i < 9; i++) gaze.step(new Vector3f(3, 0, 3));
        assertFalse(gaze.idle());
        var head = plan.parts.getFirst();
        // 45 degrees to its left, whatever the plan says at that moment.
        near(
                new Vector3f(1, 0, 1).normalize(),
                front(plan.looking(head, 5, gaze).turn()));
        near(
                new Vector3f(1, 0, 1).normalize(),
                front(plan.looking(head, 32, gaze).turn()));
        // The pony tail, 4 pixels behind the head, goes round to the other side.
        var tail = plan.looking(plan.parts.get(1), 12, gaze);
        near(new Vector3f(-2.828f, 24, -2.828f), tail.at());
    }

    @Test
    void aNeckHasItsLimits() {
        var gaze = new FigureGaze();
        for (int i = 0; i < 20; i++) gaze.step(new Vector3f(-4, 6, 1.6f));
        Vector3f front = front(gaze.over(new Quaternionf()));
        assertEquals(-FigureGaze.ASIDE, Math.toDegrees(Math.atan2(front.x, front.z)), .5);
        assertEquals(FigureGaze.UP, Math.toDegrees(Math.asin(front.y)), .5);
        for (int i = 0; i < 20; i++) gaze.step(new Vector3f(0, -3, 2));
        assertEquals(-FigureGaze.DOWN, Math.toDegrees(Math.asin(front(gaze.over(new Quaternionf())).y)), .5);
        // Somebody behind its back, far away or gone: it goes on with its work.
        for (int i = 0; i < 20; i++) gaze.step(new Vector3f(1, 0, -4));
        assertTrue(gaze.idle());
        gaze.step(new Vector3f(0, 0, (float) FigureGaze.NOTICES + 1));
        assertTrue(gaze.idle());
        gaze.step(null);
        assertTrue(gaze.idle());
    }

    @Test
    void everyFigureHasItsModels() throws IOException {
        List<Path> files;
        try (Stream<Path> all = Files.walk(PLANS)) {
            files = all.filter(Files::isRegularFile).toList();
        }
        assertFalse(files.isEmpty());
        for (Path file : files) {
            FigurePlan figure = FigurePlan.read(Files.readAllLines(file).stream());
            String name = PLANS.relativize(file).toString().replace('\\', '/').replace(".txt", "");
            assertTrue(figure.parts.stream().anyMatch(FigurePlan.Part::head), name);
            for (FigurePlan.Part part : figure.parts) {
                assertTrue(Files.exists(MODELS.resolve("items/postac/" + name + "/" + part.name() + ".json")), name);
                int last = -1;
                for (FigurePlan.Order order : part.orders()) {
                    assertTrue(order.tick() > last && order.tick() < figure.beat && order.ticks() > 0, name);
                    last = order.tick();
                }
            }
            for (FigurePlan.Event event : figure.events) assertTrue(event.tick() < figure.beat, name);
        }
    }

    /** The player's game stops drawing a figure when the room it was given is out of sight, so no part may reach out of it. */
    @Test
    void aFigureThatStandsSomewhereStaysInItsRoom() throws IOException {
        // Those of the tales play their part once and are always drawn.
        everywhere(figure -> !figure.once, (name, figure, at) -> {
            if (Math.hypot(at.x, at.z) > FigureStage.AROUND || at.y > FigureStage.TALL || at.y <= -9)
                fail(name + " reaches " + at);
        });
    }

    /** The name over a figure starts above its top, so the top in its file has to be the highest place it really reaches. */
    @Test
    void aFigureReachesAsHighAsItsFileSays() throws IOException {
        Map<String, Float> tops = new HashMap<>(), reached = new HashMap<>();
        everywhere(figure -> true, (name, figure, at) -> {
            tops.put(name, figure.top);
            reached.merge(name, at.y, Math::max);
        });
        // The timeline cuts swings into straight pieces, and a head that looks up raises its hat a little.
        tops.forEach((name, top) -> assertEquals(top, reached.get(name), .6f, name));
    }

    /** Somewhere a corner of a figure is during its movement. */
    private interface Place {
        void visited(String name, FigurePlan figure, Vector3f at);
    }

    /** Goes through all places of the figures while they work and while they look at somebody. */
    private static void everywhere(Predicate<FigurePlan> which, Place place) throws IOException {
        var glances = new ArrayList<FigureGaze>();
        for (Vector3f at : List.of(new Vector3f(3, 0, 1), new Vector3f(-3, 0, 1), new Vector3f(1, 4, 2))) {
            var gaze = new FigureGaze();
            for (int i = 0; i < 20; i++) gaze.step(at);
            glances.add(gaze);
        }
        List<Path> files;
        try (Stream<Path> all = Files.walk(PLANS)) {
            files = all.filter(Files::isRegularFile).toList();
        }
        for (Path file : files) {
            FigurePlan figure = FigurePlan.read(Files.readAllLines(file).stream());
            if (!which.test(figure)) continue;
            String name = PLANS.relativize(file).toString().replace('\\', '/').replace(".txt", "");
            for (FigurePlan.Part part : figure.parts) {
                List<Vector3f> corners = corners("models/item/postac/" + name + "/" + part.name() + ".json");
                for (int tick = 0; tick < figure.beat; tick += 2) {
                    var poses = new ArrayList<>(List.of(figure.pose(part, tick)));
                    if (!figure.once && (part.head() || part.withHead()))
                        for (FigureGaze gaze : glances) poses.add(figure.looking(part, tick, gaze));
                    for (FigurePlan.Pose pose : poses)
                        for (Vector3f corner : corners)
                            place.visited(
                                    name,
                                    figure,
                                    pose.turn().transform(new Vector3f(corner)).add(pose.at()));
                }
            }
        }
    }

    /** The corners of a model's boxes from the middle of its cube, turned like in an item display; in pixels. */
    private static List<Vector3f> corners(String model) throws IOException {
        var out = new ArrayList<Vector3f>();
        var read =
                JsonParser.parseString(Files.readString(MODELS.resolve(model))).getAsJsonObject();
        for (var element : read.getAsJsonArray("elements")) {
            JsonObject box = element.getAsJsonObject(), turned = box.getAsJsonObject("rotation");
            Vector3f from = vector(box, "from"), to = vector(box, "to"), origin = new Vector3f();
            var turn = new Quaternionf();
            if (turned != null) {
                origin = vector(turned, "origin");
                turn.rotateZYX(angle(turned, "z"), angle(turned, "y"), angle(turned, "x"));
            }
            for (int i = 0; i < 8; i++) {
                var at = new Vector3f(
                        (i & 1) == 0 ? from.x : to.x, (i & 2) == 0 ? from.y : to.y, (i & 4) == 0 ? from.z : to.z);
                turn.transform(at.sub(origin)).add(origin).sub(8, 8, 8);
                out.add(new Vector3f(-at.x, at.y, -at.z));
            }
        }
        return out;
    }

    private static Vector3f vector(JsonObject of, String name) {
        var n = of.getAsJsonArray(name);
        return new Vector3f(
                n.get(0).getAsFloat(), n.get(1).getAsFloat(), n.get(2).getAsFloat());
    }

    private static float angle(JsonObject of, String axis) {
        return of.has(axis) ? (float) Math.toRadians(of.get(axis).getAsDouble()) : 0;
    }

    private static Vector3f front(Quaternionf turn) {
        return new Vector3f(0, 0, 1).rotate(turn);
    }

    private static void near(Vector3f expected, Vector3f actual) {
        assertTrue(expected.distance(actual) < .05, () -> "expected " + expected + " but was " + actual);
    }
}
