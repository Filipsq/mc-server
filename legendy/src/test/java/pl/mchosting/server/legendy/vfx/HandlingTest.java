package pl.mchosting.server.legendy.vfx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.junit.jupiter.api.Test;

/** The weapon in the player's hands is led through a blow and back, and there is only ever one of it. */
class HandlingTest {
    private static final Map<String, Object> HAND = Map.of("hand", List.of(.7, -.9, .6), "aim", List.of(0, 60, 0));

    private static Map<String, Object> key(int at, double up, boolean level) {
        return Map.of("at", at, "hand", List.of(.4, up, .2), "aim", List.of(0, 0, 0), "level", level);
    }

    private static Map<String, Object> look(Map<String, Object> key, String model) {
        Map<String, Object> dressed = new TreeMap<>(key);
        dressed.put("look", model);
        return dressed;
    }

    private static final Swing.Book BOOK = Swing.parse(Map.of(
            "_w_dloni",
                    Map.of(
                            "axe",
                            Map.of(
                                    "model",
                                    "reka_axe",
                                    "length",
                                    2,
                                    "girth",
                                    .5,
                                    "eyes",
                                    HAND,
                                    "side",
                                    HAND,
                                    "ready",
                                    HAND)),
            "slam", List.of(key(-3, .2, false), key(-1, .5, false), key(0, -.9, true), Map.of("rest", 2)),
            "sweep", List.of(key(-2, 0, false), key(0, .1, false), key(3, .2, false), Map.of("rest", 1)),
            "pair", Map.of("left", List.of(key(0, .1, false)), "right", List.of(key(0, .1, false), key(2, 0, false))),
            "unfold", List.of(look(key(-1, .1, false), "open"), key(0, 0, false), look(key(1, .1, false), null)),
            "volley", List.of(key(0, 0, false), Map.of("muzzle", List.of(List.of(-1, .3, .7), List.of(1, .3, .7))))));
    private static final Swing.Track SLAM = BOOK.swings().get("slam").right(),
            SWEEP = BOOK.swings().get("sweep").right();

    /** Leads a weapon like the server does, one call a tick, and notes when it gets to each place. */
    private static final class Run {
        final Handling hand = new Handling(BOOK.weapons().get("axe"), false);
        final Map<Integer, Grip> own = new TreeMap<>(), side = new TreeMap<>();
        boolean more;
        float pitch;
        int now, strikes = 99;

        Run(Swing.Track swing, int from, boolean fresh) {
            hand.begin(swing, from, fresh);
            now = from;
        }

        /** Ticks up to {@code end}; the damage falls on tick 0. */
        Run to(int end) {
            for (; now < end; now++) {
                Handling.Orders orders = hand.tick(more, pitch, null);
                if (orders.own() != null)
                    own.put(now + orders.own().ticks(), orders.own().grip());
                if (orders.side() != null)
                    side.put(now + orders.side().ticks(), orders.side().grip());
                if (orders.strikes()) strikes = now;
            }
            return this;
        }
    }

    @Test
    void itIsDownOnTheTickOfTheDamage() {
        for (boolean fresh : new boolean[] {true, false}) {
            Run run = new Run(SLAM, -5, fresh).to(1);
            assertEquals(List.of(-3, -1, 0), List.copyOf(run.own.keySet()));
            for (Swing.Key key : SLAM.keys()) {
                assertEquals(key.grip().size(), run.own.get(key.at()).size());
                assertEquals(key.grip().place(), run.own.get(key.at()).place());
                assertSame(key.grip(), run.side.get(key.at()));
            }
            assertEquals(-1, run.strikes, "the arm follows as the weapon comes down");
        }
        assertEquals(-1, new Run(SWEEP, -4, false).to(9).strikes, "and once for a sweep");
    }

    /** A late start, like one from a buffered click, skips the poses it has no time for. */
    @Test
    void aShortWindupGoesStraightToTheBlow() {
        Run run = new Run(SLAM, -2, false).to(1);
        assertEquals(List.of(-1, 0), List.copyOf(run.own.keySet()));
    }

    @Test
    void thereIsAlwaysOneWeapon() {
        Run run = new Run(SLAM, -5, true);
        int back = SLAM.back();
        assertEquals(2, back);
        for (int tick = -5; tick < back + Handling.RETURN; tick++) {
            assertTrue(run.hand.busy(), "the model strikes, tick " + tick);
            assertFalse(run.hand.inHand(), "and the item is not drawn, tick " + tick);
            assertFalse(run.hand.sideGone());
            run.to(tick + 1);
        }
        // It has reached the hand: the item comes back while the model sinks out of the view.
        run.to(back + Handling.RETURN + 1);
        assertTrue(run.hand.inHand());
        assertTrue(run.hand.busy());
        run.to(back + Handling.RETURN + 2);
        assertTrue(run.hand.sideGone(), "others see the item at once");
        run.to(back + Handling.RETURN + Handling.SINK + 1);
        assertFalse(run.hand.busy());
        assertEquals(
                BOOK.weapons().get("axe").lowered().place(),
                run.own.get(back + 6).place());
        assertSame(BOOK.weapons().get("axe").side(), run.side.get(back + 3));
        assertNull(run.hand.tick(false, 0, null).own(), "nothing moves an empty hand");
    }

    @Test
    void aHitHoldsASlamButOnlyJoltsASweep() {
        Run slam = new Run(SLAM, -4, false).to(0);
        slam.hand.hold(3);
        slam.to(20);
        assertEquals(
                3 + SLAM.back() + Handling.RETURN,
                slam.side.keySet().stream().max(Integer::compare).orElseThrow());

        Run sweep = new Run(SWEEP, -4, false).to(0);
        sweep.hand.hold(3);
        sweep.to(20);
        assertNotNull(sweep.own.get(4), "one tick late: it goes on through the enemy");
        assertEquals(
                1 + SWEEP.back() + Handling.RETURN,
                sweep.side.keySet().stream().max(Integer::compare).orElseThrow());
    }

    /** With the next click already waiting a hammer that lies on the ground strikes again from there. */
    @Test
    void anotherBlowStartsWhereThisOneEnded() {
        Run run = new Run(SLAM, -4, false);
        run.more = true;
        run.to(12);
        assertEquals(0, run.own.keySet().stream().max(Integer::compare).orElseThrow());
        assertFalse(run.hand.inHand());
        run.hand.begin(SWEEP, -4, false);
        run.now = -4;
        run.own.clear();
        run.to(4);
        assertEquals(List.of(-2, 0, 3), List.copyOf(run.own.keySet()));
    }

    /** A sweep ends outside the view, so the weapon comes back into it and is held there, without becoming the item. */
    @Test
    void betweenTwoBlowsTheWeaponIsInSight() {
        Run run = new Run(SWEEP, -4, false);
        run.more = true;
        run.to(12);
        int held = SWEEP.back() + Handling.RETURN;
        assertEquals(held, run.own.keySet().stream().max(Integer::compare).orElseThrow());
        assertFalse(run.hand.inHand());
        assertTrue(run.hand.busy());
        // The click came to nothing: the weapon goes on into the hand.
        run.more = false;
        run.to(13);
        assertTrue(run.hand.inHand());
    }

    /** The head of a hammer lies on the ground, so it leaves the view of a player who looks up. */
    @Test
    void aWeaponOnTheGroundDoesNotFollowTheLook() {
        Run run = new Run(SLAM, -4, false).to(1);
        float before = run.own.get(0).along(2).y;
        run.pitch = -40;
        run.to(2);
        float after = run.own.get(2).along(2).y;
        assertTrue(after < before - 1, "the head is lower in the view: " + before + ", then " + after);
        assertFalse(run.side.containsKey(2), "for others nothing changed");
    }

    @Test
    void aBlowThatIsCalledOffLeavesTheWeaponInTheHand() {
        Run run = new Run(SLAM, -4, true).to(-2);
        run.hand.stop();
        assertFalse(run.hand.busy());
        assertTrue(run.hand.inHand());
        assertTrue(run.hand.sideGone());
    }

    /** Daggers and gauntlets strike with either hand, and the left one does what the right one would in a mirror. */
    @Test
    void theOtherHandIsAMirror() {
        Swing pair = BOOK.swings().get("pair");
        assertEquals(2, pair.tracks().size());
        assertEquals(5, pair.back(), "both hands have to be back");
        Handling right = new Handling(BOOK.weapons().get("axe"), false),
                left = new Handling(BOOK.weapons().get("axe"), true);
        right.begin(pair.right(), -1, false);
        left.begin(pair.left(), -1, false);
        Vector3f spot = new Vector3f(1, -1.6f, -4);
        Handling.Orders a = right.tick(false, 10, spot), b = left.tick(false, 10, spot);
        assertTrue(a.strikes() && b.strikes());
        mirror(a.own().grip(), b.own().grip());
        mirror(a.side().grip(), b.side().grip());
        mirror(right.ready(), left.ready());
        mirror(right.atRest(), left.atRest());
    }

    private static void mirror(Grip one, Grip other) {
        for (double up : new double[] {0, 1.5}) {
            Vector3f here = one.along(up), there = other.along(up);
            assertTrue(here.distance(-there.x, there.y, there.z) < 1e-5, here + " and " + there);
        }
        // The model itself is not mirrored: the side that struck on the right turns away on the left.
        Vector3f edge = one.turn().transform(new Vector3f(1, 0, 0)),
                back = other.turn().transform(new Vector3f(-1, 0, 0));
        assertTrue(edge.distance(-back.x, back.y, back.z) < 1e-5);
    }

    /** A crossbow unfolds on the way to the shot, stays unfolded and is its old self again when a pose says so. */
    @Test
    void aWeaponMayChangeItsLook() {
        Swing.Track unfold = BOOK.swings().get("unfold").right();
        Handling hand = new Handling(BOOK.weapons().get("axe"), false);
        hand.begin(unfold, -2, false);
        assertEquals("open", hand.tick(false, 0, null).own().look());
        assertEquals("open", hand.tick(false, 0, null).own().look());
        assertNull(hand.tick(false, 0, null).own().look());
    }

    /** A bolt leaves the front of the crossbow, rockets the places the book names, a wave no place in particular. */
    @Test
    void projectilesLeaveTheWeapon() {
        Swing.Carry carry = BOOK.weapons().get("axe");
        Swing slam = BOOK.swings().get("slam"), volley = BOOK.swings().get("volley");
        Vector3fc front = slam.muzzle(carry, true, 0);
        assertTrue(front.equals(SLAM.keys().getLast().grip().along(2), 1e-6f), "" + front);
        assertNull(slam.muzzle(carry, false, 0));
        assertEquals(new Vector3f(-1, .3f, -.7f), volley.muzzle(carry, false, 0));
        assertEquals(new Vector3f(1, .3f, -.7f), volley.muzzle(carry, true, 1));
    }

    /** Thrown away for good or to be caught: one of the two has to put a weapon into the empty hand again. */
    @Test
    void aThrownWeaponIsCaughtOrThereIsANewOne() {
        var held = key(0, 0, false);
        var gone = look(key(1, 0, false), Swing.THROWN);
        var renewed = look(key(3, 0, false), null);
        Swing.Track lost = Swing.parse(Map.of("x", List.of(held, gone, renewed)))
                .swings()
                .get("x")
                .right();
        assertTrue(lost.throwsIt());
        assertFalse(lost.endsEmpty());
        Swing.Track thrown = Swing.parse(Map.of("x", List.of(held, gone), "x" + Swing.CATCH, List.of(held)))
                .swings()
                .get("x")
                .right();
        assertTrue(thrown.throwsIt());
        assertTrue(thrown.endsEmpty());
        assertThrows(IllegalArgumentException.class, () -> Swing.parse(Map.of("x", List.of(held, gone))));
        assertFalse(SLAM.throwsIt());
    }
}
