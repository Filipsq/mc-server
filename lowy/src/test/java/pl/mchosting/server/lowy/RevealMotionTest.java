package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RevealMotionTest {
    @Test
    void orbitAndTransitionsStayContinuous() {
        for (int i = 1; i <= RevealMotion.cue(Rarity.values().length - 1); i++) {
            assertTrue(Math.abs(RevealMotion.orbit(i) - RevealMotion.orbit(i - 1)) < .015);
            assertTrue(RevealMotion.release(i) <= RevealMotion.release(i - 1));
        }
        assertEquals(1, RevealMotion.release(0));
        assertEquals(0, RevealMotion.release(9));
        float angle = 179;
        for (int i = 14; i >= 0; i--) {
            float next = RevealMotion.turn(angle, -179, i);
            assertTrue(next >= angle && next - angle < 1);
            angle = next;
        }
        assertEquals(181f, angle, .001);
    }

    @Test
    void throwsFollowEachOtherAndGrowWithTheStakes() {
        int previous = 0;
        for (var tier : Rarity.values()) {
            int i = tier.ordinal();
            assertEquals(previous, RevealMotion.start(i));
            assertEquals(RevealMotion.interval(i), RevealMotion.cue(i) - RevealMotion.start(i));
            previous = RevealMotion.cue(i);
            assertTrue(RevealMotion.growth(i + 1) > RevealMotion.growth(i));
            assertTrue(RevealMotion.pitch(i + 1) >= RevealMotion.pitch(i));
            if (i > Rarity.EPICKI.ordinal()) assertTrue(RevealMotion.interval(i) > RevealMotion.interval(i - 1));
            if (i > 0) {
                assertTrue(RevealMotion.hold(tier, 1) > RevealMotion.hold(Rarity.values()[i - 1], 1));
            }
        }
    }

    @Test
    void commonCatchesAreShortAndLegendaryResultsStay() {
        assertTrue(RevealMotion.cue(0) + RevealMotion.hold(Rarity.POSPOLITY, 1) <= 26);
        assertTrue(RevealMotion.hold(Rarity.LEGENDARNY, 1) >= 50);
    }

    @Test
    void auraChargesOnlyBeforeLegendaryAndRarerSteps() {
        int legendary = Rarity.LEGENDARNY.ordinal() - 1;
        for (int i = 0; i < Rarity.values().length - 1; i++) {
            int cue = RevealMotion.cue(i);
            if (i < legendary) {
                assertEquals(0, RevealMotion.charging(i, cue - 1));
                continue;
            }
            int ticks = RevealMotion.charge(i);
            assertTrue(ticks > 0 && ticks < RevealMotion.interval(i));
            assertEquals(0, RevealMotion.charging(i, cue - ticks - 1));
            assertEquals(1, RevealMotion.charging(i, cue - 1), 1e-9);
            for (int age = cue - ticks; age < cue; age++) {
                assertTrue(RevealMotion.charging(i, age) > RevealMotion.charging(i, age - 1));
            }
        }
    }

    @Test
    void oddsCountUpToTheRealNumber() {
        assertEquals(1, RevealMotion.countUp(10_000, 0, 20));
        assertEquals(10_000, RevealMotion.countUp(10_000, 20, 20));
        assertEquals(10_000, RevealMotion.countUp(10_000, 90, 20));
        for (int i = 1; i <= 20; i++) {
            assertTrue(RevealMotion.countUp(10_000, i, 20) >= RevealMotion.countUp(10_000, i - 1, 20));
        }
    }

    @Test
    void signsStayInsideTheirShapes() {
        for (int n = 0; n < 500; n++) {
            double[] sign = RevealMotion.infinity(n * .1);
            assertTrue(Math.abs(sign[0]) <= 1 && Math.abs(sign[1]) <= .5);
            double[] dome = RevealMotion.dome(n);
            assertTrue(dome[1] >= 0 && dome[1] < 1);
            assertEquals(1, Math.hypot(Math.hypot(dome[0], dome[2]), dome[1]), 1e-9);
        }
    }

    @Test
    void legendaryShowMovesSmoothlyAndEnds() {
        assertEquals(0, RevealMotion.waveRadius(0));
        assertEquals(6, RevealMotion.waveRadius(RevealMotion.WAVE_TICKS), 1e-9);
        assertEquals(1, RevealMotion.gemFall(-20));
        assertEquals(0, RevealMotion.gemFall(RevealMotion.GEM_FALL_TICKS));
        for (int i = 1; i < 2000; i++) {
            assertTrue(Math.abs(RevealMotion.swing(i) - RevealMotion.swing(i - 1)) < .03);
            for (int k = 0; k < 4; k++) {
                double height = RevealMotion.spiralHeight(i, k);
                assertTrue(height >= 0 && height < 1);
            }
        }
    }

    @Test
    void repeatedCatchesPlayFasterAfterTheTenth() {
        for (int seen = 0; seen < RevealMotion.FULL_CATCHES; seen++) assertEquals(1, RevealMotion.pace(seen));
        double previous = 1;
        for (int seen = RevealMotion.FULL_CATCHES; seen < 40; seen++) {
            double pace = RevealMotion.pace(seen);
            assertTrue(pace < previous || pace == RevealMotion.MIN_PACE);
            assertTrue(pace >= RevealMotion.MIN_PACE);
            previous = pace;
        }
        int last = Rarity.values().length - 1;
        assertTrue(RevealMotion.cue(last, RevealMotion.pace(10)) < RevealMotion.cue(last));
        assertTrue(RevealMotion.cue(last, RevealMotion.MIN_PACE) < RevealMotion.cue(last, RevealMotion.pace(10)));
        assertEquals(RevealMotion.cue(last), RevealMotion.cue(last, RevealMotion.pace(9)));
        for (int i = 0; i <= last; i++) {
            int start = RevealMotion.start(i, RevealMotion.MIN_PACE);
            assertTrue(RevealMotion.cue(i, RevealMotion.MIN_PACE) - start >= 8);
            assertTrue(RevealMotion.hold(Rarity.values()[i], RevealMotion.MIN_PACE) >= 12);
            double charge =
                    RevealMotion.charging(i, RevealMotion.cue(i, RevealMotion.MIN_PACE) - 1, RevealMotion.MIN_PACE);
            assertTrue(charge == 0 || charge == 1);
        }
    }
}
