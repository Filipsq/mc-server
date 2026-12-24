package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.joml.Matrix3d;
import org.joml.Vector3d;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.Outfit;
import pl.mchosting.server.legendy.ArmorMotion.Mount;
import pl.mchosting.server.legendy.combat.ArmorSet;

/**
 * Nobody sees their own armour out of their own eyes: collars and capes were in the way of players with a wide view (Fiq
 * 2026-12-24). The game does not draw a side that is looked at from behind, so it is enough when no side of the wearer's
 * copies ever looks at the wearer's eyes, wherever they turn and however wide their view is.
 */
final class ArmorViewTest {
    private static final Path MODELS = Path.of("..", "resourcepack", "pack", "assets", "mchosting", "models", "item");

    /** Where the eyes are, as in legendy_armor.py: standing, sneaking, and shaken by steps. */
    private static final List<Vector3d> EYES = List.of(
            new Vector3d(0, 27.65, 0),
            new Vector3d(0, 26.63, 1.44),
            new Vector3d(.85, 28.5, 0),
            new Vector3d(-.85, 28.5, 0),
            new Vector3d(0, 29.35, 0),
            new Vector3d(0, 28.85, 1.2),
            new Vector3d(0, 28.85, -1.2));

    private static final Map<String, Vector3d> SIDES = Map.of(
            "north", new Vector3d(0, 0, -1),
            "south", new Vector3d(0, 0, 1),
            "east", new Vector3d(1, 0, 0),
            "west", new Vector3d(-1, 0, 0),
            "up", new Vector3d(0, 1, 0),
            "down", new Vector3d(0, -1, 0));

    /** Pixels a side may look past the edge at the eyes: a hair, seen from there. */
    private static final double HAIR = .3;

    /** The middle of a side, in units of the model from its centre, and where it looks. */
    private record Side(Vector3d middle, Vector3d way) {}

    @BeforeAll
    static void pack() {
        assumeTrue(Files.isDirectory(MODELS), "resource pack not found next to the module");
    }

    private static Vector3d vector(JsonArray at) {
        return new Vector3d(
                at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble());
    }

    private static double degrees(JsonObject turn, String axis) {
        return turn.has(axis) ? Math.toRadians(turn.get(axis).getAsDouble()) : 0;
    }

    private static List<Side> sides(String model) throws IOException {
        List<Side> sides = new ArrayList<>();
        JsonObject read = JsonParser.parseString(Files.readString(MODELS.resolve(model + ".json")))
                .getAsJsonObject();
        for (var element : read.getAsJsonArray("elements")) {
            JsonObject box = element.getAsJsonObject();
            Vector3d from = vector(box.getAsJsonArray("from")), to = vector(box.getAsJsonArray("to"));
            Vector3d centre = new Vector3d(from).add(to).mul(.5),
                    half = new Vector3d(to).sub(from).mul(.5);
            Matrix3d turn = new Matrix3d();
            Vector3d origin = new Vector3d();
            if (box.has("rotation")) {
                JsonObject by = box.getAsJsonObject("rotation");
                turn.rotateZ(degrees(by, "z")).rotateY(degrees(by, "y")).rotateX(degrees(by, "x"));
                origin = vector(by.getAsJsonArray("origin"));
            }
            for (String name : box.getAsJsonObject("faces").keySet()) {
                Vector3d way = SIDES.get(name);
                Vector3d middle = new Vector3d(way).mul(half).add(centre).sub(origin);
                turn.transform(middle).add(origin).sub(8, 8, 8);
                sides.add(new Side(middle, turn.transform(new Vector3d(way))));
            }
        }
        return sides;
    }

    /** How far the eyes come before a side, at most. */
    private static double seen(Mount mount, Outfit.Pose pose, Side side) {
        Matrix3d turn =
                new Matrix3d().rotateX(pose.turnX()).rotateY(pose.turnY()).rotateZ(pose.turnZ());
        // A model is made .9375 / size units large for a pixel of the skin.
        Vector3d middle = turn.transform(new Vector3d(side.middle)).mul(pose.size() / .9375);
        middle.add(pose.x(), pose.y(), pose.z());
        Vector3d way = turn.transform(new Vector3d(side.way));
        return EYES.stream()
                .mapToDouble(eye -> new Vector3d(eye).sub(middle).dot(way))
                .max()
                .orElseThrow();
    }

    @Test
    void noSideOfTheWearersCopiesEverLooksAtTheirEyes() throws IOException {
        // Blocks walked and fallen in a tick, and whether the power of the set is used again and again.
        record Life(double walked, double fallen, boolean power) {}
        List<Life> lives =
                List.of(new Life(0, 0, false), new Life(.28, 0, false), new Life(0, .7, false), new Life(.28, 0, true));
        for (var worn : ArmorLook.load().entrySet())
            for (Mount mount : worn.getValue()) {
                if (!mount.own()) continue;
                List<Side> sides = sides(mount.model() + "_own");
                assertFalse(sides.isEmpty(), mount + " is there for a look from outside");
                for (Life life : lives) {
                    ArmorMotion motion = new ArmorMotion(new Random(1));
                    for (int tick = 0; tick < 300; tick++) {
                        motion.tick(life.walked, life.fallen);
                        if (life.power && tick % 40 == 0) motion.flare();
                        for (int copy = 0; copy < mount.copies(); copy++) {
                            Outfit.Pose pose = motion.next(mount, copy, true).pose();
                            if (pose.size() < mount.size() * .15) continue; // too small to be seen
                            for (Side side : sides)
                                assertTrue(
                                        seen(mount, pose, side) < HAIR,
                                        () -> mount.model() + " shows its wearer a side in " + life + ": " + pose);
                        }
                        if (motion.next(mount, 0, true).rest() == ArmorMotion.STILL) break;
                    }
                }
            }
    }

    /** A part without a copy of its own turns to whoever looks at it, with its only side. */
    @Test
    void everythingElseTurnsItsBackOnTheWearer() {
        for (ArmorSet set : ArmorSet.values())
            for (Mount mount : ArmorLook.load().get(set)) {
                if (mount.own()) continue;
                assertTrue(mount.facing(), mount.model());
                ArmorMotion motion = new ArmorMotion(new Random(1));
                for (int tick = 0; tick < 500; tick++) {
                    motion.tick(.28, 0);
                    // Out of the wearer's own eyes the way ahead is to the back of the figure.
                    assertTrue(motion.next(mount, 0, false).pose().z() <= 0, mount.model());
                }
            }
    }
}
