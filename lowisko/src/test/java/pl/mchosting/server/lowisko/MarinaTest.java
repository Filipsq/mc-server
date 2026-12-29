package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntPredicate;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The harbour of a settlement: room for every boat, and from the gate all of them come to every place. */
final class MarinaTest {

    private static final int WIDE = 100;

    /** Where a boat touches something, from the middle of the settlement; looked up once. */
    private static final boolean[][] LAND = land();

    private static boolean[][] land() {
        boolean[][] land = new boolean[2 * WIDE + 1][2 * WIDE + 1];
        for (int x = -WIDE; x <= WIDE; x++) {
            for (int z = -WIDE; z <= WIDE; z++) {
                land[x + WIDE][z + WIDE] = !Lagoon.harbour(Lagoon.FIRST + x, z) || !floats(Lagoon.FIRST + x, z);
            }
        }
        return land;
    }

    /** The rule of {@link Depths}: water, and nothing in the way close above it. */
    private static boolean floats(int x, int z) {
        String water = HarbourTest.at(x, Harbour.SEA, z);
        boolean free = water.equals("water") || water.equals("seagrass");
        for (int y = Harbour.SEA + 1; y <= Harbour.SEA + 3; y++) {
            free &= HarbourTest.free(x, y, z);
        }
        return free;
    }

    private static boolean land(int x, int z) {
        return Math.abs(x) > WIDE || Math.abs(z) > WIDE || LAND[x + WIDE][z + WIDE];
    }

    @Test
    void everyHouseHasItsOwnBerthAndSomeAreForGuests() {
        assertTrue(Marina.BERTHS.size() >= Plot.PLACES + 4, "places for boats: " + Marina.BERTHS.size());
        for (int number = 0; number < Marina.BERTHS.size(); number++) {
            assertEquals(number, Marina.BERTHS.get(number).number());
        }
        for (Berth one : Marina.BERTHS) {
            for (Berth other : Marina.BERTHS) {
                if (one.number() < other.number()) {
                    double x = Math.abs(middleX(one) - middleX(other)) - (sizeX(one) + sizeX(other)) / 2;
                    double z = Math.abs(middleZ(one) - middleZ(other)) - (sizeZ(one) + sizeZ(other)) / 2;
                    assertTrue(x >= 0 || z >= 0, "berths " + one.label() + " and " + other.label() + " overlap");
                }
            }
        }
    }

    private static double middleX(Berth berth) {
        return berth.x() + berth.outX() * Berth.LONG / 2;
    }

    private static double middleZ(Berth berth) {
        return berth.z() + berth.outZ() * Berth.LONG / 2;
    }

    private static double sizeX(Berth berth) {
        return berth.outX() == 0 ? Berth.WIDE : Berth.LONG;
    }

    private static double sizeZ(Berth berth) {
        return berth.outX() == 0 ? Berth.LONG : Berth.WIDE;
    }

    @Test
    void theCrewStepsAshoreOnFirmGround() {
        Set<HarbourTest.Stand> reach = HarbourTest.reach(Lagoon.FIRST + 0.5, Harbour.DECK + 1, Marina.NORTH - 1.5, 260);
        for (Berth berth : Marina.BERTHS) {
            int x = Lagoon.FIRST + (int) Math.floor(berth.shoreX());
            int z = (int) Math.floor(berth.shoreZ());
            assertTrue(
                    reach.contains(new HarbourTest.Stand(x, z, Harbour.DECK + 1)),
                    "from berth " + berth.label() + " nobody gets to the market");
        }
        assertEquals(Marina.BERTHS.size(), Marina.docks(2).size());
        assertEquals(
                Lagoon.middle(2) + Marina.BERTHS.getFirst().shoreX(),
                Marina.docks(2).getFirst().x());
    }

    /** Masts are ten blocks high. Over a berth hang only leaves of the palms on the quay. */
    @Test
    void nothingHangsOverTheWater() {
        List<String> wrong = new ArrayList<>();
        for (int x = -Marina.HALF; x <= Marina.HALF; x++) {
            for (int z = Marina.NORTH; z <= Marina.GATE_Z + 1; z++) {
                if (!Marina.water(x, z) || LAND[x + WIDE][z + WIDE]) {
                    continue;
                }
                for (int y = Harbour.SEA + 4; y <= Harbour.SEA + 11; y++) {
                    String block = HarbourTest.at(Lagoon.FIRST + x, y, z);
                    if (!block.equals("air") && !block.contains("_leaves")) {
                        wrong.add(block + " at " + x + " " + y + " " + z);
                    }
                }
            }
        }
        assertTrue(
                wrong.isEmpty(), wrong.size() + ": " + wrong.stream().limit(9).toList());
    }

    @ParameterizedTest
    @EnumSource
    void everyBoatComesFromTheGateToEveryBerthAndTouchesNothing(Boat boat) {
        BoatLook look = BoatLook.of(boat);
        List<String> wrong = new ArrayList<>();
        int longest = 0;
        for (Berth berth : Marina.BERTHS) {
            Hull hull = new Hull(look.length(), look.width(), MarinaTest::land, Marina.START_X, Marina.START_Z, 180);
            assertTrue(hull.afloat(), "there is no room behind the gate");
            int ticks = 0;
            double hit = 0;
            // The turn of a boat without anything fitted to it, see Boats.tune.
            double turn = 6.4 - look.length() * 0.32;
            while (!Pilot.near(berth, hull.x(), hull.z()) && ticks < 3000) {
                double[] next = Marina.ahead(hull.x(), hull.z(), berth).getFirst();
                double yaw = Math.toDegrees(Math.atan2(hull.x() - next[0], next[1] - hull.z()));
                hull.sail(Hull.Helm.ahead(yaw), Math.min(Pilot.CALM, boat.speed / 20), turn, false, Optional.empty());
                hit = Math.max(hit, hull.bump());
                ticks++;
            }
            if (hit > 0) {
                wrong.add("hits something on the way to " + berth.label());
            }
            Glide glide = new Glide(
                    berth,
                    look.length(),
                    new Glide.Pose(hull.x(), hull.z(), hull.yaw()),
                    hull.aheadX() * hull.ahead(),
                    hull.aheadZ() * hull.ahead());
            double fastest = 0;
            double spin = 0;
            boolean dry = false;
            while (!glide.done()) {
                Glide.Pose pose = glide.next();
                fastest = Math.max(fastest, Math.hypot(pose.x() - hull.x(), pose.z() - hull.z()));
                spin = Math.max(spin, Math.abs(Math.IEEEremainder(pose.yaw() - hull.yaw(), 360)));
                hull.lead(pose.x(), pose.z(), pose.yaw());
                dry |= !hull.afloat();
                ticks++;
            }
            if (dry) {
                wrong.add("goes over land into " + berth.label());
            }
            if (fastest > 1 || spin > 8) {
                wrong.add("jerks into " + berth.label() + ": " + fastest + " blocks, " + spin + " degrees");
            }
            assertEquals(berth.boatX(look.length()), hull.x(), 1e-6);
            assertEquals(berth.boatZ(look.length()), hull.z(), 1e-6);
            assertEquals(0, Math.IEEEremainder(berth.yaw() - hull.yaw(), 360), 1e-4, "the bow looks to the water");
            longest = Math.max(longest, ticks);
        }
        assertTrue(wrong.isEmpty(), wrong.size() + " with " + boat + ": " + wrong);
        assertTrue(longest < 20 * 45, boat + " needs " + longest / 20 + " seconds to the last berth");
    }

    /** The first press of W after a while on land leads out of the berth and not into the quay. */
    @ParameterizedTest
    @EnumSource
    void everyBoatGetsOutAgainThroughTheGate(Boat boat) {
        BoatLook look = BoatLook.of(boat);
        double turn = 6.4 - look.length() * 0.32;
        for (Berth berth : Marina.BERTHS) {
            Glide.Pose pose = Glide.berthed(berth, look.length());
            Hull hull = new Hull(look.length(), look.width(), MarinaTest::land, pose.x(), pose.z(), pose.yaw());
            assertTrue(hull.afloat(), boat + " does not fit into " + berth.label());
            while (Math.hypot(hull.x() - pose.x(), hull.z() - pose.z()) < 10) {
                hull.sail(Hull.Helm.ahead(berth.yaw()), boat.speed / 20, turn, false, Optional.empty());
                assertEquals(0, hull.bump(), boat + " hits something in front of " + berth.label());
            }
        }
        // Out of the canal there is a bit of water behind the gate, so that a boat really goes through it.
        Hull hull = new Hull(look.length(), look.width(), MarinaTest::land, 0.5, 50, 0);
        for (int tick = 0; tick < 400 && hull.z() < Marina.GATE_Z + 1; tick++) {
            hull.sail(Hull.Helm.ahead(0), boat.speed / 20, turn, false, Optional.empty());
        }
        assertTrue(hull.z() >= Marina.GATE_Z + 1, boat + " does not get through the gate: " + hull.z());
    }

    /** The golden arrows of the lessons lead a small boat out of every berth and through the gate. */
    @ParameterizedTest
    @EnumSource(names = {"TRATWA", "LODZ"})
    void whoeverFollowsTheArrowsGetsOutOfTheHarbour(Boat boat) {
        BoatLook look = BoatLook.of(boat);
        double turn = 6.4 - look.length() * 0.32;
        for (Berth berth : Marina.BERTHS) {
            Glide.Pose pose = Glide.berthed(berth, look.length());
            Hull hull = new Hull(look.length(), look.width(), MarinaTest::land, pose.x(), pose.z(), pose.yaw());
            int ticks = 0;
            for (; ticks < 20 * 60 && hull.z() < Marina.GATE_Z + 1; ticks++) {
                Vector here = new Vector(hull.x(), 0, hull.z());
                List<Vector> way = new ArrayList<>(List.of(here));
                Marina.out(hull.x(), hull.z()).forEach(corner -> way.add(new Vector(corner[0], 0, corner[1])));
                Vector next = way.get(Arrows.next(here, way));
                double yaw = Math.toDegrees(Math.atan2(hull.x() - next.getX(), next.getZ() - hull.z()));
                hull.sail(Hull.Helm.ahead(yaw), boat.speed / 20, turn, false, Optional.empty());
                assertEquals(0, hull.bump(), boat + " hits something on the way from " + berth.label());
            }
            assertTrue(hull.z() >= Marina.GATE_Z + 1, boat + " does not get out from " + berth.label());
        }
    }

    // ---------------------------------------------------------------- who gets which berth

    private static final IntPredicate NOBODY = number -> false;

    @Test
    void everybodyGetsTheBerthOfTheirHouse() {
        Moorings moorings = new Moorings();
        for (int i = 0; i < Plot.PLACES; i++) {
            Berth berth = moorings.take(new UUID(1, i), 0, i, number -> number < Plot.PLACES, 0, 55)
                    .orElseThrow();
            assertEquals(i, berth.number());
        }
        assertEquals(Plot.PLACES, moorings.taken(0));
        assertEquals(0, moorings.taken(1));
        for (int i = 0; i < 4; i++) {
            Berth guest = moorings.take(new UUID(2, i), 0, -1, number -> number < Plot.PLACES, 0, 55)
                    .orElseThrow();
            assertTrue(guest.number() >= Plot.PLACES, "a guest in the berth of house " + guest.label());
        }
        assertTrue(moorings.take(new UUID(3, 0), 0, -1, NOBODY, 0, 55).isEmpty(), "the harbour is full");
        assertTrue(moorings.take(new UUID(3, 0), 1, -1, NOBODY, 0, 55).isPresent(), "but not the next one");
    }

    @Test
    void aGuestGetsTheNearestBerthThatNobodyWants() {
        Moorings moorings = new Moorings();
        UUID guest = new UUID(1, 1);
        Berth berth =
                moorings.take(guest, 0, -1, number -> number % 2 == 0, 40, 30).orElseThrow();
        assertEquals(1, berth.number() % 2);
        double away = Math.hypot(berth.laneX() - 40, berth.laneZ() - 30);
        for (Berth other : Marina.BERTHS) {
            if (other.number() % 2 == 1) {
                assertTrue(Math.hypot(other.laneX() - 40, other.laneZ() - 30) >= away);
            }
        }
        assertEquals(berth, moorings.take(guest, 0, 3, NOBODY, -40, 0).orElseThrow(), "it stays the same");
        Berth next =
                moorings.take(new UUID(1, 2), 0, berth.number(), NOBODY, 0, 0).orElseThrow();
        assertFalse(next.equals(berth), "two boats in one berth");
        moorings.release(guest);
        assertTrue(moorings.of(guest).isEmpty());
        assertEquals(
                berth,
                moorings.take(new UUID(1, 3), 0, berth.number(), NOBODY, 0, 0).orElseThrow());
    }
}
