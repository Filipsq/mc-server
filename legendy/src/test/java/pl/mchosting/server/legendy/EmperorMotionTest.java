package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.EmperorFight.Act;
import pl.mchosting.server.legendy.EmperorFight.Dash;
import pl.mchosting.server.legendy.rig.Rig;

/** His claws have to be where the damage is, in the very tick it is dealt, and his six feet on the sand. */
class EmperorMotionTest {
    /** From the joint of a claw to the middle of it and to its tip. */
    private static final double MIDDLE = 11, TIP = 22;

    private static final List<String> CLAWS = List.of("claw_r", "claw_l");
    private static final List<String> FEET = List.of("foot_r", "foot_l", "midfoot_r", "midfoot_l", "paw_r", "paw_l");

    private final Rig rig = RigBoss.load("emperor");

    private Vector3f point(EmperorMotion motion, Rig.Placed[] placed, String bone, double y, double z) {
        return RigPoints.point(rig, motion, placed, bone, 0, y, z);
    }

    /** He is out of the sand, and somebody stands there. */
    private EmperorMotion risen(EmperorFight fight, Prey prey) {
        EmperorMotion motion = new EmperorMotion(rig, fight);
        for (int t = 0; t < EmperorFight.ENTRANCE; t++) {
            fight.tick(List.of(prey), 1);
            motion.tick();
        }
        return motion;
    }

    @Test
    void everyBoneStaysFiniteAndNothingJumpsThroughAWholeFight() {
        Set<Act> seen = EnumSet.noneOf(Act.class);
        for (long seed = 0; seed < 6; seed++) {
            Random random = new Random(seed);
            EmperorFight fight = new EmperorFight(random, .5, false);
            EmperorMotion motion = new EmperorMotion(rig, fight);
            double health = 1, x = 0, z = 6;
            boolean flipped = false;
            Vector3f[] last = null;
            for (int t = 0; t < 9000 && !motion.gone(); t++) {
                double[] to = {x + random.nextGaussian() * .3, z + random.nextGaussian() * .3};
                // Every second one leads him over the geysers.
                if (seed % 2 == 0 && fight.act() == Act.SHELL && fight.gold != null) {
                    double way = Math.atan2(fight.gold.x - fight.x, fight.gold.z - fight.z);
                    to = Lair.REEF.within(fight.gold.x + 5.4 * Math.sin(way), fight.gold.z + 5.4 * Math.cos(way), 1);
                }
                if (Lair.REEF.edge(to[0], to[1]) < -.9) {
                    x = to[0];
                    z = to[1];
                }
                if (!motion.dying()) fight.tick(List.of(new Prey(x, fight.ground(x, z), z, true)), health);
                if (!fight.immune()) health = Math.max(Math.max(.02, fight.hold()), health - .0008);
                if (t % 11 == 0) motion.hurt();
                if (t >= 8000 && !fight.immune() && !fight.buried()) motion.die();
                seen.add(fight.act());
                flipped |= fight.flipped;
                Rig.Placed[] placed = rig.solve(motion.tick());
                String when = seed + ", " + fight.act() + " at " + fight.at() + ": ";
                Vector3f him = new Vector3f((float) motion.x, (float) motion.y, (float) motion.z);
                Vector3f[] now = new Vector3f[placed.length];
                for (int i = 0; i < placed.length; i++) {
                    String name = rig.bones().get(i).name();
                    assertTrue(placed[i].at().isFinite() && placed[i].turn().isFinite(), when + name);
                    now[i] = point(motion, placed, name, 0, 0).sub(him);
                    // The sea takes him, and his crown stays.
                    if (!name.equals("crown") || !motion.dying())
                        assertTrue(now[i].length() < 12, when + name + " " + now[i]);
                    // His claws and his feet are meant to be fast.
                    double fast = name.matches("(pincer|claw|fore|.*foot|paw|.*shin|lower).*") ? 6 : 2.6;
                    if (last != null && (!name.equals("crown") || !motion.dying()))
                        assertTrue(now[i].distance(last[i]) < fast, when + name + " jumps " + now[i].distance(last[i]));
                }
                last = now;
                if (motion.dying() || fight.buried() || fight.act() == Act.ENTER) continue;
                for (String foot : FEET) {
                    Vector3f sole = point(motion, placed, foot, -2.6, 0);
                    assertTrue(
                            sole.y > EmperorMotion.floor(sole.z) - .75 || motion.folds(),
                            when + foot + " is at " + sole);
                }
            }
            assertTrue(motion.gone());
            assertEquals(seed % 2 == 0, flipped, seed + ": on his back");
        }
        assertEquals(EnumSet.allOf(Act.class), seen);
    }

    /** The first tick in which the claws come down in this act. */
    private Rig.Placed[] strikes(EmperorFight fight, EmperorMotion motion, Prey prey, Act act) {
        fight.begin(act);
        while (true) {
            int impact = fight.impact();
            fight.tick(List.of(prey), 1);
            Rig.Placed[] placed = rig.solve(motion.tick());
            if (fight.at() == impact) return placed;
        }
    }

    @Test
    void hisClawsMeetWhereItIsRed() {
        for (int seed = 0; seed < 20; seed++) {
            Random random = new Random(seed);
            Prey prey = new Prey(-12 + 24 * random.nextDouble(), -8 + 18 * random.nextDouble(), true);
            EmperorFight fight = new EmperorFight(random, .5, seed % 2 == 0);
            EmperorMotion motion = risen(fight, prey);
            Rig.Placed[] placed = strikes(fight, motion, prey, Act.CLOSE);
            for (String claw : CLAWS) {
                Vector3f middle = point(motion, placed, claw, -4, MIDDLE);
                double far = Math.hypot(middle.x - fight.x, middle.z - fight.z);
                double off = FootFight.between(fight.faces, Math.atan2(middle.x - fight.x, middle.z - fight.z));
                assertTrue(
                        far > EmperorFight.NEAR && far < EmperorFight.FAR, seed + ": " + claw + " is " + far + " away");
                assertTrue(Math.abs(off) < .3, seed + ": " + claw + " is " + off + " beside his middle");
                assertTrue(middle.y < .8, seed + ": " + claw + " is " + middle.y + " high");
            }
            double gap = point(motion, placed, "claw_r", -3, TIP).distance(point(motion, placed, "claw_l", -3, TIP));
            assertTrue(gap < 2.6, seed + ": the tips are " + gap + " apart");
        }
    }

    @Test
    void hisClawsComeDownWhereItIsRed() {
        for (int seed = 0; seed < 20; seed++) {
            Random random = new Random(seed);
            Prey prey = new Prey(-12 + 24 * random.nextDouble(), -8 + 18 * random.nextDouble(), true);
            EmperorFight fight = new EmperorFight(random, .5, seed % 2 == 0);
            EmperorMotion motion = risen(fight, prey);
            Rig.Placed[] placed = strikes(fight, motion, prey, Act.SLAM);
            for (int side = 1; side >= -1; side -= 2) {
                Vector3f middle = point(motion, placed, side > 0 ? "claw_r" : "claw_l", -4, MIDDLE);
                double off = Math.hypot(middle.x - fight.landsX(side), middle.z - fight.landsZ(side));
                assertTrue(off < .9, seed + ": " + off + " beside it");
                assertTrue(middle.y < .8, seed + ": " + middle.y + " high");
            }
        }
    }

    @Test
    void hisClawLeadsTheWayDownTheLane() {
        int runs = 0;
        for (int seed = 0; seed < 20; seed++) {
            Random random = new Random(seed);
            Prey prey = new Prey(-12 + 24 * random.nextDouble(), -8 + 18 * random.nextDouble(), true);
            EmperorFight fight = new EmperorFight(random, .5, seed % 2 == 0);
            EmperorMotion motion = risen(fight, prey);
            fight.begin(Act.DASH);
            while (fight.act() == Act.DASH) {
                Dash dash = fight.dash;
                fight.tick(List.of(prey), 1);
                Rig.Placed[] placed = rig.solve(motion.tick());
                if (dash == null || fight.now() != dash.ends()) continue;
                Vector3f tip = point(motion, placed, fight.side() > 0 ? "claw_r" : "claw_l", -3, TIP);
                double along = dash.along(tip.x, tip.z), aside = dash.aside(tip.x, tip.z);
                assertEquals(dash.length() + 1, along, 1.6, seed + ": the tip is at " + tip);
                assertTrue(Math.abs(aside) < EmperorFight.LANE, seed + ": " + aside + " beside the middle of the lane");
                runs++;
            }
        }
        assertTrue(runs >= 40, "he ran " + runs + " times");
    }

    @Test
    void aFootThatStandsOnTheSandDoesNotSlip() {
        for (long seed = 0; seed < 4; seed++) {
            Random random = new Random(seed);
            EmperorFight fight = new EmperorFight(random, .5, false);
            Prey prey = new Prey(4, 2, true);
            EmperorMotion motion = risen(fight, prey);
            fight.watch(600);
            Vector3f[] last = new Vector3f[FEET.size()];
            int stood = 0, slipped = 0;
            for (int t = 0; t < 400; t++) {
                if (t % 100 == 0) prey = new Prey(-10 + 20 * random.nextDouble(), -4 + 14 * random.nextDouble(), true);
                fight.tick(List.of(prey), 1);
                Rig.Placed[] placed = rig.solve(motion.tick());
                for (int i = 0; i < last.length; i++) {
                    Vector3f sole = point(motion, placed, FEET.get(i), -2.6, 0);
                    if (t > 20 && last[i] != null && Math.max(sole.y, last[i].y) < .02) {
                        stood++;
                        if (sole.distance(last[i]) > .05) slipped++;
                    }
                    last[i] = sole;
                }
            }
            // Only when he turns round sharply one is torn away.
            assertTrue(stood > 900 && slipped < .02 * stood, seed + ": slipped " + slipped + " of " + stood + " times");
        }
    }

    @Test
    void theSeaTakesHimAndLeavesHisCrown() {
        for (int seed = 0; seed < 8; seed++) {
            Random random = new Random(seed);
            EmperorFight fight = new EmperorFight(random, .5, true);
            EmperorMotion motion =
                    risen(fight, new Prey(-10 + 20 * random.nextDouble(), 10 * random.nextDouble(), true));
            for (int t = 0; t < 40; t++) {
                fight.tick(List.of(fight.prey()), 1);
                motion.tick();
            }
            motion.die();
            Rig.Placed[] placed = null;
            while (!motion.gone()) placed = rig.solve(motion.tick());
            assertTrue(motion.y < -8, seed + ": he is still to be seen, at " + motion.y);
            Vector3f crown = point(motion, placed, "crown", 0, 0);
            double[] stays = motion.stays();
            assertEquals(
                    0, Math.hypot(crown.x - stays[0], crown.z - stays[1]), .4, seed + ": his crown is at " + crown);
            assertEquals(.4, crown.y, .4, seed + ": his crown is at " + crown);
            assertTrue(Lair.REEF.edge(crown.x, crown.z) < -1.5, seed + ": his crown is at " + crown);
        }
    }
}
