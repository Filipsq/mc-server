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
import pl.mchosting.server.legendy.NoxFight.Act;
import pl.mchosting.server.legendy.NoxFight.Hearth;
import pl.mchosting.server.legendy.NoxFight.Lane;
import pl.mchosting.server.legendy.rig.Rig;

/** His daggers have to be where the damage is, and nothing may be seen of him where he hides. */
class NoxMotionTest {
    private final Rig rig = RigBoss.load("eclipse");

    private Vector3f middle(NoxMotion motion, Rig.Placed[] placed, String bone) {
        return RigPoints.point(rig, motion, placed, bone, 0, 0, 0);
    }

    /** The point of one of his daggers. */
    private Vector3f point(NoxMotion motion, Rig.Placed[] placed, String side) {
        return RigPoints.point(
                rig, motion, placed, "blade_" + side, 0, (float) NoxMotion.CURVE, (float) NoxMotion.POINT);
    }

    /** He has come, and somebody stands there. */
    private NoxMotion arrived(NoxFight fight, Prey prey) {
        NoxMotion motion = new NoxMotion(rig, fight);
        for (int t = 0; t < NoxFight.ENTRANCE; t++) {
            fight.tick(List.of(prey), 1);
            motion.tick();
        }
        return motion;
    }

    private static Prey somebody(Random random) {
        double angle = 2 * Math.PI * random.nextDouble(), far = 2 + 11 * random.nextDouble();
        return new Prey(far * Math.sin(angle), far * Math.cos(angle), true);
    }

    /** Where somebody goes who does what a feat asks for, or null when nothing is asked. */
    private static double[] answer(NoxFight fight) {
        return switch (fight.act()) {
            case DARKNESS -> fight.shine(1);
            case BRAZIERS -> {
                for (Hearth hearth : fight.hearths)
                    if (!hearth.burns())
                        yield fight.bears[0] ? new double[] {hearth.x * .9, hearth.z * .9} : new double[2];
                yield null;
            }
            case EYE -> {
                for (NoxFight.Column column : fight.columns) {
                    if (!column.stands(fight.now()) || column.split >= 0) continue;
                    double way = Math.atan2(column.x - fight.eyeX(), column.z - fight.eyeZ());
                    yield new double[] {column.x + 3 * Math.sin(way), column.z + 3 * Math.cos(way)};
                }
                yield null;
            }
            default -> null;
        };
    }

    @Test
    void everythingStaysFiniteAndNothingJumpsThroughAWholeFight() {
        Set<Act> seen = EnumSet.noneOf(Act.class);
        for (long seed = 0; seed < 8; seed++) {
            Random random = new Random(seed);
            NoxFight fight = new NoxFight(random, .5, false);
            NoxMotion motion = new NoxMotion(rig, fight);
            boolean knows = seed % 2 == 0;
            double health = 1, x = 0, z = 12;
            Vector3f[] last = null;
            for (int t = 0; t < 9000 && !motion.gone(); t++) {
                double[] to = {x + random.nextGaussian() * .3, z + random.nextGaussian() * .3};
                double[] answer = knows ? answer(fight) : null;
                if (answer != null) to = answer;
                if (Lair.RUINS.edge(to[0], to[1]) < -.9) {
                    x = to[0];
                    z = to[1];
                }
                if (!motion.dying()) fight.tick(List.of(new Prey(x, z, true)), health);
                if (!fight.immune()) health = Math.max(Math.max(.02, fight.hold()), health - .0008);
                if (t % 11 == 0) motion.hurt();
                if (t >= 7000 && !fight.immune() && !fight.hidden()) motion.die();
                seen.add(fight.act());
                Rig.Placed[] placed = rig.solve(motion.tick());
                String when = seed + ", " + fight.act() + " at " + fight.at() + ": ";
                if (fight.act() != Act.ENTER && fight.act() != Act.BRAZIERS && !motion.dying()) {
                    // Through the darkness he dashes, and nobody can hurt him.
                    if (fight.hidden() && fight.act() != Act.DARKNESS) assertEquals(0, motion.size, when);
                    if (motion.size == 0) assertTrue(fight.sunk(fight.at()) > .9, when);
                }
                Vector3f[] now = new Vector3f[placed.length];
                for (int i = 0; i < placed.length; i++) {
                    String name = rig.bones().get(i).name();
                    assertTrue(placed[i].at().isFinite() && placed[i].turn().isFinite(), when + name);
                    now[i] = middle(motion, placed, name);
                    // Up to the eye he flies, and falls down from it.
                    double far = fight.act() == Act.EYE || fight.act() == Act.STUN ? 14 : 6.4;
                    if (last != null && motion.size > 0)
                        assertTrue(now[i].distance(last[i]) < far, when + name + " jumps " + now[i].distance(last[i]));
                }
                last = motion.size == 0 ? null : now;
            }
            assertTrue(motion.gone());
        }
        assertEquals(EnumSet.allOf(Act.class), seen);
    }

    @Test
    void hisDaggersAreWhereItHurtsInTheVeryTick() {
        for (int seed = 0; seed < 24; seed++)
            for (Act act : new Act[] {Act.BACKSTAB, Act.STAR, Act.DARKNESS}) {
                Random random = new Random(seed);
                NoxFight fight = new NoxFight(random, .5, false);
                Prey prey = somebody(random);
                NoxMotion motion = arrived(fight, prey);
                fight.begin(act);
                int blows = 0;
                while (fight.act() == act) {
                    boolean strikes = fight.at() + 1 == fight.impact();
                    Lane dash = fight.dashes.isEmpty() ? null : fight.dashes.getFirst();
                    double starX = fight.star == null ? 0 : fight.star.x(),
                            starZ = fight.star == null ? 0 : fight.star.z();
                    fight.tick(List.of(prey), 1);
                    Rig.Placed[] placed = rig.solve(motion.tick());
                    assertTrue(middle(motion, placed, "head").isFinite(), seed + ", " + act + " at " + fight.at());
                    if (!strikes || fight.act() != act) continue;
                    blows++;
                    for (String side : List.of("r", "l")) {
                        Vector3f tip = point(motion, placed, side);
                        String what = seed + ", " + act + " at " + fight.at() + ": " + side + " is at " + tip;
                        switch (act) {
                            case BACKSTAB -> {
                                double dx = tip.x - fight.cut.x(), dz = tip.z - fight.cut.z();
                                double way = fight.cut.way(), along = dx * Math.sin(way) + dz * Math.cos(way);
                                what += ", " + along + " of " + Math.hypot(dx, dz);
                                assertTrue(along > 2.4 && Math.hypot(dx, dz) <= NoxFight.CUT, what);
                                assertTrue(tip.y > -1.4 && tip.y < 2.1, what);
                            }
                            case STAR -> {
                                assertTrue(Math.hypot(tip.x - starX, tip.z - starZ) < NoxFight.DROP, what);
                                assertTrue(tip.y < 1.8, what);
                            }
                            default -> {
                                if (side.equals("l")) continue;
                                double along = dash.along(tip.x, tip.z);
                                assertTrue(along > 0 && along < dash.reach(), what);
                                assertTrue(Math.abs(dash.aside(tip.x, tip.z)) < dash.half(), what);
                                assertTrue(tip.y > .3 && tip.y < 2.4, what);
                            }
                        }
                    }
                }
                assertTrue(blows > 0, seed + ", " + act);
            }
    }

    @Test
    void onlyAFinOfHimLooksOutOfTheFloorWhenHeHunts() {
        for (int seed = 0; seed < 8; seed++) {
            NoxFight fight = new NoxFight(new Random(seed), .5, seed % 2 == 0);
            NoxMotion motion = arrived(fight, new Prey(0, 12, true));
            fight.begin(Act.BRAZIERS);
            int hunted = 0, leapt = 0, calm = 0;
            while (fight.act() == Act.BRAZIERS && fight.at() < NoxFight.TIME - 2) {
                // Somebody has a flame and does not know what to do with it.
                double way = fight.now() * .012;
                Prey prey =
                        fight.bears[0] ? new Prey(13 * Math.sin(way), 13 * Math.cos(way), true) : new Prey(0, 0, true);
                fight.tick(List.of(prey), 1);
                Rig.Placed[] placed = rig.solve(motion.tick());
                if (fight.act() != Act.BRAZIERS || fight.at() < NoxFight.GUARDS + 16) continue;
                double hood = middle(motion, placed, "peak").y, chest = middle(motion, placed, "chest").y;
                calm = fight.crouches() < 0 ? calm + 1 : 0;
                if (calm > 8) {
                    hunted++;
                    assertTrue(hood > -.4 && hood < 2.2, seed + ": his hood is " + hood + " high at " + fight.at());
                    assertTrue(point(motion, placed, "r").y > .7, seed + ": no blade is to be seen at " + fight.at());
                    assertTrue(chest < -.4, seed + ": his chest is " + chest + " high at " + fight.at());
                }
                if (fight.at() == fight.impact()) {
                    leapt++;
                    assertTrue(chest > -.4, seed + ": he leaps, and his chest is still " + chest + " high");
                }
            }
            assertTrue(hunted > 100 && leapt > 0, seed + ": hunted " + hunted + ", leapt " + leapt);
        }
    }

    @Test
    void heIsUpInTheEyeForAsLongAsItIsOpenAndFallsOutOfIt() {
        for (int seed = 0; seed < 6; seed++) {
            NoxFight fight = new NoxFight(new Random(seed), .5, seed % 2 == 0);
            NoxMotion motion = arrived(fight, new Prey(0, 12, true));
            fight.begin(Act.EYE);
            double highest = 0;
            while (fight.act() == Act.EYE) {
                double[] to = answer(fight);
                fight.tick(List.of(to == null ? new Prey(0, 12, true) : new Prey(to[0], to[1], true)), 1);
                rig.solve(motion.tick());
                if (motion.size > 0) highest = Math.max(highest, motion.y);
                if (fight.act() == Act.EYE && fight.at() > NoxFight.CLIMBS + 1)
                    assertEquals(0, motion.size, "at " + fight.at());
            }
            assertEquals(Act.STUN, fight.act());
            assertTrue(highest > 14, seed + ": he only came up to " + highest);
            assertTrue(motion.y > 10, seed + ": he falls from " + motion.y);
            for (int t = 0; t < 14; t++) {
                fight.tick(List.of(new Prey(0, 12, true)), 1);
                rig.solve(motion.tick());
            }
            assertTrue(
                    motion.y < 1 && Math.hypot(motion.x - fight.x, motion.z - fight.z) < .1, seed + ": he lies there");
        }
    }
}
