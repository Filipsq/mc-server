package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.act.Act;

/** The full skeletons of the ultimate companions. */
final class BonesTest {
    /** The five who are two. */
    private static final Set<Ultimate> PAIRS = EnumSet.range(Ultimate.ZACMIENIE, Ultimate.SMOCZA_JAMA);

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

    @Test
    void onlyThePairsAreTwo() {
        for (Ultimate ultimate : Ultimate.values())
            for (int stars : new int[] {Ultimate.STARS, Roster.MAX_STARS}) {
                Set<Integer> who = CompanionGait.of(ultimate.id(), stars).bones().all().stream()
                        .map(Bones.Bone::who)
                        .collect(Collectors.toSet());
                assertEquals(PAIRS.contains(ultimate), who.contains(2), ultimate.label);
                // Where one carries the other its bones are those of both.
                assertTrue(who.contains(0) && (who.contains(2) || !who.contains(1)), ultimate.label);
            }
    }

    @Test
    void inAnAttackTheTwoOfAPairLeaveTheirPlacesEachOnItsOwn() {
        for (Ultimate ultimate : Ultimate.values())
            for (int stars = 0; stars <= Roster.MAX_STARS; stars++) {
                Act act = CombatData.acts().of(ultimate.id(), stars);
                String who = ultimate.label + ", level " + (stars + 1);
                assertEquals(PAIRS.contains(ultimate) ? 2 : 0, act.pair().size(), who);
                if (act.pair().isEmpty()) continue;
                Bones bones = CompanionGait.of(ultimate.id(), stars).bones();
                Limbs limbs = new Limbs(bones, act.body(), act.pair(), 1);
                double apart = 0;
                for (int t = 0; t <= act.end(); t++) {
                    limbs.at(t, 0, 0, 0, 0);
                    Vector3f[] places = {new Vector3f(), new Vector3f(), new Vector3f()};
                    for (int i = 0; i < bones.all().size(); i++) {
                        Bones.Bone bone = bones.all().get(i);
                        Vector3f shift = limbs.shift(i);
                        // Only the first bone of each moves the whole of it, the others hang on that one.
                        boolean first =
                                bone.who() > 0 && bones.all().get(bone.parent()).who() != bone.who();
                        if (!first) assertEquals(0, shift.length(), who + ": " + bone.name() + " leaves its joint");
                        else places[bone.who()] = shift;
                    }
                    apart = Math.max(apart, places[1].distance(places[2]));
                    if (t == 0 || t == act.end())
                        assertEquals(0, places[1].length() + places[2].length(), 1e-6, who + " does not come back");
                }
                assertTrue(apart > .05, who + ": the two only move together");
            }
    }
}
