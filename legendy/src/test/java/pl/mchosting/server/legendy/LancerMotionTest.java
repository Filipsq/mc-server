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
import pl.mchosting.server.legendy.LancerFight.Act;
import pl.mchosting.server.legendy.LancerFight.Lane;
import pl.mchosting.server.legendy.rig.Rig;

/** The point of his lance has to be where the damage is, in the very tick it is dealt, and his feet on the ground. */
class LancerMotionTest {
    /** From the bone that holds the point of the lance to the very tip. */
    private static final double TIP = 16.5;

    private final Rig rig = RigBoss.load(LancerStage.KEY);

    private Vector3f tip(LancerMotion motion, Rig.Placed[] placed) {
        return RigPoints.point(rig, motion, placed, "point", 0, 0, TIP);
    }

    /** His statue has woken up and come down into the court, where somebody stands. */
    private LancerMotion landed(LancerFight fight, Prey prey) {
        LancerMotion motion = new LancerMotion(rig, fight);
        for (int t = 0; t < LancerFight.ENTRANCE; t++) {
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
            LancerFight fight = new LancerFight(random, .5, false);
            LancerMotion motion = new LancerMotion(rig, fight);
            double health = 1, x = 0, z = 12;
            Vector3f[] last = null;
            double large = 1;
            for (int t = 0; t < 9000 && !motion.gone(); t++) {
                double[] to = {x + random.nextGaussian() * .3, z + random.nextGaussian() * .3};
                if (Lair.COURT.edge(to[0], to[1]) < -1) {
                    x = to[0];
                    z = to[1];
                }
                if (!motion.dying()) fight.tick(List.of(new Prey(x, z, true)), health);
                if (!fight.immune()) health = Math.max(Math.max(.02, fight.hold()), health - .0008);
                // Every second time somebody turns the mirrors.
                if (seed % 2 == 0 && t % 90 == 0)
                    fight.mirrors.stream().filter(m -> m.shines < 0).findFirst().ifPresent(m -> m.turned = 1);
                if (t % 11 == 0) motion.hurt();
                if (t >= 8000 && !fight.immune() && motion.y < 1) motion.die();
                seen.add(fight.act());
                Rig.Placed[] placed = rig.solve(motion.tick());
                String when = seed + ", " + fight.act() + " at " + fight.at() + ": ";
                Vector3f him = new Vector3f((float) motion.x, (float) motion.y, (float) motion.z);
                Vector3f[] now = new Vector3f[placed.length];
                for (int i = 0; i < placed.length; i++) {
                    String name = rig.bones().get(i).name();
                    assertTrue(placed[i].at().isFinite() && placed[i].turn().isFinite(), when + name);
                    now[i] = RigPoints.point(rig, motion, placed, name, 0, 0, 0).sub(him);
                    assertTrue(now[i].length() < 11, when + name + " " + now[i]);
                    // The lance and the hands that swing it are meant to be fast.
                    double fast = name.equals("point") ? 6.5 : name.matches("(paw|lance).*") ? 4 : 2.6;
                    // High in the sun he is not to be seen for a while.
                    if (last != null && motion.size > 0 && large > 0)
                        assertTrue(now[i].distance(last[i]) < fast, when + name + " jumps " + now[i].distance(last[i]));
                }
                last = now;
                large = motion.size;
                if (motion.dying()) continue;
                for (String foot : List.of("foot_r", "foot_l")) {
                    Vector3f sole = RigPoints.point(rig, motion, placed, foot, 0, -1.4, 0);
                    assertTrue(sole.y > -.4, when + foot + " is at " + sole);
                }
            }
            assertTrue(motion.gone());
        }
        assertEquals(EnumSet.allOf(Act.class), seen);
    }

    @Test
    void hisLanceGoesDownTheMiddleOfTheRedLane() {
        int stuck = 0;
        for (int seed = 0; seed < 60; seed++) {
            Random random = new Random(seed);
            Prey prey = new Prey(-14 + 28 * random.nextDouble(), -12 + 27 * random.nextDouble(), true);
            if (Lair.COURT.edge(prey.x(), prey.z()) > -1) continue;
            LancerFight fight = new LancerFight(random, .5, seed % 2 == 0);
            LancerMotion motion = landed(fight, prey);
            fight.begin(Act.LUNGE);
            for (int t = 0; t < 400 && fight.act() == Act.LUNGE; t++) {
                fight.tick(List.of(prey), 1);
                Vector3f tip = tip(motion, rig.solve(motion.tick()));
                if (fight.dash == null) continue;
                Lane lane = fight.dash.lane();
                int since = fight.now() - fight.dash.ends();
                if (since == 0) {
                    assertTrue(Math.abs(lane.aside(tip.x, tip.z)) < .8, seed + ": beside the lane, " + tip);
                    if (lane.length() > 7) assertEquals(lane.length(), lane.along(tip.x, tip.z), .5, seed + ": " + tip);
                }
                if (since != 6 || lane.into() == null || lane.length() < 5) continue;
                double far = Math.hypot(tip.x - lane.into().x, tip.z - lane.into().z);
                assertTrue(far < Lair.OBELISK + .1, seed + ": " + far + " blocks from the middle of the obelisk");
                assertTrue(tip.y > .3 && tip.y < CourtLair.STUMP - .3, seed + ": over its foot, at " + tip.y);
                stuck++;
            }
        }
        assertTrue(stuck > 8, "stuck " + stuck + " times");
    }

    @Test
    void theGreatRayComesOutOfThePointOfHisLance() {
        for (int seed = 0; seed < 8; seed++) {
            LancerFight fight = new LancerFight(new Random(seed), .5, true);
            Prey prey = new Prey(12, 12, true);
            LancerMotion motion = landed(fight, prey);
            fight.begin(Act.BEAM);
            while (fight.at() < LancerFight.OVER - 3) {
                fight.tick(List.of(prey), 1);
                Rig.Placed[] placed = rig.solve(motion.tick());
                if (fight.at() < LancerFight.CHARGES + 10) continue;
                Vector3f tip = tip(motion, placed);
                double way = fight.points(fight.at() + LancerMotion.LATE);
                String when = seed + " at " + fight.at() + ": " + tip;
                assertEquals(0, FootFight.between(Math.atan2(tip.x, tip.z), way), .12, when);
                assertEquals(LancerMotion.RAY_HIGH, tip.y, .5, when);
                assertTrue(Math.hypot(tip.x, tip.z) < LancerFight.BURNS + .5, when);
            }
        }
    }

    @Test
    void onceHeIsOfStoneAgainNothingOfHimMoves() {
        LancerFight fight = new LancerFight(new Random(7), .5, true);
        LancerMotion motion = landed(fight, new Prey(3, 9, true));
        motion.die();
        for (int t = 0; t <= LancerMotion.STONE; t++) motion.tick();
        Rig.Placed[] stone = rig.solve(motion.tick());
        for (int t = LancerMotion.STONE; t < LancerMotion.CRUMBLES; t++) {
            Rig.Placed[] placed = rig.solve(motion.tick());
            for (int i = 0; i < placed.length; i++)
                assertTrue(
                        placed[i].at().distance(stone[i].at()) < .01,
                        rig.bones().get(i).name() + " moves in tick " + t);
        }
    }
}
