package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.act.Gesture;

/** Every gesture on every companion that has it, in all its forms. */
class GestureTest {
    private static CompanionPose pose(int hero, int stars, Gesture gesture) {
        return new CompanionPose(
                CompanionGait.of(hero, stars),
                CompanionScale.size(hero, stars, false),
                CompanionGait.size(hero, stars),
                gesture);
    }

    @Test
    void everybodyHasMoreThanOneExceptThePairs() {
        for (int hero = 0; hero < Roster.NAMES.length; hero++) {
            int count = CombatData.gestures().of(hero).size();
            assertTrue(count >= (hero >= 175 ? 1 : 2), Roster.NAMES[hero] + ": " + count);
        }
    }

    @Test
    void allOfThemBeginAndEndAtRest() {
        for (int hero = 0; hero < Roster.NAMES.length; hero++)
            for (Gesture gesture : CombatData.gestures().of(hero)) {
                CompanionPose pose = pose(hero, 5, gesture);
                Matrix4f first = pose.body(0, 0), last = pose.body(gesture.end(), 0);
                assertTrue(first.equals(last, 1e-3f), Roster.NAMES[hero] + ", " + gesture.name() + ": " + first + last);
            }
    }

    @Test
    void noneOfThemMakesAPoseTheGameCannotRead() {
        for (int hero = 0; hero < Roster.NAMES.length; hero++)
            for (int stars : new int[] {0, 2, 5}) {
                var rig = CompanionGait.of(hero, stars);
                for (Gesture gesture : CombatData.gestures().of(hero)) {
                    CompanionPose pose = pose(hero, stars, gesture);
                    for (int tick = 0; tick <= gesture.end(); tick += 4) {
                        String where = Roster.NAMES[hero] + " " + stars + ", " + gesture.name() + " at " + tick;
                        Matrix4f body = pose.body(tick, 0);
                        assertTrue(body.isFinite(), where);
                        for (int part = 0; part < rig.size(); part++)
                            assertTrue(pose.part(part).isFinite(), where);
                    }
                }
            }
    }
}
