package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pl.mchosting.server.legendy.Lair.CAVERN;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import pl.mchosting.server.legendy.CitadelFight.Act;
import pl.mchosting.server.legendy.CitadelFight.Crystal;
import pl.mchosting.server.legendy.CitadelFight.Leg;
import pl.mchosting.server.legendy.CitadelFight.Spike;
import pl.mchosting.server.legendy.DuelFight.Blow;
import pl.mchosting.server.legendy.DuelFight.Fall;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.DuelFight.Ring;

/** The fight with the guardian of the geode has to be fair: whoever does what a feat asks for walks out of it whole. */
class CitadelFightTest {
    /** Blocks somebody covers in a tick who is too tired to run and who is not, and how long they take to see it. */
    private static final double WALK = .21, RUN = .27;

    private static final int NOTICES = 8;
    /** The height of a leap, tick by tick. */
    private static final double[] LEAP = {.42, .75, 1, 1.17, 1.25, 1.24, 1.15, .98, .74, .42, .02};
    /** How near somebody has to be to strike, and ticks between two blows. */
    private static final double REACH = 3.4;

    private static final int RESTS = 12;

    private static final double[][] OFF = {{0, 0}, {.3, 0}, {-.3, 0}, {0, .3}, {0, -.3}};

    /** Somebody who plays: does what a feat asks for, and else goes to the nearest spot where nothing hurts them. */
    private static final class Player {
        double x, z, y;
        private double goalX, goalZ;
        private int thinks, leaps = -1, rests;
        /** How far away the ring that comes was a tick ago. */
        private double was;

        Player(double x, double z) {
            this.x = goalX = x;
            this.z = goalZ = z;
        }

        void play(CitadelFight fight) {
            rests--;
            if (fight.act() == Act.GEODE) smashes(fight);
            if (!whole(fight, goalX, goalZ, 60) && ++thinks >= NOTICES || fight.act() == Act.COLLAPSE && bare(fight)) {
                thinks = 0;
                plan(fight);
            }
            double[] to = step(fight, x, z, goalX, goalZ);
            x = to[0];
            z = to[1];
            if (leaps < 0 && (rolls(fight) || lashes(fight, 2))) leaps = 0;
            y = leaps < 0 ? 0 : LEAP[leaps++];
            if (leaps == LEAP.length) leaps = -1;
        }

        // ------------------------------------------------------------ the feats

        /** Listens to the song and then smashes the crystals in the same order. */
        private void smashes(CitadelFight fight) {
            Crystal due = fight.due();
            if (due == null || fight.sung == 0 && fight.now() < fight.sings + CitadelFight.SONG + NOTICES) return;
            double far = Math.hypot(due.x - x, due.z - z);
            if (far < REACH && rests <= 0) {
                rests = RESTS;
                fight.smashes(due, .5);
            }
            double keeps = far < .1 ? 0 : Math.min(1, 2.4 / far);
            double toX = due.x + (x - due.x) * keeps, toZ = due.z + (z - due.z) * keeps;
            if (whole(fight, toX, toZ, 20)) {
                goalX = toX;
                goalZ = toZ;
            }
        }

        /** Whether they do not know yet where they will hide from the cannon. */
        private boolean bare(CitadelFight fight) {
            return fight.at() >= fight.charges && !hidden(fight, goalX, goalZ);
        }

        /** Whether a spike is between his cannon and a spot, or will be in time. */
        private static boolean hidden(CitadelFight fight, double x, double z) {
            for (Spike spike : fight.spikes) if (spike.stands() && behind(spike.x, spike.z, x, z)) return true;
            for (Fall fall : fight.falls) if (fall.big() && behind(fall.x(), fall.z(), x, z)) return true;
            return false;
        }

        private static boolean behind(double spikeX, double spikeZ, double x, double z) {
            double far = Math.hypot(x, z), along = (spikeX * x + spikeZ * z) / far;
            return along > 0 && along < far - .8 && Math.abs(spikeX * z - spikeZ * x) / far < CitadelFight.SPIKE - .4;
        }

        /** Whether a ring is going to touch their feet in a moment. */
        private boolean rolls(CitadelFight fight) {
            for (Ring ring : fight.rings) {
                double ahead = Math.hypot(x - ring.x, z - ring.z) - ring.radius(fight.now()), closes = was - ahead;
                was = ahead;
                if (fight.now() >= ring.born && ahead > 0 && ahead < 1.1 + 2 * Math.clamp(closes, .1, 1)) return true;
            }
            return false;
        }

        /** Whether a beam that sweeps over the floor will touch their feet in so many ticks. */
        private boolean lashes(CitadelFight fight, int soon) {
            double far = Math.hypot(x - fight.x, z - fight.z), way = Math.atan2(x - fight.x, z - fight.z);
            double from = fight.points(fight.at()), to = fight.points(fight.at() + soon);
            double wide = (fight.act() == Act.EYE ? CitadelFight.GAZE : CitadelFight.ARM) + .05;
            if (from == to) return false;
            for (int i = 0; i < fight.beams(); i++) {
                double off = Math.abs(FootFight.between((from + to) / 2 + i * Math.PI / 2, way));
                off = Math.max(0, off - Math.abs(to - from) / 2);
                if (off < Math.PI / 2 && far * Math.sin(off) < wide) return true;
            }
            return false;
        }

        // ------------------------------------------------------------ his blows

        private void plan(CitadelFight fight) {
            List<double[]> spots = new ArrayList<>();
            boolean hides = fight.act() == Act.COLLAPSE && fight.at() >= fight.charges;
            for (double tx = -20; tx <= 20; tx++)
                for (double tz = -20; tz <= 20; tz++)
                    if (CAVERN.edge(tx, tz) < -.6
                            && Math.hypot(tx - x, tz - z) < 16
                            && (!hides || hidden(fight, tx, tz))) spots.add(new double[] {tx, tz});
            spots.sort(Comparator.comparingDouble(spot -> Math.hypot(spot[0] - x, spot[1] - z)));
            spots.stream()
                    .filter(spot -> whole(fight, spot[0], spot[1], 60))
                    .findFirst()
                    .or(() -> spots.stream()
                            .filter(spot -> whole(fight, spot[0], spot[1], 20))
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

        private static double[] step(CitadelFight fight, double x, double z, double goalX, double goalZ) {
            double dx = goalX - x, dz = goalZ - z, far = Math.hypot(dx, dz);
            if (far < 1e-6) return new double[] {x, z};
            // Nobody has the breath for every blow, so the great feats must be fair to those who walk.
            double step = Math.min(fight.act().feat() ? WALK : RUN, far), way = Math.atan2(dx, dz);
            return CAVERN.within(x + step * Math.sin(way), z + step * Math.cos(way), .3);
        }

        /** Whether they get there unhurt and are not hurt there for so many ticks. */
        private boolean whole(CitadelFight fight, double tx, double tz, int stay) {
            double[] at = {x, z};
            int there = -1;
            for (int later = 1; later < 160 && (there < 0 || later < there + stay); later++) {
                at = step(fight, at[0], at[1], tx, tz);
                if (there < 0 && Math.hypot(tx - at[0], tz - at[1]) < .3) there = later;
                if (hurts(fight, at[0], at[1], later)) return false;
            }
            return there >= 0;
        }

        /** Whether somebody who is there in so many ticks is hurt by what can be seen now. */
        private static boolean hurts(CitadelFight fight, double x, double z, int later) {
            int then = fight.now() + later;
            // The boulder is on its way for as long as its lane is marked.
            boolean rolls = fight.act() == Act.ROLL;
            for (DuelFight.Mark mark : fight.marks) {
                if (then > mark.hit() + 1 || then <= mark.hit() - (rolls ? 50 : 2)) continue;
                // Nobody trusts the very edge of what is red.
                for (double[] off : OFF) if (mark.ground().hits(x + off[0], z + off[1])) return true;
            }
            for (Fall fall : fight.falls)
                if (Math.abs(then - fall.hit()) < 2 && Math.hypot(x - fall.x(), z - fall.z()) < fall.radius() + .3)
                    return true;
            return fight.act() == Act.MAZE
                    && fight.at() + later < fight.blazes
                    && fight.burning.stream().anyMatch(chord -> chord.away(x, z) < CitadelFight.GLOWS + .2);
        }

        Prey prey() {
            return new Prey(x, y, z, true);
        }
    }

    /** What happened while somebody lived through one act. */
    private record Tale(List<Blow> blows, Act after, double healed, int marks, boolean over) {}

    private static Tale live(Act what, boolean awakened, long seed, boolean plays, int players) {
        Random random = new Random(seed);
        CitadelFight fight = new CitadelFight(random, .5, awakened);
        List<Player> party = begins(fight, random, players);
        fight.begin(what);
        List<Blow> blows = new ArrayList<>();
        double healed = 0;
        int most = 0, t = 0, at = 0;
        // He may begin the same thing again as soon as it is over.
        for (; t < 1200 && fight.act() == what && fight.at() >= at; t++) {
            at = fight.at();
            if (plays) party.forEach(player -> player.play(fight));
            blows.addAll(fight.tick(party.stream().map(Player::prey).toList(), .5));
            healed += fight.healed();
            int marks = 0;
            for (DuelFight.Mark mark : fight.marks) if (mark.born() == fight.now()) marks += displays(mark);
            most = Math.max(most, marks);
        }
        return new Tale(blows, fight.act(), healed, most, t < 1200);
    }

    /** Everybody somewhere in the cavern, and he too. */
    private static List<Player> begins(CitadelFight fight, Random random, int players) {
        fight.watch(1);
        List<Player> party = new ArrayList<>();
        Prey his = spot(random);
        double[] free = fight.free(his.x(), his.z());
        fight.x = free[0];
        fight.z = free[1];
        while (party.size() < players) {
            Prey spot = spot(random);
            // Nobody stands inside him.
            if (Math.hypot(spot.x() - fight.x, spot.z() - fight.z) < 4.2) continue;
            party.add(new Player(spot.x(), spot.z()));
        }
        fight.tick(party.stream().map(Player::prey).toList(), .5);
        return party;
    }

    private static Prey spot(Random random) {
        double x, z;
        do {
            x = random.nextDouble() * 41 - 20.5;
            z = random.nextDouble() * 41 - 20.5;
        } while (CAVERN.edge(x, z) > -.8);
        return new Prey(x, z, true);
    }

    private static int displays(DuelFight.Mark mark) {
        DangerShape shape = DangerShape.of(mark.ground(), mark.order(), CAVERN.side, 6);
        return shape.fields().size() + shape.rim().size();
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"MAZE", "GEODE", "COLLAPSE"})
    void whoeverDoesWhatAFeatAsksForIsNotHurt(Act feat) {
        for (boolean awakened : new boolean[] {false, true})
            for (int players = 1; players <= 2; players++) {
                int hurt = 0, marks = 0, rounds = 40;
                for (int seed = 0; seed < rounds; seed++) {
                    Tale tale = live(feat, awakened, seed, true, players);
                    if (!tale.blows.isEmpty()) hurt++;
                    marks = Math.max(marks, tale.marks);
                    assertEquals(Act.STUN, tale.after, feat + " " + seed + ": he is worn out afterwards");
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
            names = {"MAZE", "GEODE", "COLLAPSE"})
    void whoeverStandsStillPays(Act feat) {
        int hurt = 0, rounds = 60;
        for (int seed = 0; seed < rounds; seed++) {
            Tale tale = live(feat, false, seed, false, 1);
            assertTrue(tale.over, feat + " " + seed + " never ends");
            if (feat == Act.GEODE) assertNotEquals(0, tale.healed, feat + " " + seed + ": he gathers strength");
            if (tale.blows.stream().mapToInt(Blow::damage).sum() >= 40) hurt++;
        }
        assertTrue(hurt >= rounds * 4 / 5, feat + " hurts only " + hurt + " of those who do nothing");
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"ROLL", "EYE", "VOLLEY", "STARS", "CROSS"})
    void aCommonBlowMissesWhoeverWatchesIt(Act blow) {
        for (boolean awakened : new boolean[] {false, true}) {
            int hurt = 0, still = 0, rounds = 60;
            for (int seed = 0; seed < rounds; seed++) {
                if (!live(blow, awakened, seed, true, 1).blows.isEmpty()) hurt++;
                if (!live(blow, awakened, seed, false, 1).blows.isEmpty()) still++;
            }
            String name = blow + (awakened ? " awakened" : "");
            assertTrue(hurt <= rounds / 8, name + " hurts " + hurt + " of " + rounds);
            assertTrue(still >= rounds * 4 / 5, name + " hurts only " + still + " of those who stand still");
        }
    }

    private static List<Act> feats(CitadelFight fight, double health, int ticks) {
        List<Act> feats = new ArrayList<>();
        Player player = new Player(0, 12);
        Act last = Act.ENTER;
        boolean common = true;
        for (int t = 0; t < ticks && health > 0; t++) {
            player.play(fight);
            fight.tick(List.of(player.prey()), health);
            Act act = fight.act();
            if (act != last && act.feat()) {
                assertTrue(common, act + " comes right after another feat");
                feats.add(act);
                common = false;
            }
            common |= EnumSet.range(Act.ROLL, Act.CROSS).contains(act);
            last = act;
            // The hardest blow there is, as often as he can be hurt.
            if (fight.share(Part.HEAD) > 0 && !fight.immune()) health = Math.max(fight.hold(), health - .2);
        }
        assertEquals(0, health);
        return feats;
    }

    @Test
    void everyFeatComesInTurnHoweverHardTheBlows() {
        CitadelFight fight = new CitadelFight(new Random(3), .5, false);
        assertEquals(List.of(Act.MAZE, Act.GEODE, Act.COLLAPSE, Act.MAZE), feats(fight, 1, 12000));
        assertTrue(fight.awakened(), "the geode ends his first phase");
    }

    @Test
    void whoeverComesBackIntoALostFightGoesOnWhereItEnded() {
        assertEquals(List.of(Act.MAZE), feats(new CitadelFight(new Random(2), .5, true), .1, 12000));
    }

    @Test
    void nothingHurtsHimBeforeAFeatIsDone() {
        CitadelFight fight = new CitadelFight(new Random(4), .5, false);
        Player player = new Player(0, 12);
        for (Act feat : new Act[] {Act.MAZE, Act.GEODE, Act.COLLAPSE}) {
            fight.next(feat);
            for (int t = 0; t < 1500 && fight.act() != feat; t++) turn(fight, player);
            while (fight.act() == feat) {
                assertEquals(0, fight.share(Part.HEAD));
                assertTrue(fight.immune());
                turn(fight, player);
            }
            assertEquals(Act.STUN, fight.act());
            assertTrue(fight.share(Part.HEAD) > 1 && !fight.immune(), "he is worn out");
        }
    }

    @Test
    void nothingSpoilsALeapOverHisBeams() {
        CitadelFight fight = new CitadelFight(new Random(4), .5, true);
        Player player = new Player(0, 12);
        for (Act act : new Act[] {Act.EYE, Act.CROSS, Act.STARS, Act.VOLLEY}) {
            fight.next(act);
            for (int t = 0; t < 1500 && fight.act() != act; t++) turn(fight, player);
            for (int t = 0; t < 60; t++) turn(fight, player);
            assertEquals(act, fight.act());
            boolean beams = act == Act.EYE || act == Act.CROSS;
            assertEquals(beams, fight.steady(), "frost stops no beams halfway");
            assertEquals(beams, fight.leaping(), "nor does a blow pull anybody down into them");
        }
    }

    private static void turn(CitadelFight fight, Player player) {
        player.play(fight);
        fight.tick(List.of(player.prey()), 1);
    }

    @Test
    void theMarksShowExactlyWhomABlowHits() {
        for (Act act : Act.values()) {
            if (act == Act.ENTER || act == Act.WATCH || act == Act.STUN) continue;
            for (int seed = 0; seed < 40; seed++) {
                Random random = new Random(seed);
                CitadelFight fight = new CitadelFight(random, .5, seed % 2 == 0);
                begins(fight, random, 2);
                fight.begin(act);
                for (int t = 0; t < 900 && fight.act() == act; t++) {
                    // Everybody stands somewhere else in every tick, so nobody can be where the mark is by luck.
                    List<Prey> party = List.of(spot(random), spot(random), spot(random));
                    List<Boolean> warned = party.stream()
                            .map(p -> fight.threatens(p.x(), p.z()))
                            .toList();
                    boolean sweeps = !fight.rings.isEmpty() || fight.beams() > 0;
                    // The cannon follows them until it is locked, and here nobody ever stands still.
                    if (act == Act.COLLAPSE) continue;
                    for (Blow blow : fight.tick(party, 1))
                        assertTrue(sweeps || warned.get(blow.who()), act + " without a mark at " + fight.at());
                }
            }
        }
    }

    @Test
    void theBoulderBouncesOffTheWallLikeLight() {
        for (int seed = 0; seed < 200; seed++) {
            Random random = new Random(seed);
            CitadelFight fight = new CitadelFight(random, .5, true);
            Player player = begins(fight, random, 1).getFirst();
            fight.begin(Act.ROLL);
            assertEquals(3, fight.legs.size());
            Leg last = null;
            for (Leg leg : fight.legs) {
                if (last == null)
                    assertTrue(leg.covers(player.x, player.z), "the way goes through whoever he looks at");
                else {
                    double wall = Math.atan2(leg.x(), leg.z());
                    double in = FootFight.between(wall, last.way()), out = FootFight.between(wall + Math.PI, leg.way());
                    assertEquals(0, FootFight.between(0, in + out), .01, "as light off a mirror");
                    assertEquals(last.x(last.reach()), leg.x(), 1e-6);
                    assertEquals(CitadelFight.BALL, -CAVERN.edge(leg.x(), leg.z()), .02, "it touches the wall");
                }
                last = leg;
            }
            double endX = last.x(last.reach()), endZ = last.z(last.reach()), was = 0;
            assertTrue(CAVERN.edge(endX, endZ) <= -CitadelFight.BALL, "he comes to rest away from the wall");
            for (int t = 0; fight.act() == Act.ROLL && !fight.tired(); t++) {
                double x = fight.x, z = fight.z;
                fight.tick(List.of(new Prey(0, 0, false)), 1);
                assertTrue(Math.hypot(fight.x - x, fight.z - z) < 1, "nobody sees him jump");
                assertTrue(t < 300, "he comes to rest");
                was = Math.hypot(fight.x - endX, fight.z - endZ);
            }
            assertEquals(0, was, .1, "where the lane ends");
        }
    }

    @Test
    void theLabyrinthGoesThroughEverybodyAndLeavesThemAWayOut() {
        int stood = 0, all = 0;
        for (int seed = 0; seed < 40; seed++) {
            Random random = new Random(seed);
            CitadelFight fight = new CitadelFight(random, .5, seed % 2 == 0);
            List<Player> party = begins(fight, random, 2);
            fight.begin(Act.MAZE);
            int round = 0;
            while (fight.act() == Act.MAZE) {
                fight.tick(party.stream().map(Player::prey).toList(), 1);
                if (fight.round == round || fight.burning.isEmpty()) continue;
                round = fight.round;
                assertEquals(2 + round + (seed % 2 == 0 ? 1 : 0), fight.burning.size());
                for (Player player : party) {
                    all++;
                    if (fight.burning.stream().anyMatch(chord -> chord.away(player.x, player.z) <= CitadelFight.BEAM))
                        stood++;
                }
            }
        }
        assertTrue(stood > all * 4 / 5, "it goes through " + stood + " of " + all);
    }

    @Test
    void aCrystalOutOfTurnSpoilsTheSong() {
        CitadelFight fight = new CitadelFight(new Random(5), .5, false);
        List<Prey> party = List.of(new Prey(3.5, 3.5, true));
        begins(fight, new Random(1), 1);
        fight.begin(Act.GEODE);
        while (fight.sounds() == null) fight.tick(party, 1);
        List<Crystal> heard = new ArrayList<>();
        while (heard.size() < CitadelFight.VOICES) {
            if (fight.sounds() != null && fight.sounding() == 0) heard.add(fight.sounds());
            fight.tick(party, 1);
        }
        for (int i = 0; i < 2; i++) fight.smashes(heard.getFirst(), .2);
        assertTrue(heard.getFirst().whole(), "a weak blow does not smash it at once");
        fight.smashes(heard.getFirst(), .9);
        fight.smashes(heard.getFirst(), .9);
        assertTrue(!heard.getFirst().whole());
        assertEquals(1, fight.sung);
        assertEquals(null, fight.sounds(), "from now on they have to know it");
        fight.smashes(heard.getLast(), .9);
        assertEquals(1, fight.sung, "the hail of blows that has just smashed it does no harm");
        for (int t = 0; t < 14; t++) fight.tick(party, 1);
        fight.smashes(heard.getLast(), .9);
        fight.smashes(heard.getFirst(), .9);
        assertEquals(1, fight.tick(party, 1).size(), "somebody pays for it, and only once");
        assertEquals(0, fight.sung);
        assertTrue(fight.crystals.stream().allMatch(Crystal::whole), "all of them are whole again");
        while (fight.sounds() == null) fight.tick(party, 1);
        assertEquals(heard.getFirst(), fight.sounds(), "the song is the same");
        for (Crystal crystal : heard) for (int i = 0; i < 3; i++) fight.smashes(crystal, .9);
        for (int t = 0; t < 14; t++) fight.tick(party, 1);
        assertEquals(Act.STUN, fight.act());
        assertTrue(fight.share(Part.HEAD) > 1.5);
    }

    @Test
    void aSpikeStopsTheCannonOnce() {
        int hidden = 0;
        for (int seed = 0; seed < 30; seed++) {
            Random random = new Random(seed);
            CitadelFight fight = new CitadelFight(random, .5, true);
            begins(fight, random, 1);
            fight.begin(Act.COLLAPSE);
            Prey away = new Prey(0, 0, false);
            while (fight.spikes.size() < 5) fight.tick(List.of(away, away), 1);
            Spike spike = fight.spikes.getFirst();
            List<Prey> party =
                    List.of(new Prey(spike.x * 1.25, spike.z * 1.25, true), new Prey(spike.x * .6, spike.z * .6, true));
            List<Integer> hurt = new ArrayList<>();
            while (fight.round == 0)
                for (Blow blow : fight.tick(party, 1)) if (blow.damage() > 30) hurt.add(blow.who());
            assertEquals(List.of(1), hurt, "only who stands before it");
            assertTrue(!spike.stands());
            hidden++;
        }
        assertEquals(30, hidden);
    }

    @Test
    void hisWallsTakeTheirShareUnlessHeShoots() {
        CitadelFight fight = new CitadelFight(new Random(7), .5, false);
        List<Prey> party = List.of(new Prey(0, 12, true));
        begins(fight, new Random(3), 1);
        fight.watch(20);
        assertEquals(CitadelFight.WALLS, fight.share(Part.HEAD));
        fight.begin(Act.ROLL);
        while (!fight.tired()) {
            fight.tick(party, 1);
            if (fight.at() >= CitadelFight.SHUTS && !fight.tired())
                assertEquals(0, fight.share(Part.HEAD), "nothing gets into the boulder");
        }
        assertEquals(1.5, fight.share(Part.HEAD));
        fight.begin(Act.STARS);
        while (!fight.sticks()) fight.tick(party, 1);
        assertEquals(1.5, fight.share(Part.LEFT));
        assertEquals(1, fight.share(Part.HEAD));
    }
}
