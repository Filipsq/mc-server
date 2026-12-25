package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.VeyraFight.Act;
import pl.mchosting.server.legendy.VeyraFight.Lane;
import pl.mchosting.server.legendy.rig.Rig;

/** Her beak, her wings and her claws have to be where the damage is, in the very tick it is dealt. */
class VeyraMotionTest {
    private final Rig rig = RigBoss.load(VeyraStage.KEY);

    /** A point of a bone in blocks from the middle of the summit. */
    private Vector3f point(VeyraMotion motion, Rig.Placed[] placed, String bone, float x, float y, float z) {
        Rig.Placed p = placed[rig.index(bone)];
        Vector3f at = p.turn().transform(new Vector3f(x, y, z)).add(p.at());
        return new Quaternionf()
                .rotateY((float) motion.yaw)
                .rotateX((float) motion.pitch)
                .rotateZ((float) motion.roll)
                .transform(at)
                .mul(rig.scale() / 16)
                .add((float) motion.x, (float) motion.y, (float) motion.z);
    }

    private Vector3f beak(VeyraMotion motion, Rig.Placed[] placed) {
        return point(motion, placed, "head", 0, -3, 22);
    }

    /** The palm at the bend of a wing. */
    private Vector3f palm(VeyraMotion motion, Rig.Placed[] placed, int side) {
        return point(motion, placed, side > 0 ? "paw_r" : "paw_l", 0, -5, 2);
    }

    /** She has come down and roared, and somebody stands at a spot. */
    private VeyraMotion landed(VeyraFight fight, Prey prey) {
        VeyraMotion motion = new VeyraMotion(rig, fight);
        for (int t = 0; t < VeyraFight.ENTRANCE; t++) {
            fight.tick(List.of(prey), 1);
            motion.tick();
        }
        return motion;
    }

    @Test
    void everyBoneStaysFiniteAndNothingJumpsThroughAWholeFight() {
        Set<Act> seen = EnumSet.noneOf(Act.class);
        for (long seed = 0; seed < 5; seed++) {
            Random random = new Random(seed);
            VeyraFight fight = new VeyraFight(random, .5, false);
            VeyraMotion motion = new VeyraMotion(rig, fight);
            double health = 1;
            Vector3f[] last = null;
            double x = 0, z = 6;
            for (int t = 0; t < 9000 && !motion.gone(); t++) {
                x = Math.clamp(x + random.nextGaussian() * .4, -13, 13);
                z = Math.clamp(z + random.nextGaussian() * .4, -13, 13);
                fight.tick(List.of(new Prey(x, z, true)), health);
                if (!fight.immune()) health = Math.max(Math.max(.02, fight.hold()), health - .0008);
                if (t % 11 == 0) motion.hurt();
                if (t >= 8000 && !fight.immune()) motion.die();
                seen.add(fight.act());
                double high = motion.y;
                Rig.Placed[] placed = rig.solve(motion.tick());
                String when = fight.act() + " at " + fight.at() + ": ";
                if (motion.jumped()) {
                    // Only where nobody sees her.
                    assertTrue(t < 3 || high < -25 || motion.y < -25, when + "she jumps");
                    last = null;
                }
                Vector3f[] now = new Vector3f[placed.length];
                for (int i = 0; i < placed.length; i++) {
                    String name = rig.bones().get(i).name();
                    assertTrue(placed[i].at().isFinite() && placed[i].turn().isFinite(), when + name);
                    now[i] = point(motion, placed, name, 0, 0, 0);
                    assertTrue(now[i].length() < (motion.dying() ? 140 : 95), when + name + " " + now[i]);
                    // A wing that beats or comes down is meant to be fast, and she herself flies fast.
                    if (last != null)
                        assertTrue(now[i].distance(last[i]) < 13, when + name + " jumps " + now[i].distance(last[i]));
                }
                last = now;
                // The rock holds: over the summit neither her palms nor her beak sink into it.
                if (motion.dying() || fight.act() == Act.PASSES) continue;
                for (int side = -1; side <= 1; side++) {
                    Vector3f limb = side == 0 ? beak(motion, placed) : palm(motion, placed, side);
                    if (Lair.SUMMIT.inside(limb.x, limb.z))
                        assertTrue(limb.y > -1.3, when + (side == 0 ? "the beak" : "a palm") + " is at " + limb);
                }
            }
            assertTrue(motion.gone());
        }
        assertEquals(EnumSet.allOf(Act.class), seen);
    }

    @Test
    void whatStrikesIsWhereItHurtsWhenItHurts() {
        for (int seed = 0; seed < 60; seed++) {
            Random random = new Random(seed);
            // Before her, as far as her beak and her wings reach.
            Prey prey = new Prey(-9 + 18 * random.nextDouble(), -14 + 12 * random.nextDouble(), true);
            if (!Lair.SUMMIT.inside(prey.x(), prey.z())) continue;
            for (Act act : new Act[] {Act.PECK, Act.WING}) {
                VeyraFight fight = new VeyraFight(random, .5, seed % 2 == 0);
                VeyraMotion motion = landed(fight, prey);
                fight.begin(act);
                String name = act + " " + seed;
                for (int blow = 0; blow < (act == Act.PECK ? fight.pecks : 1); blow++) {
                    double x = 0, z = 0;
                    Rig.Placed[] placed = null;
                    for (int impact = fight.impact(); fight.at() < impact; placed = rig.solve(motion.tick())) {
                        x = fight.goalX();
                        z = fight.goalZ();
                        fight.tick(List.of(prey), 1);
                    }
                    Vector3f limb = act == Act.PECK ? beak(motion, placed) : palm(motion, placed, fight.side());
                    assertEquals(x, limb.x, 1.3, name);
                    assertEquals(z, limb.z, 1.3, name);
                    assertTrue(limb.y < 1.2, name + " hangs in the air at " + limb.y);
                }
            }
        }
    }

    @Test
    void afterADiveSheSitsWhereItWasMarked() {
        for (int seed = 0; seed < 40; seed++) {
            Random random = new Random(seed);
            Prey prey = new Prey(-13 + 26 * random.nextDouble(), -13 + 26 * random.nextDouble(), true);
            VeyraFight fight = new VeyraFight(random, .5, seed % 2 == 0);
            VeyraMotion motion = landed(fight, prey);
            fight.begin(Act.DIVE);
            Rig.Placed[] placed = null;
            while (fight.at() < fight.impact()) {
                fight.tick(List.of(prey), 1);
                placed = rig.solve(motion.tick());
            }
            for (int side = -1; side <= 1; side += 2) {
                Vector3f palm = palm(motion, placed, side);
                double ahead = VeyraFight.ahead(fight.perch, palm.x, palm.z);
                double aside = VeyraFight.aside(fight.perch, palm.x, palm.z);
                assertTrue(Math.hypot(aside, ahead - VeyraFight.CRASH_Z) < VeyraFight.CRASH + 1.5, seed + ": " + palm);
                assertTrue(palm.y < 1.6, seed + " hangs in the air at " + palm.y);
            }
        }
    }

    @Test
    void herClawsFlyAlongTheLaneWhenItHurts() {
        for (int seed = 0; seed < 12; seed++) {
            Random random = new Random(seed);
            VeyraFight fight = new VeyraFight(random, .5, seed % 2 == 0);
            Prey prey = new Prey(-10 + 20 * random.nextDouble(), -10 + 20 * random.nextDouble(), true);
            VeyraMotion motion = landed(fight, prey);
            fight.begin(Act.PASSES);
            int over = 0;
            while (fight.lands < 0) {
                fight.tick(List.of(prey), 1);
                Rig.Placed[] placed = rig.solve(motion.tick());
                Lane lane = fight.pass();
                double flown = lane == null ? 99 : lane.flown(fight.now());
                if (Math.abs(flown) > 12) continue;
                over++;
                for (String foot : new String[] {"foot_r", "foot_l"}) {
                    Vector3f at = point(motion, placed, foot, 0, 0, 0);
                    assertTrue(lane.across(at.x, at.z) < Lane.HALF, seed + ": " + at);
                    assertTrue(at.y > -.2 && at.y < 3, seed + " flies at " + at);
                }
                Vector3f chest = point(motion, placed, "chest", 0, 0, 0);
                assertEquals(flown, lane.along(chest.x, chest.z), 8, seed + ": " + chest);
            }
            assertTrue(over >= 8 * VeyraFight.TIMES, "seen over the summit in " + over + " ticks");
        }
    }

    @Test
    void aStunnedHeadLiesOnTheRockWhereItCanBeHit() {
        for (int seed = 0; seed < 10; seed++) {
            VeyraFight fight = new VeyraFight(new Random(seed), .5, seed % 2 == 0);
            Prey prey = new Prey(seed - 5, -4, true);
            VeyraMotion motion = landed(fight, prey);
            fight.stun(120, 2);
            Rig.Placed[] placed = null;
            for (int t = 0; t < 40; t++) {
                fight.tick(List.of(prey), 1);
                placed = rig.solve(motion.tick());
            }
            Vector3f head = point(motion, placed, "head", 0, 0, 0), chin = point(motion, placed, "jaw", 0, -5, 6);
            assertEquals(VeyraMotion.LIES_X, VeyraFight.aside(fight.perch, head.x, head.z), 1);
            assertEquals(VeyraMotion.LIES_Z, VeyraFight.ahead(fight.perch, head.x, head.z), 1);
            assertTrue(chin.y > -1 && chin.y < 1.4, "her chin is at " + chin.y);
        }
    }
}
