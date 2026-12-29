package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** What only one boat can do. */
class TraitTest {

    private static final Hull.Land SEA = (x, z) -> false;

    @Test
    void aLeapIsOneSmoothArcAndNeedsARest() {
        Leap leap = new Leap();
        assertEquals(0, leap.rest());
        assertTrue(leap.tick(true));
        double before = 0;
        double way = Double.NaN;
        double most = 0;
        for (int i = 1; i < Leap.AIR; i++) {
            assertFalse(leap.tick(true), "not again in the air");
            assertTrue(leap.flies());
            double now = leap.height() - before;
            assertTrue(Double.isNaN(way) || Math.abs(now - way) < 0.05, "tick " + i + " from " + way + " to " + now);
            assertTrue(Math.abs(now) < 0.5, "tick " + i + ": " + now);
            assertTrue(i > Leap.AIR / 2 || leap.nose() > -1e-6, "up with the nose up");
            assertTrue(i < Leap.AIR / 2 || leap.nose() < 1e-6, "and down with the nose down");
            way = now;
            before = leap.height();
            most = Math.max(most, before);
        }
        assertEquals(Leap.HIGH, most, 0.01);
        assertFalse(leap.tick(false));
        assertTrue(leap.lands());
        assertEquals(0, leap.height());
        assertEquals(0, leap.nose());
        int ticks = Leap.AIR;
        while (!leap.tick(true)) {
            assertEquals(0, leap.height());
            ticks++;
        }
        assertEquals(Leap.REST, ticks + 1);
    }

    /** One tick of the jet ski as {@link Vessel} and {@link Feats} do it. */
    private static void rides(Hull hull, Leap leap, boolean pressed, Hull.Helm helm) {
        double speed = Boat.SKUTER.speed / 20;
        leap.tick(pressed);
        if (leap.lands()) {
            leap.splash(hull);
        }
        double fastest = speed * (leap.flies() ? Leap.FAST : 1);
        leap.kick(hull, fastest);
        hull.sail(leap.helm(helm), fastest, 4, false, Optional.empty());
    }

    @Test
    void aLeapGoesFarAheadWhateverTheCaptainPresses() {
        for (Hull.Helm helm : List.of(Hull.Helm.ahead(0), Hull.Helm.NONE, new Hull.Helm(0, -1))) {
            Hull hull = hull(Boat.SKUTER);
            Leap leap = new Leap();
            for (int i = 0; i < 200; i++) {
                rides(hull, leap, false, Hull.Helm.ahead(0));
            }
            double from = hull.z();
            rides(hull, leap, true, helm);
            while (leap.flies()) {
                rides(hull, leap, false, helm);
            }
            assertEquals(30, hull.z() - from, 2, "with " + helm);
        }
    }

    @Test
    void leapingAllTheTimeIsNotFasterThanTheFastestBoat() {
        Hull hull = hull(Boat.SKUTER);
        Leap leap = new Leap();
        double fastest = 0;
        for (int i = 0; i < 20 * 60; i++) {
            double before = hull.z();
            rides(hull, leap, true, Hull.Helm.ahead(0));
            fastest = Math.max(fastest, hull.z() - before);
        }
        double average = hull.z() / 60;
        assertTrue(
                average > Boat.SKUTER.speed * 1.1 && average < Boat.SCIGACZ.speed * 1.03, average + " blocks a second");
        assertTrue(fastest < Boat.SKUTER.speed / 20 * Leap.FAST * 1.01, "at most " + fastest * 20);
    }

    /** From a standstill it is not thrown away in one tick. */
    @Test
    void aLeapBeginsSoftly() {
        Hull hull = hull(Boat.SKUTER);
        Leap leap = new Leap();
        double pace = 0;
        rides(hull, leap, true, Hull.Helm.NONE);
        for (int i = 0; i < Leap.AIR; i++) {
            assertTrue(hull.ahead() - pace < 0.5, "tick " + i + " from " + pace + " to " + hull.ahead());
            pace = hull.ahead();
            rides(hull, leap, false, Hull.Helm.NONE);
        }
        assertTrue(hull.z() > 25, "only " + hull.z());
    }

    @Test
    void theTurboWantsAStraightCourseAtFullSpeed() {
        Turbo turbo = new Turbo();
        int ticks = 1;
        int quarters = 0;
        while (!turbo.tick(true, 1, 0.2, 0)) {
            assertFalse(turbo.on());
            assertEquals(1, turbo.factor());
            quarters += turbo.quarter() ? 1 : 0;
            ticks++;
        }
        assertEquals(Turbo.FULL, ticks);
        assertEquals(3, quarters, "the last quarter is the start itself");
        double before = 1;
        for (int i = 0; i < 60; i++) {
            assertFalse(turbo.tick(true, 1.2, 0.8, 0), "it starts once");
            assertTrue(turbo.factor() >= before && turbo.factor() - before < 0.02, "it rises softly");
            before = turbo.factor();
        }
        assertEquals(Turbo.FAST, turbo.factor(), 1e-9);
        turbo.tick(true, 1.3, Turbo.HARD - 0.1, 0);
        assertTrue(turbo.on(), "a soft turn does not end it");
        for (int end = 0; end < 3; end++) {
            fill(turbo);
            turbo.tick(end != 0, 1.3, end == 1 ? -3 : 0, end == 2 ? 0.2 : 0);
            assertFalse(turbo.on(), "letting go, a hard turn and a bump end it: " + end);
            assertEquals(0, turbo.gauge());
            for (int i = 0; i < 30; i++) {
                turbo.tick(false, 1, 0, 0);
            }
            assertEquals(1, turbo.factor());
        }
        for (int i = 0; i < 400; i++) {
            assertFalse(turbo.tick(true, 0.7, 0, 0), "too slow");
            assertFalse(turbo.tick(true, 1, 2, 0), "in a circle");
        }
    }

    private static void fill(Turbo turbo) {
        for (int i = 0; i <= Turbo.FULL && !turbo.on(); i++) {
            turbo.tick(true, 1, 0, 0);
        }
        assertTrue(turbo.on());
    }

    /** With the weight of a real boat: a player who only holds W gets it, and one who drives in circles does not. */
    @Test
    void theTurboStartsOnTheWater() {
        for (Boat boat : List.of(Boat.MOTOROWKA, Boat.SCIGACZ)) {
            Hull hull = hull(boat);
            Turbo turbo = new Turbo();
            double speed = boat.speed / 20;
            int ticks = 0;
            while (ticks < 200 && !turbo.on()) {
                hull.sail(new Hull.Helm(0, 1), speed, 4, false, Optional.empty());
                turbo.tick(true, hull.ahead() / speed, hull.spin(), hull.bump());
                ticks++;
            }
            assertTrue(ticks > 60 && ticks < 120, boat + " after " + ticks + " ticks");
            for (int i = 0; i < 140; i++) {
                hull.sail(new Hull.Helm(0, 1), speed * turbo.factor(), 4, false, Optional.empty());
                turbo.tick(true, hull.ahead() / speed, hull.spin(), hull.bump());
            }
            assertEquals(speed * Turbo.FAST, hull.pace(), speed * 0.03);
            for (int i = 0; i < 60; i++) {
                hull.sail(new Hull.Helm(hull.yaw() + 90, 1), speed * turbo.factor(), 4, false, Optional.empty());
                turbo.tick(true, hull.ahead() / speed, hull.spin(), hull.bump());
            }
            assertFalse(turbo.on());
        }
    }

    private static Hull hull(Boat boat) {
        BoatLook look = BoatLook.of(boat);
        return new Hull(look.length(), look.width(), SEA, 0, 0, 0);
    }

    @Test
    void theRubberBoatIsFastAtOnceAndStopsAtOnce() {
        Hull light = hull(Boat.PONTON);
        light.lighten();
        for (int i = 0; i < 10; i++) {
            light.sail(new Hull.Helm(0, 1), 0.425, 9, false, Optional.empty());
        }
        assertTrue(light.pace() > 0.4, "after half a second " + light.pace());
        double from = light.z();
        for (int i = 0; i < 40; i++) {
            light.sail(Hull.Helm.NONE, 0.425, 9, false, Optional.empty());
        }
        assertTrue(light.z() - from < 1.2, "it stops after " + (light.z() - from));
        int ticks = 0;
        while (Math.abs(light.yaw()) < 170 && ticks < 200) {
            light.sail(new Hull.Helm(180, 1), 0.425, 9, false, Optional.empty());
            ticks++;
        }
        assertTrue(ticks < 35, "around in " + ticks + " ticks");
        assertTrue(Math.hypot(light.x(), light.z() - from) < 6, "nearly on the spot");
    }

    @Test
    void everybodyAtTheOarsHelps() {
        assertEquals(1, Rowers.factor(0));
        assertEquals(1, Rowers.factor(1));
        assertEquals(1.24, Rowers.factor(3), 1e-9);
        assertEquals(48, Rowers.percent(Boat.SMOCZA.seats));
        double full = Boat.SMOCZA.speed * Rowers.factor(Boat.SMOCZA.seats);
        assertTrue(full > Boat.MOTOROWKA.speed && full < Boat.SCIGACZ.speed, "with a full crew " + full);
        assertTrue(Rowers.swing(1, 5) < Rowers.swing(3, 5));
        assertEquals(1, Rowers.swing(5, 5));
    }

    @Test
    void theNetCatchesOnlyWhileItSailsAndOnlyWithRoom() {
        Net net = new Net(new Random(4));
        for (int i = 0; i < 3 * Net.MOST; i++) {
            assertFalse(net.tick(0.3, true), "too slow");
            assertFalse(net.tick(1, false), "no room");
        }
        int fish = 0;
        int hour = 20 * 3600;
        for (int i = 0; i < hour; i++) {
            fish += net.tick(0.9, true) ? 1 : 0;
        }
        assertTrue(fish >= hour / Net.MOST && fish <= hour / Net.LEAST, fish + " in an hour");
    }

    /** Somebody who only sails around with the net gets at the most a tenth of what they would earn with their rod. */
    @Test
    void theNetIsNoWayToEarn() {
        List<GrowthSim.Run> runs = GrowthSim.runs(20, GrowthSim.USUAL, 10);
        // The first island on which the trawler is of any use, and the last one.
        earns(runs, Island.WULKAN, 8, 11);
        earns(runs, Island.MIASTO, 17, 20);
    }

    private static void earns(List<GrowthSim.Run> runs, Island island, int from, int to) {
        Random random = new Random(8);
        double fish = 0;
        int many = 4000;
        for (int i = 0; i < many; i++) {
            Fish small = Fish.small(island, Luck.small(random), random);
            fish += Prices.value(island, small.species().rarity, Prices.share(small), Optional.empty());
        }
        double net = fish / many * 2 * 20 * 60 * 30 / (Net.LEAST + Net.MOST);
        double rod = runs.stream()
                        .mapToLong(run -> run.halves.get(to - 1) - run.halves.get(from - 1))
                        .average()
                        .orElseThrow()
                / (to - from);
        assertTrue(net < rod * 0.1 && net > rod * 0.005, island + ": the net brings " + net + ", the rod " + rod);
    }

    @Test
    void theCannonsFireOneAfterTheOther() {
        Salute salute = new Salute();
        assertEquals(Optional.empty(), salute.tick(false));
        List<Salute.Shot> shots = new ArrayList<>();
        int ticks = 0;
        for (Optional<Salute.Shot> shot = salute.tick(true); ticks < 100; shot = salute.tick(ticks % 7 == 0)) {
            shot.ifPresent(shots::add);
            ticks++;
        }
        assertEquals(2 * Salute.CANNONS, shots.size());
        assertEquals(new Salute.Shot(1, 1), shots.getFirst());
        assertEquals(new Salute.Shot(-1, -1), shots.getLast());
        assertEquals(shots.size(), shots.stream().distinct().count());
        assertEquals(26, salute.rest(), 1);
        while (salute.rest() > 0) {
            assertEquals(Optional.empty(), salute.tick(false));
        }
        assertTrue(salute.tick(true).isPresent());
    }

    // ---------------------------------------------------------------- the submarine

    @Test
    void aDiveIsCalmAndEndsWhenTheAirIsUsedUp() {
        Dive dive = new Dive();
        assertEquals(Dive.Turn.DIVES, dive.tick(true, true, 20, 20));
        int ticks = 1;
        double before = dive.depth();
        while (dive.below()) {
            Dive.Turn turn = dive.tick(false, true, 20, 20);
            assertTrue(Math.abs(dive.depth() - before) < 0.15, "tick " + ticks);
            assertEquals(ticks == Dive.AIR, turn == Dive.Turn.RISES, "tick " + ticks);
            assertTrue(Math.abs(dive.nose()) < 12, "the bow at " + dive.nose());
            if (ticks == 160) {
                assertEquals(Dive.DEEP, dive.depth(), 0.05);
            }
            before = dive.depth();
            ticks++;
            assertTrue(ticks < 1000);
        }
        assertEquals(0, dive.depth());
        while (dive.rest() > 1) {
            assertEquals(Dive.Turn.NOTHING, dive.tick(ticks++ % 2 == 0, true, 20, 20), "not again at once");
        }
        for (int i = 0; i < 20; i++) {
            dive.tick(false, true, 20, 20);
        }
        assertEquals(Dive.Turn.DIVES, dive.tick(true, true, 20, 20));
        for (int i = 0; i < 100; i++) {
            dive.tick(false, true, 20, 20);
        }
        assertEquals(Dive.Turn.RISES, dive.tick(true, true, 20, 20), "the captain brings it up");
    }

    @Test
    void itDoesNotDiveWhereItIsShallowAndComesUpWithoutACaptain() {
        Dive dive = new Dive();
        assertEquals(Dive.Turn.SHALLOW, dive.tick(true, true, Dive.LEAST - 0.1, 20));
        assertEquals(Dive.Turn.SHALLOW, dive.tick(true, true, 20, 1));
        assertEquals(0, dive.depth());
        dive.tick(true, true, 20, 20);
        for (int i = 0; i < 100; i++) {
            dive.tick(false, true, 20, 20);
        }
        assertEquals(Dive.Turn.RISES, dive.tick(false, false, 20, 20));
    }

    /** Hills on the ground, as fast as it can sail: it is never deeper than the water. */
    @Test
    void theSubmarineRisesWithTheGround() {
        for (double pace : new double[] {0.2, 0.5, 0.9}) {
            Dive dive = new Dive();
            Hull.Sounding ground = (x, z) -> z < 60 ? 8 : z < 90 ? 5 : z < 120 ? 7 : z < 126 ? 1 : 8;
            double highest = 0;
            double z = 0;
            double before = 0;
            dive.tick(true, true, 8, 8);
            for (int i = 0; z < 200; i++, z += i > 200 ? pace : 0) {
                int soon = 8;
                for (double far = 0; far <= pace * 25; far += 1) {
                    soon = Math.min(soon, ground.under(0, (int) Math.floor(z + far)));
                }
                double here = ground.under(0, (int) Math.floor(z));
                dive.tick(false, true, here, soon);
                assertTrue(dive.depth() <= here, "at " + z + " deep " + dive.depth());
                highest = Math.max(highest, Math.abs(dive.depth() - before));
                before = dive.depth();
            }
            assertTrue(highest < 0.45, "it never leaps: " + highest);
            assertFalse(dive.down(), "over the bank it had to come up");
        }
    }

    @Test
    void theWholeBoatAsksForTheGround() {
        Hull hull = hull(Boat.PODWODNA);
        assertEquals(8, hull.under((x, z) -> 8, 0));
        // One rock under the stern, and one ahead that only counts when it looks there.
        assertEquals(2, hull.under((x, z) -> z == -4 && x == 0 ? 2 : 8, 0));
        Hull.Sounding rock = (x, z) -> z >= 12 ? 3 : 8;
        hull.push(0.3);
        assertEquals(8, hull.under(rock, 0));
        assertEquals(3, hull.under(rock, 10));
    }

    // ---------------------------------------------------------------- how a boat lies in the water

    @ParameterizedTest
    @EnumSource(Boat.class)
    void aBoatLeansIntoTheTurnAndLiftsItsBow(Boat boat) {
        assertTrue(Trim.lean(boat, 2) > 0 && Trim.lean(boat, -2) < 0);
        assertTrue(Math.abs(Trim.lean(boat, 20)) <= 22);
        assertEquals(0, Trim.bow(boat, 0));
        assertTrue(Trim.bow(boat, -0.3) <= 0);
        double before = 0;
        for (double fast = 0; fast <= 1.7; fast += 0.05) {
            double bow = Trim.bow(boat, fast);
            assertTrue(bow >= 0 && bow < 10 && Math.abs(bow - before) < 1.4, boat + " at " + fast + ": " + bow);
            before = bow;
        }
        boolean motor = boat.kind == Boat.Kind.MOTOROWKA;
        assertEquals(motor, Trim.bow(boat, 0.5) > 5);
        assertEquals(motor, Trim.lift(boat, 1) > 0);
    }

    // ---------------------------------------------------------------- every boat has a reason

    @Test
    void whatIsDearerIsBetterInSomethingAndNothingIsBestAtEverything() {
        for (Boat dear : Boat.values()) {
            for (Boat cheap : Boat.values()) {
                if (cheap.price > 0 && dear.price > cheap.price) {
                    assertTrue(
                            dear.trait != Trait.BRAK && dear.trait != cheap.trait
                                    || dear.speed > cheap.speed
                                    || dear.seats > cheap.seats
                                    || dear.hold > cheap.hold
                                    || more(dear, cheap),
                            dear + " has nothing that " + cheap + " has not");
                }
            }
            boolean best = true;
            for (Boat other : Boat.values()) {
                best &= dear.speed >= other.speed && dear.seats >= other.seats && dear.hold >= other.hold;
            }
            assertFalse(best, dear + " is best at everything");
        }
    }

    private static boolean more(Boat one, Boat other) {
        for (Water water : Water.values()) {
            if (one.sails(water) && !other.sails(water)) {
                return true;
            }
        }
        return false;
    }

    /** The new boats are fun and no short cut: the first one for every water costs as much as ever. */
    @Test
    void noBoatOpensAnIslandEarlier() {
        for (Water water : Water.values()) {
            long cheapest = Long.MAX_VALUE;
            for (Boat boat : Boat.values()) {
                if (boat.sails(water) && boat.price > 0) {
                    cheapest = Math.min(cheapest, boat.price);
                }
            }
            Boat way = switch (water) {
                case CALM -> Boat.LODZ;
                case ICE -> Boat.KUTER;
                case HOT -> Boat.PAROWIEC;
                case STORM -> Boat.FREGATA;
            };
            assertEquals(way.price, cheapest, water.name());
        }
    }

    @Test
    void theSpaceBarBelongsToTheBoatOrToTheSprint() {
        List<Boat> own = new ArrayList<>();
        for (Boat boat : Boat.values()) {
            if (boat.trait.takesSpace()) {
                own.add(boat);
                assertTrue(boat.trait.words.contains("spację"), boat.trait.words);
            }
        }
        assertEquals(List.of(Boat.SKUTER, Boat.PODWODNA, Boat.PIRACKI), own);
    }

    @Test
    void allTreasuresBringThePirateShipOnce() {
        Journal journal = new Journal();
        for (Relic relic : Relic.values()) {
            assertFalse(Loot.ship(journal), "too early, before " + relic);
            journal.hoard.relics.add(relic);
        }
        assertTrue(Loot.ship(journal));
        assertEquals(Boat.PIRACKI, journal.boat);
        journal.boat = Boat.TRATWA;
        assertFalse(Loot.ship(journal), "only once, and the boat the player picks stays");
        assertEquals(Boat.TRATWA, journal.boat);
    }
}
