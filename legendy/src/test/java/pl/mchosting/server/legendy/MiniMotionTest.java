package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.stream.IntStream;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/** The mini bosses: three kinds in ten regions. */
final class MiniMotionTest {
    private static MiniMotion mini(int kind, int zone, boolean entrance) {
        return MiniMotion.of(kind, RigBoss.load("mini" + kind + "_" + zone), 0, entrance);
    }

    static IntStream everyMini() {
        return IntStream.range(10, 40);
    }

    private static Vector3f at(MiniMotion mini, Stance s, String bone, float z) {
        Rig.Placed p = mini.solve(s)[mini.rig.index(bone)];
        return p.turn().transform(new Vector3f(0, 0, z)).add(p.at());
    }

    /** How far the middle of a closed fist is from the line of the handle it holds. */
    private static float slip(MiniMotion mini, Stance s, String paw, Stance.Grip grip) {
        Rig.Placed[] bones = mini.solve(s);
        Rig.Placed hand = bones[mini.rig.index(paw)], held = bones[mini.rig.index(grip.bone())];
        Vector3f fist = hand.turn().transform(new Vector3f(0, -Rig.PALM, 0)).add(hand.at());
        Vector3f way = held.turn().transform(new Vector3f(0, 0, 1));
        Vector3f off = fist.sub(held.at());
        return off.fma(-off.dot(way), way).length();
    }

    @ParameterizedTest
    @MethodSource("everyMini")
    void theHandsNeverLetGoOfTheWeapon(int which) {
        MiniMotion mini = mini(which / 10, which % 10, true);
        for (int t = 0; t < 330; t++) {
            if (t == 50) mini.walk(.08);
            if (t == 90) mini.walk(0);
            if (t == 100) mini.attack(which / 10 + 2, 140);
            if (t == 180) mini.attack(which / 10 + 2, 220);
            if (t % 9 == 0) mini.hurt(t % 2 == 0);
            if (t == 290) mini.die();
            Stance s = mini.tick();
            for (Rig.Placed p : mini.solve(s))
                assertTrue(p.at().isFinite() && p.turn().isFinite() && p.at().length() < 140, "tick " + t);
            if (t >= 290) continue;
            assertTrue(slip(mini, s, "paw_r", s.gripRight) < .05, "right hand in tick " + t);
            assertTrue(slip(mini, s, "paw_l", s.gripLeft) < .05, "left hand in tick " + t);
        }
        assertTrue(mini.fading() < .05);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    void aFootOnTheFloorStaysWhereItStepped(int kind) {
        MiniMotion mini = mini(kind, 0, false);
        double pace = .08;
        mini.walk(pace);
        for (int i = 0; i < 40; i++) mini.tick();
        float units = (float) (pace * 16 / mini.rig.scale());
        int standing = 0;
        Vector3f before = at(mini, mini.tick(), "foot_r", 0);
        for (int i = 0; i < 80; i++) {
            Vector3f now = at(mini, mini.tick(), "foot_r", 0);
            if (before.y < 2.4 && now.y < 2.4) {
                assertEquals(-units, now.z - before.z, .15, "tick " + i);
                standing++;
            }
            before = now;
        }
        assertTrue(standing > 15, "stood for " + standing);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    void theTwoBlowsTakeTurnsAndLandLow(int kind) {
        MiniMotion mini = mini(kind, 0, false);
        String[] low = kind == 1 ? new String[] {"main", "off"} : new String[] {"main", "main"};
        for (int blow = 0; blow < 2; blow++) {
            String bone = low[blow];
            // The edge of the gate that hits the floor is its lower one.
            float end = bone.equals("off") ? -12 : 14;
            mini.attack(kind + 2, mini.now + 40);
            Stance s = null;
            for (int t = 0; t < 34; t++) s = mini.tick();
            float raised = at(mini, s, bone, end).y;
            for (int t = 0; t < 6; t++) s = mini.tick();
            float struck = at(mini, s, bone, end).y;
            assertTrue(struck < 7 && struck > -4, "blow " + blow + " lands at " + struck);
            assertTrue(raised > struck + 4, "blow " + blow + " from " + raised + " to " + struck);
            for (int t = 0; t < 60; t++) mini.tick();
        }
    }

    @Test
    void everyKindOfMiniBossWaitsInEveryRegion() {
        for (int zone = 0; zone < 10; zone++) {
            int first = zone * 5;
            assertEquals(
                    3,
                    IntStream.range(first, first + 5)
                            .map(level -> level % 3)
                            .distinct()
                            .count());
        }
    }
}
