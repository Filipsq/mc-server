package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.MatronFight.Act;
import pl.mchosting.server.legendy.MatronFight.Lash;
import pl.mchosting.server.legendy.rig.Rig;

/** Her fists have to be where the damage is, in the very tick it is dealt, and her cap has to look like what it does. */
class MatronMotionTest {
    /** The outer edge of a petal, seen from its joint. */
    private static final double EDGE = 14;

    private final Rig rig = RigBoss.load("matron");

    private Vector3f point(MatronMotion motion, Rig.Placed[] placed, String bone, double y, double z) {
        return RigPoints.point(rig, motion, placed, bone, 0, y, z);
    }

    /** She is out of her egg, and somebody stands there. */
    private MatronMotion risen(MatronFight fight, Prey prey) {
        MatronMotion motion = new MatronMotion(rig, fight);
        for (int t = 0; t < MatronFight.ENTRANCE; t++) {
            fight.tick(List.of(prey), 1);
            motion.tick();
        }
        return motion;
    }

    private static Prey somebody(Random random) {
        double angle = 2 * Math.PI * random.nextDouble(), far = 5 + 12 * random.nextDouble();
        return new Prey(far * Math.sin(angle), far * Math.cos(angle), true);
    }

    @Test
    void everythingStaysFiniteAndNothingJumpsThroughAWholeFight() {
        Set<Act> seen = EnumSet.noneOf(Act.class);
        for (long seed = 0; seed < 6; seed++) {
            Random random = new Random(seed);
            MatronFight fight = new MatronFight(random, .5, false);
            MatronMotion motion = new MatronMotion(rig, fight);
            double health = 1, x = 0, z = 9;
            Vector3f[] last = null, lastLinks = null;
            for (int t = 0; t < 9000 && !motion.gone(); t++) {
                double[] to = {x + random.nextGaussian() * .3, z + random.nextGaussian() * .3};
                if (Lair.GLADE.edge(to[0], to[1]) < -.9 && Math.hypot(to[0], to[1]) > MatronFight.STALK + .5) {
                    x = to[0];
                    z = to[1];
                }
                if (!motion.dying()) fight.tick(List.of(new Prey(x, z, true)), health);
                if (!fight.immune()) health = Math.max(Math.max(.02, fight.hold()), health - .0008);
                // Every second one cuts her roots.
                if (seed % 2 == 0) fight.roots.forEach(root -> fight.cuts(root, .02));
                if (t % 11 == 0) motion.hurt();
                if (t >= 8000 && !fight.immune()) motion.die();
                seen.add(fight.act());
                Rig.Placed[] placed = rig.solve(motion.tick());
                String when = seed + ", " + fight.act() + " at " + fight.at() + ": ";
                Vector3f[] now = new Vector3f[placed.length];
                boolean shoots = fight.act() == Act.ENTER && fight.at() < MatronFight.UNFOLDS;
                for (int i = 0; i < placed.length; i++) {
                    String name = rig.bones().get(i).name();
                    assertTrue(placed[i].at().isFinite() && placed[i].turn().isFinite(), when + name);
                    now[i] = point(motion, placed, name, 0, 0);
                    if (last != null)
                        assertTrue(
                                now[i].distance(last[i]) < (shoots ? 2.6 : 2),
                                when + name + " jumps " + now[i].distance(last[i]));
                }
                last = now;
                Vector3f[] links = new Vector3f[2 * Vine.LINKS + 2];
                for (int v = 0; v < 2; v++) {
                    Vine vine = motion.vines.get(v);
                    for (int i = 0; i < Vine.LINKS; i++) {
                        assertTrue(vine.at[i].isFinite() && vine.turn[i].isFinite(), when + "link " + i);
                        assertTrue(vine.length[i] < 2.6, when + "link " + i + " is " + vine.length[i] + " long");
                        links[v * (Vine.LINKS + 1) + i] = new Vector3f(vine.at[i]);
                    }
                    assertTrue(vine.fist.isFinite() && vine.fistTurn.isFinite(), when + "fist");
                    links[v * (Vine.LINKS + 1) + Vine.LINKS] = new Vector3f(vine.fist);
                }
                if (lastLinks != null)
                    for (int i = 0; i < links.length; i++)
                        assertTrue(
                                links[i].distance(lastLinks[i]) < 9,
                                when + "link " + i + " jumps " + links[i].distance(lastLinks[i]));
                lastLinks = links;
            }
            assertTrue(motion.gone());
        }
        assertEquals(EnumSet.allOf(Act.class), seen);
    }

    @Test
    void herFistComesDownWhereItIsRedAndStaysThere() {
        for (int seed = 0; seed < 24; seed++) {
            Random random = new Random(seed);
            MatronFight fight = new MatronFight(random, .5, seed % 2 == 0);
            MatronMotion motion = risen(fight, somebody(random));
            fight.begin(Act.WHIP);
            int blows = 0;
            while (fight.act() == Act.WHIP) {
                Lash lash = fight.lash;
                fight.tick(List.of(somebody(random)), 1);
                motion.tick();
                Vector3f fist = motion.fist(lash == null ? 1 : lash.side());
                boolean strikes = lash != null && fight.now() == lash.hit();
                if (strikes) blows++;
                if (!strikes && (lash == null || !fight.sticks(DuelFight.arm(lash.side())))) continue;
                double off = Math.hypot(fist.x - lash.x(), fist.z - lash.z());
                assertTrue(off < .5, seed + ": her fist is " + off + " beside it");
                assertTrue(fist.y < 1.5, seed + ": her fist is " + fist.y + " high");
            }
            assertEquals(seed % 2 == 0 ? 3 : 2, blows);
        }
    }

    @Test
    void theVineLiesDownAlongTheLane() {
        for (int seed = 0; seed < 24; seed++) {
            Random random = new Random(seed);
            MatronFight fight = new MatronFight(random, .5, false);
            MatronMotion motion = risen(fight, somebody(random));
            fight.begin(Act.WHIP);
            while (fight.act() == Act.WHIP) {
                Lash lash = fight.lash;
                fight.tick(List.of(somebody(random)), 1);
                motion.tick();
                if (lash == null || fight.now() != lash.hit()) continue;
                Vine vine = lash.side() > 0 ? motion.right : motion.left;
                for (Vector3f at : vine.at) {
                    double along = at.x * lash.wayX() + at.z * lash.wayZ();
                    if (along < MatronFight.STALK) continue;
                    double aside = Math.abs(at.x * lash.wayZ() - at.z * lash.wayX());
                    assertTrue(aside < 1.1, seed + ": a link is " + aside + " beside the lane");
                    if (along > .6 * lash.reach()) assertTrue(at.y < 1.8, seed + ": a link hangs " + at.y + " high");
                }
            }
        }
    }

    @Test
    void nothingOfHerIsSeenBeforeTheEggBursts() {
        MatronFight fight = new MatronFight(new Random(1), .5, false);
        MatronMotion motion = new MatronMotion(rig, fight);
        for (int t = 0; t < MatronFight.SHOOTS - 1; t++) {
            fight.tick(List.of(new Prey(0, 9, true)), 1);
            Rig.Placed[] placed = rig.solve(motion.tick());
            for (int i = 1; i <= 8; i++) {
                Vector3f edge = point(motion, placed, "petal" + i, 0, EDGE);
                assertTrue(Math.hypot(edge.x, edge.z) < 2.2 && edge.y < 5, t + ": a petal is at " + edge);
            }
            for (Vine vine : motion.vines) assertEquals(0, vine.grown);
        }
    }

    /** How far down and how far out the petals of her cap reach now, in blocks. */
    private double[] cap(MatronMotion motion, Rig.Placed[] placed) {
        double low = 99, near = 99;
        for (int i = 1; i <= 8; i++) {
            Vector3f edge = point(motion, placed, "petal" + i, 0, EDGE);
            low = Math.min(low, edge.y);
            near = Math.min(near, Math.hypot(edge.x, edge.z));
        }
        return new double[] {low, near};
    }

    @Test
    void herCapIsAShieldAndARoof() {
        for (int seed = 0; seed < 8; seed++) {
            Random random = new Random(seed);
            MatronFight fight = new MatronFight(random, .5, seed % 2 == 0);
            Prey prey = somebody(random);
            MatronMotion motion = risen(fight, prey);
            fight.begin(Act.ROOTS);
            while (fight.at() < MatronFight.FOLDS + 60) {
                fight.tick(List.of(prey), 1);
                Rig.Placed[] placed = rig.solve(motion.tick());
                if (fight.at() < MatronFight.FOLDS) continue;
                double[] cap = cap(motion, placed);
                assertTrue(cap[0] < 6.6 && cap[1] < 4.4, seed + ": it does not hide her, " + cap[0] + ", " + cap[1]);
            }
            fight.begin(Act.RAIN);
            boolean poured = false;
            while (fight.act() == Act.RAIN) {
                fight.tick(List.of(prey), 1);
                Rig.Placed[] placed = rig.solve(motion.tick());
                if (!fight.pours() || !fight.last()) continue;
                poured = true;
                double[] cap = cap(motion, placed);
                assertEquals(MatronFight.HERS, cap[1], .6, seed + ": her roof");
                assertTrue(cap[0] > 5, seed + ": one cannot stand under a roof that is " + cap[0] + " high");
            }
            assertTrue(poured);
        }
    }

    @Test
    void sheShrinksIntoTheGround() {
        MatronFight fight = new MatronFight(new Random(3), .5, true);
        MatronMotion motion = risen(fight, new Prey(5, 8, true));
        motion.die();
        while (!motion.gone()) motion.tick();
        assertTrue(motion.size < .05, "she is still " + motion.size);
        for (Vine vine : motion.vines) assertTrue(vine.grown < .02, "a vine is still " + vine.grown);
        assertTrue(fight.share(Part.HEAD) > 0);
    }
}
