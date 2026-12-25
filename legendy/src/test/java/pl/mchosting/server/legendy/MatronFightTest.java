package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pl.mchosting.server.legendy.Lair.GLADE;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import pl.mchosting.server.legendy.DuelFight.Blow;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.MatronFight.Act;
import pl.mchosting.server.legendy.MatronFight.Daughter;
import pl.mchosting.server.legendy.MatronFight.Root;

/** The fight with the mother of spores has to be fair: whoever does what a feat asks for walks out of it whole. */
class MatronFightTest {
    /** Blocks somebody covers in a tick who is too tired to run and who is not, and how long they take to see it. */
    private static final double WALK = .21, RUN = .27;

    private static final int NOTICES = 8;
    /** How near somebody has to be to strike, how much of a daughter or a root a blow takes, and ticks between two. */
    private static final double REACH = 3.4, STRIKES = .35;

    private static final int RESTS = 12;

    /** Somebody who plays: goes to the nearest spot that is good and that they get to unhurt. */
    private static final class Player {
        final int who;
        double x, z;
        private double goalX, goalZ;
        private int thinks, rests;
        /** How far it is from every block to the spring somebody has to get to, as they saw it last. */
        private double[] ways;

        Player(int who, double x, double z) {
            this.who = who;
            this.x = goalX = x;
            this.z = goalZ = z;
        }

        void play(MatronFight fight) {
            strikes(fight);
            if (fight.ill == who) {
                carries(fight);
                return;
            }
            ways = null;
            if (!good(fight, goalX, goalZ) && ++thinks >= NOTICES) {
                thinks = 0;
                plan(fight);
            }
            double[] to = step(fight, x, z, goalX, goalZ);
            x = to[0];
            z = to[1];
        }

        /** Whatever is near enough and has to be hit. */
        private void strikes(MatronFight fight) {
            if (--rests > 0) return;
            for (Root root : fight.roots)
                if (root.whole() && Math.hypot(root.x - x, root.z - z) < REACH) {
                    fight.cuts(root, STRIKES);
                    rests = RESTS;
                    return;
                }
            for (Daughter daughter : fight.daughters)
                if (daughter.whole()
                        && fight.now() > daughter.lands
                        && Math.hypot(daughter.x(fight.now()) - x, daughter.z(fight.now()) - z) < REACH) {
                    fight.cracks(daughter, STRIKES);
                    rests = RESTS;
                    return;
                }
        }

        /** On the shortest way to the spring that does not cross any mold. */
        private void carries(MatronFight fight) {
            if (fight.now() < fight.infected + NOTICES) return;
            if (ways == null || fight.now() % 6 == 0) ways = fight.mold.ways(fight.gush.x(), fight.gush.z());
            int best = Mold.block(x, z);
            double toX = fight.gush.x(), toZ = fight.gush.z();
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    int block = Mold.block(x + dx, z + dz);
                    // Not round a corner of something that stands in the way.
                    if (block < 0 || ways[block] >= ways[best]) continue;
                    if (dx != 0
                            && dz != 0
                            && (Double.isInfinite(ways[Mold.block(x + dx, z)])
                                    || Double.isInfinite(ways[Mold.block(x, z + dz)]))) continue;
                    best = block;
                    toX = Mold.x(block);
                    toZ = Mold.z(block);
                }
            double far = Math.hypot(toX - x, toZ - z), step = Math.min(WALK, far);
            if (far < 1e-6) return;
            x += (toX - x) / far * step;
            z += (toZ - z) / far * step;
            goalX = x;
            goalZ = z;
        }

        private void plan(MatronFight fight) {
            List<double[]> spots = new ArrayList<>();
            for (double tx = -20; tx <= 20; tx++)
                for (double tz = -20; tz <= 20; tz++)
                    if (GLADE.edge(tx, tz) < -.6 && Math.hypot(tx, tz) > MatronFight.STALK + .4)
                        spots.add(new double[] {tx, tz});
            spots.sort(Comparator.comparingDouble(spot -> Math.hypot(spot[0] - x, spot[1] - z)));
            spots.stream()
                    .filter(spot -> good(fight, spot[0], spot[1]))
                    .findFirst()
                    .or(() -> spots.stream()
                            .filter(spot -> whole(fight, spot[0], spot[1], 40))
                            .findFirst())
                    // Too late, but nobody just stands there.
                    .or(() -> spots.stream()
                            .filter(spot -> !fight.threatens(spot[0], spot[1]))
                            .findFirst())
                    .ifPresent(spot -> {
                        goalX = spot[0];
                        goalZ = spot[1];
                    });
        }

        private static double[] step(MatronFight fight, double x, double z, double goalX, double goalZ) {
            double dx = goalX - x, dz = goalZ - z, far = Math.hypot(dx, dz);
            if (far < 1e-6) return new double[] {x, z};
            // Nobody has the breath for every blow, so the great feats must be fair to those who walk.
            double step = Math.min(fight.act().feat() ? WALK : RUN, far), way = Math.atan2(dx, dz);
            way = round(x, z, 0, 0, MatronFight.STALK + .35, far, way);
            for (double[] at : Lair.PARASOLS) way = round(x, z, at[0], at[1], Lair.STEM + .35, far, way);
            return new double[] {x + step * Math.sin(way), z + step * Math.cos(way)};
        }

        /** Which way to go so as not to run into something round. */
        private static double round(double x, double z, double atX, double atZ, double wide, double far, double way) {
            double near = Math.hypot(atX - x, atZ - z), to = Math.atan2(atX - x, atZ - z);
            double off = Math.IEEEremainder(way - to, 2 * Math.PI), half = Math.asin(Math.min(1, wide / near));
            return near > far + wide || Math.abs(off) >= half ? way : to + Math.copySign(half, off);
        }

        /** Whether it is worth going there: unhurt on the way, unhurt there, and that is where the feat is solved. */
        private boolean good(MatronFight fight, double tx, double tz) {
            return solves(fight, tx, tz) && whole(fight, tx, tz, 90);
        }

        private boolean solves(MatronFight fight, double tx, double tz) {
            // To the nearest root that is still whole, or to the nearest daughter.
            if (fight.act() == Act.ROOTS)
                return fight.roots.stream()
                        .filter(Root::whole)
                        .min(Comparator.comparingDouble(root -> Math.hypot(root.x - x, root.z - z)))
                        .map(root -> near(root.x, root.z, tx, tz))
                        .orElse(true);
            return fight.act().feat()
                    || fight.daughters.stream()
                            .filter(Daughter::whole)
                            .min(Comparator.comparingDouble(daughter -> Math.hypot(daughter.x - x, daughter.z - z)))
                            .map(daughter -> near(daughter.x, daughter.z, tx, tz))
                            .orElse(true);
        }

        private static boolean near(double x, double z, double tx, double tz) {
            double far = Math.hypot(x - tx, z - tz);
            return far < REACH - .3 && far > MatronFight.KNOT;
        }

        /** Whether they get there unhurt and are not hurt there for so many ticks. */
        private boolean whole(MatronFight fight, double tx, double tz, int stay) {
            double[] at = {x, z};
            int there = -1, burns = 0;
            for (int later = 1; later < 260 && (there < 0 || later < there + stay); later++) {
                at = step(fight, at[0], at[1], tx, tz);
                if (there < 0 && Math.hypot(tx - at[0], tz - at[1]) < .3) there = later;
                burns = fight.mold.covers(at[0], at[1]) ? burns + 1 : 0;
                if (burns > 3 || hurts(fight, at[0], at[1], later)) return false;
            }
            return there >= 0;
        }

        /** Whether somebody who is there in so many ticks is hurt by what can be seen now. */
        private static boolean hurts(MatronFight fight, double x, double z, int later) {
            int then = fight.now() + later, pours = fight.act() == Act.RAIN ? MatronFight.POURS : 0;
            // Nobody trusts the very edge of what is red.
            for (double[] off : new double[][] {{0, 0}, {.3, 0}, {-.3, 0}, {0, .3}, {0, -.3}}) {
                for (DuelFight.Mark mark : fight.marks)
                    if (then <= mark.hit() + pours
                            && then > mark.hit() - 2
                            && mark.ground().hits(x + off[0], z + off[1])) return true;
                if (fight.pours()
                        && fight.since() + later < MatronFight.WARNS + MatronFight.POURS
                        && !fight.dry(x + off[0], z + off[1])) return true;
            }
            for (DuelFight.Fall fall : fight.falls)
                if (Math.abs(then - fall.hit()) < 2 && Math.hypot(x - fall.x(), z - fall.z()) < fall.radius() + .3)
                    return true;
            if (fight.ill >= 0) {
                Prey ill = fight.party.get(fight.ill);
                if (Math.hypot(x - ill.x(), z - ill.z()) < MatronFight.INFECTS + 1) return true;
            }
            return Math.hypot(x, z) < MatronFight.STALK;
        }

        Prey prey() {
            return new Prey(x, z, true);
        }
    }

    /** What happened while somebody lived through one act. */
    private record Tale(List<Blow> blows, Act after, double healed, int marks, boolean over) {}

    private static Tale live(Act what, boolean awakened, long seed, boolean plays, int players) {
        Random random = new Random(seed);
        MatronFight fight = new MatronFight(random, .5, awakened);
        fight.watch(1);
        List<Player> party = new ArrayList<>();
        while (party.size() < players) {
            Prey spot = spot(random);
            // Her roots do not reach those who keep away from her.
            if (what == Act.SPIKES && Math.hypot(spot.x(), spot.z()) > fight.rim(awakened ? 2 : 0)) continue;
            party.add(new Player(party.size(), spot.x(), spot.z()));
        }
        fight.tick(party.stream().map(Player::prey).toList(), .5);
        fight.begin(what);
        List<Blow> blows = new ArrayList<>();
        double healed = 0;
        int most = 0, t = 0, at = 0;
        // She may begin the same thing again as soon as it is over.
        for (; t < 1200 && fight.act() == what && fight.at() >= at; t++) {
            at = fight.at();
            if (plays) party.forEach(player -> player.play(fight));
            blows.addAll(fight.tick(party.stream().map(Player::prey).toList(), .5));
            healed += fight.healed();
            for (DuelFight.Mark mark : fight.marks)
                if (mark.born() == fight.now()) most = Math.max(most, displays(mark));
        }
        return new Tale(blows, fight.act(), healed, most, t < 1200);
    }

    /** Somewhere in the glade, but not where she stands or in one of the toadstools. */
    private static Prey spot(Random random) {
        double x, z;
        do {
            x = random.nextDouble() * 41 - 20.5;
            z = random.nextDouble() * 41 - 20.5;
        } while (GLADE.edge(x, z) > -.8 || Math.hypot(x, z) < MatronFight.STALK + .4);
        return new Prey(x, z, true);
    }

    private static int displays(DuelFight.Mark mark) {
        DangerShape shape = DangerShape.of(mark.ground(), mark.order(), GLADE.side, 6);
        return shape.fields().size() + shape.rim().size();
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"RAIN", "ROOTS", "PLAGUE"})
    void whoeverDoesWhatAFeatAsksForIsNotHurt(Act feat) {
        for (boolean awakened : new boolean[] {false, true})
            for (int players = 1; players <= 2; players++) {
                int hurt = 0, marks = 0, rounds = 40;
                for (int seed = 0; seed < rounds; seed++) {
                    Tale tale = live(feat, awakened, seed, true, players);
                    if (!tale.blows.isEmpty()) hurt++;
                    marks = Math.max(marks, tale.marks);
                    assertEquals(Act.STUN, tale.after, feat + " " + seed + ": she withers afterwards");
                    assertEquals(0, tale.healed, feat + " " + seed);
                }
                String who = feat + (awakened ? " awakened" : "") + " against " + players;
                assertTrue(marks <= DangerShape.MAX_DISPLAYS, who + " needs " + marks + " marks");
                assertTrue(hurt <= rounds * players / 10, who + " hurts " + hurt + " of " + rounds);
            }
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"RAIN", "ROOTS", "PLAGUE"})
    void whoeverStandsStillPays(Act feat) {
        int hurt = 0, rounds = 60;
        for (int seed = 0; seed < rounds; seed++) {
            Tale tale = live(feat, false, seed, false, 1);
            assertTrue(tale.over, feat + " " + seed + " never ends");
            if (tale.blows.stream().mapToInt(Blow::damage).sum() >= 26) hurt++;
        }
        assertTrue(hurt >= rounds * 3 / 5, feat + " hurts only " + hurt + " of " + rounds);
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"WHIP", "SPIKES", "FAIRY", "BREATH"})
    void aCommonBlowMissesWhoeverWatchesIt(Act blow) {
        for (boolean awakened : new boolean[] {false, true}) {
            int hurt = 0, still = 0, rounds = 60;
            for (int seed = 0; seed < rounds; seed++) {
                if (!live(blow, awakened, seed, true, 1).blows.isEmpty()) hurt++;
                if (!live(blow, awakened, seed, false, 1).blows.isEmpty()) still++;
            }
            String name = blow + (awakened ? " awakened" : "");
            assertTrue(hurt <= rounds / 8, name + " hurts " + hurt + " of " + rounds);
            assertTrue(still >= rounds * 3 / 5, name + " hurts only " + still + " of those who stand still");
        }
    }

    private static List<Act> feats(MatronFight fight, double health, int ticks) {
        List<Act> feats = new ArrayList<>();
        Player player = new Player(0, 0, 12);
        Act last = Act.ENTER;
        for (int t = 0; t < ticks && health > 0; t++) {
            player.play(fight);
            fight.tick(List.of(player.prey()), health);
            Act act = fight.act();
            if (act != last && act.feat()) feats.add(act);
            last = act;
            // The hardest blow there is, as often as she can be hurt.
            if (fight.share(Part.HEAD) > 0 && !fight.immune()) health = Math.max(fight.hold(), health - .2);
        }
        assertEquals(0, health);
        return feats;
    }

    @Test
    void everyFeatComesInTurnHoweverHardTheBlows() {
        MatronFight fight = new MatronFight(new Random(3), .5, false);
        assertEquals(List.of(Act.RAIN, Act.ROOTS, Act.PLAGUE, Act.RAIN), feats(fight, 1, 12000));
        assertTrue(fight.awakened(), "the roots end her first phase");
    }

    @Test
    void whoeverComesBackIntoALostFightGoesOnWhereItEnded() {
        assertEquals(List.of(Act.RAIN), feats(new MatronFight(new Random(2), .5, true), .1, 12000));
    }

    @Test
    void nothingHurtsHerBeforeAFeatIsDone() {
        MatronFight fight = new MatronFight(new Random(4), .5, false);
        Player player = new Player(0, 0, 12);
        for (Act feat : new Act[] {Act.RAIN, Act.ROOTS, Act.PLAGUE}) {
            fight.next(feat);
            for (int t = 0; t < 1500 && fight.act() != feat; t++) turn(fight, player);
            while (fight.act() == feat) {
                assertEquals(0, fight.share(Part.HEAD));
                assertTrue(fight.immune());
                turn(fight, player);
            }
            assertEquals(Act.STUN, fight.act());
            assertTrue(fight.share(Part.HEAD) > 1 && !fight.immune(), "she has withered");
        }
    }

    private static void turn(MatronFight fight, Player player) {
        player.play(fight);
        fight.tick(List.of(player.prey()), 1);
    }

    @Test
    void theMarksShowExactlyWhomABlowHits() {
        for (Act act : Act.values()) {
            if (act == Act.ENTER || act == Act.WATCH || act == Act.STUN) continue;
            for (int seed = 0; seed < 40; seed++) {
                Random random = new Random(seed);
                MatronFight fight = new MatronFight(random, .5, seed % 2 == 0);
                fight.watch(1);
                fight.tick(List.of(spot(random), spot(random)), 1);
                fight.begin(act);
                for (int t = 0; t < 900 && fight.act() == act; t++) {
                    // Everybody stands somewhere else in every tick, so nobody can be where the mark is by luck.
                    List<Prey> party = List.of(spot(random), spot(random), spot(random));
                    List<Boolean> warned = party.stream()
                            .map(p -> fight.threatens(p.x(), p.z()))
                            .toList();
                    int ill = fight.ill;
                    for (Blow blow : fight.tick(party, 1))
                        assertTrue(ill >= 0 || warned.get(blow.who()), act + " without a mark at " + fight.at());
                }
            }
        }
    }

    @Test
    void theMoldSpreadsUntilSheIsBrokenAndIsGoneInAFeat() {
        MatronFight fight = new MatronFight(new Random(5), .5, false);
        fight.watch(1);
        Player player = new Player(0, 0, 12);
        int most = 0;
        for (int t = 0; t < 1200; t++) {
            // Somebody who does nothing about it.
            fight.tick(List.of(player.prey()), 1);
            most = Math.max(most, covered(fight));
        }
        assertTrue(most > 180, "a good part of the glade is overgrown: " + most);
        assertTrue(most < 600, "there is always room: " + most);
        Daughter daughter =
                fight.daughters.stream().filter(Daughter::whole).findFirst().orElseThrow();
        for (int i = 0; i < 3; i++) fight.cracks(daughter, .5);
        for (int t = 0; t < 60; t++) fight.tick(List.of(player.prey()), 1);
        assertTrue(!fight.mold.covers(daughter.x, daughter.z), "it withers with her");
        fight.next(Act.RAIN);
        for (int t = 0; t < 800 && fight.act() != Act.RAIN; t++) fight.tick(List.of(player.prey()), 1);
        for (int t = 0; t < MatronFight.CLOUDS; t++) fight.tick(List.of(player.prey()), 1);
        assertEquals(0, covered(fight), "nobody has to run over it when it rains");
    }

    private static int covered(MatronFight fight) {
        int n = 0;
        for (int i = 0; i < Mold.SIDE * Mold.SIDE; i++) if (fight.mold.covers(i)) n++;
        return n;
    }

    @Test
    void aCapThatHasKeptSomebodyDryFoldsAndTheNextOneIsNeverFar() {
        for (int seed = 0; seed < 20; seed++) {
            Random random = new Random(seed);
            MatronFight fight = new MatronFight(random, .5, true);
            fight.watch(1);
            List<Player> party = List.of(
                    new Player(0, spot(random).x(), 12),
                    new Player(1, 12, spot(random).z()));
            fight.tick(party.stream().map(Player::prey).toList(), .3);
            fight.begin(Act.RAIN);
            while (fight.act() == Act.RAIN) {
                party.forEach(player -> player.play(fight));
                fight.tick(party.stream().map(Player::prey).toList(), .3);
                if (fight.shower >= fight.showers - 1 || fight.at() < MatronFight.CLOUDS || fight.since() != 0)
                    continue;
                for (Player player : party)
                    assertTrue(
                            fight.parasols.stream()
                                    .anyMatch(cap -> cap.open()
                                            && Math.hypot(cap.x - player.x, cap.z - player.z) < 12 + MatronFight.DRY),
                            seed + ": there is somewhere to go");
            }
        }
    }

    @Test
    void whoeverIsIllAlwaysHasAWayToTheSpring() {
        for (int seed = 0; seed < 30; seed++) {
            Random random = new Random(seed);
            MatronFight fight = new MatronFight(random, .5, true);
            fight.watch(1);
            Player player = new Player(0, 4, 12);
            fight.tick(List.of(player.prey()), .3);
            fight.begin(Act.PLAGUE);
            int healed = 0, ill = fight.ill;
            while (fight.act() == Act.PLAGUE) {
                turn(fight, player);
                if (fight.ill >= 0) assertNotNull(fight.gush);
                if (ill >= 0 && fight.ill < 0) healed++;
                ill = fight.ill;
            }
            assertEquals(3, healed, "seed " + seed);
            assertEquals(0, fight.failed, "seed " + seed);
        }
    }

    @Test
    void theSpringsTheKnotsAndTheToadstoolsLeaveEachOtherRoom() {
        for (MatronFight.Spring spring : MatronFight.SPRINGS) {
            assertTrue(GLADE.edge(spring.x(), spring.z()) < -MatronFight.BASIN - .5, "it lies in the glade");
            double way = MatronFight.drinks(spring);
            for (double[] stem : Lair.PARASOLS) {
                assertTrue(spring.far(stem[0], stem[1]) > MatronFight.DRY + MatronFight.BASIN + 1);
                assertTrue(Math.hypot(
                                stem[0] - MatronFight.KNOTS * Math.sin(way),
                                stem[1] - MatronFight.KNOTS * Math.cos(way))
                        > Lair.STEM + 3);
            }
        }
    }
}
