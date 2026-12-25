package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pl.mchosting.server.legendy.Lair.REEF;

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
import pl.mchosting.server.legendy.DuelFight.Ring;
import pl.mchosting.server.legendy.EmperorFight.Act;
import pl.mchosting.server.legendy.EmperorFight.Bubble;
import pl.mchosting.server.legendy.EmperorFight.Rock;
import pl.mchosting.server.legendy.EmperorFight.Vent;
import pl.mchosting.server.legendy.EmperorFight.Wave;
import pl.mchosting.server.legendy.EmperorFight.Wreck;

/** The crowned crab's fight has to be fair: whoever does what a feat asks for walks out of it whole, the others pay. */
class EmperorFightTest {
    /** Blocks somebody covers in a tick who is too tired to run and who is not, and how long they take to see it. */
    private static final double WALK = .21, RUN = .27;

    private static final int NOTICES = 8;
    /** The height of a leap, tick by tick. */
    private static final double[] LEAP = {.42, .75, 1, 1.17, 1.25, 1.24, 1.15, .98, .74, .42, .02};
    /** How near to his middle somebody gets while all of him is over the sand. */
    private static final double BODY = 3.4;

    /** Where somebody is. */
    private record Spot(double x, double y, double z) {
        double far(double px, double pz) {
            return Math.hypot(px - x, pz - z);
        }
    }

    /** Somebody who plays: goes to the nearest spot that is good and that they get to unhurt. */
    private static final class Player {
        Spot at;
        private double goalX, goalZ;
        private int thinks, leaps = -1;

        Player(double x, double z) {
            at = new Spot(x, 0, z);
            goalX = x;
            goalZ = z;
        }

        void play(EmperorFight fight) {
            if (!good(fight, goalX, goalZ) && ++thinks >= NOTICES) {
                thinks = 0;
                plan(fight);
            }
            at = step(fight, at, goalX, goalZ, 0);
            if (leaps < 0 && rolls(fight)) leaps = 0;
            if (leaps < 0) return;
            at = new Spot(at.x, Math.max(LEAP[leaps++], fight.ground(at.x, at.z, fight.now())), at.z);
            if (leaps == LEAP.length) leaps = -1;
        }

        private boolean rolls(EmperorFight fight) {
            for (Ring ring : fight.rings) {
                double ahead = at.far(ring.x, ring.z) - ring.radius(fight.now());
                if (fight.now() >= ring.born - 3 && ahead > 0 && ahead < 2.4) return true;
            }
            return false;
        }

        private void plan(EmperorFight fight) {
            List<double[]> spots = new ArrayList<>();
            for (Rock rock : fight.rocks) spots.add(new double[] {rock.x, rock.z});
            boolean flood = fight.act() == Act.TIDE && !fight.rocks.isEmpty();
            for (double tx = -20; tx <= 20 && !flood; tx++)
                for (double tz = -14; tz <= 20; tz++) if (REEF.edge(tx, tz) < -.8) spots.add(new double[] {tx, tz});
            spots.sort(Comparator.comparingDouble(spot -> at.far(spot[0], spot[1])));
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

        /** Where somebody is a tick later who goes there: the water carries them, and every ledge takes a leap. */
        private static Spot step(EmperorFight fight, Spot at, double goalX, double goalZ, int later) {
            double x = at.x + fight.flowsX(at.x, at.z), z = at.z + fight.flowsZ(at.x, at.z);
            double far = Math.hypot(goalX - x, goalZ - z), way = Math.atan2(goalX - x, goalZ - z);
            // Nobody has the breath for every blow, so the great feats must be fair to those who walk.
            double fast = Math.min(far, fight.act().feat() ? WALK : RUN), near = Math.hypot(fight.x - x, fight.z - z);
            double off = Math.IEEEremainder(way - Math.atan2(fight.x - x, fight.z - z), 2 * Math.PI);
            double half = Math.asin(Math.min(1, (EmperorFight.BUMPS + .5) / near));
            // Round him, not through him.
            if (fight.act() == Act.SHELL && far > near && Math.abs(off) < half) way += Math.copySign(half, off) - off;
            x += fast * Math.sin(way);
            z += fast * Math.cos(way);
            double ground = fight.ground(x, z, fight.now() + later);
            if (ground > at.y + .6) return new Spot(at.x, at.y + .2, at.z);
            return new Spot(x, ground > at.y ? ground : Math.max(ground, at.y - .35), z);
        }

        /** Whether it is worth going there: unhurt on the way, unhurt there, and that is where the feat is solved. */
        private boolean good(EmperorFight fight, double tx, double tz) {
            return solves(fight, tx, tz) && whole(fight, tx, tz, fight.act() == Act.TIDE ? 60 : 100);
        }

        private static boolean solves(EmperorFight fight, double tx, double tz) {
            return switch (fight.act()) {
                // Up on a rock that has not held a wave yet.
                case TIDE ->
                    fight.rocks.isEmpty()
                            || fight.rocks.stream().anyMatch(rock -> rock.whole() && rock.far(tx, tz) < 1.2);
                // The golden geyser has to be between him and them.
                case SHELL -> {
                    Vent gold = fight.gold;
                    if (gold == null) yield true;
                    double wayX = tx - fight.x, wayZ = tz - fight.z, far = Math.max(.1, Math.hypot(wayX, wayZ));
                    double along = ((gold.x - fight.x) * wayX + (gold.z - fight.z) * wayZ) / far;
                    double aside = Math.abs((gold.x - fight.x) * wayZ - (gold.z - fight.z) * wayX) / far;
                    yield aside < 1.4 && along > -1 && far - along > 5 && far - along < 9;
                }
                default -> true;
            };
        }

        /** Whether they get there unhurt and are not hurt there for so many ticks. */
        private boolean whole(EmperorFight fight, double tx, double tz, int stay) {
            Spot spot = at;
            List<Bubble> bubbles = new ArrayList<>();
            for (Bubble b : fight.bubbles)
                if (b.burst < 0) bubbles.add(new Bubble(b.x, b.z, b.way, b.born, b.ends, b.after));
            int there = -1;
            for (int later = 1; later < 320 && (there < 0 || later < there + stay); later++) {
                spot = step(fight, spot, tx, tz, later);
                if (there < 0 && spot.far(tx, tz) < .3) there = later;
                for (Bubble bubble : bubbles) {
                    bubble.floats(new Prey(spot.x, spot.z, true), fight.now() + later);
                    if (fight.now() + later < bubble.ends && spot.far(bubble.x, bubble.z) < EmperorFight.TOUCH + .3)
                        return false;
                }
                if (hurts(fight, spot, later)) return false;
            }
            return true;
        }

        /** Whether somebody who is there in so many ticks is hurt by what can be seen now. */
        private static boolean hurts(EmperorFight fight, Spot spot, int later) {
            int then = fight.now() + later, at = fight.at() + later;
            double x = spot.x, z = spot.z, far = spot.far(fight.x, fight.z);
            // Nobody trusts the very edge of what is red.
            for (double[] off : new double[][] {{0, 0}, {.4, 0}, {-.4, 0}, {0, .4}, {0, -.4}}) {
                for (DuelFight.Mark mark : fight.marks)
                    if (then <= mark.hit()
                            && then > mark.hit() - 2
                            && mark.ground().hits(x + off[0], z + off[1])) return true;
                if (fight.dash != null
                        && then > fight.dash.leaves()
                        && then <= fight.dash.ends()
                        && fight.dash.covers(x + off[0], z + off[1])) return true;
            }
            for (Wave wave : fight.waves)
                if (Math.abs(wave.at(then) - z) < EmperorFight.THICK + .5 && spot.y < EmperorFight.DRY) return true;
            for (Wreck wreck : fight.wrecks)
                if (wreck.floats(then) && spot.far(wreck.x(then), wreck.z(then)) < EmperorFight.BULK + .3) return true;
            return switch (fight.act()) {
                // The crown is where he comes up; nobody lets it get near them.
                case BURROW -> at < fight.impact() && later < 30 && far < (at < EmperorFight.DIGS ? BODY : 5);
                case WHIRL ->
                    at >= EmperorFight.SWIRLS - 2
                            && at < EmperorFight.OVER
                            && EmperorFight.eye(x, z) < EmperorFight.CLAWS + .5;
                case DASH -> false;
                default -> far < BODY;
            };
        }

        Prey prey() {
            return new Prey(at.x, at.y, at.z, true);
        }
    }

    /** What happened while somebody lived through one act. */
    private record Tale(List<Blow> blows, Act after, double healed, int marks) {}

    private static Tale live(Act what, boolean awakened, long seed, boolean plays, int players) {
        Random random = new Random(seed);
        EmperorFight fight = new EmperorFight(random, .5, awakened);
        place(fight, random);
        List<Player> party = new ArrayList<>();
        while (party.size() < players) {
            Prey spot = spot(random);
            double far = Math.hypot(spot.x() - fight.x, spot.z() - fight.z);
            // He does not strike at those who are out of his reach, and nobody stands inside him.
            if (far < BODY + .2 || (what == Act.CLOSE || what == Act.SLAM) && far > EmperorFight.FAR) continue;
            if (REEF.edge(spot.x(), spot.z()) < -1) party.add(new Player(spot.x(), spot.z()));
        }
        fight.tick(party.stream().map(Player::prey).toList(), .5);
        fight.begin(what);
        List<Blow> blows = new ArrayList<>();
        double healed = 0;
        int most = 0;
        // The bubbles float on when he does something else.
        for (int t = 0; t < 1200 && (fight.act() == what || what == Act.BUBBLES && !fight.bubbles.isEmpty()); t++) {
            if (plays) party.forEach(player -> player.play(fight));
            blows.addAll(fight.tick(party.stream().map(Player::prey).toList(), .5));
            healed += fight.healed();
            for (DuelFight.Mark mark : fight.marks)
                if (mark.born() == fight.now()) most = Math.max(most, displays(mark));
            if (what == Act.BUBBLES && fight.act() != what) fight.watch(1000);
        }
        return new Tale(blows, fight.act(), healed, most);
    }

    /** He stands somewhere on the beach, as if the fight had gone on for a while. */
    private static void place(EmperorFight fight, Random random) {
        do {
            fight.x = random.nextDouble() * 34 - 17;
            fight.z = random.nextDouble() * 34 - 17;
        } while (REEF.edge(fight.x, fight.z) > -4.2);
        fight.faces = random.nextDouble() * 6;
        fight.watch(1);
    }

    private static Prey spot(Random random) {
        double x, z;
        do {
            x = random.nextDouble() * 41 - 20.5;
            z = random.nextDouble() * 41 - 20.5;
        } while (!REEF.inside(x, z));
        return new Prey(x, z, true);
    }

    private static int displays(DuelFight.Mark mark) {
        DangerShape shape = DangerShape.of(mark.ground(), mark.order(), 22, 6);
        return shape.fields().size() + shape.rim().size();
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"TIDE", "SHELL", "WHIRL"})
    void whoeverDoesWhatAFeatAsksForIsNotHurt(Act feat) {
        for (boolean awakened : new boolean[] {false, true})
            for (int players = 1; players <= 2; players++) {
                int hurt = 0, marks = 0, rounds = 40;
                for (int seed = 0; seed < rounds; seed++) {
                    Tale tale = live(feat, awakened, seed, true, players);
                    if (!tale.blows.isEmpty()) hurt++;
                    marks = Math.max(marks, tale.marks);
                    assertEquals(Act.STUN, tale.after, feat + " " + seed + ": he lies on the beach afterwards");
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
            names = {"TIDE", "SHELL", "WHIRL"})
    void whoeverStandsStillPays(Act feat) {
        int hurt = 0, rounds = 60;
        for (int seed = 0; seed < rounds; seed++) {
            Tale tale = live(feat, false, seed, false, 1);
            if (tale.blows.stream().mapToInt(Blow::damage).sum() >= 26) hurt++;
        }
        assertTrue(hurt >= rounds * 3 / 5, feat + " hurts only " + hurt + " of " + rounds);
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"CLOSE", "SLAM", "DASH", "BURROW", "BUBBLES"})
    void aCommonBlowMissesWhoeverWatchesIt(Act blow) {
        for (boolean awakened : new boolean[] {false, true}) {
            // He only learns to blow them in his second phase.
            if (blow == Act.BUBBLES && !awakened) continue;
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

    private static List<Act> feats(EmperorFight fight, double health, int ticks) {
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
        EmperorFight fight = new EmperorFight(new Random(3), .5, false);
        assertEquals(List.of(Act.TIDE, Act.SHELL, Act.WHIRL, Act.TIDE), feats(fight, 1, 12000));
        assertTrue(fight.awakened(), "the shell ends his first phase");
    }

    @Test
    void whoeverComesBackIntoALostFightGoesOnWhereItEnded() {
        assertEquals(List.of(Act.TIDE), feats(new EmperorFight(new Random(2), .5, true), .1, 12000));
    }

    @Test
    void nothingHurtsHimBeforeAFeatIsDone() {
        EmperorFight fight = new EmperorFight(new Random(4), .5, false);
        Player player = new Player(0, 12);
        for (Act feat : new Act[] {Act.TIDE, Act.SHELL, Act.WHIRL}) {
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

    @Test
    void underTheSandNothingReachesHimAndAClawThatIsStuckTakesMore() {
        EmperorFight fight = new EmperorFight(new Random(5), .5, false);
        Player player = new Player(0, 8);
        boolean buried = false, stuck = false;
        for (int t = 0; t < 4000; t++) {
            turn(fight, player);
            double claw = Math.max(fight.share(Part.RIGHT), fight.share(Part.LEFT));
            if (fight.buried()) {
                buried = true;
                assertEquals(0, Math.max(claw, fight.share(Part.HEAD)));
            } else if (claw > 1 && fight.act() != Act.STUN) {
                stuck = true;
                assertTrue(fight.at() >= fight.impact(), "only after the blow");
                assertEquals("SZCZYPCE UTKNĘŁY • bij", fight.hint());
            }
        }
        assertTrue(buried && stuck);
    }

    private static void turn(EmperorFight fight, Player player) {
        player.play(fight);
        fight.tick(List.of(player.prey()), 1);
    }

    @Test
    void theMarksShowExactlyWhomABlowHits() {
        for (Act act : Act.values()) {
            if (act == Act.ENTER || act == Act.WATCH || act == Act.STUN) continue;
            for (int seed = 0; seed < 40; seed++) {
                Random random = new Random(seed);
                EmperorFight fight = new EmperorFight(random, .5, seed % 2 == 0);
                place(fight, random);
                fight.tick(List.of(spot(random), spot(random)), 1);
                fight.begin(act);
                for (int t = 0; t < 900 && fight.act() == act; t++) {
                    // Everybody stands somewhere else in every tick, so nobody can be where the mark is by luck.
                    List<Prey> party = List.of(on(fight, random), on(fight, random), on(fight, random));
                    List<Boolean> warned = party.stream()
                            .map(p -> fight.threatens(p.x(), p.z()))
                            .toList();
                    boolean ring = !fight.rings.isEmpty();
                    for (Blow blow : fight.tick(party, 1))
                        assertTrue(ring || warned.get(blow.who()), act + " without a mark at " + fight.at());
                }
            }
        }
    }

    /** Somewhere on the beach, or on the rock that stands there. */
    private static Prey on(EmperorFight fight, Random random) {
        Prey spot = spot(random);
        return new Prey(spot.x(), fight.ground(spot.x(), spot.z()), spot.z(), true);
    }

    @Test
    void aRockHoldsOneWaveAndAnotherOneIsNeverFar() {
        for (int seed = 0; seed < 20; seed++) {
            EmperorFight fight = new EmperorFight(new Random(seed), .5, true);
            fight.watch(1);
            Player player = new Player(4 - seed % 9, 12 - seed);
            fight.tick(List.of(player.prey()), .3);
            fight.begin(Act.TIDE);
            int cracked = 0;
            while (fight.act() == Act.TIDE) {
                turn(fight, player);
                for (Rock rock : fight.rocks) {
                    if (rock.cracked != fight.now()) continue;
                    cracked++;
                    assertTrue(
                            fight.rocks.stream().anyMatch(next -> next.whole() && next.far(rock.x, rock.z) < 12),
                            seed + ": there is somewhere to go");
                }
            }
            assertTrue(cracked >= 3, seed + ": every wave breaks the rock somebody stands on");
        }
    }

    @Test
    void theRocksAndTheGeysersLeaveEachOtherRoom() {
        for (int[] rock : EmperorFight.CORALS) {
            assertTrue(REEF.edge(rock[0], rock[1]) < -4, "it does not grow into the cliffs");
            for (double[] vent : EmperorFight.VENTS) assertTrue(Math.hypot(rock[0] - vent[0], rock[1] - vent[1]) > 5.5);
        }
        assertEquals(Rock.HIGH, Rock.high(0, 0));
        assertEquals(0, Rock.high(3, 3));
        assertTrue(Rock.HIGH > EmperorFight.DRY, "no wave gets up there");
    }

    @Test
    void heNeverStandsInTheCliffs() {
        for (int seed = 0; seed < 12; seed++) {
            Random random = new Random(seed);
            EmperorFight fight = new EmperorFight(random, .5, seed % 2 == 0);
            Player player = new Player(0, 12);
            for (int t = 0; t < 4000; t++) {
                player.play(fight);
                double x = fight.x, z = fight.z;
                fight.tick(List.of(player.prey()), Math.max(.3, 1 - t / 4000.0));
                String who = "seed " + seed + ": " + fight.act() + " at " + fight.at() + " ";
                assertTrue(Math.hypot(fight.x - x, fight.z - z) < 1.8, who + "jumps");
                // The lagoon is his home.
                if (fight.act() == Act.TIDE) continue;
                assertTrue(REEF.edge(fight.x, fight.z) < -3, who + "in the cliffs");
            }
        }
    }
}
