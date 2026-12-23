package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** The full skeletons of the ultimate companions. */
final class BonesTest {
    @Test
    void everyUltimateCompanionHasASkeletonInBothForms() {
        for (Ultimate ultimate : Ultimate.values())
            for (int stars = 0; stars <= Roster.MAX_STARS; stars++) {
                CompanionGait.Rig rig = CompanionGait.of(ultimate.id(), stars);
                assertNotNull(rig, ultimate.label);
                assertNotNull(rig.bones(), ultimate.label);
                assertTrue(rig.size() >= 10, ultimate.label + " has " + rig.size() + " moving parts");
                assertEquals(CompanionOrbit.flies(ultimate.id()), rig.bones().flies, ultimate.label);
                assertTrue(rig.bones().stride > 1, ultimate.label);
            }
    }

    @Test
    void nothingFliesApartHoweverTheyMove() {
        for (Ultimate ultimate : Ultimate.values())
            for (int stars : new int[] {Ultimate.STARS, Roster.MAX_STARS}) {
                CompanionGait.Rig rig = CompanionGait.of(ultimate.id(), stars);
                for (double t = 0; t < 12; t += .35) {
                    Matrix4f[] pose = rig.bones().pose(t, t * 1.3, t < 6 ? 0 : 1);
                    assertEquals(rig.size(), pose.length);
                    for (int part = 0; part < pose.length; part++) {
                        float[] j = rig.joints()[part];
                        Vector3f joint = new Vector3f(-j[0], j[1], -j[2]);
                        float away = pose[part]
                                .transformPosition(new Vector3f(joint))
                                .distance(joint);
                        // The planets of Orbit go round him; every other joint stays by its place.
                        if (ultimate != Ultimate.ORBIT)
                            assertTrue(away < .75f, ultimate.label + " part " + part + " moved " + away);
                        assertTrue(pose[part].isFinite() && pose[part].determinant() > 0, ultimate.label);
                    }
                }
            }
    }

    @Test
    void aStandingOneBreathesAndAWalkingOneMovesItsLegs() {
        for (Ultimate ultimate : Ultimate.values()) {
            CompanionGait.Rig rig = CompanionGait.of(ultimate.id(), Ultimate.STARS);
            Matrix4f[] one = rig.bones().pose(0, 0, 0), later = rig.bones().pose(.7, 0, 0);
            boolean moved = false;
            for (int part = 0; part < one.length; part++) moved |= !one[part].equals(later[part], 1e-3f);
            assertTrue(moved, ultimate.label + " stands like a stone");
            for (int part = 0; part < rig.size(); part++) {
                if (rig.parts()[part] != CompanionGait.Part.LEG) continue;
                Matrix4f first = rig.bones().pose(.1, .1, 1)[part],
                        second = rig.bones().pose(.7, .6, 1)[part];
                assertFalse(first.equals(second, 1e-2f), ultimate.label + " does not lift leg " + part);
            }
        }
    }
}
