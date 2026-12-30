package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Where a boat comes up that its owner puts into the water, on the real map. */
class SlipwayTest {

    /** Blocks from the eyes to a boat that somebody can still click at, see {@link Boats}. */
    private static final double ARM = 6;

    private static Slipway slipway(Boat boat) {
        return new Slipway(boat, TrackTest::land, hull -> true);
    }

    /** The piers of the islands a boat is built for, and the landings of the archipelago. */
    private static List<Isle.Dock> docks(Boat boat) {
        return Sea.docks(0).stream()
                .filter(dock -> dock.island() == null || boat.sails(dock.island().water))
                .toList();
    }

    private static String name(Isle.Dock dock) {
        return dock.island() == null
                ? "the landing at " + dock.boatX() + " " + dock.boatZ()
                : dock.island().id();
    }

    @ParameterizedTest
    @EnumSource
    void atEveryPierEveryBoatComesUpWithinReachAndSailsOut(Boat boat) {
        for (Isle.Dock dock : docks(boat)) {
            Hull hull = slipway(boat)
                    .beside(dock.x(), dock.z(), dock.yaw(), Sea.docks(0))
                    .orElseThrow(() -> new AssertionError(boat + " does not fit at " + name(dock)));
            assertTrue(hull.afloat(), boat + " " + name(dock));
            assertTrue(hull.over(dock.x(), dock.z(), Slipway.REACH), boat + " is too far from " + name(dock));
            assertTrue(
                    clicks(boat, hull, dock.x(), dock.y() - Vessel.WATER + 1.62, dock.z()) > 2.5,
                    boat + " cannot be clicked at " + name(dock));
            double x = hull.x();
            double z = hull.z();
            for (int tick = 0; tick < 200; tick++) {
                hull.sail(Hull.Helm.ahead(hull.yaw()), boat.speed / 20, 3, false, Optional.empty());
            }
            assertTrue(Math.hypot(hull.x() - x, hull.z() - z) > 25, boat + " does not get away from " + name(dock));
        }
    }

    /** Blocks along the boat that somebody reaches with a click from where they stand. */
    private static double clicks(Boat boat, Hull hull, double x, double eye, double z) {
        BoatLook look = BoatLook.of(boat);
        double reached = 0;
        for (double ahead = -look.length() / 2; ahead <= look.length() / 2; ahead += 0.1) {
            Vector3d from = new Vector3d(x, eye, z);
            Vector3d way = new Vector3d(
                            hull.x() + hull.aheadX() * ahead, look.rail() / 2, hull.z() + hull.aheadZ() * ahead)
                    .sub(from)
                    .normalize();
            reached += hull.seen(from, way, look.rail()).orElse(99) <= ARM ? 0.1 : 0;
        }
        return reached;
    }

    /** Nobody wants to swim to their boat: on a beach it comes as near as at a pier, unless the water is too narrow for it. */
    @Test
    void onTheShoresOfTheIslandsItComesUpBesideItsOwner() {
        List<String> wrong = new ArrayList<>();
        int all = 0;
        int far = 0;
        for (Island island : Island.values()) {
            for (Boat boat : List.of(Boat.TRATWA, Boat.KUTER, Boat.FREGATA)) {
                if (!boat.sails(island.water)) {
                    continue;
                }
                for (int degrees = 0; degrees < 360; degrees += 10) {
                    double angle = Math.toRadians(degrees);
                    double away = 118;
                    while (away > 10
                            && !TrackTest.land((int) Math.floor(island.x + Math.cos(angle) * away), (int)
                                    Math.floor(island.z + Math.sin(angle) * away))) {
                        away--;
                    }
                    double x = island.x + Math.cos(angle) * (away - 1);
                    double z = island.z + Math.sin(angle) * (away - 1);
                    double yaw = Math.toDegrees(Math.atan2(-Math.cos(angle), Math.sin(angle)));
                    all++;
                    Optional<Hull> beside = slipway(boat).beside(x, z, yaw, List.of());
                    if (beside.isEmpty()) {
                        far++;
                    }
                    Optional<Hull> place = beside.or(() -> slipway(boat).away(x, z, yaw, List.of()));
                    if (place.isEmpty()) {
                        wrong.add(boat + " " + island + " " + degrees);
                    } else {
                        assertTrue(place.get().afloat());
                    }
                }
            }
        }
        assertTrue(wrong.isEmpty(), wrong.toString());
        assertTrue(far <= all / 20, far + " of " + all + " are too far away");
    }

    @Test
    void aSecondBoatFindsAPlaceBesideTheFirst() {
        for (Boat boat : Boat.values()) {
            for (Isle.Dock dock : docks(boat)) {
                List<Hull> lie = new ArrayList<>();
                double length = BoatLook.of(boat).length();
                for (int i = 0; i < 3; i++) {
                    Hull next = new Slipway(
                                    boat,
                                    TrackTest::land,
                                    hull -> lie.stream()
                                            .allMatch(
                                                    one -> Math.hypot(one.x() - hull.x(), one.z() - hull.z()) > length))
                            .pier(dock.x(), dock.z(), Sea.docks(0))
                            .orElseThrow(() -> new AssertionError("no room for " + boat + " at " + name(dock)));
                    lie.add(next);
                }
                assertEquals(3, lie.size());
            }
        }
    }

    /** Friends who all want their boat at the end of the same pier, a step from each other. */
    @Test
    void aCrowdAtOnePierGetsItsBoatsRightThere() {
        double[][] crowd = {{-36.8, 1}, {-38.4, 1.3}, {-38.4, 0.5}, {-37.3, 0.6}, {-38, 3}, {-38, -1}};
        for (Boat boat : List.of(Boat.TRATWA, Boat.SKUTER, Boat.KUTER, Boat.FREGATA)) {
            List<Hull> lie = new ArrayList<>();
            int beside = 0;
            int around = 0;
            for (double[] who : crowd) {
                Slipway slipway = new Slipway(
                        boat, TrackTest::land, hull -> lie.stream().noneMatch(one -> one.near(hull, Slipway.BESIDE)));
                Optional<Hull> near = slipway.beside(who[0], who[1], 90, Sea.docks(0));
                beside += near.isPresent() ? 1 : 0;
                Hull hull = near.or(() -> slipway.away(who[0], who[1], 90, Sea.docks(0)))
                        .orElseThrow();
                assertTrue(hull.afloat());
                assertTrue(
                        lie.stream().noneMatch(one -> one.near(hull, Slipway.BESIDE)), boat + " comes up in another");
                around += hull.over(who[0], who[1], 10) ? 1 : 0;
                lie.add(hull);
            }
            assertTrue(beside > 0, "nobody can step into " + boat + " at once");
            assertTrue(around >= 4, boat + ": only " + around + " of 6 are nearer than a pier");
        }
    }

    @Test
    void inTheMiddleOfAnIslandThereIsNoWater() {
        Hull.Land land = (x, z) -> true;
        Slipway slipway = new Slipway(Boat.TRATWA, land, hull -> true);
        assertTrue(slipway.beside(0, 0, 0, List.of()).isEmpty());
        assertTrue(slipway.away(0, 0, 0, List.of()).isEmpty());
        assertTrue(slipway.pier(500, 0, Sea.docks()).isEmpty(), "every pier is too far away");
    }

    @Test
    void theWordsAboutANewBoatAreTrue() {
        assertEquals(Delivery.ABOARD, Delivery.of(true, false, true));
        assertEquals(Delivery.ABOARD, Delivery.of(true, true, true));
        assertEquals(Delivery.PIER, Delivery.of(false, false, true));
        assertEquals(Delivery.BERTH, Delivery.of(false, true, true));
        assertEquals(Delivery.HAND, Delivery.of(false, false, false));
        assertEquals(Delivery.HAND, Delivery.of(false, true, false));
        for (Delivery way : Delivery.values()) {
            assertTrue(Texts.width(way.words, false) * 2 <= Texts.SCREEN, "too long for the screen: " + way.words);
            assertEquals(way == Delivery.PIER, way.words.contains("pomoście"), "only one of them is at the pier");
        }
    }
}
