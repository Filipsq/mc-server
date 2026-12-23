package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.vfx.Beats;
import pl.mchosting.server.legendy.vfx.Grip;
import pl.mchosting.server.legendy.vfx.Swing;
import pl.mchosting.server.legendy.vfx.Timeline;

/** The swings of {@code walka/ruch.yml}: attacks struck by the very weapon the player holds. */
class WeaponInHandsTest {
    private static final double EYES = 1.62;
    private static final Path MODELS =
            Path.of("..", "resourcepack", "pack", "assets", "mchosting", "models", "item", "legendy");
    /** The world is drawn a little wider than the hand: players of this mode are always under Speed I. */
    private static final double WIDER = Math.tan(Math.toRadians(77 / 2.)) / Math.tan(Math.toRadians(70 / 2.));

    private static List<WeaponSpec> weapons() {
        return CombatData.swings().weapons().keySet().stream()
                .map(id -> CombatData.armory().get(id))
                .toList();
    }

    private static List<Move> moves(WeaponSpec weapon) {
        List<Move> moves = new ArrayList<>(weapon.combo());
        moves.addAll(List.of(weapon.heavy(), weapon.skill1(), weapon.skill2(), weapon.ultimate()));
        for (int i = 0; i < moves.size(); i++)
            if (moves.get(i).then() != null) moves.add(moves.get(i).then());
        return moves;
    }

    @Test
    void everyAttackOfSuchAWeaponHasItsSwing() {
        assertFalse(weapons().isEmpty());
        Set<String> used = new HashSet<>();
        for (WeaponSpec weapon : weapons()) {
            assertNotNull(weapon);
            assertTrue(CombatData.motifs().own(weapon.id()), weapon.id() + " has effects of its own");
            for (Move move : moves(weapon)) {
                assertNotNull(CombatData.swings().swings().get(move.vfx()), move.vfx());
                assertTrue(used.add(move.vfx()), move.vfx() + " is one attack");
                assertTrue(
                        CombatData.effect(move.vfx()).layers().stream()
                                .noneMatch(l -> !l.isParticle() && l.model().startsWith("bron_")),
                        move.vfx() + " shows a second weapon next to the one in the hands");
            }
        }
        for (String name : CombatData.swings().swings().keySet())
            assertTrue(
                    used.contains(name)
                            || name.endsWith(Swing.CATCH)
                                    && used.contains(name.substring(0, name.length() - Swing.CATCH.length())),
                    name + " belongs to no attack");
    }

    /** The poses of both hands at a tick of the attack. */
    private static List<Swing.Key> blows(Swing swing, int at) {
        return swing.tracks().stream()
                .flatMap(way -> way.keys().stream())
                .filter(key -> key.at() == at)
                .toList();
    }

    @Test
    void aSwingFitsIntoItsAttack() {
        for (WeaponSpec weapon : weapons())
            for (Move move : moves(weapon)) {
                Beats plan = Beats.of(move);
                Swing swing = CombatData.swings().swings().get(move.vfx());
                String what = move.vfx();
                assertTrue(swing.left() == null || weapon.kind().dual, what + " is struck with one hand");
                for (Swing.Track way : swing.tracks())
                    // One tick goes by before the server's answer, one until the first pose is reached.
                    assertTrue(way.keys().getFirst().at() >= 2 - plan.contact(), what + " starts before the click");
                assertTrue(!blows(swing, 0).isEmpty(), what + " has no pose for the damage");
                int end = plan.lastHit() - plan.contact() + move.recovery();
                assertTrue(
                        swing.back() <= end, what + " starts back at " + swing.back() + ", the attack ends at " + end);
            }
        // Every shock of the earthquake is a blow of its own; those of other attacks come out of the ground.
        Move quake = CombatData.armory().get("terron").ultimate();
        List<Integer> blows = CombatData.swings().swings().get(quake.vfx()).right().keys().stream()
                .map(Swing.Key::at)
                .toList();
        for (int hit = 0; hit < quake.hits(); hit++) assertTrue(blows.contains(hit * quake.every()), "blow " + hit);
    }

    /** When the damage falls the head of the weapon is on the ground, or in front of the attacker if it sweeps. */
    @Test
    void theHeadIsWhereTheDamageFalls() {
        for (WeaponSpec weapon : weapons()) {
            Swing.Carry carry = CombatData.swings().weapons().get(weapon.id());
            for (Move move : moves(weapon))
                for (Swing.Key key : CombatData.swings().swings().get(move.vfx()).tracks().stream()
                        .flatMap(way -> way.keys().stream())
                        .toList()) {
                    if (key.at() != 0 && !key.level()) continue;
                    Grip grip = key.grip();
                    if (!weapon.kind().melee) {
                        Vector3f way = grip.along(1).sub(grip.place()).normalize();
                        assertTrue(-way.z > .95, move.vfx() + " is aimed ahead, " + way);
                        continue;
                    }
                    Vector3f head = grip.along(carry.length());
                    Vector3f struck = grip.turn()
                            .transform(new Vector3f((float) carry.girth() * grip.size(), 0, 0))
                            .add(head);
                    String what = move.vfx() + " at " + key.at() + ": ";
                    double ahead = Math.hypot(head.x, head.z);
                    assertTrue(-head.z > 1.2 && ahead < 8, what + "in front of the attacker, " + head);
                    if (key.level()) assertEquals(-EYES, struck.y, .16, what + "it lies on the ground");
                    else {
                        assertTrue(Math.abs(head.x) < .6, what + "straight ahead, " + head);
                        assertTrue(
                                head.y + EYES > .4 && head.y + EYES < 1.5, what + "at the height of enemies, " + head);
                    }
                }
        }
    }

    /**
     * A weapon that is thrown flies with its own model. It is caught when its projectile comes back; one that is gone
     * for good leaves something where it ended, and there is a new one in the hand before the attack is over.
     */
    @Test
    void aWeaponThatIsThrownIsInTheHandAgain() {
        int caught = 0, renewed = 0;
        for (WeaponSpec weapon : weapons())
            for (Move move : moves(weapon)) {
                Swing swing = CombatData.swings().swings().get(move.vfx());
                Swing back = CombatData.swings().swings().get(move.vfx() + Swing.CATCH);
                boolean thrown = swing.right() != null && swing.right().throwsIt();
                assertTrue(thrown || back == null, move.vfx() + " is caught but never thrown");
                if (!thrown) continue;
                String model = CombatData.swings().weapons().get(weapon.id()).model();
                Timeline effect = CombatData.effect(move.vfx());
                // A weapon thrown at a spot has no projectile: the attack itself shows where it lands.
                assertTrue(
                        (move.shape() == Move.Shape.SHOT ? effect.flight(0) : effect)
                                .layers().stream()
                                        .anyMatch(l ->
                                                !l.isParticle() && l.model().startsWith(model)),
                        move.vfx() + " does not show the weapon in flight");
                assertEquals(move.flight().returns(), swing.right().endsEmpty(), move.vfx());
                assertEquals(move.flight().returns(), back != null, move.vfx());
                if (back != null) {
                    caught++;
                    assertEquals(0, back.right().keys().getFirst().at(), move.vfx() + " is caught at once");
                } else {
                    renewed++;
                    for (boolean wall : new boolean[] {true, false})
                        assertNotNull(CombatData.end(weapon, wall), move.vfx() + " vanishes, in a wall: " + wall);
                }
            }
        assertTrue(caught > 0 && renewed > 0);
    }

    private static JsonObject model(String path) throws IOException {
        Path file = MODELS.resolve(path + ".json");
        assertTrue(Files.isRegularFile(file), file.toString());
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    /** Three numbers of a pose; without them the client neither moves, turns nor resizes the item. */
    private static Vector3f list(JsonObject pose, String key) {
        if (!pose.has(key)) return new Vector3f(key.equals("scale") ? 1 : 0);
        JsonArray raw = pose.getAsJsonArray(key);
        return new Vector3f(
                raw.get(0).getAsFloat(), raw.get(1).getAsFloat(), raw.get(2).getAsFloat());
    }

    /** What the client does with the pose of an item in the hand. */
    private static Matrix4f posed(Matrix4f hand, JsonObject pose) {
        Vector3f turn = list(pose, "rotation").mul((float) Math.PI / 180);
        return hand.translate(list(pose, "translation").div(16))
                .rotateXYZ(turn.x, turn.y, turn.z)
                .scale(list(pose, "scale"));
    }

    private static void same(Grip expected, Matrix4f held, Matrix4f grip, double wider, String what) {
        Matrix4f model = held.mul(grip);
        Vector3f from = model.transformPosition(new Vector3f()), to = model.transformPosition(new Vector3f(0, 1, 0));
        for (Vector3f point : List.of(from, to)) point.mul((float) wider, (float) wider, 1);
        assertTrue(from.distance(new Vector3f(expected.place())) < .02, what + " is held at " + from);
        Vector3f there = to.sub(from), said = expected.along(1).sub(expected.place());
        assertTrue(there.angle(said) < Math.toRadians(1), what + " points along " + there + ", not " + said);
        assertEquals(there.length(), expected.size(), .04, what + " is as large as");
    }

    /** The model takes the place of the item without a jump: both numbers in ruch.yml come from the poses of the pack. */
    @Test
    void theSwingBeginsWhereTheItemIsHeld() throws IOException {
        assumeTrue(Files.isDirectory(MODELS), "resource pack not found next to the module");
        for (WeaponSpec weapon : weapons()) {
            Swing.Carry carry = CombatData.swings().weapons().get(weapon.id());
            JsonObject poses = model("bron/" + weapon.id()).getAsJsonObject("display");
            JsonObject own = model("fx/" + carry.model());
            assertEquals(
                    "mchosting:item/legendy/bron/" + weapon.id(),
                    own.get("parent").getAsString());
            // The model in hand has the end of the handle (a bow: its grip) on the origin and points up from there.
            Matrix4f grip = posed(new Matrix4f(), own.getAsJsonObject("display").getAsJsonObject("fixed"))
                    .invert();
            Matrix4f first = new Matrix4f().translation(.56f, -.52f, -.72f);
            same(
                    carry.eyes(),
                    posed(first, poses.getAsJsonObject("firstperson_righthand")),
                    grip,
                    WIDER,
                    weapon.id() + " in the first person");
            JsonObject drawn = model("bron/" + weapon.id() + "_zamach").getAsJsonObject("display");
            same(
                    carry.ready(),
                    posed(
                            new Matrix4f().translation(.56f, -.52f, -.72f),
                            drawn.getAsJsonObject("firstperson_righthand")),
                    grip,
                    WIDER,
                    weapon.id() + " drawn back on a click");
            if (weapon.kind().dual) {
                for (String person : List.of("firstperson_", "thirdperson_"))
                    assertEquals(
                            poses.get(person + "righthand"),
                            poses.get(person + "lefthand"),
                            weapon.id() + ": the game mirrors the pose of the other hand itself");
                assertEquals(drawn.get("firstperson_righthand"), drawn.get("firstperson_lefthand"));
            }
            // The body, the right arm holding something and swaying a little, the item in its fist; seen from the eyes.
            Matrix4f third = new Matrix4f()
                    .translation(0, (float) -EYES, 0)
                    .scale(-.9375f, -.9375f, .9375f)
                    .translate(0, -1.501f, 0)
                    .translate(-5 / 16f, 2 / 16f, 0)
                    .rotateZ(.05f)
                    .rotateX((float) -Math.PI / 10)
                    .rotateX((float) -Math.PI / 2)
                    .rotateY((float) Math.PI)
                    .translate(1 / 16f, .125f, -.625f);
            same(
                    carry.side(),
                    posed(third, poses.getAsJsonObject("thirdperson_righthand")),
                    grip,
                    1,
                    weapon.id() + " in the third person");
        }
    }
}
