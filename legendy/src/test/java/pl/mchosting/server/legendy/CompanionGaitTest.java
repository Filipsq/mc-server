package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

final class CompanionGaitTest {
    @Test
    void everyCompanionHasARigInEveryFormAndFlyersHaveWings() {
        int walkers = 0;
        for (int id = 0; id < Roster.ULTIMATE; id++)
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
        Matrix4f base = new Matrix4f().scale(CompanionGait.size(1, 0));
        assertEquals(
                base,
                CompanionGait.part(rig, base, left, CompanionGait.Moment.REST),
                "standing: the leg hangs as modelled");
        float[] j = rig.joints()[left];
        Vector3f hip = new Vector3f(-j[0], j[1], -j[2]);
        Vector3f atRest = base.transformPosition(new Vector3f(hip));
        Vector3f foot = new Vector3f(hip).sub(0, .3f, 0);
        for (int step = 0; step < 2; step++) {
            Matrix4f swung = CompanionGait.part(rig, base, left, walking(step));
            assertTrue(swung.transformPosition(new Vector3f(hip)).distance(atRest) < 1e-4, "the hip stays put");
            assertTrue(
                    swung.transformPosition(new Vector3f(foot)).distance(base.transformPosition(new Vector3f(foot)))
                            > .1,
                    "the foot swings");
        }
        Vector3f one = CompanionGait.part(rig, base, left, walking(0)).transformPosition(new Vector3f(foot));
        Vector3f other = CompanionGait.part(rig, base, right, walking(0)).transformPosition(new Vector3f(foot));
        assertTrue(Math.signum(one.z - atRest.z) != Math.signum(other.z - atRest.z), "left and right step in turn");
    }

    /** A quarter of a stride, or three: with one leg or the other right in front. */
    private static CompanionGait.Moment walking(int step) {
        return new CompanionGait.Moment(.25 + .5 * step, 0, 1, 0, 0, 0);
    }

    @Test
    void theFeetStayOnTheGroundAndDoNotSlide() {
        for (int id : new int[] {0, 1, 3, 50, 61}) {
            var rig = CompanionGait.of(id, 5);
            if (rig.kind() != CompanionGait.Kind.WALK) continue;
            float size = CompanionGait.size(id, 5), foot = -.9f, legs = CompanionGait.legs(rig, size, foot);
            Matrix4f base = new Matrix4f().scale(size);
            int leg = java.util.Arrays.asList(rig.parts()).indexOf(CompanionGait.Part.LEG);
            for (int i = leg; i < rig.size(); i++)
                if (rig.parts()[i] == CompanionGait.Part.LEG && rig.joints()[i][1] < rig.joints()[leg][1]) leg = i;
            float[] j = rig.joints()[leg];
            Vector3f sole = new Vector3f(-j[0], j[1] - legs / size, -j[2]);
            for (float run : new float[] {0, 1}) {
                double covered = CompanionGait.stride(rig, legs, 2, run), low = 9, high = -9;
                for (double strides = 0; strides < 1; strides += .05) {
                    var at = new CompanionGait.Moment(strides, 0, 1, run, 0, 0);
                    Matrix4f body = CompanionGait.body(rig, base, at, legs, foot);
                    Vector3f now = CompanionGait.part(rig, body, leg, at).transformPosition(new Vector3f(sole));
                    low = Math.min(low, now.z);
                    high = Math.max(high, now.z);
                    if (run == 0) assertEquals(foot, now.y, .07 * legs + .02, "on the ground " + id);
                }
                // While a foot is on the ground the body goes as far as the foot swings: twice in a stride.
                assertEquals(covered, 2 * (high - low), .2 * covered, "companion " + id);
            }
        }
    }

    @Test
    void theHeadLooksRoundAndNothingElseMoves() {
        var rig = CompanionGait.of(0, 5);
        var at = new CompanionGait.Moment(.2, .3, 0, 0, 0, 30);
        Matrix4f base = new Matrix4f().scale(2), body = CompanionGait.body(rig, base, at, .5f, -.6f);
        assertEquals(base, body);
        for (int i = 0; i < rig.size(); i++) {
            Matrix4f part = CompanionGait.part(rig, body, i, at);
            if (rig.parts()[i] != CompanionGait.Part.HEAD) assertEquals(base, part);
            else // It looks along -z, so its right is +x.
            assertTrue(part.transformDirection(new Vector3f(0, 0, -1)).x > .5);
        }
    }
}
