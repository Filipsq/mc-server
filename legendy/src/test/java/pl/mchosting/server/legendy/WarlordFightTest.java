package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pl.mchosting.server.legendy.Lair.CAMP;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import pl.mchosting.server.legendy.DuelFight.Blow;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.DuelFight.Ring;
import pl.mchosting.server.legendy.WarlordFight.Act;
import pl.mchosting.server.legendy.WarlordFight.Drum;
import pl.mchosting.server.legendy.WarlordFight.Trunk;

/** The goblin king's fight has to be fair: whoever does what a feat asks for walks out of it whole, the others pay. */
class WarlordFightTest {
    /** Blocks somebody covers in a tick who is too tired to run and who is not, and how long they take to see it. */
    private static final double WALK = .21, RUN = .27;

    private static final int NOTICES = 8;
    /** The height of a leap, tick by tick. */
    private static final double[] LEAP = {.42, .75, 1, 1.17, 1.25, 1.24, 1.15, .98, .74, .42, .02};

    /** Somebody who plays: walks to the nearest spot that is good now and leaps over what runs along the floor. */
    private static final class Player {
        double x, z, y;
        private double goalX, goalZ;
        private int thinks, leaps = -1, hits;

        Player(double x, double z) {
            goalX = this.x = x;
            goalZ = this.z = z;
        }

        void play(WarlordFight fight) {
            if (!good(fight, goalX, goalZ) && ++thinks >= NOTICES) {
                thinks = 0;
                double best = Double.MAX_VALUE;
                for (double tx = -20; tx <= 20; tx += .5)
                    for (double tz = -20; tz <= 20; tz += .5) {
                        double far = Math.hypot(tx - x, tz - z);
                        if (far < best && good(fight, tx, tz)) {
                            best = far;
                            goalX = tx;
                            goalZ = tz;
                        }
                    }
            }
            double dx = goalX - x, dz = goalZ - z, far = Math.hypot(dx, dz);
            // Nobody has the breath for every blow, so the great feats must be fair to those who walk.
            double step = Math.min(fight.act().feat() ? WALK : RUN, far);
            if (far > 1e-6) {
                double[] to = around(x + dx / far * step, z + dz / far * step);
                x = to[0];
                z = to[1];
            }
            if (leaps < 0 && rolls(fight)) leaps = 0;
            y = leaps < 0 ? 0 : LEAP[leaps++];
            if (leaps == LEAP.length) leaps = -1;
            hits++;
            for (Drum drum : fight.drums)
                if (drum.whole() && hits >= 10 && Math.hypot(drum.x - x, drum.z - z) < Drum.RADIUS + 2) {
                    fight.cracks(drum, .3);
                    hits = 0;
                }
        }

        /** Nobody walks through a trunk. */
        private static double[] around(double x, double z) {
            for (double[] trunk : Lair.TRUNKS) {
                double dx = x - trunk[0], dz = z - trunk[1], far = Math.hypot(dx, dz);
                if (far < Lair.TRUNK + .3)
                    return new double[] {
                        trunk[0] + dx / far * (Lair.TRUNK + .31) - .1 * dz / far,
                        trunk[1] + dz / far * (Lair.TRUNK + .31) + .1 * dx / far
                    };
            }
            return new double[] {x, z};
        }

        private boolean rolls(WarlordFight fight) {
            for (Ring ring : fight.rings) {
                double ahead = Math.hypot(x - ring.x, z - ring.z) - ring.radius(fight.now());
                if (fight.now() >= ring.born - 3 && ahead > 0 && ahead < 2.4) return true;
            }
            return false;
        }

        private static boolean good(WarlordFight fight, double x, double z) {
            if (CAMP.edge(x, z) > -.6) return false;
            for (double[] off : new double[][] {{0, 0}, {.4, 0}, {-.4, 0}, {0, .4}, {0, -.4}})
                if (fight.threatens(x + off[0], z + off[1])) return false;
            return switch (fight.act()) {
                case BULL -> fight.sticks() || fight.rush != null || before(fight, x, z);
                case WHIRL -> fight.sticks() || behind(fight, x, z);
                case DRUMS ->
                    fight.drums.stream().noneMatch(Drum::whole)
                            || fight.drums.stream()
                                    .anyMatch(d -> d.whole() && Math.hypot(d.x - x, d.z - z) < Drum.RADIUS + 1.8);
                default -> true;
            };
        }

        /** Whether a charge at somebody at this spot ends at a trunk right behind them. */
        private static boolean before(WarlordFight fight, double x, double z) {
            WarlordFight.Rush lane = fight.lane(new Prey(x, z, true));
            if (lane.into() == null) return false;
            double behind = Math.hypot(lane.into().x - x, lane.into().z - z);
            return behind < Lair.TRUNK + 3 && lane.aside(lane.into().x, lane.into().z) < 1;
        }

        /** Whether a trunk stands between him and this spot. */
        private static boolean behind(WarlordFight fight, double x, double z) {
            double dx = x - fight.x, dz = z - fight.z, far = Math.hypot(dx, dz);
            return fight.trunks.stream().filter(Trunk::stands).anyMatch(trunk -> {
                double tx = trunk.x - fight.x, tz = trunk.z - fight.z, along = (tx * dx + tz * dz) / far;
                return along > 0 && along < far && Math.abs(tx * dz - tz * dx) / far < Lair.TRUNK;
            });
        }

        Prey prey() {
            return new Prey(x, y, z, true);
        }
    }

    /** What happened while somebody lived through one act. */
    private record Tale(List<Blow> blows, Act after, double healed, int marks) {}

    private static Tale live(Act what, boolean awakened, long seed, boolean plays, int players) {
        Random random = new Random(seed);
        WarlordFight fight = new WarlordFight(random, .5, awakened, false);
        place(fight, random);
        List<Player> party = new ArrayList<>();
        while (party.size() < players) {
            Prey spot = spot(random);
            double far = Math.hypot(spot.x() - fight.x, spot.z() - fight.z);
            // He does not strike at those who are out of his reach, and nobody stands inside him.
            if (far < 2.2 || (what == Act.CHOP || what == Act.SWEEP) && far > WarlordFight.AXE) continue;
            if (CAMP.edge(spot.x(), spot.z()) < -1) party.add(new Player(spot.x(), spot.z()));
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

    /** He stands somewhere in the yard, as if the fight had gone on for a while. */
    private static void place(WarlordFight fight, Random random) {
        do {
            fight.x = random.nextDouble() * 32 - 16;
            fight.z = random.nextDouble() * 32 - 16;
        } while (CAMP.edge(fight.x, fight.z) > -3.7);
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
            names = {"BULL", "DRUMS", "SIEGE"})
    void whoeverDoesWhatAFeatAsksForIsNotHurt(Act feat) {
        for (boolean awakened : new boolean[] {false, true})
            for (int players = 1; players <= 2; players++) {
                int hurt = 0, marks = 0, rounds = 60;
                for (int seed = 0; seed < rounds; seed++) {
                    Tale tale = live(feat, awakened, seed, true, players);
                    if (!tale.blows.isEmpty()) hurt++;
                    marks = Math.max(marks, tale.marks);
                    assertEquals(Act.STUN, tale.after, feat + " " + seed + ": he lies in the yard afterwards");
                    assertEquals(0, tale.healed, feat + " " + seed);
                }
                assertTrue(marks <= DangerShape.MAX_DISPLAYS, feat + " needs " + marks + " marks");
                String who = feat + (awakened ? " awakened" : "") + " against " + players;
                assertTrue(hurt <= rounds * players / 10, who + " hurts " + hurt + " of " + rounds);
            }
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"BULL", "DRUMS", "SIEGE"})
    void whoeverStandsStillPays(Act feat) {
        int hurt = 0, rounds = 60;
        for (int seed = 0; seed < rounds; seed++) {
            Tale tale = live(feat, false, seed, false, 1);
            if (tale.blows.stream().mapToInt(Blow::damage).sum() >= 26) hurt++;
            if (tale.after != Act.STUN) assertTrue(tale.healed > 0, "he has gathered strength");
        }
        assertTrue(hurt >= rounds * 3 / 5, feat + " hurts only " + hurt + " of " + rounds);
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"CHOP", "SWEEP", "WHIRL", "RUSH", "LEAP", "BOMBS"})
    void aCommonBlowMissesWhoeverWatchesIt(Act blow) {
        for (boolean awakened : new boolean[] {false, true}) {
            int hurt = 0, still = 0, rounds = 60;
            for (int seed = 0; seed < rounds; seed++) {
                if (!live(blow, awakened, seed, true, 1).blows.isEmpty()) hurt++;
                if (!live(blow, awakened, seed, false, 1).blows.isEmpty()) still++;
            }
            String name = blow + (awakened ? " awakened" : "");
            assertTrue(hurt <= rounds / 8, name + " hurts " + hurt + " of " + rounds);
            // Whoever has a trunk before them is safe from the whirling axe and from most charges.
            int most = blow == Act.WHIRL ? rounds / 3 : blow == Act.RUSH ? rounds * 3 / 5 : rounds * 2 / 3;
            assertTrue(still >= most, name + " hurts only " + still + " of those who stand still");
        }
    }

    private static List<Act> feats(WarlordFight fight, double health, int ticks) {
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
        WarlordFight fight = new WarlordFight(new Random(3), .5, false, false);
        assertEquals(List.of(Act.BULL, Act.DRUMS, Act.SIEGE, Act.BULL), feats(fight, 1, 12000));
        assertTrue(fight.awakened(), "the drums end his first phase");
    }

    @Test
    void whoeverLearnsToPlaySeesOneFeatAndNoSecondPhase() {
        WarlordFight fight = new WarlordFight(new Random(3), .5, false, true);
        assertEquals(List.of(Act.BULL), feats(fight, 1, 12000));
        assertFalse(fight.awakened());
    }

    @Test
    void whoeverComesBackIntoALostFightGoesOnWhereItEnded() {
        assertEquals(List.of(Act.BULL), feats(new WarlordFight(new Random(2), .5, true, false), .1, 12000));
    }

    @Test
    void nothingHurtsHimBeforeAFeatIsDoneExceptAtATrunk() {
        WarlordFight fight = new WarlordFight(new Random(4), .5, false, false);
        Player player = new Player(0, 12);
        for (Act feat : new Act[] {Act.BULL, Act.DRUMS, Act.SIEGE}) {
            fight.next(feat);
            for (int t = 0; t < 1500 && fight.act() != feat; t++) turn(fight, player);
            int stuck = 0;
            while (fight.act() == feat) {
                turn(fight, player);
                if (fight.act() != feat) break;
                assertEquals(fight.sticks(), fight.share(Part.HEAD) > 0, feat + " at " + fight.at());
                assertEquals(fight.sticks(), !fight.immune(), feat + " at " + fight.at());
                if (fight.sticks()) stuck++;
            }
            assertEquals(feat == Act.BULL, stuck > 25, feat + " leaves " + stuck + " ticks");
            assertEquals(Act.STUN, fight.act());
            assertTrue(fight.share(Part.HEAD) > 1 && !fight.immune(), "he lies there");
        }
    }

    private static void turn(WarlordFight fight, Player player) {
        player.play(fight);
        fight.tick(List.of(player.prey()), 1);
    }

    @Test
    void theMarksShowExactlyWhomABlowHits() {
        for (Act act : new Act[] {Act.CHOP, Act.SWEEP, Act.RUSH, Act.LEAP, Act.BOMBS, Act.BULL, Act.SIEGE})
            for (int seed = 0; seed < 60; seed++) {
                Random random = new Random(seed);
                WarlordFight fight = new WarlordFight(random, .5, seed % 2 == 0, false);
                place(fight, random);
                fight.tick(List.of(spot(random), spot(random)), 1);
                fight.begin(act);
                for (int t = 0; t < 900 && fight.act() == act; t++) {
                    // Everybody stands somewhere else in every tick, so nobody can be where the mark is by luck.
                    List<Prey> party = List.of(spot(random), spot(random), spot(random));
                    List<Boolean> warned = party.stream()
                            .map(p -> fight.threatens(p.x(), p.z()))
                            .toList();
                    boolean ring = !fight.rings.isEmpty();
                    for (Blow blow : fight.tick(party, 1))
                        assertTrue(ring || warned.get(blow.who()), act + " without a mark at " + fight.at());
                }
            }
    }

    private static Prey spot(Random random) {
        double x, z;
        do {
            x = random.nextDouble() * 41 - 20.5;
            z = random.nextDouble() * 41 - 20.5;
        } while (!CAMP.inside(x, z));
        return new Prey(x, z, true);
    }

    @Test
    void aChargeEndsAtTheTrunkBehindWhomeverHeRunsAt() {
        for (double[] at : Lair.TRUNKS) {
            WarlordFight fight = new WarlordFight(new Random(1), .5, false, false);
            fight.x = fight.z = 0;
            fight.watch(1);
            double k = 1 - 4 / Math.hypot(at[0], at[1]);
            Prey prey = new Prey(k * at[0], k * at[1], true);
            fight.tick(List.of(prey), 1);
            fight.begin(Act.BULL);
            while (fight.rush == null) fight.tick(List.of(prey), 1);
            Trunk trunk = fight.rush.into();
            assertNotNull(trunk);
            assertEquals(at[0], trunk.x);
            assertEquals(at[1], trunk.z);
            // Whoever has stepped aside by then sees the trunk come down, away from him.
            Prey gone = new Prey(0, 15, true);
            while (trunk.stands()) assertEquals(List.of(), fight.tick(List.of(gone), 1));
            assertTrue(fight.sticks());
            assertTrue(trunk.crushes(1.3 * at[0], 1.3 * at[1]) && !trunk.crushes(.5 * at[0], .5 * at[1]));
            assertEquals(WarlordFight.BUTTS, Math.hypot(at[0] - fight.x, at[1] - fight.z), .1);
        }
    }

    @Test
    void heNeverStandsInAWallOrInATrunk() {
        for (int seed = 0; seed < 12; seed++) {
            Random random = new Random(seed);
            WarlordFight fight = new WarlordFight(random, .5, seed % 2 == 0, false);
            Player player = new Player(0, 12);
            for (int t = 0; t < 4000; t++) {
                player.play(fight);
                double x = fight.x, z = fight.z;
                fight.tick(List.of(player.prey()), Math.max(.3, 1 - t / 4000.0));
                boolean walks = switch (fight.act()) {
                    case WATCH, CHOP, SWEEP, WHIRL, RUSH, BOMBS -> !fight.enthroned();
                    case BULL -> fight.leapt < 0 && fight.at() > 1;
                    default -> false;
                };
                if (!walks) continue;
                String who = "seed " + seed + ": " + fight.act() + " at " + fight.at() + " ";
                assertTrue(Math.hypot(fight.x, fight.z) < CAMP.side - 1.9, who + "in the wall");
                for (Trunk trunk : fight.trunks) {
                    // He leaps over what is left of one that has fallen.
                    double far = Math.hypot(trunk.x - fight.x, trunk.z - fight.z);
                    assertTrue(!trunk.stands() || far > Lair.TRUNK + .8, who + "in a trunk: " + far);
                }
                assertTrue(Math.hypot(fight.x - x, fight.z - z) < 1.3, who + "jumps");
            }
        }
    }

    @Test
    void everySecondSalvoHitsWhatTheOneBeforeHasSpared() {
        for (double x = -20; x <= 20; x += .37)
            for (double z = -20; z <= 20; z += .37)
                for (int salvo = 0; salvo + 1 < WarlordFight.SALVOS; salvo += 2)
                    assertTrue(WarlordFight.pounded(salvo, x, z) != WarlordFight.pounded(salvo + 1, x, z));
    }

    @Test
    void theDrumsStandOutInTheOpen() {
        for (double[] drum : WarlordFight.DRUMS)
            assertTrue(CAMP.edge(drum[0], drum[1]) < -Drum.RADIUS - 2, "there is room to walk round it");
    }
}
