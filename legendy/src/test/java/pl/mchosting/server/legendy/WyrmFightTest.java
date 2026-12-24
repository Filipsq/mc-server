package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pl.mchosting.server.legendy.Lair.SHELF;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import pl.mchosting.server.legendy.DuelFight.Blow;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.WyrmFight.Act;
import pl.mchosting.server.legendy.WyrmFight.Heart;
import pl.mchosting.server.legendy.WyrmFight.Rock;

/** Skeld's fight has to be fair: whoever does what a feat asks for walks out of it whole, whoever does not pays. */
class WyrmFightTest {
    /** Blocks a running player covers in a tick, and how long somebody takes to see that they have to go elsewhere. */
    private static final double RUN = .27;

    private static final int NOTICES = 7;

    /** Somebody who plays: runs to the nearest spot that is good now and hits hearts when next to them. */
    private static final class Runner {
        double x, z;
        private double goalX, goalZ;
        private int thinks;

        Runner(double x, double z) {
            goalX = this.x = x;
            goalZ = this.z = z;
        }

        void run(WyrmFight fight) {
            if ((!good(fight, goalX, goalZ) || cold(fight, goalX, goalZ)) && ++thinks >= NOTICES) {
                thinks = 0;
                double best = Double.MAX_VALUE;
                for (double tx = -21; tx <= 21; tx++)
                    for (double tz = -10; tz <= 15; tz++) {
                        double far = Math.hypot(tx - x, tz - z) + (cold(fight, tx, tz) ? 50 : 0);
                        if (far < best && good(fight, tx, tz)) {
                            best = far;
                            goalX = tx;
                            goalZ = tz;
                        }
                    }
            }
            double dx = goalX - x, dz = goalZ - z, far = Math.hypot(dx, dz), step = Math.min(RUN, far);
            if (far > 1e-6) {
                x += dx / far * step;
                z += dz / far * step;
            }
            for (Heart heart : fight.hearts)
                if (heart.whole() && fight.at() % 10 == 0 && Math.hypot(heart.x - x, heart.z - z) < 3)
                    fight.crack(heart, .2);
        }

        private static boolean cold(WyrmFight fight, double x, double z) {
            return fight.act() == Act.BLIZZARD && fight.fires.stream().noneMatch(fire -> fire.warms(x, z));
        }

        private static boolean good(WyrmFight fight, double x, double z) {
            if (SHELF.edge(x, z) > -.6) return false;
            for (Rock rock : fight.rocks) if (Math.hypot(rock.x - x, rock.z - z) < Rock.RADIUS + .3) return false;
            for (double[] off : new double[][] {{0, 0}, {.5, 0}, {-.5, 0}, {0, .5}, {0, -.5}})
                if (fight.threatens(x + off[0], z + off[1])) return false;
            return switch (fight.act()) {
                case BREATH -> fight.rocks.isEmpty() || fight.rocks.stream().anyMatch(rock -> rock.shades(x, z));
                case ARMOUR ->
                    fight.hearts.stream().noneMatch(Heart::whole)
                            || fight.hearts.stream().anyMatch(h -> h.whole() && Math.hypot(h.x - x, h.z - z) < 2.6);
                default -> true;
            };
        }

        Prey prey() {
            return new Prey(x, z, true);
        }
    }

    /** What happened while somebody lived through one feat. */
    private record Tale(List<Blow> blows, Act after, double healed, int marks) {}

    private static Tale live(Act feat, boolean awakened, long seed, boolean plays) {
        Random random = new Random(seed);
        WyrmFight fight = new WyrmFight(random, .5, awakened);
        Runner runner = new Runner(random.nextDouble() * 34 - 17, random.nextDouble() * 18 - 5);
        fight.begin(feat);
        List<Blow> blows = new ArrayList<>();
        double healed = 0;
        int most = 0;
        for (int t = 0; t < 900 && fight.act() == feat; t++) {
            if (plays) runner.run(fight);
            blows.addAll(fight.tick(List.of(runner.prey()), .5));
            healed += fight.healed();
            for (DuelFight.Mark mark : fight.marks)
                if (mark.born() == fight.now()) most = Math.max(most, displays(mark));
        }
        return new Tale(blows, fight.act(), healed, most);
    }

    private static int displays(DuelFight.Mark mark) {
        DangerShape shape = DangerShape.of(mark.ground(), mark.order(), 22, 6);
        return shape.fields().size() + shape.rim().size();
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"BREATH", "AVALANCHE", "ARMOUR", "BLIZZARD"})
    void whoeverDoesWhatAFeatAsksForIsNotHurt(Act feat) {
        for (boolean awakened : new boolean[] {false, true}) {
            int hurt = 0, marks = 0, rounds = 60;
            for (int seed = 0; seed < rounds; seed++) {
                Tale tale = live(feat, awakened, seed, true);
                if (!tale.blows.isEmpty()) hurt++;
                marks = Math.max(marks, tale.marks);
                assertEquals(Act.STUN, tale.after, feat + " " + seed + ": he lies on the ice afterwards");
                assertEquals(0, tale.healed, feat + " " + seed);
            }
            assertTrue(marks <= DangerShape.MAX_DISPLAYS, feat + " needs " + marks + " marks");
            assertTrue(hurt <= rounds / 10, feat + (awakened ? " awakened" : "") + " hurts " + hurt + " of " + rounds);
        }
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"BREATH", "AVALANCHE", "ARMOUR", "BLIZZARD"})
    void whoeverStandsStillPays(Act feat) {
        int hurt = 0, rounds = 60;
        for (int seed = 0; seed < rounds; seed++) {
            Tale tale = live(feat, false, seed, false);
            if (tale.blows.stream().mapToInt(Blow::damage).sum() >= 26) hurt++;
            if (feat != Act.ARMOUR) continue;
            assertEquals(Act.WATCH, tale.after, "the armour has burst by itself");
            assertTrue(tale.healed > 0, "he has gathered strength");
        }
        assertTrue(hurt >= rounds * 3 / 4, feat + " hurts only " + hurt + " of " + rounds);
    }

    @Test
    void everyFeatComesInTurnHoweverHardTheBlows() {
        WyrmFight fight = new WyrmFight(new Random(3), .5, false);
        List<Act> feats = new ArrayList<>();
        double health = 1;
        Runner runner = new Runner(3, 5);
        Act last = Act.ENTER;
        for (int t = 0; t < 12000 && health > 0; t++) {
            runner.run(fight);
            fight.tick(List.of(runner.prey()), health);
            Act act = fight.act();
            if (act != last && (act.feat() || act == Act.RAGE)) feats.add(act);
            last = act;
            if (act == Act.ENTER || act.feat()) {
                assertTrue(fight.immune(), act + " cannot be hurt");
                for (Part part : Part.values()) assertEquals(0, fight.share(part), act + " " + part);
            }
            // The hardest blow there is, as often as he can be hurt.
            boolean open = false;
            for (Part part : Part.values()) open |= fight.share(part) > 0;
            if (open && !fight.immune()) health = Math.max(fight.hold(), health - .2);
        }
        assertEquals(0, health);
        assertEquals(List.of(Act.BREATH, Act.RAGE, Act.ARMOUR, Act.BLIZZARD, Act.AVALANCHE), feats);
        assertTrue(fight.awakened());
    }

    @Test
    void theMarksShowExactlyWhomABlowHits() {
        for (Act act : new Act[] {Act.SLAM, Act.SWEEP, Act.BITE, Act.SHARDS})
            for (int seed = 0; seed < 80; seed++) {
                Random random = new Random(seed);
                WyrmFight fight = new WyrmFight(random, .5, seed % 2 == 0);
                Prey first = spot(random);
                fight.tick(List.of(first, spot(random)), 1);
                fight.begin(act);
                for (int t = 0; t < 400 && fight.act() == act; t++) {
                    // Everybody stands somewhere else in every tick, so nobody can be where the mark is drawn by luck.
                    List<Prey> party = List.of(spot(random), spot(random), spot(random));
                    List<Boolean> warned = party.stream()
                            .map(p -> fight.threatens(p.x(), p.z()))
                            .toList();
                    for (Blow blow : fight.tick(party, 1)) assertTrue(warned.get(blow.who()), act + " without a mark");
                }
            }
    }

    private static Prey spot(Random random) {
        double x, z;
        do {
            x = random.nextDouble() * 44 - 22;
            z = random.nextDouble() * 28 - 11;
        } while (!SHELF.inside(x, z));
        return new Prey(x, z, true);
    }

    @Test
    void aPawOrAJawIsOpenOnlyAfterItHasStruck() {
        for (Act act : new Act[] {Act.SLAM, Act.SWEEP, Act.BITE}) {
            WyrmFight fight = new WyrmFight(new Random(5), .5, false);
            fight.tick(List.of(new Prey(6, 0, true)), 1);
            fight.begin(act);
            Part part = act == Act.BITE ? Part.HEAD : DuelFight.arm(fight.side());
            int open = 0;
            while (fight.act() == act) {
                fight.tick(List.of(new Prey(6, 0, true)), 1);
                if (fight.share(part) <= 1) continue;
                assertTrue(fight.at() >= fight.impact(), act + " opens before the blow");
                open++;
            }
            assertTrue(open >= 40, act + " leaves " + open + " ticks for blows in return");
        }
    }

    @Test
    void aRockHidesOnlyWhoeverIsBehindIt() {
        Rock rock = new Rock(8, 3);
        double far = Math.hypot(8, 15), x = 8 / far, z = 15 / far;
        assertTrue(rock.shades(8 + 2 * x, 3 + 2 * z));
        assertTrue(rock.shades(8 + 7 * x, 3 + 7 * z));
        assertFalse(rock.shades(8 - 2 * x, 3 - 2 * z), "in front of it");
        assertFalse(rock.shades(-8, 5), "beside it");
        WyrmFight fight = new WyrmFight(new Random(1), .5, false);
        fight.rocks.add(rock);
        double way = Math.atan2(8, 15);
        assertTrue(fight.reach(way) < far, "the breath breaks on it");
        assertTrue(fight.reach(0) > 26, "and goes on beside it");
    }

    @Test
    void whoeverComesBackIntoALostFightGoesOnWhereItEnded() {
        WyrmFight fight = new WyrmFight(new Random(2), .5, true);
        Runner runner = new Runner(0, 5);
        List<Act> feats = new ArrayList<>();
        Act last = Act.ENTER;
        // He has almost no health left, and still shows only what comes last.
        for (int t = 0; t < 1200; t++) {
            runner.run(fight);
            fight.tick(List.of(runner.prey()), .1);
            if (fight.act() != last && fight.act().feat()) feats.add(fight.act());
            last = fight.act();
        }
        assertEquals(List.of(Act.AVALANCHE), feats);
    }

    @Test
    void theGroundOfTheLairIsRoundAndOpen() {
        assertTrue(SHELF.inside(0, 0) && SHELF.inside(0, SHELF.entry) && SHELF.inside(20, 3) && SHELF.inside(-20, -9));
        assertFalse(SHELF.inside(0, -11) || SHELF.inside(0, 16) || SHELF.inside(22, 0) || SHELF.inside(20, 14));
        for (double x = -30; x < 30; x += .7)
            for (double z = -20; z < 25; z += .7) assertEquals(SHELF.edge(x, z), SHELF.edge(-x, z), 1e-9);
    }
}
