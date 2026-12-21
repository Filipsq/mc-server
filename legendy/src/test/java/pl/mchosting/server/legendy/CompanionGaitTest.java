package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

final class CompanionGaitTest {
    @Test
    void everyCompanionHasARigInEveryFormAndFlyersHaveWings() {
        int walkers = 0;
        for (int id = 0; id < Roster.NAMES.length; id++)
            for (int stars = 0; stars <= 5; stars++) {
                CompanionGait.Rig rig = CompanionGait.of(id, stars);
                assertNotNull(rig, "companion " + id);
                assertEquals(CompanionOrbit.flies(id), rig.kind() == CompanionGait.Kind.FLY, "companion " + id);
                int legs = 0, balance = 0, wings = 0;
                for (int part = 0; part < rig.size(); part++) {
                    if (rig.parts()[part] == CompanionGait.Part.WING) wings++;
                    if (rig.parts()[part] != CompanionGait.Part.LEG) continue;
                    legs++;
                    balance += rig.sides()[part];
                }
                assertEquals(rig.kind() == CompanionGait.Kind.WALK, legs > 0 && !CompanionOrbit.flies(id));
                assertEquals(0, balance, "half of the legs step on each beat: " + id);
                if (rig.kind() == CompanionGait.Kind.WALK) walkers++;
                if (id >= 15 && id % 15 == 4) assertTrue(wings >= 2, "a flyer beats its wings: " + id);
            }
        assertTrue(walkers > 100 * 6, "most companions walk on legs: " + walkers / 6);
    }

    @Test
    void aLegTurnsAroundItsHipAndRestsWhenTheCompanionStands() {
        CompanionGait.Rig rig = CompanionGait.of(1, 0);
        int left = -1, right = -1;
        for (int part = 0; part < rig.size(); part++)
            if (rig.parts()[part] == CompanionGait.Part.LEG) {
                if (rig.sides()[part] > 0) left = part;
                else right = part;
            }
        assertTrue(left >= 0 && right >= 0, "a druid has two legs");
        Matrix4f base = new Matrix4f().scale(CompanionGait.size(0));
        assertEquals(base, CompanionGait.part(rig, base, left, 0, 0), "standing: the leg hangs as modelled");
        float[] j = rig.joints()[left];
        Vector3f hip = new Vector3f(-j[0], j[1], -j[2]);
        Vector3f atRest = base.transformPosition(new Vector3f(hip));
        Vector3f foot = new Vector3f(hip).sub(0, .3f, 0);
        for (int step = 0; step < 2; step++) {
            Matrix4f swung = CompanionGait.part(rig, base, left, step, 1);
            assertTrue(swung.transformPosition(new Vector3f(hip)).distance(atRest) < 1e-4, "the hip stays put");
            assertTrue(
                    swung.transformPosition(new Vector3f(foot)).distance(base.transformPosition(new Vector3f(foot)))
                            > .1,
                    "the foot swings");
        }
        Vector3f one = CompanionGait.part(rig, base, left, 0, 1).transformPosition(new Vector3f(foot));
        Vector3f other = CompanionGait.part(rig, base, right, 0, 1).transformPosition(new Vector3f(foot));
        assertTrue(Math.signum(one.z - atRest.z) != Math.signum(other.z - atRest.z), "left and right step in turn");
    }
}
