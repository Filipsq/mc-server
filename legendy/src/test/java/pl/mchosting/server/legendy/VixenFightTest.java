package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pl.mchosting.server.legendy.Lair.SHRINE;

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
import pl.mchosting.server.legendy.VixenFight.Act;
import pl.mchosting.server.legendy.VixenFight.Flame;
import pl.mchosting.server.legendy.VixenFight.Fox;
import pl.mchosting.server.legendy.VixenFight.Lantern;

/** The fight with the jade kitsune has to be fair: whoever does what a feat asks for walks out of it whole. */
class VixenFightTest {
    /** Blocks somebody covers in a tick who is too tired to run and who is not, and how long they take to see it. */
    private static final double WALK = .21, RUN = .27;

    private static final int NOTICES = 8;
    /** The height of a leap, tick by tick. */
    private static final double[] LEAP = {.42, .75, 1, 1.17, 1.25, 1.24, 1.15, .98, .74, .42, .02};
    /** How near somebody has to be to strike, and ticks between two blows. */
    private static final double REACH = 3.4;

    private static final int RESTS = 12;

    /** Somebody who plays: does what a feat asks for, and else goes to the nearest spot where nothing hurts them. */
    private static final class Player {
        double x, z, y;
        private double goalX, goalZ;
        private int thinks, leaps = -1, rests;
        /** How far away the ring that comes was a tick ago. */
        private double was;
        /** For how many ticks they have seen which of the foxes casts a shadow, and in which round. */
        private int sees, round = -1;

        private boolean knows;

        Player(double x, double z) {
            this.x = goalX = x;
            this.z = goalZ = z;
        }

        void play(VixenFight fight) {
            rests--;
            switch (fight.act()) {
                case MIRRORS -> seeks(fight);
                case FLAMES -> runs(fight);
                case LANTERNS -> dances(fight);
                default -> {
                    if (!whole(fight, goalX, goalZ, 60) && ++thinks >= NOTICES) {
                        thinks = 0;
                        plan(fight);
                    }
                }
            }
            double[] to = step(fight, x, z, goalX, goalZ);
            x = to[0];
            z = to[1];
            if (leaps < 0 && rolls(fight)) leaps = 0;
            y = leaps < 0 ? 0 : LEAP[leaps++];
            if (leaps == LEAP.length) leaps = -1;
        }

        private void stays() {
            goalX = x;
            goalZ = z;
        }

        // ------------------------------------------------------------ the feats

        /** Looks for the one with a shadow, does not lose sight of her any more and strikes her. */
        private void seeks(VixenFight fight) {
            if (!fight.searching()) {
                stays();
                return;
            }
            if (fight.round != round) {
                round = fight.round;
                sees = 0;
                knows = false;
            }
            if (fight.moonlit()) knows |= ++sees > 2 * NOTICES;
            if (!knows) return;
            Fox her = fight.foxes.get(fight.real);
            double hx = her.x(fight.now()), hz = her.z(fight.now()), far = Math.hypot(hx - x, hz - z);
            if (far < REACH) {
                stays();
                if (rests <= 0) {
                    rests = RESTS;
                    fight.strikes(fight.real);
                }
                return;
            }
            goalX = hx;
            goalZ = hz;
        }

        /** To the flame that they can run through first. */
        private void runs(VixenFight fight) {
            stays();
            if (fight.at() < VixenFight.GUARDS + NOTICES) return;
            double least = Double.MAX_VALUE;
            for (Flame flame : fight.flames) {
                if (!flame.burns()) continue;
                for (int later = 1; later < 200; later++) {
                    double fx = flame.x(fight.now() + later), fz = flame.z(fight.now() + later);
                    if (Math.hypot(fx - x, fz - z) - VixenFight.TOUCHES + .4 > WALK * later) continue;
                    if (later < least) {
                        least = later;
                        goalX = fx;
                        goalZ = fz;
                    }
                    break;
                }
            }
        }

        /** To the lantern that comes next. */
        private void dances(VixenFight fight) {
            if (!fight.asks()) {
                stays();
                return;
            }
            if (fight.at() < fight.asked() + 2 * NOTICES) return;
            Lantern next = fight.lanterns.get(fight.dance[fight.danced]);
            goalX = next.x;
            goalZ = next.z;
        }

        /** Whether a ring is going to touch their feet in a moment. */
        private boolean rolls(VixenFight fight) {
            for (Ring ring : fight.rings) {
                double ahead = Math.hypot(x - ring.x, z - ring.z) - ring.radius(fight.now()), closes = was - ahead;
                was = ahead;
                if (fight.now() >= ring.born && ahead > 0 && ahead < 1.1 + 2 * Math.clamp(closes, .1, 1)) return true;
            }
            return false;
        }

        // ------------------------------------------------------------ her blows

        private void plan(VixenFight fight) {
            List<double[]> spots = new ArrayList<>();
            for (double tx = -22; tx <= 22; tx++)
                for (double tz = -19; tz <= 19; tz++)
                    if (SHRINE.edge(tx, tz) < -.6 && Math.hypot(tx - x, tz - z) < 16) spots.add(new double[] {tx, tz});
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

        private static double[] step(VixenFight fight, double x, double z, double goalX, double goalZ) {
            double dx = goalX - x, dz = goalZ - z, far = Math.hypot(dx, dz);
            if (far < 1e-6) return new double[] {x, z};
            // Nobody has the breath for every blow, so the great feats must be fair to those who walk.
            double step = Math.min(fight.act().feat() ? WALK : RUN, far), way = Math.atan2(dx, dz);
            if (fight.asks())
                for (Lantern lantern : fight.lanterns)
                    if (Math.hypot(lantern.x - goalX, lantern.z - goalZ) > .1)
                        way = round(x, z, lantern.x, lantern.z, VixenFight.PLATE + .3, far, way);
            return SHRINE.within(x + step * Math.sin(way), z + step * Math.cos(way), .3);
        }

        /** Which way to go so as not to run into something round. */
        private static double round(double x, double z, double atX, double atZ, double wide, double far, double way) {
            double near = Math.hypot(atX - x, atZ - z), to = Math.atan2(atX - x, atZ - z);
            // Whoever stands in it goes straight out.
            if (near < wide) return way;
            double off = Math.IEEEremainder(way - to, 2 * Math.PI), half = Math.asin(Math.min(1, wide / near));
            return near > far + wide || Math.abs(off) >= half ? way : to + Math.copySign(half, off);
        }

        /** Whether they get there unhurt and are not hurt there for so many ticks. */
        private boolean whole(VixenFight fight, double tx, double tz, int stay) {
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
        private static boolean hurts(VixenFight fight, double x, double z, int later) {
            int then = fight.now() + later;
            // Nobody trusts the very edge of what is red.
            for (double[] off : new double[][] {{0, 0}, {.3, 0}, {-.3, 0}, {0, .3}, {0, -.3}})
                for (DuelFight.Mark mark : fight.marks)
                    if (then <= mark.hit() + 1
                            && then > mark.hit() - 2
                            && mark.ground().hits(x + off[0], z + off[1])) return true;
            for (VixenFight.Wisp wisp : fight.wisps)
                if (then >= wisp.born() && Math.hypot(x - wisp.x(then), z - wisp.z(then)) < VixenFight.WISP + .25)
                    return true;
            VixenFight.Cage cage = fight.cage;
            return cage != null && fight.now() > cage.cast() + VixenFight.FOLLOWS && cage.hot(then) && cage.zaps(x, z);
        }

        Prey prey() {
            return new Prey(x, y, z, true);
        }
    }

    /** What happened while somebody lived through one act. */
    private record Tale(List<Blow> blows, Act after, double healed, int marks, boolean over) {}

    private static Tale live(Act what, boolean awakened, long seed, boolean plays, int players) {
        Random random = new Random(seed);
        VixenFight fight = new VixenFight(random, .5, awakened);
        List<Player> party = begins(fight, random, players);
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

    /** Everybody somewhere in the courtyard, and she too. */
    private static List<Player> begins(VixenFight fight, Random random, int players) {
        fight.watch(1);
        List<Player> party = new ArrayList<>();
        while (party.size() < players) {
            Prey spot = spot(random);
            party.add(new Player(spot.x(), spot.z()));
        }
        Prey hers = spot(random);
        double[] free = fight.free(hers.x(), hers.z());
        fight.x = free[0];
        fight.z = free[1];
        fight.tick(party.stream().map(Player::prey).toList(), .5);
        return party;
    }

    private static Prey spot(Random random) {
        double x, z;
        do {
            x = random.nextDouble() * 45 - 22.5;
            z = random.nextDouble() * 39 - 19.5;
        } while (SHRINE.edge(x, z) > -.8);
        return new Prey(x, z, true);
    }

    private static int displays(DuelFight.Mark mark) {
        DangerShape shape = DangerShape.of(mark.ground(), mark.order(), SHRINE.side, 6);
        return shape.fields().size() + shape.rim().size();
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"MIRRORS", "FLAMES", "LANTERNS"})
    void whoeverDoesWhatAFeatAsksForIsNotHurt(Act feat) {
        for (boolean awakened : new boolean[] {false, true})
            for (int players = 1; players <= 2; players++) {
                int hurt = 0, marks = 0, rounds = 40;
                for (int seed = 0; seed < rounds; seed++) {
                    Tale tale = live(feat, awakened, seed, true, players);
                    if (!tale.blows.isEmpty()) hurt++;
                    marks = Math.max(marks, tale.marks);
                    assertEquals(Act.STUN, tale.after, feat + " " + seed + ": she is worn out afterwards");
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
            names = {"MIRRORS", "FLAMES", "LANTERNS"})
    void whoeverStandsStillPays(Act feat) {
        int hurt = 0, rounds = 60;
        for (int seed = 0; seed < rounds; seed++) {
            Tale tale = live(feat, false, seed, false, 1);
            assertTrue(tale.over, feat + " " + seed + " never ends");
            assertNotEquals(0, tale.healed, feat + " " + seed + ": she gathers strength");
            if (tale.blows.stream().mapToInt(Blow::damage).sum() >= 40) hurt++;
        }
        assertEquals(rounds, hurt, feat + " hurts everybody who does nothing");
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"STALK", "FAN", "SWIRL", "CHARMS", "GATES"})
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

    private static List<Act> feats(VixenFight fight, double health, int ticks) {
        List<Act> feats = new ArrayList<>();
        Player player = new Player(0, 12);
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
        VixenFight fight = new VixenFight(new Random(3), .5, false);
        assertEquals(List.of(Act.MIRRORS, Act.FLAMES, Act.LANTERNS, Act.MIRRORS), feats(fight, 1, 12000));
        assertTrue(fight.awakened(), "the flames end her first phase");
    }

    @Test
    void whoeverComesBackIntoALostFightGoesOnWhereItEnded() {
        assertEquals(List.of(Act.MIRRORS), feats(new VixenFight(new Random(2), .5, true), .1, 12000));
    }

    @Test
    void nothingHurtsHerBeforeAFeatIsDone() {
        VixenFight fight = new VixenFight(new Random(4), .5, false);
        Player player = new Player(0, 12);
        for (Act feat : new Act[] {Act.MIRRORS, Act.FLAMES, Act.LANTERNS}) {
            fight.next(feat);
            for (int t = 0; t < 1500 && fight.act() != feat; t++) turn(fight, player);
            while (fight.act() == feat) {
                assertEquals(0, fight.share(Part.HEAD));
                assertTrue(fight.immune());
                turn(fight, player);
            }
            assertEquals(Act.STUN, fight.act());
            assertTrue(fight.share(Part.HEAD) > 1 && !fight.immune(), "she is worn out");
        }
    }

    private static void turn(VixenFight fight, Player player) {
        player.play(fight);
        fight.tick(List.of(player.prey()), 1);
    }

    @Test
    void theMarksShowExactlyWhomABlowHits() {
        for (Act act : Act.values()) {
            if (act == Act.ENTER || act == Act.WATCH || act == Act.STUN) continue;
            for (int seed = 0; seed < 40; seed++) {
                Random random = new Random(seed);
                VixenFight fight = new VixenFight(random, .5, seed % 2 == 0);
                begins(fight, random, 2);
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
    }

    @Test
    void sheCastsAShadowInEveryRoundAndNeverSitsWhereSheSatBefore() {
        for (int seed = 0; seed < 30; seed++) {
            Random random = new Random(seed);
            VixenFight fight = new VixenFight(random, .5, seed % 2 == 0);
            begins(fight, random, 1);
            fight.begin(Act.MIRRORS);
            int[] lit = new int[3];
            int round = -1, last = -1;
            while (fight.act() == Act.MIRRORS) {
                fight.tick(List.of(new Prey(0, 0, true)), 1);
                if (!fight.searching()) continue;
                if (fight.round != round) {
                    round = fight.round;
                    assertNotEquals(last, fight.real);
                    last = fight.real;
                }
                if (fight.moonlit()) lit[round]++;
            }
            for (int ticks : lit) assertTrue(ticks > 40, "long enough to look at nine foxes: " + ticks);
        }
    }

    @Test
    void aFalseOneBurnsWhoeverStrikesItAndSheIsFoundAllTheSame() {
        VixenFight fight = new VixenFight(new Random(8), .5, false);
        Random random = new Random(1);
        begins(fight, random, 1);
        fight.begin(Act.MIRRORS);
        List<Prey> party = List.of(new Prey(0, 0, true));
        while (!fight.searching()) fight.tick(party, 1);
        int wrong = (fight.real + 3) % VixenFight.NINE, other = (fight.real + 4) % VixenFight.NINE;
        fight.strikes(wrong);
        fight.strikes(other);
        assertEquals(1, fight.tick(party, 1).size(), "one blow, one fire, however many it reached");
        assertEquals(
                VixenFight.NINE - 1, fight.foxes.stream().filter(Fox::whole).count());
        for (int t = 0; t < 12; t++) fight.tick(party, 1);
        fight.strikes(fight.foxes.get(wrong).whole() ? other : wrong);
        fight.strikes(fight.real);
        assertEquals(0, fight.tick(party, 1).size(), "a blow that reaches her too has found her");
        assertTrue(!fight.searching());
    }

    @Test
    void aWrongLanternBurstsAndTheRightOneShowsItself() {
        VixenFight fight = new VixenFight(new Random(6), .5, true);
        begins(fight, new Random(2), 1);
        fight.begin(Act.LANTERNS);
        while (!fight.asks()) fight.tick(List.of(new Prey(0, 0, true)), 1);
        int right = fight.dance[0];
        Lantern wrong = fight.lanterns.get((right + 1) % VixenFight.LAMPS);
        assertEquals(1, fight.tick(List.of(new Prey(wrong.x, wrong.z, true)), 1).size());
        assertEquals(0, fight.tick(List.of(new Prey(wrong.x, wrong.z, true)), 1).size(), "once is enough");
        for (int t = 0; t < 30; t++) fight.tick(List.of(new Prey(0, 0, true)), 1);
        assertEquals(fight.lanterns.get(right), fight.helps());
        fight.tick(List.of(new Prey(fight.helps().x, fight.helps().z, true)), 1);
        assertEquals(1, fight.danced);
        assertEquals(null, fight.helps());
    }

    @Test
    void nobodyStepsOnAThirdLanternOnTheWayFromOneToAnother() {
        List<double[]> plates = new ArrayList<>();
        for (int i = 0; i < VixenFight.LAMPS; i++)
            plates.add(new double[] {
                VixenFight.ROUND * Math.sin(VixenFight.lamp(i)), VixenFight.ROUND * Math.cos(VixenFight.lamp(i))
            });
        for (double[] from : plates)
            for (double[] to : plates)
                for (double[] other : plates) {
                    if (other == from || other == to) continue;
                    for (double k = 0; k <= 1; k += .02)
                        assertTrue(Math.hypot(
                                        from[0] + (to[0] - from[0]) * k - other[0],
                                        from[1] + (to[1] - from[1]) * k - other[1])
                                > VixenFight.PLATE + .5);
                }
    }
}
