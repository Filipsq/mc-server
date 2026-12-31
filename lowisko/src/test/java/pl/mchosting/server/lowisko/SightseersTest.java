package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** People come to look at the fish: more of them to the better ones, never too many, and nobody walks through a wall. */
final class SightseersTest {

    private static final int MINUTE = 1200;

    /** A few houses all over the settlement, from a shed with one fish to a palace. */
    private static final List<Sightseers.Sight> SOME = List.of(
            new Sightseers.Sight(new Plot(0), 1, 150),
            new Sightseers.Sight(new Plot(13), 4, 3_000),
            new Sightseers.Sight(new Plot(14), 7, 14_000),
            new Sightseers.Sight(new Plot(30), 10, 120_000));

    private static Sightseers settlement(long seed, List<Sightseers.Sight> houses) {
        Sightseers all = new Sightseers(new Random(seed), (from, to) -> Optional.of(Walkway.way(from, to)));
        all.look(houses);
        all.fill();
        return all;
    }

    @Test
    void betterFishBringMorePeople() {
        assertEquals(0, Sightseers.wanted(0));
        assertEquals(1, Sightseers.wanted(100), "one little fish");
        int last = 0;
        for (int rate = 0; rate < 200_000; rate += 50) {
            int now = Sightseers.wanted(rate);
            assertTrue(now >= last);
            last = now;
        }
        assertEquals(8, last);
    }

    @Test
    void neverTooManyHoweverManyHousesThereAre() {
        List<Sightseers.Sight> all = IntStream.range(0, Plot.PLACES)
                .mapToObj(
                        number -> new Sightseers.Sight(new Plot(number), 1 + number % Stage.MOST, 200 + number * 2_000))
                .toList();
        Map<Plot, Integer> share = Sightseers.share(all);
        assertEquals(
                Sightseers.MOST - Sightseers.STROLLERS,
                share.values().stream().mapToInt(count -> count).sum());
        assertTrue(share.containsKey(new Plot(Plot.PLACES - 1)), "nobody goes to the best aquarium");
        // With fewer houses everybody has a visitor before somebody has many.
        Map<Plot, Integer> few = Sightseers.share(all.subList(0, 20));
        assertEquals(20, few.size());
        Sightseers people = settlement(3, all);
        for (int tick = 0; tick < 10 * MINUTE; tick++) {
            people.tick();
            assertTrue(people.guests().size() <= Sightseers.MOST);
        }
    }

    @Test
    void withoutFishOnlyAFewStrollOverTheMarket() {
        Sightseers people = settlement(1, List.of());
        for (int tick = 0; tick < 5 * MINUTE; tick++) {
            people.tick();
            // Some are on the way home while others come already.
            assertTrue(people.guests().size() <= 2 * Sightseers.STROLLERS);
            people.guests().forEach(guest -> assertTrue(guest.sees().isEmpty()));
        }
        assertFalse(people.guests().isEmpty());
    }

    @Test
    void nobodyWalksThroughWallsOrOverWater() {
        Sightseers people = settlement(7, SOME);
        Map<Sightseers.Guest, double[]> last = new HashMap<>();
        for (int tick = 0; tick < 30 * MINUTE; tick++) {
            people.tick();
            for (Sightseers.Guest guest : people.guests()) {
                double[] before = last.put(guest, new double[] {guest.x, guest.z});
                assertTrue(
                        before == null || Math.hypot(guest.x - before[0], guest.z - before[1]) < 0.15,
                        guest.who + " jumps");
                assertTrue(
                        Walkway.cost(guest.x, guest.z) > 0
                                || Math.hypot(guest.x - Portals.LEAVES.x(), guest.z - Portals.LEAVES.z()) < 3
                                || deck(guest.x, guest.z),
                        guest.who + " is at " + guest.x + " " + guest.z);
            }
        }
    }

    /** Whether a place is one where people may walk on the plot of one of the houses. */
    private static boolean deck(double x, double z) {
        return SOME.stream().anyMatch(house -> {
            Plot plot = house.plot();
            for (double atX = 0.5 - Plot.WIDE; atX < Plot.WIDE + 1; atX++) {
                for (double atZ = Plot.FRONT - 1.5; atZ < Plot.BACK; atZ++) {
                    double worldX = plot.worldX(atX, atZ) - Lagoon.FIRST;
                    double worldZ = plot.worldZ(atX, atZ);
                    if (Math.abs(worldX - x) <= 0.5
                            && Math.abs(worldZ - z) <= 0.5
                            && Terrace.of(house.stage()).cost(atX, atZ) > 0) {
                        return true;
                    }
                }
            }
            return false;
        });
    }

    /** Whoever stands at their house for a while sees what they were promised, and always other people. */
    @Test
    void somebodyAlwaysStandsBeforeTheGlass() {
        List<Double> average = new ArrayList<>();
        for (Sightseers.Sight house : SOME) {
            Sightseers people = settlement(5, SOME);
            double x = house.plot().worldX(0.5, 0) - Lagoon.FIRST;
            double z = house.plot().worldZ(0.5, 0);
            int ticks = 60 * MINUTE;
            long stood = 0;
            Set<Sightseers.Guest> seen = new HashSet<>();
            for (int tick = 0; tick < ticks; tick++) {
                people.guests().forEach(guest -> guest.far = Math.hypot(guest.x - x, guest.z - z) > 60);
                people.tick();
                for (Sightseers.Guest guest : people.guests()) {
                    if (guest.sees()
                            .filter(sight -> sight.plot().equals(house.plot()))
                            .isPresent()) {
                        stood++;
                        seen.add(guest);
                    }
                }
            }
            double mean = stood / (double) ticks;
            average.add(mean);
            int wanted = Sightseers.wanted(house.rate());
            assertTrue(mean > wanted * 0.6, house + ": " + mean + " of " + wanted);
            assertTrue(mean < wanted + 0.6, house + ": " + mean + " of " + wanted);
            assertTrue(seen.size() > 15 * wanted, house + ": always the same " + seen.size());
        }
        assertEquals(average.stream().sorted().toList(), average, "better fish have more visitors");
    }

    @Test
    void nobodyStaysOnTheDeckOfAHouseThatIsBuiltAnew() {
        Sightseers people = settlement(9, SOME);
        for (int tick = 0; tick < 2 * MINUTE; tick++) {
            people.tick();
        }
        Sightseers.Sight palace = SOME.getLast();
        List<Sightseers.Sight> others = SOME.subList(0, SOME.size() - 1);
        people.look(others);
        assertFalse(people.chased().isEmpty());
        for (int tick = 0; tick < 5 * MINUTE; tick++) {
            for (Sightseers.Guest guest : people.guests()) {
                Harbour.Spot spot =
                        palace.plot().spot((int) Math.floor(guest.x) + Lagoon.FIRST, 0, (int) Math.floor(guest.z));
                assertFalse(
                        Math.abs(spot.x()) <= Plot.WIDE && spot.z() >= -1 && spot.z() < Plot.BACK,
                        guest.who + " is still there: " + spot + " after " + tick);
            }
            people.tick();
        }
    }

    @Test
    void everyAquariumHasRoomForAllWhoCome() {
        for (int stage = 1; stage <= Stage.MOST; stage++) {
            List<Terrace.Stand> stands = Terrace.of(stage).stands;
            assertTrue(stands.size() >= (stage == 1 ? 5 : stage < 4 ? 6 : 8), stage + ": " + stands.size());
            for (Terrace.Stand one : stands) {
                assertTrue(one.at().z() > 0, "on the way to the house: " + stage + " " + one);
                for (Terrace.Stand other : stands) {
                    assertTrue(
                            one == other
                                    || one.at().away(other.at().x(), other.at().z()) > 1.4,
                            "stage " + stage + ": " + one + " and " + other);
                }
            }
        }
    }

    @Test
    void theSightsOfTheMarketAreOnFreeGround() {
        for (Terrace.Stand sight : Sightseers.SIGHTS) {
            assertTrue(Walkway.cost(sight.at().x(), sight.at().z()) > 0, sight.toString());
            for (Isle.Stand seller : Lagoon.stands(0)) {
                assertTrue(
                        sight.at().away(seller.x() - Lagoon.FIRST, seller.z()) > 4,
                        sight + " is before " + seller.role());
            }
        }
    }
}
