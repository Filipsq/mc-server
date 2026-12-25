package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pl.mchosting.server.legendy.Lair.COURT;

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
import pl.mchosting.server.legendy.LancerFight.Act;
import pl.mchosting.server.legendy.LancerFight.Mirror;
import pl.mchosting.server.legendy.LancerFight.Obelisk;

/** Avar's fight has to be fair: whoever does what a feat asks for walks out of it whole, the others pay. */
class LancerFightTest {
    /** Blocks somebody covers in a tick who is too tired to run and who is not, and how long they take to see it. */
    private static final double WALK = .21, RUN = .27;

    private static final int NOTICES = 8;
    /** How near to the middle of an obelisk somebody gets: the corners of its blocks stand out a little. */
    private static final double AROUND = Lair.OBELISK + .8;

    /** Somewhere to go, and on which side of an obelisk to get there: 1, -1, or 0 for the nearer one. */
    private record Plan(double x, double z, int side) {}

    /** Somebody who plays: goes to the nearest spot that is good and that they get to unhurt. */
    private static final class Player {
        double x, z;
        private Plan plan;
        private int thinks;

        Player(double x, double z) {
            this.x = x;
            this.z = z;
            plan = new Plan(x, z, 0);
        }

        void play(LancerFight fight) {
            if (!good(fight, plan) && ++thinks >= NOTICES) {
                thinks = 0;
                plan = plans(fight);
            }
            double[] to = step(fight, x, z, plan);
            x = to[0];
            z = to[1];
        }

        private Plan plans(LancerFight fight) {
            List<Plan> plans = new ArrayList<>();
            for (double tx = -20; tx <= 20; tx++)
                for (double tz = -20; tz <= 20; tz++) {
                    if (COURT.edge(tx, tz) > -.8) continue;
                    plans.add(new Plan(tx, tz, 0));
                    if (round(x, z, tx, tz) == null) continue;
                    plans.add(new Plan(tx, tz, -1));
                    plans.add(new Plan(tx, tz, 1));
                }
            plans.sort(Comparator.comparingDouble(plan -> Math.hypot(plan.x - x, plan.z - z)));
            // After the great ray to the next obelisk, as the bar says: towards it there is not time enough.
            if (fight.act() == Act.BEAM && fight.at() > LancerFight.CHARGES)
                return plans.stream()
                        .filter(plan -> good(fight, plan))
                        .min(Comparator.comparingDouble(
                                plan -> fight.comes(plan.x, plan.z) + Math.hypot(plan.x - x, plan.z - z) / 2))
                        .orElse(plan);
            return plans.stream()
                    .filter(plan -> good(fight, plan))
                    .findFirst()
                    .or(() -> plans.stream()
                            .filter(plan -> whole(fight, plan, 40))
                            .findFirst())
                    // Too late, but nobody just stands there.
                    .or(() -> plans.stream()
                            .filter(plan -> !fight.threatens(plan.x, plan.z))
                            .findFirst())
                    .orElse(plan);
        }

        private static double[] step(LancerFight fight, double x, double z, Plan plan) {
            double dx = plan.x - x, dz = plan.z - z, far = Math.hypot(dx, dz);
            if (far < 1e-6) return new double[] {x, z};
            // Nobody has the breath for every blow, so the great feats must be fair to those who walk.
            double step = Math.min(fight.act().feat() ? WALK : RUN, far), way = Math.atan2(dx, dz);
            double[] at = round(x, z, plan.x, plan.z);
            if (at != null) {
                double to = Math.atan2(at[0] - x, at[1] - z), off = Math.IEEEremainder(way - to, 2 * Math.PI);
                double half = Math.asin(Math.min(1, AROUND / Math.hypot(at[0] - x, at[1] - z)));
                way = to + half * (plan.side == 0 ? Math.copySign(1, off) : plan.side);
            }
            return new double[] {x + step * Math.sin(way), z + step * Math.cos(way)};
        }

        /** The obelisk, or what is left of it, that they have to go round on the way there, or null. */
        private static double[] round(double x, double z, double goalX, double goalZ) {
            double dx = goalX - x, dz = goalZ - z, far = Math.hypot(dx, dz);
            for (double[] at : Lair.OBELISKS) {
                double ox = at[0] - x, oz = at[1] - z, near = Math.hypot(ox, oz);
                boolean ahead = ox * dx + oz * dz > 0, close = near < AROUND;
                if (near < far + 1 && ahead && (close || Math.abs(ox * dz - oz * dx) / far < AROUND)) return at;
            }
            return null;
        }

        /** Whether it is worth going there: unhurt on the way, unhurt there, and that is where the feat is solved. */
        private boolean good(LancerFight fight, Plan plan) {
            boolean solves = switch (fight.act()) {
                case MIRRORS ->
                    fight.mirrors.stream().allMatch(mirror -> mirror.shines >= 0)
                            || fight.mirrors.stream()
                                    .anyMatch(mirror -> mirror.shines < 0 && mirror.near(plan.x, plan.z));
                case BEAM ->
                    fight.at() >= LancerFight.OVER
                            || fight.obelisks.stream()
                                    .anyMatch(o -> o.stands() && o.shadows(plan.x, plan.z, fight.now()));
                default -> true;
            };
            return solves && whole(fight, plan, 100);
        }

        /** Whether they get there unhurt and are not hurt there for so many ticks. */
        private boolean whole(LancerFight fight, Plan plan, int stay) {
            double px = x, pz = z;
            int tick = 0;
            for (; tick < 180 && Math.hypot(plan.x - px, plan.z - pz) > 1e-6; tick++) {
                double[] to = step(fight, px, pz, plan);
                px = to[0];
                pz = to[1];
                if (hurts(fight, px, pz, tick + 1)) return false;
            }
            for (int stays = tick + 1; stays < tick + stay; stays++)
                if (hurts(fight, plan.x, plan.z, stays)) return false;
            return true;
        }

        /** Whether somebody who is there in so many ticks is hurt by what can be seen now. */
        private static boolean hurts(LancerFight fight, double x, double z, int later) {
            int then = fight.now() + later, at = fight.at() + later;
            double far = Math.hypot(x, z);
            // Nobody trusts the very edge of what is red.
            // He goes through a lane himself and needs a moment for it; everything else hits in a single tick.
            int takes = fight.dash == null ? 2 : 9;
            for (double[] off : new double[][] {{0, 0}, {.4, 0}, {-.4, 0}, {0, .4}, {0, -.4}}) {
                for (DuelFight.Mark mark : fight.marks)
                    if (then <= mark.hit()
                            && then > mark.hit() - takes
                            && mark.ground().hits(x + off[0], z + off[1])) return true;
                for (LancerFight.Wall wall : fight.walls)
                    if (Math.abs(wall.along(x, z) - wall.at(then)) < LancerFight.THICK + .4
                            && then > wall.leaves
                            && !wall.open(x + off[0], z + off[1])) return true;
            }
            for (DuelFight.Fall fall : fight.falls)
                if (Math.abs(then - fall.hit()) < 3 && Math.hypot(x - fall.x(), z - fall.z()) < fall.radius() + .4)
                    return true;
            if (fight.act() == Act.STORM) return at >= LancerFight.RISES && far < LancerFight.DEVIL + .4;
            if (fight.act() != Act.BEAM || at >= LancerFight.OVER) return false;
            if (far < LancerFight.BURNS + .4) return at >= LancerFight.BLAZES;
            double wayX = Math.sin(fight.points(at)), wayZ = Math.cos(fight.points(at));
            boolean on = x * wayX + z * wayZ > 0 && Math.abs(x * wayZ - z * wayX) < LancerFight.WIDE + .4;
            return at >= LancerFight.CHARGES - 2 && on && fight.shelter(x, z, then) == null;
        }

        Prey prey() {
            return new Prey(x, z, true);
        }
    }

    /** What happened while somebody lived through one act. */
    private record Tale(List<Blow> blows, Act after, double healed, int marks) {}

    private static Tale live(Act what, boolean awakened, long seed, boolean plays, int players) {
        Random random = new Random(seed);
        LancerFight fight = new LancerFight(random, .5, awakened);
        place(fight, random);
        List<Player> party = new ArrayList<>();
        while (party.size() < players) {
            Prey spot = spot(random);
            double far = Math.hypot(spot.x() - fight.x, spot.z() - fight.z);
            // He does not strike at those who are out of his reach, and nobody stands inside him.
            if (far < 1.6 || what == Act.WHEEL && far > LancerFight.OUTER) continue;
            if (COURT.edge(spot.x(), spot.z()) < -1) party.add(new Player(spot.x(), spot.z()));
        }
        fight.tick(party.stream().map(Player::prey).toList(), .5);
        fight.begin(what);
        List<Blow> blows = new ArrayList<>();
        double healed = 0;
        int most = 0;
        for (int t = 0; t < 1200 && fight.act() == what; t++) {
            if (plays) party.forEach(player -> player.play(fight));
            blows.addAll(fight.tick(party.stream().map(Player::prey).toList(), .5));
            healed += fight.healed();
            for (DuelFight.Mark mark : fight.marks)
                if (mark.born() == fight.now()) most = Math.max(most, displays(mark));
        }
        return new Tale(blows, fight.act(), healed, most);
    }

    /** He stands somewhere in the court, as if the fight had gone on for a while. */
    private static void place(LancerFight fight, Random random) {
        do {
            fight.x = random.nextDouble() * 36 - 18;
            fight.z = random.nextDouble() * 36 - 18;
        } while (COURT.edge(fight.x, fight.z) > -2.7);
        fight.faces = random.nextDouble() * 6;
        fight.watch(1);
    }

    private static int displays(DuelFight.Mark mark) {
        DangerShape shape = DangerShape.of(mark.ground(), mark.order(), 22, 6);
        return shape.fields().size() + shape.rim().size();
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"STORM", "MIRRORS", "BEAM"})
    void whoeverDoesWhatAFeatAsksForIsNotHurt(Act feat) {
        for (boolean awakened : new boolean[] {false, true})
            for (int players = 1; players <= 2; players++) {
                int hurt = 0, marks = 0, rounds = 40;
                for (int seed = 0; seed < rounds; seed++) {
                    Tale tale = live(feat, awakened, seed, true, players);
                    if (!tale.blows.isEmpty()) hurt++;
                    marks = Math.max(marks, tale.marks);
                    assertEquals(Act.STUN, tale.after, feat + " " + seed + ": he lies in the court afterwards");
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
            names = {"STORM", "MIRRORS", "BEAM"})
    void whoeverStandsStillPays(Act feat) {
        int hurt = 0, rounds = 60;
        for (int seed = 0; seed < rounds; seed++) {
            Tale tale = live(feat, false, seed, false, 1);
            if (tale.blows.stream().mapToInt(Blow::damage).sum() >= 26) hurt++;
            if (feat == Act.MIRRORS) assertTrue(tale.healed > 0, "he has gathered strength");
        }
        assertTrue(hurt >= rounds * 3 / 5, feat + " hurts only " + hurt + " of " + rounds);
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"LUNGE", "WHEEL", "FAN", "DIVE", "RAIN"})
    void aCommonBlowMissesWhoeverWatchesIt(Act blow) {
        for (boolean awakened : new boolean[] {false, true}) {
            int hurt = 0, still = 0, rounds = 60;
            for (int seed = 0; seed < rounds; seed++) {
                if (!live(blow, awakened, seed, true, 1).blows.isEmpty()) hurt++;
                if (!live(blow, awakened, seed, false, 1).blows.isEmpty()) still++;
            }
            String name = blow + (awakened ? " awakened" : "");
            assertTrue(hurt <= rounds / 8, name + " hurts " + hurt + " of " + rounds);
            // Whoever has an obelisk before them is safe from everything that is thrust or shines.
            assertTrue(still >= rounds * 3 / 5, name + " hurts only " + still + " of those who stand still");
        }
    }

    private static List<Act> feats(LancerFight fight, double health, int ticks) {
        List<Act> feats = new ArrayList<>();
        Player player = new Player(0, 12);
        Act last = Act.ENTER;
        for (int t = 0; t < ticks && health > 0; t++) {
            player.play(fight);
            fight.tick(List.of(player.prey()), health);
            Act act = fight.act();
            if (act != last && act.feat()) feats.add(act);
            last = act;
            // The hardest blow there is, as often as he can be hurt.
            if (fight.share(Part.HEAD) > 0 && !fight.immune()) health = Math.max(fight.hold(), health - .2);
        }
        assertEquals(0, health);
        return feats;
    }

    @Test
    void everyFeatComesInTurnHoweverHardTheBlows() {
        LancerFight fight = new LancerFight(new Random(3), .5, false);
        assertEquals(List.of(Act.STORM, Act.MIRRORS, Act.BEAM, Act.STORM), feats(fight, 1, 12000));
        assertTrue(fight.awakened(), "the mirrors end his first phase");
    }

    @Test
    void whoeverComesBackIntoALostFightGoesOnWhereItEnded() {
        assertEquals(List.of(Act.STORM), feats(new LancerFight(new Random(2), .5, true), .1, 12000));
    }

    @Test
    void nothingHurtsHimBeforeAFeatIsDone() {
        LancerFight fight = new LancerFight(new Random(4), .5, false);
        Player player = new Player(0, 12);
        for (Act feat : new Act[] {Act.STORM, Act.MIRRORS, Act.BEAM}) {
            fight.next(feat);
            for (int t = 0; t < 1500 && fight.act() != feat; t++) turn(fight, player);
            while (fight.act() == feat) {
                assertEquals(0, fight.share(Part.HEAD));
                assertTrue(fight.immune());
                turn(fight, player);
            }
            assertEquals(Act.STUN, fight.act());
            assertTrue(fight.share(Part.HEAD) > 1 && !fight.immune(), "he lies there");
        }
    }

    private static void turn(LancerFight fight, Player player) {
        player.play(fight);
        fight.tick(List.of(player.prey()), 1);
    }

    @Test
    void theMarksShowExactlyWhomABlowHits() {
        for (Act act : new Act[] {Act.LUNGE, Act.WHEEL, Act.FAN, Act.DIVE, Act.RAIN, Act.STORM, Act.MIRRORS, Act.BEAM})
            for (int seed = 0; seed < 60; seed++) {
                Random random = new Random(seed);
                LancerFight fight = new LancerFight(random, .5, seed % 2 == 0);
                place(fight, random);
                fight.tick(List.of(spot(random), spot(random)), 1);
                fight.begin(act);
                for (int t = 0; t < 900 && fight.act() == act; t++) {
                    // Everybody stands somewhere else in every tick, so nobody can be where the mark is by luck.
                    List<Prey> party = List.of(spot(random), spot(random), spot(random));
                    List<Boolean> warned = party.stream()
                            .map(p -> fight.threatens(p.x(), p.z()))
                            .toList();
                    for (Blow blow : fight.tick(party, 1))
                        assertTrue(warned.get(blow.who()), act + " without a mark at " + fight.at());
                }
            }
    }

    private static Prey spot(Random random) {
        double x, z;
        do {
            x = random.nextDouble() * 41 - 20.5;
            z = random.nextDouble() * 41 - 20.5;
        } while (!COURT.inside(x, z));
        return new Prey(x, z, true);
    }

    @Test
    void anObeliskFallsOnceItHasHiddenSomebodyAndTheNextOneIsNear() {
        for (int seed = 0; seed < 20; seed++) {
            LancerFight fight = new LancerFight(new Random(seed), .5, true);
            fight.watch(1);
            Player player = new Player(4 - seed % 9, 12 - seed);
            fight.tick(List.of(player.prey()), .3);
            fight.begin(Act.BEAM);
            int hurt = 0;
            while (fight.act() == Act.BEAM) {
                player.play(fight);
                hurt += fight.tick(List.of(player.prey()), 1).size();
            }
            long fell =
                    fight.obelisks.stream().filter(obelisk -> !obelisk.stands()).count();
            // Whoever runs ahead of the ray meets it once less.
            assertTrue(fell + hurt >= LancerFight.ROUNDS - 1, seed + ": one for every time it has not hurt them");
            assertTrue(fell <= LancerFight.ROUNDS && fight.obelisks.stream().anyMatch(Obelisk::stands), "one is left");
        }
    }

    @Test
    void theMirrorsStandOutInTheOpen() {
        LancerFight fight = new LancerFight(new Random(1), .5, false);
        for (double[] spot : LancerFight.MIRRORS) {
            assertTrue(COURT.edge(spot[0], spot[1]) < -LancerFight.BEFORE - 1, "there is room to step aside");
            assertNull(fight.shelter(spot[0], spot[1], 0), "his rays get there");
            assertTrue(new Mirror(spot[0], spot[1]).near(spot[0], spot[1]));
        }
    }

    @Test
    void heNeverStandsInAWallOrInAnObelisk() {
        for (int seed = 0; seed < 12; seed++) {
            Random random = new Random(seed);
            LancerFight fight = new LancerFight(random, .5, seed % 2 == 0);
            Player player = new Player(0, 12);
            for (int t = 0; t < 4000; t++) {
                player.play(fight);
                double x = fight.x, z = fight.z;
                fight.tick(List.of(player.prey()), Math.max(.3, 1 - t / 4000.0));
                if (fight.act() == Act.ENTER) continue;
                String who = "seed " + seed + ": " + fight.act() + " at " + fight.at() + " ";
                assertTrue(COURT.edge(fight.x, fight.z) < -1, who + "in the wall or in an obelisk");
                // Nobody sees where he goes high up in the sun.
                if (fight.act() == Act.DIVE && fight.at() == LancerFight.SEEN) continue;
                assertTrue(Math.hypot(fight.x - x, fight.z - z) < 4.5, who + "jumps");
            }
        }
    }
}
