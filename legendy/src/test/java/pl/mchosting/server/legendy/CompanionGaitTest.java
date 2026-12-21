package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

final class CompanionGaitTest {
    @Test
    void everyWalkerHasAGaitInEveryFormAndFlyersHaveNone() {
        int legs = 0;
        for (int id = 0; id < Roster.NAMES.length; id++)
            for (int stars = 0; stars <= 5; stars++) {
                CompanionGait.Rig rig = CompanionGait.of(id, stars);
                assertEquals(CompanionOrbit.flies(id), rig == null, "companion " + id);
                if (rig == null || rig.kind() != CompanionGait.Kind.LEGS) continue;
                legs++;
                assertTrue(rig.legs() == 2 || rig.legs() == 4, "two or four legs: " + id);
                int balance = 0;
                for (int side : rig.sides()) balance += side;
                assertEquals(0, balance, "half of the legs step on each beat: " + id);
            }
        assertTrue(legs > 80 * 6, "most walkers have legs: " + legs / 6);
    }

    @Test
    void aLegTurnsAroundItsHipAndRestsWhenTheCompanionStands() {
        CompanionGait.Rig rig = CompanionGait.of(1, 0);
        Matrix4f base = new Matrix4f().scale(CompanionGait.size(0));
        assertEquals(base, CompanionGait.leg(rig, base, 0, 0, 0), "standing: the leg hangs as modelled");
        float[] j = rig.joints()[0];
        Vector3f hip = new Vector3f(-j[0], j[1], -j[2]);
        Vector3f atRest = base.transformPosition(new Vector3f(hip));
        Vector3f foot = new Vector3f(hip).sub(0, .3f, 0);
        for (int step = 0; step < 2; step++) {
            Matrix4f swung = CompanionGait.leg(rig, base, 0, step, 1);
            assertTrue(swung.transformPosition(new Vector3f(hip)).distance(atRest) < 1e-4, "the hip stays put");
            assertTrue(
                    swung.transformPosition(new Vector3f(foot)).distance(base.transformPosition(new Vector3f(foot)))
                            > .1,
                    "the foot swings");
        }
        Vector3f one = CompanionGait.leg(rig, base, 0, 0, 1).transformPosition(new Vector3f(foot));
        Vector3f other = CompanionGait.leg(rig, base, 1, 0, 1).transformPosition(new Vector3f(foot));
        assertTrue(Math.signum(one.z - atRest.z) != Math.signum(other.z - atRest.z), "left and right step in turn");
    }
}
