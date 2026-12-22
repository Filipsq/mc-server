package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.Vec;
import pl.mchosting.server.legendy.vfx.Beats;
import pl.mchosting.server.legendy.vfx.Easing;
import pl.mchosting.server.legendy.vfx.Layer;
import pl.mchosting.server.legendy.vfx.Pose;
import pl.mchosting.server.legendy.vfx.Quality;
import pl.mchosting.server.legendy.vfx.Timeline;

/** How the shapes of an effect move: swings around a grip, throws, trails and rows of copies. */
class PoseTest {
    private static List<Layer> layers(Object... pairs) {
        Map<String, Object> map = new HashMap<>(Map.of("model", "ring", "sized", false, "ease", "linear"));
        for (int i = 0; i < pairs.length; i += 2) map.put(pairs[i].toString(), pairs[i + 1]);
        return Timeline.parseAll(Map.of("x", List.of(map))).get("x").layers();
    }

    private static Layer layer(Object... pairs) {
        return layers(pairs).getFirst();
    }

    /** Where a point of the model is at {@code t} of the layer's life; the model's -z is forward, +x right. */
    private static Vector3f point(Layer layer, int copy, double t, float x, float y, float z) {
        return Pose.of(layer, copy, t, t * layer.life(), 1, 0, t).transformPosition(new Vector3f(x, y, z));
    }

    private static void assertAt(double side, double up, double forward, Vector3f at) {
        assertEquals(side, at.x, 1e-3, "side of " + at);
        assertEquals(up, at.y, 1e-3, "height of " + at);
        assertEquals(forward, -at.z, 1e-3, "forward of " + at);
    }

    @Test
    void aHammerSwingsAroundItsGripAndComesDownInFront() {
        // Its grip is a block below the middle; the swing starts upright and ends level, pointing forward.
        Layer hammer =
                layer("pos", List.of(0, 1, 0), "rot", List.of(-90, 0, 0), "swing", 90, "pivot", List.of(0, -1, 0));
        for (double t = 0; t <= 1; t += .25) assertAt(0, 1, 0, point(hammer, 0, t, 0, -1, 0));
        assertAt(0, 3, 0, point(hammer, 0, 0, 0, 1, 0));
        assertAt(0, 1, 2, point(hammer, 0, 1, 0, 1, 0));
        // Between two poses the client moves in a straight line, so a wide swing is cut into short pieces.
        Layer wide = layer("swing", 240, "life", 12);
        assertTrue(wide.keyframes().size() >= 8);
        assertEquals(wide.life(), wide.segmentEnd(wide.keyframes().size() - 1));
    }

    @Test
    void aHeavyBlowDrawsBackFirstAndSlabsSinkBackWhereTheyCameFrom() {
        assertTrue(Easing.SWING.at(.3) < 0, "drawn back");
        assertTrue(Easing.SWING.at(.7) < .3, "it hangs before it falls");
        assertEquals(1, Easing.SWING.at(1), 1e-9);
        assertEquals(0, Easing.HEAVE.at(0), 1e-9);
        assertTrue(Easing.HEAVE.at(.2) > .9);
        assertEquals(1, Easing.HEAVE.at(.5), 1e-9);
        assertEquals(0, Easing.HEAVE.at(1), 1e-9);
    }

    @Test
    void whatIsThrownUpFallsBack() {
        Layer block = layer("hop", 1.5, "pos", List.of(0, -.5, 3));
        assertAt(0, -.5, 3, point(block, 0, 0, 0, 0, 0));
        assertAt(0, 1, 3, point(block, 0, .5, 0, 0, 0));
        assertAt(0, -.5, 3, point(block, 0, 1, 0, 0, 0));
    }

    @Test
    void wingsBeatToAndFro() {
        Layer wing = layer("flap", List.of(30, 8), "life", 16);
        assertEquals(30, wing.turned(0, 2), 1e-9);
        assertEquals(-30, wing.turned(0, 6), 1e-9);
        assertEquals(0, wing.turned(0, 8), 1e-9);
        assertThrows(IllegalArgumentException.class, () -> layer("flap", List.of(30, 2)));
    }

    @Test
    void aRowOfCopiesIsWrittenOnce() {
        List<Layer> row = layers(
                "pos",
                List.of(0, 0, 2),
                "travel",
                1,
                "repeat",
                Map.of("times", 3, "step", List.of(0, 0, 1.5), "start", 1.4, "scale", 2));
        assertEquals(3, row.size());
        assertEquals(List.of(0, 1, 3), row.stream().map(Layer::start).toList());
        assertAt(0, 0, 5, point(row.get(2), 0, 0, 0, 0, 0));
        assertEquals(4, row.get(2).scale(0, 0), 1e-9);
        // A fan: every copy is turned around the attacker, and so is the way it flies.
        List<Layer> fan = layers("pos", List.of(0, 0, 2), "travel", 1, "repeat", Map.of("times", 2, "turn", 90));
        assertAt(2, 0, 0, point(fan.get(1), 0, 0, 0, 0, 0));
        assertAt(3, 0, 0, point(fan.get(1), 0, 1, 0, 0, 0));
    }

    @Test
    void picturesCanStandInARingAroundASpot() {
        Object[] ring = {"face", true, "around", true, "ring", List.of(4, 2), "pos", List.of(0, 1, 5)};
        Layer flames = layer(ring);
        // The entity of every copy stands on its spot and the client turns the picture, so the spot is what counts.
        assertTrue(flames.around());
        assertThrows(IllegalArgumentException.class, () -> layer("around", true, "ring", List.of(4, 2)));
        assertTrue(layer("face", "upright").upright());
        assertTrue(layer("face", "upright").face());
        assertFalse(layer("face", true).upright());
    }

    @Test
    void aSingleShapeCanCircleAloneFromAnyAngle() {
        // Half a turn from the right hand side, closing in from four blocks to two.
        Layer blade = layer("ring", List.of(1, 4, 2, 90), "spin", 180, "pos", List.of(0, 1, 0));
        assertAt(4, 1, 0, point(blade, 0, 0, 0, 0, 0));
        assertAt(0, 1, -3, point(blade, 0, .5, 0, 0, 0));
        assertAt(-2, 1, 0, point(blade, 0, 1, 0, 0, 0));
        // It keeps looking away from the middle, and without a radius a shape still turns on the spot.
        assertAt(-3, 1, 0, point(blade, 0, 1, 0, 0, -1));
        assertAt(1, 0, 0, point(layer("spin", 90), 0, 1, 0, 0, -1));
    }

    @Test
    void aHitRightInFrontOfTheEyesIsDrawnSmaller() {
        assertEquals(1, Pose.nearby(4), 1e-9);
        assertEquals(.5, Pose.nearby(1.3), 1e-9);
        assertEquals(.35, Pose.nearby(0), 1e-9);
        assertEquals(1, Pose.legible(5), 1e-9);
        assertEquals(.5, Pose.legible(2), 1e-9);
        assertEquals(.3, Pose.legible(0), 1e-9);
    }

    @Test
    void roughCopiesDifferButAlwaysInTheSameWay() {
        Layer debris = layer("ring", List.of(6, 1, 3), "rough", .5);
        assertEquals(point(debris, 2, .5, 0, 0, 0), point(debris, 2, .5, 0, 0, 0));
        assertNotEquals(debris.quirk(1, 0), debris.quirk(2, 0));
        for (int copy = 0; copy < 6; copy++)
            for (int trait = 0; trait < 6; trait++) assertTrue(Math.abs(debris.quirk(copy, trait)) <= .5);
        assertEquals(0, layer("ring", List.of(6, 1, 3)).quirk(3, 1));
    }

    @Test
    void trailsAreLeftBehindByTheProjectileOrTheRush() {
        Layer fire = layer("at", "trace", "every", 2, "life", 9);
        Timeline trail = new Timeline("x", List.of(fire));
        assertEquals(5, trail.displays(Quality.LOW), "one copy every two ticks, each for nine");
        Layer piece = fire.dropped();
        assertEquals(Layer.Anchor.ORIGIN, piece.anchor());
        assertEquals(9, piece.life());
        // With a projectile the trail belongs to the flight, without one to the attack itself.
        Beats plan = new Beats(4, 5, 5, 7, 15, false);
        Timeline shot = new Timeline("x", List.of(fire, layer("at", "path")));
        assertEquals(2, shot.flight(0).layers().size());
        assertTrue(shot.planned(plan).layers().isEmpty());
        assertEquals(1, trail.planned(plan).layers().size());
        assertThrows(IllegalArgumentException.class, () -> layer("at", "wake"));
        assertThrows(IllegalArgumentException.class, () -> layer("every", 2));
    }

    @Test
    void everyProjectileOfAVolleyCanHaveItsOwnPicture() {
        Timeline cards = new Timeline(
                "x",
                List.of(layer("at", "path", "nth", 1), layer("at", "path", "nth", 2), layer("at", "line", "every", 1)));
        assertEquals(2, cards.flight(0).layers().size());
        assertEquals(2, cards.flight(1).layers().getFirst().nth(), "the second projectile has the second picture");
        assertEquals(1, cards.flight(2).layers().size(), "only what all of them leave behind");
        assertThrows(IllegalArgumentException.class, () -> layer("nth", 1));
    }

    /** What a weapon takes from an enemy sets out from there and is with the player when its time is over. */
    @Test
    void whatIsTakenComesHome() {
        Layer soul = layer("face", true, "home", true, "ease", "in", "life", 10);
        assertEquals(0, soul.homeward(0));
        assertTrue(soul.homeward(.5) < .5, "slowly at first");
        assertEquals(1, soul.homeward(1));
        assertEquals(0, layer("face", true).homeward(1));
        assertThrows(IllegalArgumentException.class, () -> layer("home", true));
    }

    /** A rail behind a bolt: every piece begins where the last one ended and is exactly as long as the way flown. */
    @Test
    void aLineIsAsLongAsTheWay() {
        Layer rail = layer("at", "line", "every", 1, "pos", List.of(.4, 0, 1.5));
        assertTrue(rail.isLeft());
        Layer piece = rail.joined(3.2);
        assertAt(0, 0, 0, point(piece, 0, 0, 0, 0, .5f));
        assertAt(0, 0, 3.2, point(piece, 0, 0, 0, 0, -.5f));
        assertThrows(IllegalArgumentException.class, () -> layer("at", "line", "every", 1, "sized", true));
    }

    /** The rope of a thrown trident: its pieces lie end to end from the hand to the trident, wherever that is. */
    @Test
    void aRopeReachesFromTheHandToTheProjectile() {
        Layer rope = layer("at", "cord", "ring", List.of(3));
        assertTrue(rope.rides() && !rope.isLeft());
        Vector3f end = new Vector3f(2, -1.5f, -9), from = new Vector3f();
        for (int piece = 0; piece < 3; piece++) {
            Matrix4f pose = Pose.along(rope, piece, end);
            Vector3f back = pose.transformPosition(new Vector3f(0, 0, .5f)),
                    front = pose.transformPosition(new Vector3f(0, 0, -.5f));
            assertEquals(0, back.distance(from), 1e-3, "piece " + piece + " begins where the last one ended");
            from = front;
        }
        assertEquals(0, from.distance(end), 1e-3);
    }

    /** The same spot seen from the model and from the world, for a player who looks east (yaw -90). */
    @Test
    void theFloorUnderAPieceIsLookedUpWhereThePieceIs() {
        Layer slab = layer("model", "ground", "pos", List.of(1, 0, 3));
        assertTrue(slab.isGround());
        Vec at = Pose.at(Pose.of(slab, 0, 0, 0, 1, 0, 0), -90);
        assertEquals(3, at.x(), 1e-3, "forward is east");
        assertEquals(1, at.z(), 1e-3, "right is south");
        at = Pose.at(Pose.of(slab, 0, 0, 0, 1, 0, 0), 0);
        assertEquals(3, at.z(), 1e-3, "forward is south");
        assertEquals(-1, at.x(), 1e-3, "right is west");
    }
}
