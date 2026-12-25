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
import pl.mchosting.server.legendy.WarlordFight.Act;
import pl.mchosting.server.legendy.WarlordFight.Drum;
import pl.mchosting.server.legendy.WarlordFight.Rush;
import pl.mchosting.server.legendy.WarlordFight.Trunk;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/** His axe and his horns have to be where the damage is, in the very tick it is dealt, and his feet on the ground. */
class WarlordMotionTest {
    private final Rig rig = RigBoss.load(WarlordStage.KEY);

    /** A point of a bone in blocks from the middle of the yard. */
    private Vector3f point(WarlordMotion motion, Rig.Placed[] placed, String bone, float x, float y, float z) {
        Rig.Placed p = placed[rig.index(bone)];
        Vector3f at = p.turn().transform(new Vector3f(x, y, z)).add(p.at());
        return new Quaternionf()
                .rotateY((float) motion.yaw)
                .rotateX((float) motion.pitch)
                .rotateZ((float) motion.roll)
                .transform(at)
                .mul((float) motion.size * rig.scale() / 16)
                .add((float) motion.x, (float) motion.y, (float) motion.z);
    }

    /** He has come down from his throne and roared, and somebody stands at a spot. */
    private WarlordMotion landed(WarlordFight fight, Prey prey) {
        WarlordMotion motion = new WarlordMotion(rig, fight);
        for (int t = 0; t < WarlordFight.ENTRANCE; t++) {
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
            WarlordFight fight = new WarlordFight(random, .5, false, false);
            WarlordMotion motion = new WarlordMotion(rig, fight);
            double health = 1, x = 0, z = 6;
            Vector3f[] last = null;
            for (int t = 0; t < 9000 && !motion.gone(); t++) {
                x = Math.clamp(x + random.nextGaussian() * .4, -13, 13);
                z = Math.clamp(z + random.nextGaussian() * .4, -13, 13);
                if (!motion.dying()) fight.tick(List.of(new Prey(x, z, true)), health);
                if (!fight.immune()) health = Math.max(Math.max(.02, fight.hold()), health - .0008);
                // Every second time somebody breaks his drums.
                if (seed % 2 == 0 && t % 30 == 0) for (Drum drum : List.copyOf(fight.drums)) fight.cracks(drum, .2);
                if (t % 11 == 0) motion.hurt();
                if (t >= 8000 && !fight.immune() && !fight.enthroned()) motion.die();
                seen.add(fight.act());
                Rig.Placed[] placed = rig.solve(motion.tick());
                String when = seed + ", " + fight.act() + " at " + fight.at() + ": ";
                Vector3f[] now = new Vector3f[placed.length];
                for (int i = 0; i < placed.length; i++) {
                    String name = rig.bones().get(i).name();
                    assertTrue(placed[i].at().isFinite() && placed[i].turn().isFinite(), when + name);
                    now[i] = point(motion, placed, name, 0, 0, 0);
                    assertTrue(now[i].length() < 45, when + name + " " + now[i]);
                    // An arm that throws or strikes is meant to be fast, and his cape flies about.
                    double fast = name.matches("(lower|paw|axe|cape).*") ? 6 : 4.4;
                    if (last != null)
                        assertTrue(now[i].distance(last[i]) < fast, when + name + " jumps " + now[i].distance(last[i]));
                }
                last = now;
                if (motion.dying()) continue;
                for (String foot : List.of("foot_r", "foot_l")) {
                    Vector3f sole = point(motion, placed, foot, 0, -1.4f, 0);
                    assertTrue(sole.y > -.4, when + foot + " is at " + sole);
                }
            }
            assertTrue(motion.gone());
        }
        assertEquals(EnumSet.allOf(Act.class), seen);
    }

    @Test
    void hisAxeComesDownWhereTheGroundIsRed() {
        for (int seed = 0; seed < 60; seed++) {
            Random random = new Random(seed);
            Prey prey = new Prey(-8 + 16 * random.nextDouble(), -4 + 14 * random.nextDouble(), true);
            if (!Lair.CAMP.inside(prey.x(), prey.z())) continue;
            WarlordFight fight = new WarlordFight(random, .5, seed % 2 == 0, false);
            WarlordMotion motion = landed(fight, prey);
            fight.begin(Act.CHOP);
            for (int blow = 0; blow < fight.chops; blow++) {
                Rig.Placed[] placed = null;
                for (int impact = fight.impact(); fight.at() < impact; placed = rig.solve(motion.tick()))
                    fight.tick(List.of(prey), 1);
                Vector3f blade = point(motion, placed, "axe", 0, -17, 16);
                double dx = blade.x - fight.x,
                        dz = blade.z - fight.z,
                        sin = Math.sin(fight.faces),
                        cos = Math.cos(fight.faces);
                assertEquals(5, dx * sin + dz * cos, 1, "how far ahead, " + seed);
                assertEquals(0, dx * cos - dz * sin, .8, "how far aside, " + seed);
                assertTrue(blade.y < 1, seed + ": the blade hangs in the air at " + blade.y);
            }
        }
    }

    @Test
    void hisHornsReachTheTrunkThatStopsHim() {
        int stopped = 0;
        for (int seed = 0; seed < 40; seed++) {
            WarlordFight fight = new WarlordFight(new Random(seed), .5, seed % 2 == 0, false);
            Trunk trunk = fight.trunks.get(seed % 4);
            // Before the trunk, on the side of the middle.
            Prey prey = new Prey(trunk.x * .72, trunk.z * .72, true);
            WarlordMotion motion = landed(fight, prey);
            fight.begin(Act.RUSH);
            Rush rush = null;
            Stance stance = null;
            for (int t = 0; t < 120 && (rush == null || fight.now() < rush.ends()); t++) {
                fight.tick(List.of(prey), 1);
                stance = motion.tick();
                rush = fight.rush;
            }
            if (rush == null || rush.into() == null) continue;
            stopped++;
            // The client needs another two ticks to bring him there; then they sit in the wood.
            for (int t = 0; t < 2; t++) {
                fight.tick(List.of(prey), 1);
                stance = motion.tick();
            }
            Rig.Placed[] placed = rig.solve(stance);
            double nearest = 99;
            for (int side = -1; side <= 1; side += 2) {
                Vector3f horn = point(motion, placed, "head", side * 16, 23, 4.4f);
                nearest = Math.min(nearest, Math.hypot(horn.x - rush.into().x, horn.z - rush.into().z));
                assertTrue(horn.y > 1 && horn.y < CampLair.TALL[0], seed + ": a horn is at " + horn.y);
            }
            assertTrue(
                    nearest < Lair.TRUNK + .4, seed + ": his horns end " + nearest + " blocks from the trunk's middle");
        }
        assertTrue(stopped > 25, "stopped " + stopped + " times");
    }

    @Test
    void heSitsOnHisThroneAndFallsOffIt() {
        WarlordFight fight = new WarlordFight(new Random(5), .5, false, false);
        Prey prey = new Prey(3, 9, true);
        WarlordMotion motion = landed(fight, prey);
        fight.begin(Act.DRUMS);
        for (int t = 0; t < WarlordFight.BEGINS + 20; t++) {
            fight.tick(List.of(prey), 1);
            motion.tick();
        }
        assertEquals(WarlordFight.THRONE, motion.z, .1);
        assertEquals(CampLair.MOUND, motion.y, .1);
        for (Drum drum : List.copyOf(fight.drums)) for (int i = 0; i < 6; i++) fight.cracks(drum, 1);
        for (int t = 0; t < WarlordMotion.TUMBLES + 6; t++) {
            fight.tick(List.of(prey), 1);
            motion.tick();
        }
        assertEquals(Act.STUN, fight.act());
        assertEquals(WarlordFight.FOOT, motion.z, .1);
        assertEquals(0, motion.y, .1);
        assertEquals(0, motion.pitch, 1e-3);
    }

    @Test
    void whenHeIsBeatenHeIsSmallAgain() {
        WarlordFight fight = new WarlordFight(new Random(7), .5, true, false);
        Prey prey = new Prey(3, 9, true);
        WarlordMotion motion = landed(fight, prey);
        assertEquals(1, motion.size);
        motion.die();
        for (int t = 0; t < WarlordMotion.SMALL + 1; t++) motion.tick();
        assertTrue(motion.size < .4, "his size is " + motion.size);
    }
}
