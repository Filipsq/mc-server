package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pl.mchosting.server.legendy.Lair.CRATER;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import pl.mchosting.server.legendy.DuelFight.Blow;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.KragorFight.Act;
import pl.mchosting.server.legendy.KragorFight.Column;
import pl.mchosting.server.legendy.KragorFight.Crack;
import pl.mchosting.server.legendy.KragorFight.Ring;

/** Kragor's fight has to be fair: whoever does what a feat asks for walks out of it whole, whoever does not pays. */
class KragorFightTest {
    /** Blocks somebody covers in a tick who is too tired to run and who is not, and how long they take to see it. */
    private static final double WALK = .21, RUN = .27;

    private static final int NOTICES = 8;
    /** The height of a leap, tick by tick. */
    private static final double[] LEAP = {.42, .75, 1, 1.17, 1.25, 1.24, 1.15, .98, .74, .42, .02};

    /** Somebody who plays: walks to the nearest spot that is good now and leaps over what runs along the floor. */
    private static final class Player {
        double x, z, y;
        private double goalX, goalZ;
        private int thinks, leaps = -1;

        Player(double x, double z) {
            goalX = this.x = x;
            goalZ = this.z = z;
        }

        void play(KragorFight fight) {
            if (!good(fight, goalX, goalZ) && ++thinks >= NOTICES) {
                thinks = 0;
                double best = Double.MAX_VALUE;
                for (double tx = -20; tx <= 20; tx += .5)
                    for (double tz = -13; tz <= 18; tz += .5) {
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
            boolean stood = fight.column(x, z) != null;
            if (far > 1e-6) {
                x += dx / far * step;
                z += dz / far * step;
            }
            double floor = fight.column(x, z) != null ? 1 : 0;
            boolean over = fight.act() == Act.FLOOD && fight.lava(z) > 0 && floor == 0;
            // Up onto a column, from one to the next, or over the fire.
            if (leaps < 0 && (floor > y || over && stood || rolls(fight))) leaps = 0;
            if (leaps >= 0) {
                double up = (stood || y >= 1 && over ? 1 : 0) + LEAP[leaps++];
                y = Math.max(up, floor);
                if (leaps == LEAP.length) leaps = -1;
            } else y = floor;
        }

        private boolean rolls(KragorFight fight) {
            for (Ring ring : fight.rings) {
                double ahead = Math.hypot(x, z - KragorFight.RING_Z) - ring.radius(fight.now());
                if (ahead > 0 && ahead < 4 * KragorFight.SPEED + .5) return true;
            }
            return false;
        }

        private static boolean good(KragorFight fight, double x, double z) {
            if (CRATER.edge(x, z) > -.6) return false;
            for (double[] off : new double[][] {{0, 0}, {.4, 0}, {-.4, 0}, {0, .4}, {0, -.4}})
                if (fight.threatens(x + off[0], z + off[1])) return false;
            return switch (fight.act()) {
                case SHELL ->
                    fight.at() >= KragorFight.SHELL
                            || fight.at() - fight.blow() > KragorFight.AIMS
                                    && fight.at() - fight.blow() <= KragorFight.STRIKES
                            || fight.cracks.stream().anyMatch(c -> !c.burst && Math.hypot(c.x - x, c.z - z) < 1.2);
                case FLOOD -> {
                    Column column = fight.column(x, z);
                    if (fight.columns.isEmpty() || fight.flooded >= 0 && fight.lava(z) < 0) yield true;
                    boolean next = column != null && column == fight.smashed && !fight.marks.isEmpty();
                    yield column != null && column.far(x, z) < 1 && !next;
                }
                default -> true;
            };
        }

        Prey prey() {
            return new Prey(x, y, z, true);
        }
    }

    /** What happened while somebody lived through one act. */
    private record Tale(List<Blow> blows, Act after, double healed, int marks) {}

    private static Tale live(Act what, boolean awakened, long seed, boolean plays, int players) {
        Random random = new Random(seed);
        KragorFight fight = new KragorFight(random, .5, awakened);
        List<Player> party = new ArrayList<>();
        while (party.size() < players) {
            Prey spot = spot(random);
            // He does not strike at those who are out of his reach.
            if (!what.feat() && KragorFight.far(spot.x(), spot.z()) > KragorFight.REACH) continue;
            if (CRATER.edge(spot.x(), spot.z()) < -1) party.add(new Player(spot.x(), spot.z()));
        }
        fight.tick(party.stream().map(Player::prey).toList(), .5);
        fight.begin(what);
        List<Blow> blows = new ArrayList<>();
        double healed = 0;
        int most = 0;
        for (int t = 0; t < 900 && fight.act() == what; t++) {
            if (plays) party.forEach(player -> player.play(fight));
            blows.addAll(fight.tick(party.stream().map(Player::prey).toList(), .5));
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
            names = {"RAIN", "SHELL", "FLOOD"})
    void whoeverDoesWhatAFeatAsksForIsNotHurt(Act feat) {
        for (boolean awakened : new boolean[] {false, true})
            for (int players = 1; players <= 2; players++) {
                int hurt = 0, marks = 0, rounds = 60;
                for (int seed = 0; seed < rounds; seed++) {
                    Tale tale = live(feat, awakened, seed, true, players);
                    if (!tale.blows.isEmpty()) hurt++;
                    marks = Math.max(marks, tale.marks);
                    assertEquals(Act.STUN, tale.after, feat + " " + seed + ": he lies on the rock afterwards");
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
            names = {"RAIN", "SHELL", "FLOOD"})
    void whoeverStandsStillPays(Act feat) {
        int hurt = 0, rounds = 60;
        for (int seed = 0; seed < rounds; seed++) {
            Tale tale = live(feat, false, seed, false, 1);
            if (tale.blows.stream().mapToInt(Blow::damage).sum() >= 26) hurt++;
            if (feat != Act.SHELL) continue;
            if (tale.after == Act.WATCH) assertTrue(tale.healed > 0, "he has gathered strength");
        }
        assertTrue(hurt >= rounds * 3 / 4, feat + " hurts only " + hurt + " of " + rounds);
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"PUNCH", "POUND", "CLAP", "SPIT"})
    void aCommonBlowMissesWhoeverWatchesIt(Act blow) {
        for (boolean awakened : new boolean[] {false, true}) {
            int hurt = 0, still = 0, rounds = 60;
            for (int seed = 0; seed < rounds; seed++) {
                if (!live(blow, awakened, seed, true, 1).blows.isEmpty()) hurt++;
                if (!live(blow, awakened, seed, false, 1).blows.isEmpty()) still++;
            }
            String name = blow + (awakened ? " awakened" : "");
            assertTrue(hurt <= rounds / 8, name + " hurts " + hurt + " of " + rounds);
            assertTrue(still >= rounds * 2 / 3, name + " hurts only " + still + " of those who stand still");
        }
    }

    @Test
    void everyFeatComesInTurnHoweverHardTheBlows() {
        KragorFight fight = new KragorFight(new Random(3), .5, false);
        List<Act> feats = new ArrayList<>();
        double health = 1;
        Player player = new Player(3, 5);
        Act last = Act.ENTER;
        for (int t = 0; t < 12000 && health > 0; t++) {
            player.play(fight);
            fight.tick(List.of(player.prey()), health);
            Act act = fight.act();
            if (act != last && act.feat()) feats.add(act);
            last = act;
            if (act == Act.ENTER || act.feat()) {
                assertTrue(fight.immune(), act + " cannot be hurt");
                for (Part part : Part.values()) assertEquals(0, fight.share(part), act + " " + part);
            }
            assertEquals(feats.contains(Act.SHELL) && act != Act.SHELL, fight.awakened(), "at " + act);
            // The hardest blow there is, as often as he can be hurt.
            boolean open = false;
            for (Part part : Part.values()) open |= fight.share(part) > 0;
            if (open && !fight.immune()) health = Math.max(fight.hold(), health - .2);
        }
        assertEquals(0, health);
        assertEquals(List.of(Act.RAIN, Act.SHELL, Act.FLOOD, Act.RAIN), feats);
    }

    @Test
    void theMarksShowExactlyWhomABlowHits() {
        for (Act act : new Act[] {Act.PUNCH, Act.POUND, Act.CLAP, Act.SPIT, Act.RAIN})
            for (int seed = 0; seed < 60; seed++) {
                Random random = new Random(seed);
                KragorFight fight = new KragorFight(random, .5, seed % 2 == 0);
                fight.tick(List.of(spot(random), spot(random)), 1);
                fight.begin(act);
                for (int t = 0; t < 400 && fight.act() == act; t++) {
                    // Everybody stands somewhere else in every tick, so nobody can be where the mark is drawn by luck.
                    List<Prey> party = List.of(spot(random), spot(random), spot(random));
                    List<Boolean> warned = party.stream()
                            .map(p -> fight.threatens(p.x(), p.z()))
                            .toList();
                    boolean fire = !fight.rings.isEmpty();
                    for (Blow blow : fight.tick(party, 1))
                        assertTrue(fire || warned.get(blow.who()), act + " without a mark at " + fight.at());
                }
            }
    }

    private static Prey spot(Random random) {
        double x, z;
        do {
            x = random.nextDouble() * 42 - 21;
            z = random.nextDouble() * 33 - 14;
        } while (!CRATER.inside(x, z));
        return new Prey(x, z, true);
    }

    @Test
    void aFistIsOpenOnlyAfterItHasStruck() {
        for (Act act : new Act[] {Act.PUNCH, Act.POUND, Act.CLAP}) {
            KragorFight fight = new KragorFight(new Random(5), .5, false);
            Prey prey = new Prey(6, 0, true);
            fight.tick(List.of(prey), 1);
            fight.begin(act);
            Part part = DuelFight.arm(fight.side());
            int open = 0;
            while (fight.act() == act) {
                fight.tick(List.of(prey), 1);
                assertEquals(0, fight.share(Part.HEAD), "his head is out of reach");
                if (fight.share(part) <= 1) continue;
                assertTrue(fight.at() >= fight.impact(), act + " opens before the blow");
                open++;
            }
            assertTrue(open >= 40, act + " leaves " + open + " ticks for blows in return");
        }
    }

    @Test
    void onlyAFistOnACrackBreaksTheShell() {
        KragorFight fight = new KragorFight(new Random(1), .5, false);
        fight.tick(List.of(new Prey(0, 10, true)), 1);
        fight.begin(Act.SHELL);
        assertEquals(3, fight.cracks.size());
        for (Crack crack : fight.cracks) {
            assertTrue(CRATER.edge(crack.x, crack.z) < -2, "a crack is out in the open");
            assertTrue(KragorFight.far(crack.x, crack.z) < KragorFight.REACH, "and within his reach");
        }
        Crack first = fight.cracks.getFirst();
        // Somebody stands well beside it, then right on it.
        while (fight.at() < KragorFight.HIDES + KragorFight.EACH)
            fight.tick(List.of(new Prey(first.x, first.z + 5, true)), 1);
        assertFalse(first.burst);
        while (fight.at() < KragorFight.HIDES + 2 * KragorFight.EACH)
            fight.tick(List.of(new Prey(first.x, first.z, true)), 1);
        assertTrue(first.burst);
        assertEquals("SKORUPA • zwab pięść na pęknięcie 1/3", fight.hint());
    }

    @Test
    void thereIsAlwaysAColumnToLeapTo() {
        for (int seed = 0; seed < 80; seed++) {
            Random random = new Random(seed);
            KragorFight fight = new KragorFight(random, .5, true);
            List<Player> party = new ArrayList<>();
            for (int i = 0; i <= seed % 2; i++) {
                Prey spot = spot(random);
                party.add(new Player(spot.x(), spot.z()));
            }
            fight.tick(party.stream().map(Player::prey).toList(), .3);
            fight.begin(Act.FLOOD);
            Column before = null;
            int sunk = 0;
            while (fight.act() == Act.FLOOD) {
                party.forEach(player -> player.play(fight));
                fight.tick(party.stream().map(Player::prey).toList(), .3);
                Column now = fight.smashed;
                if (now == before || now == null) continue;
                before = now;
                sunk++;
                assertTrue(
                        fight.columns.stream()
                                .anyMatch(c -> !c.sunk && c != now && c.far(now.x, now.z) <= KragorFight.LEAP),
                        "seed " + seed + ": nowhere to go from " + now.x + ", " + now.z);
            }
            assertEquals(4, sunk);
        }
    }

    @Test
    void theLavaComesFromTheBayAndGoesAgain() {
        KragorFight fight = new KragorFight(new Random(2), .5, true);
        fight.tick(List.of(new Prey(0, 6, true)), .3);
        fight.begin(Act.FLOOD);
        double last = -1;
        boolean full = false;
        while (fight.act() == Act.FLOOD) {
            fight.tick(List.of(new Prey(0, 6, true)), .3);
            double near = fight.lava(-8), far = fight.lava(16);
            assertTrue(near >= far && near <= KragorFight.HIGH, "it slopes down from the bay");
            assertTrue(Math.abs(near - last) < .1 || last < 0, "it does not jump at " + fight.at());
            full |= far == KragorFight.HIGH;
            last = near;
        }
        assertTrue(full, "it covers everything");
    }

    @Test
    void whoeverComesBackIntoALostFightGoesOnWhereItEnded() {
        KragorFight fight = new KragorFight(new Random(2), .5, true);
        Player player = new Player(0, 5);
        List<Act> feats = new ArrayList<>();
        Act last = Act.ENTER;
        // He has almost no health left, and still shows only what comes last.
        for (int t = 0; t < 900; t++) {
            player.play(fight);
            fight.tick(List.of(player.prey()), .1);
            if (fight.act() != last && fight.act().feat()) feats.add(fight.act());
            last = fight.act();
        }
        assertEquals(List.of(Act.RAIN), feats);
    }
}
