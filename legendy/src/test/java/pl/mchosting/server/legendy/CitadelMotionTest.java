package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.CitadelFight.Act;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.rig.Rig;

/** Nothing holds the guardian of the geode together, so his parts have to be where the damage is all by themselves. */
class CitadelMotionTest {
    private final Rig rig = RigBoss.load("citadel");

    private Vector3f point(CitadelMotion motion, Rig.Placed[] placed, String bone, double y) {
        return RigPoints.point(rig, motion, placed, bone, 0, y, 0);
    }

    /** His entrance is over, and somebody stands there. */
    private CitadelMotion arrived(CitadelFight fight, Prey prey) {
        CitadelMotion motion = new CitadelMotion(rig, fight);
        for (int t = 0; t < CitadelFight.ENTRANCE; t++) {
            fight.tick(List.of(prey), 1);
            motion.tick();
        }
        return motion;
    }

    private static Prey somebody(Random random) {
        double angle = 2 * Math.PI * random.nextDouble(), far = 6 + 9 * random.nextDouble();
        return new Prey(far * Math.sin(angle), far * Math.cos(angle), true);
    }

    @Test
    void everythingStaysFiniteAndNothingJumpsThroughAWholeFight() {
        Set<Act> seen = EnumSet.noneOf(Act.class);
        for (long seed = 0; seed < 8; seed++) {
            Random random = new Random(seed);
            CitadelFight fight = new CitadelFight(random, .5, false);
            CitadelMotion motion = new CitadelMotion(rig, fight);
            // Every second one listens to the song of the crystals.
            boolean knows = seed % 2 == 0;
            double health = 1, x = 0, z = 12;
            Vector3f[] last = null;
            for (int t = 0; t < 9000 && !motion.gone(); t++) {
                double toX = x + random.nextGaussian() * .3, toZ = z + random.nextGaussian() * .3;
                if (Lair.CAVERN.edge(toX, toZ) < -.9) {
                    x = toX;
                    z = toZ;
                }
                if (!motion.dying()) fight.tick(List.of(new Prey(x, z, true)), health);
                if (knows && fight.due() != null && t % 30 == 0) fight.smashes(fight.due(), .5);
                if (!fight.immune()) health = Math.max(Math.max(.02, fight.hold()), health - .0008);
                if (t % 11 == 0) motion.hurt();
                if (t >= 6500 && !fight.immune()) motion.die();
                seen.add(fight.act());
                Rig.Placed[] placed = rig.solve(motion.tick());
                String when = seed + ", " + fight.act() + " at " + fight.at() + ": ";
                Vector3f[] now = new Vector3f[placed.length];
                for (int i = 0; i < placed.length; i++) {
                    String name = rig.bones().get(i).name();
                    assertTrue(placed[i].at().isFinite() && placed[i].turn().isFinite(), when + name);
                    now[i] = point(motion, placed, name, 0);
                    // When he bursts open his parts are faster than anything else.
                    if (last != null)
                        assertTrue(now[i].distance(last[i]) < 4.5, when + name + " jumps " + now[i].distance(last[i]));
                    // Only his point is meant to go into the floor.
                    if (!name.equals("point")) assertTrue(now[i].y > .3, when + name + " is " + now[i].y + " high");
                }
                last = now;
            }
            assertTrue(motion.gone());
        }
        assertEquals(EnumSet.allOf(Act.class), seen);
    }

    @Test
    void whileHeIsShutAllOfHimIsInTheBoulder() {
        for (int seed = 0; seed < 12; seed++) {
            Random random = new Random(seed);
            CitadelFight fight = new CitadelFight(random, .5, seed % 2 == 0);
            Prey prey = somebody(random);
            CitadelMotion motion = arrived(fight, prey);
            fight.begin(Act.ROLL);
            int rolled = 0;
            while (fight.act() == Act.ROLL) {
                fight.tick(List.of(prey), 1);
                Rig.Placed[] placed = rig.solve(motion.tick());
                if (!fight.shut()) continue;
                rolled++;
                double low = motion.y - CitadelFight.BALL;
                assertTrue(low > -.1 && low < .9, seed + ": the boulder is " + low + " over the floor");
                assertTrue(Math.hypot(motion.x - fight.x, motion.z - fight.z) < 1, seed + ": he rolls beside his lane");
                for (Rig.Bone bone : rig.bones()) {
                    double out = point(motion, placed, bone.name(), 0)
                            .distance((float) motion.x, (float) motion.y, (float) motion.z);
                    assertTrue(
                            out < 2, seed + ", " + fight.at() + ": " + bone.name() + " is " + out + " off the middle");
                }
            }
            assertTrue(rolled > 40);
        }
    }

    @Test
    void hisFistsLieWhereItIsRedInTheVeryTickItHurts() {
        for (int seed = 0; seed < 24; seed++) {
            Random random = new Random(seed);
            CitadelFight fight = new CitadelFight(random, .5, seed % 2 == 0);
            Prey prey = somebody(random);
            CitadelMotion motion = arrived(fight, prey);
            fight.begin(Act.STARS);
            int stuck = 0;
            while (fight.act() == Act.STARS) {
                fight.tick(List.of(prey), 1);
                Rig.Placed[] placed = rig.solve(motion.tick());
                if (fight.at() != fight.impact() && !fight.sticks()) continue;
                stuck++;
                for (int side = -1; side < 2; side += 2) {
                    Vector3f fist = point(motion, placed, side > 0 ? "fist_r" : "fist_l", 0);
                    double off = Math.hypot(fist.x - fight.fistX(side), fist.z - fight.fistZ(side));
                    assertTrue(off < .1, seed + ", " + fight.at() + ": a fist is " + off + " beside the red");
                    assertTrue(fist.y > .5 && fist.y < 1.1, seed + ": a fist is " + fist.y + " high");
                }
            }
            assertTrue(stuck > 30);
        }
    }

    @Test
    void everyCannonShootsAlongItsLane() {
        for (int seed = 0; seed < 24; seed++) {
            Random random = new Random(seed);
            boolean furious = seed % 2 == 0;
            CitadelFight fight = new CitadelFight(random, .5, furious);
            Prey prey = somebody(random);
            CitadelMotion motion = arrived(fight, prey);
            fight.begin(Act.VOLLEY);
            int salvos = 0;
            while (fight.act() == Act.VOLLEY) {
                boolean shoots = fight.at() + 1 == fight.impact();
                fight.tick(List.of(prey), 1);
                Rig.Placed[] placed = rig.solve(motion.tick());
                if (!shoots) continue;
                salvos++;
                double sin = Math.sin(fight.rowWay), cos = Math.cos(fight.rowWay);
                for (int i = 0; i < CitadelMotion.CANNONS; i++) {
                    Vector3f at = point(motion, placed, "cannon" + (i + 1), 0);
                    Vector3f mouth = point(motion, placed, "cannon" + (i + 1), 10);
                    double aside = (at.x - fight.rowX) * cos - (at.z - fight.rowZ) * sin;
                    assertEquals(fight.lane(i), aside, .1, seed + ": cannon " + i);
                    mouth.sub(at).normalize();
                    double off = Math.acos(Math.min(1, mouth.x * sin + mouth.z * cos));
                    assertTrue(off < .05, seed + ": cannon " + i + " points " + off + " away");
                }
            }
            assertEquals(furious ? 5 : 3, salvos);
        }
    }

    @Test
    void hisEyeIsWhereItsBeamBegins() {
        for (int seed = 0; seed < 12; seed++) {
            Random random = new Random(seed);
            CitadelFight fight = new CitadelFight(random, .5, seed % 2 == 0);
            Prey prey = somebody(random);
            CitadelMotion motion = arrived(fight, prey);
            fight.begin(Act.EYE);
            int swept = 0;
            while (fight.act() == Act.EYE) {
                fight.tick(List.of(prey), 1);
                Rig.Placed[] placed = rig.solve(motion.tick());
                if (fight.beams() == 0 || fight.at() < fight.sets()) continue;
                swept++;
                double way = fight.points(fight.at() + CitadelMotion.AHEAD);
                Vector3f eye = point(motion, placed, "eye", 0);
                double off = Math.hypot(
                        eye.x - fight.x - CitadelMotion.EYE * Math.sin(way),
                        eye.z - fight.z - CitadelMotion.EYE * Math.cos(way));
                assertTrue(
                        off < .1 && eye.y < 1, seed + ": his eye is " + off + " beside its beam, " + eye.y + " high");
            }
            assertTrue(swept > 50);
        }
    }

    @Test
    void heHangsUnderTheCeilingUntilHeComesDownInTheVeryTickTheFloorBreaks() {
        for (int seed = 0; seed < 6; seed++) {
            CitadelFight fight = new CitadelFight(new Random(seed), .5, seed % 2 == 0);
            Prey prey = new Prey(3, 14, true);
            CitadelMotion motion = arrived(fight, prey);
            fight.begin(Act.MAZE);
            int burnt = 0;
            while (fight.act() == Act.MAZE) {
                fight.tick(List.of(prey), 1);
                Rig.Placed[] placed = rig.solve(motion.tick());
                if (fight.act() != Act.MAZE || fight.at() >= fight.blazes) continue;
                burnt++;
                for (Rig.Bone bone : rig.bones()) {
                    double high = point(motion, placed, bone.name(), 0).y;
                    assertTrue(high > 9, seed + ": his " + bone.name() + " is only " + high + " high");
                }
            }
            assertTrue(burnt > 50);
            // The very point of him is five blocks under his middle, and it goes deep into the floor.
            assertTrue(motion.y < 3.6, seed + ": he is still " + motion.y + " high");
        }
    }
}
