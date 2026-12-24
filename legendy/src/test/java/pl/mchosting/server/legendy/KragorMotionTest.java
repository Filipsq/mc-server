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
import pl.mchosting.server.legendy.KragorFight.Act;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/** His fists have to be where the damage is, in the very tick it is dealt. */
class KragorMotionTest {
    private final Rig rig = RigBoss.load(KragorStage.KEY);

    /** A point of a bone in blocks from the middle of the arena. */
    private Vector3f point(KragorMotion motion, Rig.Placed[] placed, String bone, float y, float z) {
        Rig.Placed p = placed[rig.index(bone)];
        return p.turn()
                .transform(new Vector3f(0, y, z))
                .add(p.at())
                .mul(rig.scale() / 16)
                .rotateY((float) motion.yaw)
                .add((float) motion.x, (float) motion.y, (float) (motion.z + KragorFight.HOME));
    }

    /** The middle of the underside of a fist. */
    private Vector3f fist(KragorMotion motion, Rig.Placed[] placed, int side) {
        return point(motion, placed, side > 0 ? "paw_r" : "paw_l", -12.4f, 0);
    }

    @Test
    void everyBoneStaysFiniteAndNothingJumpsThroughAWholeFight() {
        Set<Act> seen = EnumSet.noneOf(Act.class);
        for (long seed = 0; seed < 6; seed++) {
            Random random = new Random(seed);
            KragorFight fight = new KragorFight(random, .5, false);
            KragorMotion motion = new KragorMotion(rig, fight);
            double health = 1;
            Vector3f[] last = null;
            double x = 0, z = 6;
            for (int t = 0; t < 7000 && !motion.gone(); t++) {
                x = Math.clamp(x + random.nextGaussian() * .4, -19, 19);
                z = Math.clamp(z + random.nextGaussian() * .4, -9, 17);
                fight.tick(List.of(new Prey(x, z, true)), health);
                if (!fight.immune()) health = Math.max(Math.max(.02, fight.hold()), health - .0008);
                if (t % 11 == 0) motion.hurt();
                if (t >= 6000 && !fight.immune()) motion.die();
                seen.add(fight.act());
                Rig.Placed[] placed = rig.solve(motion.tick());
                Vector3f[] now = new Vector3f[placed.length];
                for (int i = 0; i < placed.length; i++) {
                    String name = rig.bones().get(i).name(), when = fight.act() + " at " + fight.at() + ": " + name;
                    assertTrue(placed[i].at().isFinite() && placed[i].turn().isFinite(), when);
                    now[i] = point(motion, placed, name, 0, 0);
                    assertTrue(now[i].length() < 90, when + " " + now[i]);
                    // A fist that comes down is meant to be fast.
                    boolean arm = name.startsWith("paw") || name.startsWith("lower");
                    if (last != null)
                        assertTrue(
                                now[i].distance(last[i]) < (arm ? 13 : 5), when + " jumps " + now[i].distance(last[i]));
                }
                last = now;
                // The rock holds: over the arena no fist sinks into it by more than half a block or so.
                for (int side = -1; side <= 1; side += 2) {
                    Vector3f fist = fist(motion, placed, side);
                    boolean rock = Math.hypot(fist.x, fist.z - KragorFight.HOME) > Lair.BAY + .5
                            && Lair.CRATER.inside(fist.x, fist.z);
                    if (rock && !motion.dying() && fight.act() != Act.ENTER)
                        assertTrue(fist.y > -1.1, fight.act() + " at " + fight.at() + ": a fist is at " + fist);
                }
            }
            assertTrue(motion.gone());
        }
        assertEquals(EnumSet.allOf(Act.class), seen);
    }

    @Test
    void whatStrikesIsWhereItHurtsWhenItHurts() {
        for (int seed = 0; seed < 80; seed++) {
            Random random = new Random(seed);
            // As far as his fists reach, all over the arena.
            double way = (random.nextDouble() - .5) * 2.2, far = 8 + 12 * random.nextDouble();
            Prey prey = new Prey(far * Math.sin(way), KragorFight.HOME + far * Math.cos(way), true);
            if (!Lair.CRATER.inside(prey.x(), prey.z())) continue;
            for (Act act : new Act[] {Act.PUNCH, Act.POUND, Act.CLAP}) {
                KragorFight fight = new KragorFight(random, .5, seed % 2 == 0);
                KragorMotion motion = new KragorMotion(rig, fight);
                for (int t = 0; t < KragorFight.ENTRANCE; t++) {
                    fight.tick(List.of(prey), 1);
                    motion.tick();
                }
                fight.begin(act);
                Stance s = null;
                while (fight.at() < fight.impact()) {
                    fight.tick(List.of(prey), 1);
                    s = motion.tick();
                }
                String name = act + " " + seed;
                if (act == Act.CLAP) {
                    for (int k = 1; k <= KragorFight.ACROSS; k++) {
                        fight.tick(List.of(prey), 1);
                        Rig.Placed[] placed = rig.solve(motion.tick());
                        for (int side = -1; side <= 1; side += 2) {
                            Vector3f fist = fist(motion, placed, side);
                            double a = fight.sweeping(k), r = fight.goalX();
                            assertEquals(side * r * Math.sin(a), fist.x, 2, name + " after " + k);
                            assertEquals(KragorFight.HOME + r * Math.cos(a), fist.z, 2, name + " after " + k);
                            assertTrue(fist.y < 1.4, name + " after " + k + " hangs in the air at " + fist.y);
                        }
                    }
                    continue;
                }
                Rig.Placed[] placed = rig.solve(s);
                for (int side = -1; side <= 1; side += 2) {
                    if (act == Act.PUNCH && side != fight.side()) continue;
                    Vector3f fist = fist(motion, placed, side);
                    double x = act == Act.PUNCH ? fight.goalX() : side * KragorFight.POUND_X;
                    double z = act == Act.PUNCH ? fight.goalZ() : KragorFight.POUND_Z;
                    assertEquals(x, fist.x, 1.5, name);
                    assertEquals(z, fist.z, 1.5, name);
                    assertTrue(fist.y < 1.2, name + " hangs in the air at " + fist.y);
                }
            }
        }
    }

    @Test
    void aStunnedHeadLiesOnTheRockWhereItCanBeHit() {
        for (int seed = 0; seed < 10; seed++) {
            KragorFight fight = new KragorFight(new Random(seed), .5, seed % 2 == 0);
            KragorMotion motion = new KragorMotion(rig, fight);
            Prey prey = new Prey(seed - 5, 5, true);
            for (int t = 0; t < KragorFight.ENTRANCE; t++) {
                fight.tick(List.of(prey), 1);
                motion.tick();
            }
            fight.stun(120, 2);
            Rig.Placed[] placed = null;
            for (int t = 0; t < 40; t++) {
                fight.tick(List.of(prey), 1);
                placed = rig.solve(motion.tick());
            }
            Vector3f middle = point(motion, placed, "head", 4, 2), chin = point(motion, placed, "jaw", -5, 4);
            assertEquals(KragorMotion.LIES_X, middle.x, 1.6);
            assertEquals(KragorMotion.LIES_Z, middle.z, 2.4);
            assertTrue(chin.y > -.6 && chin.y < 1.6, "his chin is at " + chin.y);
        }
    }
}
