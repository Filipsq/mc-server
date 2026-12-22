package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

final class KingMotionTest {
    private final Rig rig = RigBoss.load("king");
    private final KingMotion king = new KingMotion(rig, 0, false);

    private Vector3f at(Stance s, String bone, float x, float y, float z) {
        Rig.Placed p = rig.solve(s)[rig.index(bone)];
        return p.turn().transform(new Vector3f(x, y, z)).add(p.at());
    }

    private Stance run(int ticks) {
        Stance s = null;
        for (int i = 0; i < ticks; i++) s = king.tick();
        return s;
    }

    @Test
    void aFootOnTheFloorStaysWhereItStepped() {
        double pace = .065;
        king.walk(pace);
        run(40);
        float units = (float) (pace * 16 / rig.scale());
        int standing = 0;
        Vector3f before = at(run(1), "foot_r", 0, 0, 0);
        for (int i = 0; i < 60; i++) {
            Vector3f now = at(king.tick(), "foot_r", 0, 0, 0);
            // While it stands low, the foot goes back exactly as fast as the king goes ahead.
            if (before.y < 3.3 && now.y < 3.3) {
                assertEquals(-units, now.z - before.z, .12, "tick " + i);
                standing++;
            }
            before = now;
        }
        assertTrue(standing > 15, "stood for " + standing);
    }

    @Test
    void theAxeReachesTheFloorInTheTickOfTheDamage() {
        for (int move : new int[] {0, Hazard.SIGNATURE}) {
            KingMotion one = new KingMotion(rig, 0, false);
            one.attack(move, 40);
            for (int t = 1; t < 34; t++) one.tick();
            assertTrue(at(one.tick(), "axe", 0, -11, 16).y > 25, "held high just before, move " + move);
            for (int t = 35; t < 40; t++) one.tick();
            float edge = at(one.tick(), "axe", 0, -13, 16).y;
            assertTrue(edge < 5 && edge > -4, "blade at " + edge + ", move " + move);
        }
    }

    @Test
    void theAxeNeverSinksDeepIntoTheFloor() {
        for (int move : new int[] {0, 1, 2, Hazard.SIGNATURE}) {
            KingMotion one = new KingMotion(rig, 0, false);
            one.attack(move, 40);
            one.tire(20);
            for (int t = 0; t < 80; t++)
                assertTrue(at(one.tick(), "axe", 0, -13, 16).y > -4, "move " + move + " tick " + t);
        }
    }

    @Test
    void everyBoneStaysFiniteThroughAWholeFight() {
        KingMotion one = new KingMotion(rig, 0, true);
        for (int t = 0; t < 400; t++) {
            if (t == 60) one.walk(.09);
            if (t == 100) one.attack(1, 140);
            if (t % 7 == 0) one.hurt(t % 2 == 0);
            if (t == 200) one.rage();
            if (t == 300) one.die();
            for (Rig.Placed p : rig.solve(one.tick())) {
                assertTrue(p.at().isFinite() && p.turn().isFinite(), "tick " + t);
                assertTrue(p.at().length() < 140, "tick " + t);
            }
        }
        assertTrue(one.fading() < .05);
    }

    @Test
    void anAttackThatIsBrokenOffGoesBackToRest() {
        king.attack(0, 40);
        run(20);
        king.calm();
        assertFalse(king.busy());
        assertFalse(king.swinging());
    }
}
