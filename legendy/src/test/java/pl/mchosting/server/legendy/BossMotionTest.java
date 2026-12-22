package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/** Avar and Skeld: the promises every boss with a skeleton keeps, and the blows of their own. */
final class BossMotionTest {
    private static BossMotion boss(String key, boolean entrance) {
        Rig rig = RigBoss.load(key);
        return key.equals("avar") ? new AvarMotion(rig, 0, entrance) : new DragonMotion(rig, 0, entrance);
    }

    private static Vector3f at(BossMotion boss, Stance s, String bone, float x, float y, float z) {
        Rig.Placed p = boss.solve(s)[boss.rig.index(bone)];
        return p.turn().transform(new Vector3f(x, y, z)).add(p.at());
    }

    /** The stance {@code after} ticks from the damage (negative before it). */
    private static Stance blow(BossMotion boss, int move, int after) {
        boss.attack(move, 40);
        Stance s = null;
        for (int t = 0; t < 40 + after; t++) s = boss.tick();
        return s;
    }

    @ParameterizedTest
    @ValueSource(strings = {"avar", "skeld"})
    void everyBoneStaysFiniteAndHangsTogetherThroughAWholeFight(String key) {
        BossMotion boss = boss(key, true);
        for (int t = 0; t < 420; t++) {
            if (t == 60) boss.walk(.09);
            if (t == 100) boss.attack(1, 140);
            if (t == 160) boss.attack(2, 200);
            if (t % 7 == 0) boss.hurt(t % 2 == 0);
            if (t == 225) boss.rage();
            if (t == 245) boss.awaken();
            if (t == 280) boss.attack(Hazard.SIGNATURE, 330);
            if (t == 370) boss.die();
            for (Rig.Placed p : boss.solve(boss.tick())) {
                assertTrue(p.at().isFinite() && p.turn().isFinite(), "tick " + t);
                assertTrue(p.at().length() < 140, "tick " + t);
            }
        }
        assertTrue(boss.fading() < .05);
    }

    @ParameterizedTest
    @ValueSource(strings = {"foot_r", "foot_l", "paw_r", "paw_l"})
    void aPawOnTheFloorStaysWhereItStepped(String paw) {
        BossMotion skeld = boss("skeld", false);
        double pace = .065;
        skeld.walk(pace);
        for (int i = 0; i < 40; i++) skeld.tick();
        float units = (float) (pace * 16 / skeld.rig.scale());
        int standing = 0;
        Vector3f before = at(skeld, skeld.tick(), paw, 0, 0, 0);
        for (int i = 0; i < 80; i++) {
            Vector3f now = at(skeld, skeld.tick(), paw, 0, 0, 0);
            if (before.y < 2.9 && now.y < 2.9) {
                assertEquals(-units, now.z - before.z, .12, "tick " + i);
                standing++;
            }
            before = now;
        }
        assertTrue(standing > 25, "stood for " + standing);
    }

    @Test
    void theLanceReachesFarAheadInTheTickOfTheDamage() {
        float before = at(boss("avar", false), blow(boss("avar", false), 0, -4), "lance", 0, 0, 23).z;
        float tip = at(boss("avar", false), blow(boss("avar", false), 0, 0), "lance", 0, 0, 23).z;
        assertTrue(tip > 38 && tip > before + 18, before + " then " + tip);
    }

    @ParameterizedTest
    @ValueSource(ints = {2, Hazard.SIGNATURE})
    void theLanceStandsInTheFloorInTheTickOfTheDamage(int move) {
        BossMotion avar = boss("avar", false);
        float tip = at(avar, blow(avar, move, 0), "lance", 0, 0, 23).y;
        assertTrue(tip > -4 && tip < 3, "point at " + tip);
    }

    @Test
    void theDragonRearsUpAndComesDownWithTheDamage() {
        assertTrue(at(boss("skeld", false), blow(boss("skeld", false), 1, -6), "paw_r", 0, 0, 0).y > 14);
        assertTrue(at(boss("skeld", false), blow(boss("skeld", false), 1, 0), "paw_r", 0, 0, 0).y < 4);
    }

    @Test
    void theDragonFliesBeforeItFallsOnTheArena() {
        assertTrue(at(boss("skeld", false), blow(boss("skeld", false), Hazard.SIGNATURE, -6), "foot_r", 0, 0, 0).y
                > 15);
        assertTrue(at(boss("skeld", false), blow(boss("skeld", false), Hazard.SIGNATURE, 0), "foot_r", 0, 0, 0).y < 4);
    }

    @Test
    void onlyTheBreathBreathesFrost() {
        BossMotion skeld = boss("skeld", false);
        blow(skeld, 0, 0);
        assertNotNull(skeld.breath());
        skeld = boss("skeld", false);
        blow(skeld, 1, 0);
        assertNull(skeld.breath());
    }
}
