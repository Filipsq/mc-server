package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class PetMotionTest {

    private static final double WALK = 0.2;

    private static List<Cosmetic> pets() {
        List<Cosmetic> pets = new ArrayList<>(Cosmetic.in(Slot.PET));
        pets.addAll(Cosmetic.in(Slot.LATAJACY));
        return pets;
    }

    private static PetMotion motion(Cosmetic pet) {
        return new PetMotion(PetHabit.of(pet), GearPart.of(pet), 0);
    }

    private static GearPart part(Cosmetic pet, GearPart.Hold hold) {
        GearPart part = GearPart.of(pet).stream()
                .filter(one -> one.hold() == hold)
                .findFirst()
                .orElse(null);
        assertNotNull(part, pet + " has no " + hold);
        return part;
    }

    /** The place that is this far below the joint of a part, in pixels: x to the right, y up, z to the back. */
    private static Vector3f under(GearPart part, Transformation pose, float down) {
        Vector3f fromMiddle = new Vector3f(0, -down, 0).sub(part.middle());
        Vector3f shown = GearPose.seen(fromMiddle);
        Vector3f at = pose.getLeftRotation().transform(shown).add(pose.getTranslation());
        return new Vector3f(-at.x, at.y, -at.z).div(GearPose.PIXEL);
    }

    /** Where a leg stands: as far under its joint as the ground is. */
    private static Vector3f foot(Cosmetic pet, PetMotion motion, GearPart.Hold leg) {
        GearPart part = part(pet, leg);
        return under(part, motion.pose(part), part.joint().y());
    }

    @Test
    void everyPetHasATrunkAndMovesAllItsParts() {
        for (Cosmetic pet : pets()) {
            List<GearPart> parts = GearPart.of(pet);
            assertEquals(GearPart.Hold.PET, parts.getFirst().hold(), pet.name());
            PetMotion motion = motion(pet);
            Set<GearPart.Hold> moved = EnumSet.noneOf(GearPart.Hold.class);
            for (int i = 0; i < 200; i++) {
                motion.tick(WALK);
                parts.stream().filter(part -> motion.due(part.hold()) > 0).forEach(part -> moved.add(part.hold()));
            }
            for (GearPart part : parts) {
                assertTrue(moved.contains(part.hold()), part.model() + " never moves");
            }
            if (PetHabit.of(pet).legs() == null) {
                assertEquals(0, motion.lift(), pet.name());
            } else {
                part(pet, GearPart.Hold.BACK_L);
            }
        }
    }

    @Test
    void theLegsAcrossGoTogether() {
        PetMotion motion = motion(Cosmetic.PET_KOTEK);
        for (int step = 0; step < 6; step++) {
            do {
                motion.tick(WALK);
            } while (motion.due(GearPart.Hold.FRONT_P) == 0);
            float right = foot(Cosmetic.PET_KOTEK, motion, GearPart.Hold.FRONT_P).z
                    - part(Cosmetic.PET_KOTEK, GearPart.Hold.FRONT_P).joint().z();
            float left = foot(Cosmetic.PET_KOTEK, motion, GearPart.Hold.FRONT_L).z
                    - part(Cosmetic.PET_KOTEK, GearPart.Hold.FRONT_L).joint().z();
            float across = foot(Cosmetic.PET_KOTEK, motion, GearPart.Hold.BACK_L).z
                    - part(Cosmetic.PET_KOTEK, GearPart.Hold.BACK_L).joint().z();
            assertTrue(
                    Math.abs(right) > .5 && right * left < 0 && right * across > 0, right + " " + left + " " + across);
        }
    }

    @Test
    void aPetThatStandsHasItsFeetUnderItAndIsNotSentOnAllTheTime() {
        for (Cosmetic pet : Cosmetic.in(Slot.PET)) {
            PetMotion motion = motion(pet);
            for (int i = 0; i < 60; i++) {
                motion.tick(WALK);
            }
            int steps = 0;
            for (int i = 0; i < 45; i++) {
                motion.tick(0);
                steps += motion.due(GearPart.Hold.BACK_P) > 0 ? 1 : 0;
            }
            assertTrue(steps <= 6, pet + " took " + steps + " steps on the spot");
            assertEquals(0, motion.lift(), pet.name());
            Vector3f foot = foot(pet, motion, GearPart.Hold.BACK_P);
            assertEquals(0, foot.y, 1e-3, pet.name());
            assertEquals(part(pet, GearPart.Hold.BACK_P).joint().z(), foot.z, 1e-3, pet.name());
        }
    }

    @Test
    void aSittingPetHasItsFrontFeetOnTheGroundAndItsHipsDown() {
        int sitting = 0;
        for (Cosmetic pet : Cosmetic.in(Slot.PET)) {
            if (!PetHabit.of(pet).legs().sits()) {
                continue;
            }
            sitting++;
            PetMotion motion = motion(pet);
            GearPart hind = part(pet, GearPart.Hold.BACK_P);
            Vector3f stood = under(hind, motion.pose(hind), 0);
            for (int i = 0; i < 200; i++) {
                motion.tick(0);
            }
            assertEquals(0, foot(pet, motion, GearPart.Hold.FRONT_P).y, .05, pet.name());
            assertEquals(0, foot(pet, motion, GearPart.Hold.BACK_P).y, .3, pet.name());
            Vector3f sat = under(hind, motion.pose(hind), 0);
            assertTrue(sat.y < stood.y * .6 && sat.y > 0, pet + " sits at " + sat.y);
            GearPart head = part(pet, GearPart.Hold.HEAD);
            assertTrue(under(head, motion.pose(head), 0).y > head.joint().y() - .5, pet + " holds its head up");
            for (int i = 0; i < 3; i++) {
                motion.tick(WALK);
            }
            assertEquals(stood.y, under(hind, motion.pose(hind), 0).y, 1e-3, "it stands up to walk");
        }
        assertTrue(sitting >= 4);
    }

    @Test
    void aHopEndsOnTheGround() {
        PetMotion motion = motion(Cosmetic.PET_KROLIK);
        double highest = 0;
        for (int i = 0; i < 40; i++) {
            motion.tick(WALK);
            highest = Math.max(highest, motion.lift());
        }
        assertTrue(highest > .15, "it jumps");
        while (motion.lift() < .1) {
            motion.tick(WALK);
        }
        int left = 0;
        while (motion.lift() > 0) {
            motion.tick(0);
            assertTrue(++left <= 10, "it comes down");
        }
        for (int i = 0; i < 30; i++) {
            motion.tick(0);
        }
        assertEquals(0, motion.lift());
        assertEquals(0, motion.tilt());
    }

    @Test
    void bothWingsBeatAlikeAndRestOnAWalkingPet() {
        PetMotion dragon = motion(Cosmetic.LATAJACY_SMOK);
        float low = 99;
        float high = -99;
        GearPart right = part(Cosmetic.LATAJACY_SMOK, GearPart.Hold.WING_P);
        GearPart left = part(Cosmetic.LATAJACY_SMOK, GearPart.Hold.WING_L);
        for (int i = 0; i < 60; i++) {
            dragon.tick(0);
            Vector3f a = dragon.pose(right).getTranslation();
            Vector3f b = dragon.pose(left).getTranslation();
            assertEquals(0, new Vector3f(-a.x, a.y, a.z).distance(b), 1e-4);
            low = Math.min(low, a.y);
            high = Math.max(high, a.y);
        }
        assertTrue(high - low > .1, "a beat of " + (high - low));
        PetMotion hen = motion(Cosmetic.PET_KURCZAK);
        int beats = 0;
        for (int i = 0; i < 40; i++) {
            hen.tick(0);
            beats += hen.due(GearPart.Hold.WING_P) > 0 ? 1 : 0;
        }
        assertEquals(0, beats, "a hen that stands keeps its wings");
    }

    @Test
    void whatCirclesAPetNeverStopsOrJumps() {
        PetMotion fox = motion(Cosmetic.PET_LISEK);
        GearPart fires = part(Cosmetic.PET_LISEK, GearPart.Hold.ORBIT);
        Double before = null;
        for (int i = 0; i < 400; i++) {
            fox.tick(i < 200 ? 0 : WALK);
            if (fox.due(GearPart.Hold.ORBIT) == 0) {
                continue;
            }
            Vector3f way = fox.pose(fires).getLeftRotation().transform(new Vector3f(0, 0, 1));
            double angle = Math.atan2(way.x, way.z);
            if (before != null) {
                double turned = AuraPattern.turnBetween(Math.toDegrees(before), Math.toDegrees(angle));
                assertEquals(360.0 * 10 / PetHabit.of(Cosmetic.PET_LISEK).round(), Math.abs(turned), .01);
            }
            before = angle;
        }
        assertNotNull(before);
    }

    /** How far a pet turns its head to the side, degrees. */
    private static double aside(Cosmetic pet, PetMotion motion) {
        Vector3f way =
                motion.pose(part(pet, GearPart.Hold.HEAD)).getLeftRotation().transform(new Vector3f(0, 0, 1));
        return Math.abs(Math.toDegrees(Math.atan2(way.x, way.z)));
    }

    @Test
    void aFlyingPetLooksAheadAndOnlyGlancesAside() {
        PetMotion dragon = motion(Cosmetic.LATAJACY_SMOK);
        int ahead = 0;
        double most = 0;
        for (int i = 0; i < 2000; i++) {
            dragon.tick(0);
            double aside = aside(Cosmetic.LATAJACY_SMOK, dragon);
            ahead += aside < 0.1 ? 1 : 0;
            most = Math.max(most, aside);
        }
        assertTrue(ahead > 1400, "it looks ahead for " + ahead + " of 2000 ticks");
        assertTrue(most > 10 && most < 20, "a glance of " + most + " degrees");
        for (int i = 0; i < 2000; i++) {
            dragon.tick(WALK);
            assertTrue(i < 3 || aside(Cosmetic.LATAJACY_SMOK, dragon) < 0.1, "on its way it looks ahead");
        }
    }

    @Test
    void aPetThatFliesFastBendsForward() {
        PetMotion parrot = motion(Cosmetic.LATAJACY_PAPUGA);
        assertEquals(0, parrot.tilt());
        for (int i = 0; i < 20; i++) {
            parrot.tick(.3);
        }
        assertTrue(parrot.tilt() > 10);
        assertFalse(parrot.tilt() > 30);
    }
}
