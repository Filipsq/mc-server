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
import pl.mchosting.server.legendy.VixenFight.Act;
import pl.mchosting.server.legendy.VixenFight.Flame;
import pl.mchosting.server.legendy.VixenFight.Lantern;
import pl.mchosting.server.legendy.rig.Rig;

/** Her tails have to be where the damage is, and nothing of her may tell more than the feat lets anybody know. */
class VixenMotionTest {
    /** The end of a tail, seen from its last joint. */
    private static final double END = -15;

    private final Rig rig = RigBoss.load("vixen");

    private Vector3f point(VixenMotion motion, Rig.Placed[] placed, String bone, double y) {
        return RigPoints.point(rig, motion, placed, bone, 0, y, 0);
    }

    /** She has come down from her gate, and somebody stands there. */
    private VixenMotion arrived(VixenFight fight, Prey prey) {
        VixenMotion motion = new VixenMotion(rig, fight);
        for (int t = 0; t < VixenFight.ENTRANCE; t++) {
            fight.tick(List.of(prey), 1);
            motion.tick();
        }
        return motion;
    }

    private static Prey somebody(Random random) {
        double angle = 2 * Math.PI * random.nextDouble(), far = 5 + 9 * random.nextDouble();
        return new Prey(far * Math.sin(angle), far * Math.cos(angle), true);
    }

    /** Where somebody has to be who knows the answer to every riddle, or null when there is none now. */
    private static double[] answer(VixenFight fight) {
        if (fight.act() == Act.FLAMES)
            for (Flame flame : fight.flames)
                if (flame.burns()) return new double[] {flame.x(fight.now() + 1), flame.z(fight.now() + 1)};
        if (!fight.asks() || fight.at() < fight.hop + VixenFight.HOPS) return null;
        Lantern next = fight.lanterns.get(fight.dance[fight.danced]);
        return new double[] {next.x, next.z};
    }

    @Test
    void everythingStaysFiniteAndNothingJumpsThroughAWholeFight() {
        Set<Act> seen = EnumSet.noneOf(Act.class);
        for (long seed = 0; seed < 8; seed++) {
            Random random = new Random(seed);
            VixenFight fight = new VixenFight(random, .5, false);
            VixenMotion motion = new VixenMotion(rig, fight);
            // Every second one solves her riddles.
            boolean knows = seed % 2 == 0;
            double health = 1, x = 0, z = 12;
            Vector3f[] last = null;
            for (int t = 0; t < 8000 && !motion.gone(); t++) {
                double[] to = {x + random.nextGaussian() * .3, z + random.nextGaussian() * .3};
                double[] answer = knows ? answer(fight) : null;
                if (answer != null) to = answer;
                if (Lair.SHRINE.edge(to[0], to[1]) < -.9) {
                    x = to[0];
                    z = to[1];
                }
                if (!motion.dying()) fight.tick(List.of(new Prey(x, z, true)), health);
                if (knows && fight.searching() && random.nextInt(40) == 0) fight.strikes(fight.real);
                if (!fight.immune()) health = Math.max(Math.max(.02, fight.hold()), health - .0008);
                if (t % 11 == 0) motion.hurt();
                if (t >= 6000 && !fight.immune()) motion.die();
                seen.add(fight.act());
                Rig.Placed[] placed = rig.solve(motion.tick());
                String when = seed + ", " + fight.act() + " at " + fight.at() + ": ";
                Vector3f[] now = new Vector3f[placed.length];
                for (int i = 0; i < placed.length; i++) {
                    String name = rig.bones().get(i).name();
                    assertTrue(placed[i].at().isFinite() && placed[i].turn().isFinite(), when + name);
                    now[i] = point(motion, placed, name, 0);
                    if (last != null && !fight.hidden())
                        assertTrue(now[i].distance(last[i]) < 6.4, when + name + " jumps " + now[i].distance(last[i]));
                    if (name.startsWith("tip") && !fight.hidden() && motion.size > .99) {
                        double high = point(motion, placed, name, END).y;
                        assertTrue(high > .3, when + name + " is " + high + " high, under the floor");
                    }
                }
                // Out of her leaves she comes wherever she likes.
                last = fight.hidden() ? null : now;
            }
            assertTrue(motion.gone());
        }
        assertEquals(EnumSet.allOf(Act.class), seen);
    }

    @Test
    void herTailsLieWhereItIsRedInTheVeryTickItHurts() {
        for (int seed = 0; seed < 24; seed++) {
            Random random = new Random(seed);
            boolean furious = seed % 2 == 0;
            VixenFight fight = new VixenFight(random, .5, furious);
            Prey prey = somebody(random);
            VixenMotion motion = arrived(fight, prey);
            fight.begin(Act.FAN);
            int strokes = 0;
            while (fight.act() == Act.FAN) {
                boolean strikes = fight.at() + 1 == fight.impact(), second = fight.second;
                fight.tick(List.of(prey), 1);
                Rig.Placed[] placed = rig.solve(motion.tick());
                if (!strikes) continue;
                strokes++;
                int rays = VixenFight.rays(second);
                for (int i = 0; i < rays; i++) {
                    // Her tails are counted from her right side, and the rays from the other one.
                    double way = fight.fan + VixenFight.ray(second, rays - 1 - i);
                    Vector3f end = point(motion, placed, "tip" + (second ? 2 * i + 2 : 2 * i + 1), END);
                    double dx = end.x - fight.x, dz = end.z - fight.z;
                    double aside = Math.abs(dx * Math.cos(way) - dz * Math.sin(way));
                    assertTrue(aside < VixenFight.RAY, seed + ": tail " + i + " is " + aside + " beside its ray");
                    assertTrue(end.y < 1, seed + ": tail " + i + " is still " + end.y + " high");
                    assertTrue(dx * Math.sin(way) + dz * Math.cos(way) > 4, seed + ": tail " + i + " points away");
                }
            }
            assertEquals(furious ? 2 : 1, strokes);
        }
    }

    @Test
    void nothingTellsWhichOfTheNineSheIs() {
        VixenFight fight = new VixenFight(new Random(5), .5, false);
        Prey prey = new Prey(0, 14, true);
        VixenMotion motion = arrived(fight, prey);
        fight.begin(Act.MIRRORS);
        int searched = 0;
        while (fight.act() == Act.MIRRORS) {
            fight.tick(List.of(prey), 1);
            Rig.Placed[] placed = rig.solve(motion.tick());
            if (!fight.searching()) continue;
            searched++;
            for (Rig.Bone bone : rig.bones()) {
                Vector3f at = point(motion, placed, bone.name(), 0);
                assertTrue(at.y < 0 && Math.hypot(at.x, at.z) < 1, bone.name() + " is at " + at);
            }
        }
        assertTrue(searched > 200);
    }

    @Test
    void aTailLiesDownForEveryFlameThatIsOut() {
        VixenFight fight = new VixenFight(new Random(5), .5, false);
        VixenMotion motion = arrived(fight, new Prey(0, 14, true));
        fight.begin(Act.FLAMES);
        int[] out = new int[VixenMotion.TAILS];
        int down = 0;
        while (fight.immune()) {
            // One flame after another, with time for its tail to come down.
            double[] to = fight.at() % 40 == 0 ? answer(fight) : null;
            fight.tick(List.of(to == null ? new Prey(0, 19, true) : new Prey(to[0], to[1], true)), 1);
            Rig.Placed[] placed = rig.solve(motion.tick());
            if (fight.at() < VixenFight.GUARDS + 10) continue;
            for (int i = 0; i < fight.flames.size(); i++) {
                boolean burns = fight.flames.get(i).burns();
                out[i] = burns ? 0 : out[i] + 1;
                double high = point(motion, placed, "tip" + (i + 1), END).y;
                if (burns) assertTrue(high > 1.4, "tail " + i + " burns and is " + high + " high");
                if (out[i] != 30) continue;
                down++;
                assertTrue(high < .8, "tail " + i + " is out and still " + high + " high");
            }
        }
        assertEquals(VixenMotion.TAILS - 1, down);
    }

    @Test
    void sheWatchesTheDanceFromHerGate() {
        for (int seed = 0; seed < 6; seed++) {
            VixenFight fight = new VixenFight(new Random(seed), .5, seed % 2 == 0);
            Prey prey = new Prey(3, 16, true);
            VixenMotion motion = arrived(fight, prey);
            fight.begin(Act.LANTERNS);
            int watched = 0;
            while (fight.act() == Act.LANTERNS) {
                double[] to = answer(fight);
                fight.tick(List.of(to == null || seed % 3 == 0 ? prey : new Prey(to[0], to[1], true)), 1);
                Rig.Placed[] placed = rig.solve(motion.tick());
                // Time is up when she howls, and then she comes down again.
                if (!fight.asks() || !fight.perched || fight.at() < fight.hop + VixenFight.HOPS) continue;
                watched++;
                for (Rig.Bone bone : rig.bones()) {
                    Vector3f at = point(motion, placed, bone.name(), 0);
                    assertTrue(at.y > 13 && at.z < -18, seed + ": her " + bone.name() + " is at " + at);
                }
            }
            assertTrue(watched > 0);
        }
    }
}
