package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The berths of a settlement: room for every boat, and from each of them a free way to the sea and back. */
final class MarinaTest {

    private static final int WIDE = 200;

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

    /** What is written on a house and what one says about its berth: they count from one. */
    private static String label(Berth berth) {
        return "" + (berth.number() + 1);
    }

    @Test
    void everyHouseHasItsOwnBerthAndSomeAreForGuests() {
        assertTrue(Marina.BERTHS.size() >= Plot.PLACES + 20, "places for boats: " + Marina.BERTHS.size());
        for (int number = 0; number < Marina.BERTHS.size(); number++) {
            assertEquals(number, Marina.BERTHS.get(number).number());
        }
        for (Berth one : Marina.BERTHS) {
            for (Berth other : Marina.BERTHS) {
                if (one.number() < other.number()) {
                    double x = Math.abs(middleX(one) - middleX(other)) - (sizeX(one) + sizeX(other)) / 2;
                    double z = Math.abs(middleZ(one) - middleZ(other)) - (sizeZ(one) + sizeZ(other)) / 2;
                    assertTrue(x >= 0 || z >= 0, "berths " + label(one) + " and " + label(other) + " overlap");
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

    /** Whoever lives in the outer street has the boat right behind the house: a few steps, and not half the settlement. */
    @Test
    void theBoatsOfTheOuterStreetLieBehindTheHouses() {
        for (int number = 0; number < Plot.PLACES; number++) {
            Plot plot = new Plot(number);
            Berth berth = Marina.BERTHS.get(number);
            assertEquals(!plot.firstRow(), Marina.behind(berth), "house " + plot.label());
            if (!plot.firstRow()) {
                double x = Lagoon.FIRST + berth.shoreX();
                assertTrue(plot.near(x, berth.shoreZ(), 0), "the captain of " + plot.label() + " is not at home");
                assertTrue(Math.hypot(berth.shoreX() - berth.x(), berth.shoreZ() - berth.z()) < 6);
            }
        }
    }

    @Test
    void theCrewStepsAshoreOnFirmGround() {
        Set<HarbourTest.Stand> reach = HarbourTest.reach(Lagoon.FIRST + 0.5, Harbour.DECK + 1, Marina.NORTH - 1.5, 400);
        for (Berth berth : Marina.BERTHS) {
            int x = Lagoon.FIRST + (int) Math.floor(berth.shoreX());
            int z = (int) Math.floor(berth.shoreZ());
            if (Marina.behind(berth)) {
                // From there it goes through the house, see HouseTest.
                assertTrue(HarbourTest.at(x, Harbour.DECK, z).endsWith("_planks"), label(berth));
                assertTrue(HarbourTest.free(x, Harbour.DECK + 1, z) && HarbourTest.free(x, Harbour.DECK + 2, z));
                continue;
            }
            assertTrue(
                    reach.contains(new HarbourTest.Stand(x, z, Harbour.DECK + 1)),
                    "from berth " + label(berth) + " nobody gets to the market");
        }
        List<Isle.Dock> docks = Marina.docks(2);
        assertEquals(
                Marina.BERTHS.stream().filter(berth -> !Marina.behind(berth)).count(), docks.size());
        assertEquals(
                Lagoon.middle(2) + Marina.BERTHS.getFirst().shoreX(),
                docks.getFirst().x());
    }

    /** Masts are ten blocks high. Over a berth hang only leaves of the palms on the quay. */
    @Test
    void nothingHangsOverTheWater() {
        List<String> wrong = new ArrayList<>();
        for (int x = -WIDE; x <= WIDE; x++) {
            for (int z = -WIDE; z <= WIDE; z++) {
                if (!Marina.sailed(x, z) || LAND[x + WIDE][z + WIDE]) {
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

    /** The turn of a boat without anything fitted to it, see Boats.tune. */
    private static double turn(BoatLook look) {
        return 6.4 - look.length() * 0.32;
    }

    private static Hull hull(BoatLook look, Glide.Pose pose) {
        return new Hull(look.length(), look.width(), MarinaTest::land, pose.x(), pose.z(), pose.yaw());
    }

    /** Whoever only holds W is on the sea a few seconds later and touches nothing on the way. */
    @ParameterizedTest
    @EnumSource
    void everyBoatIsOnTheSeaAfterAFewSeconds(Boat boat) {
        BoatLook look = BoatLook.of(boat);
        for (Berth berth : Marina.BERTHS) {
            Hull hull = hull(look, Glide.berthed(berth, look.length()));
            assertTrue(hull.afloat(), boat + " does not fit into " + label(berth));
            assertFalse(berth.left(hull.x(), hull.z()), boat + " has left before it sets off");
            int ticks = 0;
            while (!berth.left(hull.x(), hull.z())) {
                hull.sail(Hull.Helm.ahead(berth.yaw()), boat.speed / 20, turn(look), false, Optional.empty());
                assertEquals(0, hull.bump(), boat + " hits something in front of " + label(berth));
                ticks++;
                assertTrue(ticks < 20 * 9, boat + " needs too long from " + label(berth));
            }
            assertTrue(ticks > 20, boat + " is gone before anybody has seen that it sails: " + ticks);
        }
    }

    /** Whoever has turned the boat in front of its berth and does not want to go is brought back, over water and without a jerk. */
    @ParameterizedTest
    @EnumSource
    void everyBoatGetsBackFromWhereverItIs(Boat boat) {
        BoatLook look = BoatLook.of(boat);
        List<String> wrong = new ArrayList<>();
        int longest = 0;
        int ways = 0;
        for (Berth berth : Marina.BERTHS) {
            for (double out = berth.out(berth.boatX(look.length()), berth.boatZ(look.length())) + 1;
                    out < Berth.LINE;
                    out += 2.5) {
                for (double aside = -4; aside <= 4; aside += 2) {
                    for (int yaw : new int[] {0, 25, -25, 45, 90, 135, 180, 225, 270, 315}) {
                        double[] at = berth.at(out);
                        Glide.Pose from = new Glide.Pose(
                                at[0] + berth.outZ() * aside, at[1] + berth.outX() * aside, berth.yaw() + yaw);
                        Hull hull = hull(look, from);
                        if (!hull.afloat()) {
                            continue;
                        }
                        String where = label(berth) + " from " + out + " " + aside + " " + yaw;
                        Glide glide = new Glide(berth, look.length(), from, 0, 0);
                        if (!new Glide(berth, look.length(), from, 0, 0).clear(hull(look, from), 0)) {
                            // It is put there at once. Whoever has steered straight ahead never sees that.
                            if (Math.abs(aside) < 1 && Math.abs(yaw) < (Marina.behind(berth) ? 30 : 12)) {
                                wrong.add("does not get back into " + where);
                            }
                            continue;
                        }
                        ways++;
                        double fastest = 0;
                        double spin = 0;
                        boolean dry = false;
                        while (!glide.done()) {
                            Glide.Pose pose = glide.next();
                            fastest = Math.max(fastest, Math.hypot(pose.x() - hull.x(), pose.z() - hull.z()));
                            spin = Math.max(spin, Math.abs(Math.IEEEremainder(pose.yaw() - hull.yaw(), 360)));
                            hull.lead(pose.x(), pose.z(), pose.yaw());
                            dry |= !hull.afloat();
                        }
                        if (dry) {
                            wrong.add("goes over land into " + where);
                        }
                        if (fastest > 1 || spin > 8) {
                            wrong.add("jerks into " + where + ": " + fastest + " blocks, " + spin + " degrees");
                        }
                        assertEquals(berth.boatX(look.length()), hull.x(), 1e-6);
                        assertEquals(berth.boatZ(look.length()), hull.z(), 1e-6);
                        assertEquals(0, Math.IEEEremainder(berth.yaw() - hull.yaw(), 360), 1e-4, "the bow looks out");
                        longest = Math.max(longest, glide.length());
                    }
                }
            }
        }
        assertTrue(
                wrong.isEmpty(),
                wrong.size() + " with " + boat + ": " + wrong.stream().limit(20).toList());
        assertTrue(longest < 20 * 9, boat + " needs " + longest / 20 + " seconds back");
        assertTrue(ways > 1000, boat + " gets back from only " + ways + " places");
    }

    /** The first ones who change their mind have not even turned the boat: it goes straight back. */
    @Test
    void aBoatThatHasOnlyJustSetOffGoesStraightBack() {
        Berth berth = Marina.BERTHS.get(20);
        double[] at = berth.at(9);
        Glide glide = new Glide(berth, 6, new Glide.Pose(at[0], at[1], berth.yaw() + 3), 0, 0);
        double farthest = 0;
        while (!glide.done()) {
            Glide.Pose pose = glide.next();
            farthest = Math.max(farthest, berth.out(pose.x(), pose.z()));
        }
        assertTrue(farthest < 10.5, "it goes out first, to " + farthest);
    }

    // ---------------------------------------------------------------- who gets which berth

    @Test
    void everybodyGetsTheBerthOfTheirHouse() {
        Moorings moorings = new Moorings();
        for (int i = 0; i < Plot.PLACES; i++) {
            Berth berth = moorings.take(new UUID(1, i), 0, i, 0, 55).orElseThrow();
            assertEquals(i, berth.number());
        }
        assertEquals(Plot.PLACES, moorings.taken(0));
        assertEquals(0, moorings.taken(1));
        for (int i = Plot.PLACES; i < Marina.BERTHS.size(); i++) {
            Berth guest = moorings.take(new UUID(2, i), 0, -1, 0, 55).orElseThrow();
            assertTrue(guest.number() >= Plot.PLACES, "a guest in the berth of house " + label(guest));
        }
        assertTrue(moorings.take(new UUID(3, 0), 0, -1, 0, 55).isEmpty(), "the harbour is full");
        assertTrue(moorings.take(new UUID(3, 0), 1, -1, 0, 55).isPresent(), "but not the next one");
    }

    /** A guest never takes the place of somebody who is away: their boat has to have room as soon as they come home. */
    @Test
    void aGuestGetsTheNearestBerthForGuests() {
        Moorings moorings = new Moorings();
        UUID guest = new UUID(1, 1);
        Berth berth = moorings.take(guest, 0, -1, 40, 30).orElseThrow();
        assertTrue(berth.number() >= Plot.PLACES);
        double away = Math.hypot(berth.x() - 40, berth.z() - 30);
        for (Berth other : Marina.BERTHS.subList(Plot.PLACES, Marina.BERTHS.size())) {
            assertTrue(Math.hypot(other.x() - 40, other.z() - 30) >= away);
        }
        assertEquals(berth, moorings.take(guest, 0, 3, -40, 0).orElseThrow(), "it stays the same");
        Berth next = moorings.take(new UUID(1, 2), 0, -1, 40, 30).orElseThrow();
        assertFalse(next.equals(berth), "two boats in one berth");
        moorings.release(guest);
        assertTrue(moorings.of(guest).isEmpty());
        assertEquals(berth, moorings.take(new UUID(1, 3), 0, -1, 40, 30).orElseThrow());
    }
}
