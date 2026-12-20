package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.Colosseum.Spot;
import pl.mchosting.server.legendy.HatcheryLayout.Arc;
import pl.mchosting.server.legendy.HatcheryLayout.Slot;

/**
 * The hatchery's display as numbers: the regions run west to east in the order of the dungeon map, a column holds the
 * two eggs of one dungeon, every egg can be pointed at from the alley and none is left out, whatever the number of
 * eggs a region has.
 */
final class HatcheryLayoutTest {
    private static final double EYE = HatcheryLayout.EYE;

    private static double angle(Slot slot) {
        return Math.atan2(slot.x(), -slot.z());
    }

    @Test
    void theLayoutFollowsTheAtlas() {
        assertEquals(Atlas.REGIONS.length, HatcheryLayout.REGIONS);
        assertEquals(Atlas.SIGILS.length, HatcheryLayout.PER_REGION);
        Arc arc = HatcheryLayout.arc();
        assertEquals(Atlas.REGIONS.length * Atlas.SIGILS.length, arc.eggs());
        Roster roster = new Roster();
        for (int egg = 0; egg < arc.eggs(); egg++) {
            // The same region and number the game's own names use.
            assertEquals(egg / 10, HatcheryLayout.region(egg));
            assertEquals(egg % 10 + 1, HatcheryLayout.number(egg));
            assertTrue(Atlas.egg(egg).endsWith(Atlas.REGIONS[HatcheryLayout.region(egg)]));
            // A column is the pair of eggs one dungeon unlocks: lower egg first.
            int dungeon = egg / 2;
            assertEquals(dungeon % 5, HatcheryLayout.column(egg));
            assertEquals(egg % 2, HatcheryLayout.tier(egg));
            roster.unlocked = dungeon;
            assertEquals(arc.egg(egg / 10, HatcheryLayout.column(egg), 0) / 2, roster.unlocked);
            assertEquals(arc.egg(egg / 10, HatcheryLayout.column(egg), 1) / 2, roster.unlocked);
        }
    }

    @Test
    void regionsRunWestToEastAndEggsInTheOrderOfTheirNumbers() {
        Arc arc = HatcheryLayout.arc();
        assertEquals(-HatcheryLayout.HALF_SPAN, arc.edge(0), 1e-12);
        assertEquals(HatcheryLayout.HALF_SPAN, arc.edge(arc.regions()), 1e-12);
        assertEquals(Math.toRadians(58), HatcheryLayout.HALF_SPAN, 1e-12, "the span the ring wall keeps open");
        for (int r = 0; r < arc.regions(); r++) {
            assertEquals(2 * HatcheryLayout.HALF_SPAN / arc.regions(), arc.edge(r + 1) - arc.edge(r), 1e-12);
            assertEquals(r, HatcheryLayout.regionAt(47 * Math.sin(arc.middle(r)), -47 * Math.cos(arc.middle(r))));
        }
        for (int egg = 0; egg < arc.eggs(); egg++) {
            Slot slot = arc.slot(egg);
            double a = angle(slot);
            assertTrue(Math.abs(a) < HatcheryLayout.HALF_SPAN, "egg " + egg + " inside the span");
            assertTrue(a > arc.edge(slot.region()) && a < arc.edge(slot.region() + 1), "egg " + egg + " in its region");
            assertTrue(slot.z() < 0, "egg " + egg + " in the north");
            assertEquals(HatcheryLayout.RADIUS[slot.tier()], Math.hypot(slot.x(), slot.z()), 1e-9);
            assertEquals(HatcheryLayout.BASE[slot.tier()] + HatcheryLayout.PLATE, slot.y(), 1e-9);
            // The egg's front looks at the rose's middle.
            double yaw = Math.toDegrees(Math.atan2(slot.x(), -slot.z()));
            assertEquals(0, Math.abs(Math.IEEEremainder(yaw - slot.yaw(), 360)), .06, "egg " + egg + " faces the rose");
            if (egg == 0) continue;
            Slot before = arc.slot(egg - 1);
            if (slot.tier() == 1) {
                assertEquals(angle(before), a, 1e-12, "egg " + egg + " right behind egg " + (egg - 1));
                assertTrue(slot.y() > before.y() + HatcheryLayout.EGG_HEIGHT, "the upper egg clears the lower one");
            } else assertTrue(a > angle(before), "egg " + egg + " further east than egg " + (egg - 1));
        }
        // Left to right for a player on the rose looking north: x grows along each row.
        for (int egg = 2; egg < arc.eggs(); egg++)
            assertTrue(arc.slot(egg).x() > arc.slot(egg - 2).x());
    }

    @Test
    void columnsAreAboutTwoBlocksApartAndEggsDoNotTouch() {
        Arc arc = HatcheryLayout.arc();
        for (int egg = 0; egg < arc.eggs(); egg++) {
            Slot slot = arc.slot(egg);
            for (int other = 0; other < egg; other++) {
                Slot o = arc.slot(other);
                double apart = Math.hypot(slot.x() - o.x(), slot.z() - o.z());
                if (o.tier() == slot.tier() && other == egg - 2) {
                    assertTrue(apart >= 1.8 && apart <= 2.05, "eggs " + other + " and " + egg + ": " + apart);
                } else if (o.tier() == slot.tier()) {
                    assertTrue(apart > 1.8, "eggs " + other + " and " + egg);
                } else {
                    assertTrue(apart >= HatcheryLayout.RADIUS[1] - HatcheryLayout.RADIUS[0] - 1e-9);
                    assertTrue(apart > HatcheryLayout.EGG_WIDTH, "rows of eggs do not touch");
                }
            }
        }
        // Fiq's measures: eggs 1 to 1.3 tall and .85 to 1.1 wide, at least five blocks of alley.
        assertTrue(HatcheryLayout.EGG_HEIGHT >= 1 && HatcheryLayout.EGG_HEIGHT <= 1.3);
        assertTrue(HatcheryLayout.EGG_WIDTH >= .85 && HatcheryLayout.EGG_WIDTH <= 1.1);
        assertTrue(HatcheryLayout.ALLEY >= 5);
        assertEquals(46, HatcheryLayout.FRONT);
    }

    @Test
    void everyEggIsPointedAtFromItsStandWithinReach() {
        Arc arc = HatcheryLayout.arc();
        Set<String> stands = new HashSet<>();
        for (int egg = 0; egg < arc.eggs(); egg++) {
            Spot stand = HatcheryLayout.stand(egg);
            Slot slot = arc.slot(egg);
            assertEquals(0, stand.y(), "no step to climb for egg " + egg);
            double d = Math.hypot(stand.x(), stand.z());
            assertTrue(
                    d < HatcheryLayout.FRONT - .5 && d > HatcheryLayout.FRONT - HatcheryLayout.ALLEY, "in the alley");
            stands.add(Math.round(stand.x() * 100) + "," + Math.round(stand.z() * 100));
            // Looking where the stand looks hits this egg.
            double yaw = Math.toRadians(stand.yaw()), pitch = Math.toRadians(stand.pitch());
            double dx = -Math.sin(yaw) * Math.cos(pitch), dy = -Math.sin(pitch), dz = Math.cos(yaw) * Math.cos(pitch);
            assertEquals(
                    egg,
                    HatcheryLayout.lookedAt(stand.x(), EYE, stand.z(), dx, dy, dz, HatcheryLayout.REACH),
                    "egg " + egg + " from its stand");
            // So does aiming at any part of its shell, from the foot to the tip.
            for (double fy : new double[] {.12, .5, .88})
                for (double fx : new double[] {-.3, 0, .3}) {
                    double tx = slot.x() + fx * HatcheryLayout.EGG_WIDTH * Math.cos(yaw),
                            ty = slot.y() + fy * HatcheryLayout.EGG_HEIGHT,
                            tz = slot.z() + fx * HatcheryLayout.EGG_WIDTH * Math.sin(yaw);
                    assertEquals(
                            egg,
                            HatcheryLayout.lookedAt(
                                    stand.x(),
                                    EYE,
                                    stand.z(),
                                    tx - stand.x(),
                                    ty - EYE,
                                    tz - stand.z(),
                                    HatcheryLayout.REACH),
                            "egg " + egg + " at " + fx + "," + fy);
                }
            // Looking away or from too far finds nothing.
            assertEquals(-1, HatcheryLayout.lookedAt(stand.x(), EYE, stand.z(), -dx, dy, -dz, HatcheryLayout.REACH));
            assertEquals(-1, HatcheryLayout.lookedAt(stand.x(), EYE, stand.z(), dx, dy, dz, .5));
        }
        // The two eggs of a column share one place to stand.
        assertEquals(arc.eggs() / HatcheryLayout.TIERS, stands.size());
        assertEquals(-1, HatcheryLayout.lookedAt(0, EYE, 0, 0, 0, 0, 5));
    }

    /** The upper egg shows whole over the lower one: from the alley in front of it and from the rose's middle. */
    @Test
    void theUpperEggIsNotHiddenByTheLowerOne() {
        Arc arc = HatcheryLayout.arc();
        for (int egg = 0; egg < arc.eggs(); egg++) {
            Slot slot = arc.slot(egg);
            if (slot.tier() == 0) continue;
            Spot stand = HatcheryLayout.stand(egg), region = HatcheryLayout.stand(arc.middle(slot.region()));
            double[][] eyes = {{stand.x(), stand.z()}, {region.x(), region.z()}, {0, 0}, {0, 42}};
            for (double[] eye : eyes)
                for (double fy : new double[] {.05, .3, .6, .95}) {
                    double ty = slot.y() + fy * HatcheryLayout.EGG_HEIGHT;
                    int seen = HatcheryLayout.lookedAt(
                            eye[0], EYE, eye[1], slot.x() - eye[0], ty - EYE, slot.z() - eye[1], 200);
                    assertEquals(egg, seen, "egg " + egg + " at " + fy + " from " + eye[0] + "," + eye[1]);
                }
        }
    }

    @Test
    void regionLandingsLookAtTheirRegionFromTheAlley() {
        Arc arc = HatcheryLayout.arc();
        for (int r = 0; r < arc.regions(); r++) {
            Spot stand = HatcheryLayout.stand(arc.middle(r));
            assertEquals(r, HatcheryLayout.regionAt(stand.x(), stand.z()));
            assertEquals(HatcheryLayout.FRONT - HatcheryLayout.ALLEY + 1, Math.hypot(stand.x(), stand.z()), 1e-9);
            double yaw = Math.toDegrees(Math.atan2(stand.x(), -stand.z())) + 180;
            assertEquals(0, Math.abs(Math.IEEEremainder(yaw - stand.yaw(), 360)), .06, "looks straight at the display");
            for (int egg = arc.first(r); egg < arc.first(r) + arc.eggs(r); egg++) {
                Spot at = HatcheryLayout.stand(egg);
                assertEquals(r, HatcheryLayout.regionAt(at.x(), at.z()), "stand of egg " + egg);
            }
        }
        assertEquals(-1, HatcheryLayout.regionAt(0, 0));
        assertEquals(-1, HatcheryLayout.regionAt(0, 42));
        assertEquals(-1, HatcheryLayout.regionAt(-47, -17), "the training yard is not the hatchery");
        assertEquals(-1, HatcheryLayout.regionAt(0, -60));
    }

    /** The model's foot (pixel 1 of its cube) rests on the slot and its 14 pixel shell ends EGG_HEIGHT higher. */
    @Test
    void theEggModelStandsOnItsSlotAndIsAsTallAsTheLayoutSays() {
        double scale = HatcheryLayout.MODEL_SCALE, origin = HatcheryLayout.MODEL_ORIGIN;
        double foot = origin + (HatcheryLayout.MODEL_FOOT - 8) / 16.0 * scale;
        double top = origin + (HatcheryLayout.MODEL_FOOT + HatcheryLayout.MODEL_PIXELS - 8) / 16.0 * scale;
        assertEquals(0, foot, 1e-6, "the foot rests on the slot");
        assertEquals(HatcheryLayout.EGG_HEIGHT, top, 1e-6, "the shell is EGG_HEIGHT tall");
        assertEquals(HatcheryLayout.EGG_HEIGHT / 2, origin, 1e-6);
    }

    /** The reach filter of lookedAt changes nothing: every egg is still found from its stand. */
    @Test
    void everyEggIsFoundFromItsStandAndNoneFromFarAway() {
        Arc arc = HatcheryLayout.arc();
        for (int egg = 0; egg < arc.eggs(); egg++) {
            Slot slot = arc.slot(egg);
            var stand = HatcheryLayout.stand(egg);
            double ex = stand.x(), ey = stand.y() + HatcheryLayout.EYE, ez = stand.z();
            double dx = slot.x() - ex, dy = slot.y() + HatcheryLayout.EGG_HEIGHT / 2 - ey, dz = slot.z() - ez;
            if (slot.tier() == 0)
                assertEquals(egg, HatcheryLayout.lookedAt(ex, ey, ez, dx, dy, dz, HatcheryLayout.REACH));
            assertEquals(-1, HatcheryLayout.lookedAt(0, HatcheryLayout.EYE, 0, slot.x(), 0, slot.z(), 5));
        }
    }

    /** Regions with other numbers of eggs: every egg gets a place, columns stay equally wide, none is skipped. */
    @Test
    void unevenRegionsKeepEveryEgg() {
        int[][] cases = {{10, 7, 12, 1, 0, 10}, {3}, {9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9}, {}, {0, 0}};
        for (int[] counts : cases) {
            Arc arc = new Arc(counts);
            int total = 0, columns = 0;
            for (int count : counts) {
                total += count;
                columns += (count + 1) / 2;
            }
            assertEquals(total, arc.eggs());
            Set<String> places = new HashSet<>();
            int egg = 0;
            double step = columns == 0 ? 0 : 2 * HatcheryLayout.HALF_SPAN / columns;
            for (int r = 0; r < counts.length; r++) {
                assertEquals(counts[r], arc.eggs(r));
                assertEquals((counts[r] + 1) / 2, arc.columns(r));
                assertEquals(arc.columns(r) * step, arc.edge(r + 1) - arc.edge(r), 1e-9, "width follows the columns");
                for (int n = 0; n < counts[r]; n++, egg++) {
                    Slot slot = arc.slot(egg);
                    assertEquals(r, slot.region());
                    assertEquals(n + 1, arc.number(egg));
                    assertEquals(n / 2, slot.column());
                    assertEquals(n % 2, slot.tier());
                    assertEquals(egg, arc.egg(r, n / 2, n % 2));
                    assertTrue(Math.abs(angle(slot)) < HatcheryLayout.HALF_SPAN);
                    assertTrue(places.add(slot.tier() + ":" + Math.round(angle(slot) * 1e6)), "own place: " + egg);
                    assertEquals(r, arc.regionAt(angle(slot)));
                    // From the alley right in front of it, the egg's middle is what the sight line meets first.
                    double d = Math.hypot(slot.x(), slot.z()), front = HatcheryLayout.FRONT - 1;
                    double ex = slot.x() * front / d, ez = slot.z() * front / d;
                    double ty = slot.y() + HatcheryLayout.EGG_HEIGHT / 2;
                    assertEquals(
                            egg,
                            arc.lookedAt(ex, EYE, ez, slot.x() - ex, ty - EYE, slot.z() - ez, 6),
                            "egg " + egg + " of " + counts.length + " regions can be pointed at");
                }
                // An odd region ends with a single egg in its last column.
                if (counts[r] % 2 == 1) assertEquals(-1, arc.egg(r, arc.columns(r) - 1, 1));
                assertEquals(-1, arc.egg(r, arc.columns(r), 0));
            }
            assertEquals(total, egg);
            assertEquals(total, places.size());
            assertEquals(-1, arc.regionAt(HatcheryLayout.HALF_SPAN + .01));
            if (total == 0) assertEquals(-1, arc.regionAt(0));
        }
        assertThrows(IllegalArgumentException.class, () -> new Arc(new int[] {4, -1}));
    }
}
