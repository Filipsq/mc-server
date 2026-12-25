package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pl.mchosting.server.legendy.Lair.SUMMIT;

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
import pl.mchosting.server.legendy.VeyraFight.Act;
import pl.mchosting.server.legendy.VeyraFight.Mast;
import pl.mchosting.server.legendy.VeyraFight.Orb;

/** Veyra's fight has to be fair: whoever does what a feat asks for walks out of it whole, whoever does not pays. */
class VeyraFightTest {
    /** Blocks somebody covers in a tick who is too tired to run and who is not, and how long they take to see it. */
    private static final double WALK = .21, RUN = .27;

    private static final int NOTICES = 8;
    /** How far the storm pushes somebody in a tick whom no rock shelters (see VeyraStage). */
    static final double WIND = .075;

    /** Somebody who plays: walks to the nearest spot that is good now. */
    static final class Player {
        final int index;
        double x, z;
        private double goalX, goalZ;
        private int thinks;
        private Mast mast;

        Player(int index, double x, double z) {
            this.index = index;
            goalX = this.x = x;
            goalZ = this.z = z;
        }

        void play(VeyraFight fight) {
            if (fight.act() == Act.THUNDER && !fight.orbs.isEmpty() && fight.at() < VeyraFight.TIME) leads(fight);
            else if ((!good(fight, goalX, goalZ) || Math.hypot(goalX - x, goalZ - z) > 5) && ++thinks >= NOTICES) {
                // Whoever has far to go looks out for something nearer on the way.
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
                x += dx / far * step;
                z += dz / far * step;
            }
            if (fight.storming() && !fight.sheltered(x, z) && SUMMIT.edge(x, z) < -1) {
                x += WIND * fight.windX();
                z += WIND * fight.windZ();
            }
        }

        /** Keeps a mast between the lightning and themselves, and steps aside when it comes too close. */
        private void leads(VeyraFight fight) {
            Orb orb =
                    fight.orbs.stream().filter(o -> o.who == index).findFirst().orElse(null);
            List<Mast> left = fight.masts.stream().filter(m -> !m.charged).toList();
            if (orb == null || !orb.there() || left.isEmpty()) {
                goalX = x;
                goalZ = z;
                return;
            }
            if (mast == null || mast.charged)
                mast = left.stream()
                        .min(Comparator.comparingDouble(m -> m.far(x, z)))
                        .orElseThrow();
            double dx = mast.x - orb.x, dz = mast.z - orb.z, far = Math.max(.1, Math.hypot(dx, dz));
            goalX = mast.x + dx / far * 3.4;
            goalZ = mast.z + dz / far * 3.4;
            double ax = x - orb.x, az = z - orb.z, near = Math.hypot(ax, az);
            if (near > 4.5 || (goalX - x) * ax + (goalZ - z) * az > 0) return;
            // It is in the way: round it.
            double turn = ax * (goalZ - z) - az * (goalX - x) > 0 ? 1 : -1;
            goalX = x + 2 * (-turn * az + .8 * ax) / near;
            goalZ = z + 2 * (turn * ax + .8 * az) / near;
        }

        private static boolean good(VeyraFight fight, double x, double z) {
            if (SUMMIT.edge(x, z) > -.8) return false;
            for (double[] off : new double[][] {{0, 0}, {.4, 0}, {-.4, 0}, {0, .4}, {0, -.4}}) {
                if (fight.threatens(x + off[0], z + off[1])) return false;
                if (fight.storming() && !fight.rocks.isEmpty() && !fight.sheltered(x + off[0], z + off[1]))
                    return false;
            }
            return true;
        }

        Prey prey() {
            return new Prey(x, 0, z, true);
        }
    }

    /** What happened while somebody lived through one act. */
    private record Tale(List<Blow> blows, Act after, double healed, int marks, int ticks) {}

    private static Tale live(Act what, boolean awakened, long seed, boolean plays, int players) {
        Random random = new Random(seed);
        VeyraFight fight = new VeyraFight(random, .5, awakened);
        List<Player> party = new ArrayList<>();
        while (party.size() < players) {
            Prey spot = spot(random);
            // She does not strike at those who are out of her reach.
            if (!what.feat() && VeyraFight.ahead(fight.perch, spot.x(), spot.z()) > VeyraFight.LONGEST) continue;
            if (SUMMIT.edge(spot.x(), spot.z()) < -1.5) party.add(new Player(party.size(), spot.x(), spot.z()));
        }
        fight.tick(party.stream().map(Player::prey).toList(), .5);
        fight.begin(what);
        List<Blow> blows = new ArrayList<>();
        double healed = 0;
        int most = 0, t = 0;
        for (; t < 900 && fight.act() == what; t++) {
            if (plays) party.forEach(player -> player.play(fight));
            blows.addAll(fight.tick(party.stream().map(Player::prey).toList(), .5));
            healed += fight.healed();
            for (DuelFight.Mark mark : fight.marks)
                if (mark.born() == fight.now()) most = Math.max(most, displays(mark));
        }
        return new Tale(blows, fight.act(), healed, most, t);
    }

    private static int displays(DuelFight.Mark mark) {
        DangerShape shape = DangerShape.of(mark.ground(), mark.order(), SUMMIT.side, 6);
        return shape.fields().size() + shape.rim().size();
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"GALE", "THUNDER", "PASSES"})
    void whoeverDoesWhatAFeatAsksForIsNotHurt(Act feat) {
        for (boolean awakened : new boolean[] {false, true})
            for (int players = 1; players <= 2; players++) {
                int hurt = 0, marks = 0, rounds = 60;
                for (int seed = 0; seed < rounds; seed++) {
                    Tale tale = live(feat, awakened, seed, true, players);
                    if (!tale.blows.isEmpty()) hurt++;
                    marks = Math.max(marks, tale.marks);
                    assertEquals(Act.STUN, tale.after, feat + " " + seed + ": she lies on the rim afterwards");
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
            names = {"GALE", "THUNDER", "PASSES"})
    void whoeverStandsStillPays(Act feat) {
        int hurt = 0, rounds = 60;
        for (int seed = 0; seed < rounds; seed++) {
            Tale tale = live(feat, false, seed, false, 1);
            if (tale.blows.stream().mapToInt(Blow::damage).sum() >= 26) hurt++;
            if (feat == Act.THUNDER && tale.after == Act.WATCH)
                assertTrue(tale.healed > 0, "she has gathered strength");
        }
        assertTrue(hurt >= rounds * 3 / 4, feat + " hurts only " + hurt + " of " + rounds);
    }

    @ParameterizedTest
    @EnumSource(
            value = Act.class,
            names = {"PECK", "WING", "QUILLS", "DIVE"})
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
        VeyraFight fight = new VeyraFight(new Random(3), .5, false);
        List<Act> feats = new ArrayList<>();
        double health = 1;
        Player player = new Player(0, 3, 5);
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
            if (fight.airborne())
                for (Part part : Part.values()) assertEquals(0, fight.share(part), act + " in the air: " + part);
            if (act != Act.THUNDER) assertEquals(feats.contains(Act.THUNDER), fight.awakened(), "at " + act);
            // The hardest blow there is, as often as she can be hurt.
            boolean open = false;
            for (Part part : Part.values()) open |= fight.share(part) > 0;
            if (open && !fight.immune()) health = Math.max(fight.hold(), health - .2);
        }
        assertEquals(0, health);
        assertEquals(List.of(Act.GALE, Act.THUNDER, Act.PASSES, Act.GALE), feats);
    }

    @Test
    void theMarksShowExactlyWhomABlowHits() {
        for (Act act : new Act[] {Act.PECK, Act.WING, Act.QUILLS, Act.DIVE, Act.GALE, Act.PASSES})
            for (int seed = 0; seed < 60; seed++) {
                Random random = new Random(seed);
                VeyraFight fight = new VeyraFight(random, .5, seed % 2 == 0);
                fight.tick(List.of(spot(random), spot(random)), 1);
                fight.begin(act);
                for (int t = 0; t < 600 && fight.act() == act; t++) {
                    // Everybody stands somewhere else in every tick, so nobody can be where the mark is drawn by luck.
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
            x = random.nextDouble() * 42 - 21;
            z = random.nextDouble() * 42 - 21;
        } while (!SUMMIT.inside(x, z));
        return new Prey(x, z, true);
    }

    @Test
    void whatHasStruckIsOpenAfterwards() {
        for (Act act : new Act[] {Act.PECK, Act.WING, Act.DIVE}) {
            VeyraFight fight = new VeyraFight(new Random(5), .5, false);
            Prey prey = new Prey(3, -6, true);
            fight.tick(List.of(prey), 1);
            fight.begin(act);
            Part part = act == Act.WING ? DuelFight.arm(fight.side()) : Part.HEAD;
            int open = 0;
            while (fight.act() == act) {
                fight.tick(List.of(prey), 1);
                if (fight.share(part) <= 1) continue;
                assertTrue(fight.at() >= fight.impact(), act + " opens before the blow");
                open++;
            }
            assertTrue(open >= 40, act + " leaves " + open + " ticks for blows in return");
        }
    }

    @Test
    void sheComesDownOnAnotherSideOfTheIslandNearSomebody() {
        for (int seed = 0; seed < 40; seed++) {
            Random random = new Random(seed);
            VeyraFight fight = new VeyraFight(random, .5, seed % 2 == 0);
            Prey prey = spot(random);
            fight.tick(List.of(prey), 1);
            double before = fight.perch;
            fight.begin(Act.DIVE);
            double off = Math.IEEEremainder(fight.perch - before, 2 * Math.PI);
            assertTrue(Math.abs(off) > .7, "she has flown somewhere");
            // The way she flies ends where she sits.
            assertEquals(0, Math.IEEEremainder(before + fight.way * fight.round - fight.perch, 2 * Math.PI), 1e-6);
            if (Math.hypot(prey.x(), prey.z()) < 4) continue;
            double there = Math.IEEEremainder(Math.atan2(prey.x(), prey.z()) - fight.perch, 2 * Math.PI);
            assertTrue(Math.abs(there) < 1.2, "seed " + seed + ": near whoever it is for, not " + there);
        }
    }

    @Test
    void onlyLightningThatReachesAMastChargesIt() {
        VeyraFight fight = new VeyraFight(new Random(1), .5, false);
        fight.tick(List.of(new Prey(0, 0, true)), .5);
        fight.begin(Act.THUNDER);
        assertEquals(3, fight.masts.size());
        for (Mast mast : fight.masts) assertTrue(SUMMIT.edge(mast.x, mast.z) < -4, "a mast is out in the open");
        Player player = new Player(0, 0, 0);
        boolean led = false;
        while (fight.act() == Act.THUNDER && fight.lands < 0) {
            long before = fight.masts.stream().filter(m -> m.charged).count();
            player.play(fight);
            List<Orb> there = fight.orbs.stream().filter(Orb::there).toList();
            assertEquals("PIORUN CIĘ GONI • zaprowadź go do masztu " + before + "/3", fight.hint());
            fight.tick(List.of(player.prey()), .5);
            long after = fight.masts.stream().filter(m -> m.charged).count();
            if (after == before) continue;
            assertEquals(1, there.size());
            led = true;
        }
        assertTrue(led && fight.struck(), "the masts have struck her");
        assertTrue(fight.awakened());
    }

    @Test
    void thereIsAlwaysARockWithinReachBeforeAGust() {
        for (int seed = 0; seed < 80; seed++) {
            Random random = new Random(seed);
            VeyraFight fight = new VeyraFight(random, .5, true);
            Prey prey = spot(random);
            fight.tick(List.of(prey), .3);
            fight.begin(Act.GALE);
            while (fight.act() == Act.GALE) {
                fight.tick(List.of(prey), .3);
                if (fight.gust == null || fight.gust.born() != fight.now()) continue;
                double nearest = fight.rocks.stream()
                        .mapToDouble(r ->
                                Math.hypot(r.x + 2.6 * fight.windX() - prey.x(), r.z + 2.6 * fight.windZ() - prey.z()))
                        .min()
                        .orElse(99);
                assertTrue(nearest < 14, "seed " + seed + ": the next rock is " + nearest + " blocks away");
            }
        }
    }

    @Test
    void whoeverComesBackIntoALostFightGoesOnWhereItEnded() {
        VeyraFight fight = new VeyraFight(new Random(2), .5, true);
        Player player = new Player(0, 0, 5);
        List<Act> feats = new ArrayList<>();
        Act last = Act.ENTER;
        // She has almost no health left, and still shows only what comes last.
        for (int t = 0; t < 900; t++) {
            player.play(fight);
            fight.tick(List.of(player.prey()), .1);
            if (fight.act() != last && fight.act().feat()) feats.add(fight.act());
            last = fight.act();
        }
        assertEquals(List.of(Act.GALE), feats);
        assertFalse(fight.masts.stream().anyMatch(mast -> mast.charged));
    }
}
