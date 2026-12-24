package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class PackFriendTest {

    private static final GearPart HEAD = part(GearPart.Hold.FRIEND, 0, 2);
    private static final GearPart TAIL = part(GearPart.Hold.WAG, 2, 3);
    private static final GearPart SCARF = part(GearPart.Hold.WAG, 2, -3);
    private static final GearPart WING = part(GearPart.Hold.FLUTTER_P, -1.5f, 2);
    private static final GearPart OTHER_WING = part(GearPart.Hold.FLUTTER_L, 1.5f, 2);

    private static GearPart part(GearPart.Hold hold, float side, float up) {
        return new GearPart(hold.name(), hold, new Vector3f(side, up, 0), .5f, new Vector3f(side, 24, 5), true);
    }

    /** Where the tip of a part is, one pixel over its joint or beside it. */
    private static Vector3f tip(PackFriend friend, GearPart part, float x, float y, float z) {
        return friend.turn(part).transform(new Vector3f(x, y, z));
    }

    @Test
    void looksAroundWhileItsPlayerStands() {
        PackFriend friend = new PackFriend(7);
        List<Integer> turns = new ArrayList<>();
        Quaternionf before = friend.turn(HEAD);
        for (int i = 0; i < 400; i++) {
            friend.tick(0, 0, false, 0);
            if (friend.due(GearPart.Hold.FRIEND) > 0) {
                turns.add(i);
                assertNotEquals(before, friend.turn(HEAD), "looks somewhere else");
                before = friend.turn(HEAD);
            }
            assertEquals(0, friend.down(HEAD), "with its whole head out of the bag");
        }
        assertTrue(turns.size() >= 8 && turns.size() <= 9, "a packet now and then is enough: " + turns);
        assertEquals(0, friend.due(GearPart.Hold.PACK), "the bag itself never moves");
    }

    @Test
    void nodsWithTheStepsAndLiesLowInASprint() {
        PackFriend friend = new PackFriend(7);
        double walking = lowest(friend, 0.2);
        double sprinting = lowest(friend, 0.28);
        assertTrue(walking > 0.2 && walking < 0.4, "a nod: " + walking);
        assertTrue(sprinting > 1, "holds on: " + sprinting);
    }

    private static double lowest(PackFriend friend, double speed) {
        double low = 0;
        for (int i = 0; i < 60; i++) {
            friend.tick(speed, 0, false, 0);
            low = Math.max(low, friend.down(HEAD));
        }
        return low;
    }

    @Test
    void hidesAfterABlowAndLooksOutBeforeItComesBack() {
        PackFriend friend = new PackFriend(7);
        friend.tick(0, 0, true, 0);
        assertEquals(2, friend.due(GearPart.Hold.FRIEND), "at once");
        assertEquals(2.5f, friend.down(HEAD));
        friend.tick(0, 0, true, 0);
        assertEquals(0, friend.due(GearPart.Hold.FRIEND), "a second blow does not send it anywhere");
        List<Float> places = new ArrayList<>();
        List<Float> sides = new ArrayList<>();
        for (int i = 0; i < 120 && (places.isEmpty() || places.getLast() > 0); i++) {
            friend.tick(0, 0, false, 0);
            if (friend.due(GearPart.Hold.FRIEND) > 0) {
                places.add(friend.down(HEAD));
                sides.add(tip(friend, HEAD, 0, 0, 1).x);
            }
        }
        assertEquals(List.of(1.2f, 1f, 0f), places);
        assertTrue(sides.get(0) > 0.4 && sides.get(1) < -0.4, "to one side, then to the other: " + sides);
    }

    @Test
    void makesRoomForTheHeadOfAPlayerWhoLooksUp() {
        PackFriend friend = new PackFriend(7);
        friend.tick(0, 0, false, -45);
        assertTrue(friend.due(GearPart.Hold.FRIEND) > 0 && friend.down(HEAD) > 2);
        friend.tick(0, 0, false, -25);
        assertEquals(0, friend.due(GearPart.Hold.FRIEND), "no trembling at the edge");
        friend.tick(0, 0, false, -10);
        assertEquals(0, friend.down(HEAD));
    }

    @Test
    void floatsOutOfTheBagInAFallAndBeatsItsWings() {
        PackFriend friend = new PackFriend(7);
        int beats = 0;
        for (int i = 0; i < 40; i++) {
            friend.tick(0, -0.8, false, 0);
            beats += friend.due(GearPart.Hold.FLUTTER_P) > 0 ? 1 : 0;
        }
        assertTrue(friend.down(HEAD) < 0);
        assertTrue(beats >= 14, "up and down all the time: " + beats);
        for (int i = 0; i < 20; i++) {
            friend.tick(0, 0, false, 0);
        }
        assertEquals(new Quaternionf(), friend.turn(WING), "at rest again");
    }

    @Test
    void bothWingsGoUpTogether() {
        PackFriend friend = new PackFriend(7);
        friend.tick(0, -0.8, false, 0);
        Vector3f left = tip(friend, WING, -1, 0, 0);
        Vector3f right = tip(friend, OTHER_WING, 1, 0, 0);
        assertTrue(left.y > 0.4, "up: " + left);
        assertEquals(0, left.mul(-1, 1, 1).distance(right), 1e-6);
    }

    @Test
    void aRunBlowsTailsBack() {
        PackFriend friend = new PackFriend(7);
        for (int i = 0; i < 30; i++) {
            friend.tick(0.3, 0, false, 0);
        }
        assertTrue(tip(friend, TAIL, 0, 1, 0).z > 0.2, "one that stands up leans back");
        assertTrue(tip(friend, SCARF, 0, -1, 0).z > 0.2, "one that hangs down flies back");
    }

    /** The wearer's copies leave out what their eyes could see of a part as far as gear3d_pack.MOVES lets it move. */
    @Test
    void staysWithinTheMovesTheirModelsWereMadeFor() {
        PackFriend friend = new PackFriend(99);
        for (int i = 0; i < 4000; i++) {
            double speed = i / 500 % 3 * 0.15;
            friend.tick(speed, Math.sin(i * 0.21) * 0.6, i % 333 == 0, Math.sin(i * 0.05) * 60);
            within(friend.turn(HEAD), 0.3, 0.62, 0.24);
            within(friend.turn(TAIL), 0.36, 0.17, 0.18);
            within(friend.turn(SCARF), 0.36, 0.17, 0.18);
            within(friend.turn(WING), 0, 0.21, 0.51);
            within(friend.turn(OTHER_WING), 0, 0.21, 0.51);
            assertTrue(friend.down(HEAD) >= -0.6 - 1e-6 && friend.down(HEAD) <= 2.5, "down " + friend.down(HEAD));
        }
    }

    private static void within(Quaternionf turn, double x, double y, double z) {
        Vector3f angles = turn.getEulerAnglesYXZ(new Vector3f());
        assertTrue(
                Math.abs(angles.x) <= x + 1e-4 && Math.abs(angles.y) <= y + 1e-4 && Math.abs(angles.z) <= z + 1e-4,
                angles.toString());
    }
}
