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
import pl.mchosting.server.legendy.WyrmFight.Act;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/** What strikes has to be where the damage is, in the very tick it is dealt. */
class WyrmMotionTest {
    private final Rig rig = RigBoss.load(WyrmStage.KEY);

    /** A point of a bone in blocks from the middle of the arena. */
    private Vector3f point(WyrmMotion motion, Rig.Placed[] placed, String bone, float y, float z) {
        Rig.Placed p = placed[rig.index(bone)];
        return p.turn()
                .transform(new Vector3f(0, y, z))
                .add(p.at())
                .mul(rig.scale() / 16)
                .rotateY((float) motion.yaw)
                .add((float) motion.x, (float) motion.y, (float) (motion.z + WyrmMotion.EDGE));
    }

    /** Whether his jaws come down in this moment: nothing else about him is that fast. */
    private static boolean strikes(WyrmFight fight) {
        return fight.act() == Act.BITE && Math.abs(fight.at() - fight.impact()) < 4;
    }

    @Test
    void everyBoneStaysFiniteAndNothingJumpsThroughAWholeFight() {
        Set<Act> seen = EnumSet.noneOf(Act.class);
        for (long seed = 0; seed < 6; seed++) {
            Random random = new Random(seed);
            WyrmFight fight = new WyrmFight(random, .5, false);
            WyrmMotion motion = new WyrmMotion(rig, fight);
            double health = 1;
            Vector3f[] last = null;
            double x = 0, z = 6;
            for (int t = 0; t < 4800 && !motion.gone(); t++) {
                x = Math.clamp(x + random.nextGaussian() * .4, -18, 18);
                z = Math.clamp(z + random.nextGaussian() * .4, -9, 13);
                fight.tick(List.of(new Prey(x, z, true)), health);
                if (!fight.immune()) health = Math.max(Math.max(.02, fight.hold()), health - .0009);
                if (t % 11 == 0) motion.hurt();
                if (t >= 4100 && !fight.immune()) motion.die();
                seen.add(fight.act());
                Rig.Placed[] placed = rig.solve(motion.tick());
                boolean cut = motion.jumped();
                Vector3f[] now = new Vector3f[placed.length];
                for (int i = 0; i < placed.length; i++) {
                    assertTrue(
                            placed[i].at().isFinite() && placed[i].turn().isFinite(),
                            fight.act() + " at " + fight.at());
                    now[i] = point(motion, placed, rig.bones().get(i).name(), 0, 0);
                    assertTrue(now[i].length() < 120, fight.act() + " at " + fight.at() + ": " + now[i]);
                    // The tips of his wings beat as fast as they like.
                    if (last != null && !cut && !rig.bones().get(i).name().startsWith("wing"))
                        assertTrue(
                                now[i].distance(last[i]) < (strikes(fight) ? 11 : 7),
                                fight.act() + " at " + fight.at() + ": "
                                        + rig.bones().get(i).name() + " jumps " + now[i].distance(last[i]));
                }
                last = now;
            }
            assertTrue(motion.gone());
        }
        assertEquals(EnumSet.allOf(Act.class), seen);
    }

    @Test
    void whatStrikesIsWhereItHurtsWhenItHurts() {
        for (int seed = 0; seed < 60; seed++) {
            Random random = new Random(seed);
            Prey prey = new Prey(random.nextDouble() * 30 - 15, random.nextDouble() * 18 - 7, true);
            for (Act act : new Act[] {Act.SLAM, Act.BITE}) {
                WyrmFight fight = new WyrmFight(random, .5, seed % 2 == 0);
                WyrmMotion motion = new WyrmMotion(rig, fight);
                // He has to be on the edge before he can strike.
                for (int t = 0; t < WyrmFight.ENTRANCE; t++) {
                    fight.tick(List.of(prey), 1);
                    motion.tick();
                }
                fight.begin(act);
                Stance s = null;
                while (fight.at() < fight.impact()) {
                    fight.tick(List.of(prey), 1);
                    s = motion.tick();
                }
                Rig.Placed[] placed = rig.solve(s);
                String name = act + " " + seed;
                if (act == Act.SLAM) {
                    Vector3f paw = point(motion, placed, fight.side() > 0 ? "paw_r" : "paw_l", -4, 4);
                    assertEquals(fight.goalX(), paw.x, 1.6, name);
                    assertEquals(fight.goalZ(), paw.z, 1.6, name);
                    assertTrue(paw.y < 1.4, name + " hangs in the air at " + paw.y);
                } else {
                    Vector3f nose = point(motion, placed, "head", -4, 21);
                    double far = Math.hypot(nose.x - fight.goalX(), nose.z - fight.goalZ());
                    assertTrue(far < 3.2, name + " bites " + far + " blocks beside it");
                    assertTrue(nose.y < 2.2, name + " hangs in the air at " + nose.y);
                }
            }
        }
    }
}
