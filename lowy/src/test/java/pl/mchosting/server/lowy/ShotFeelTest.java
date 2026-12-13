package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class ShotFeelTest {

    @Test
    void gunsKickHarderThanBows() {
        assertTrue(ShotFeel.recoil(Weapon.PISTOLET) > ShotFeel.recoil(Weapon.LUK_MYSLIWEGO));
        assertTrue(ShotFeel.recoil(Weapon.KUSZA_TRAPERSKA) > ShotFeel.recoil(Weapon.LUK_MYSLIWEGO));
        for (Weapon weapon : Weapon.values()) {
            assertTrue(ShotFeel.recoil(weapon) <= 0.35, weapon.name());
        }
    }

    @Test
    void pitchStaysWithinTenPercent() {
        Random random = new Random(1);
        for (int i = 0; i < 1000; i++) {
            float pitch = ShotFeel.vary(1.0f, random);
            assertTrue(pitch >= 0.9f && pitch <= 1.1f);
        }
    }

    @Test
    void sparksFlyOnInTheShotsDirection() {
        Point direction = new Point(0, 0, 3);
        List<Point> sparks = ShotFeel.spray(direction, 50, 0.4, 0.5, new Random(7));
        assertEquals(50, sparks.size());
        for (Point spark : sparks) {
            assertTrue(spark.z() > 0, "every spark goes forward");
            assertTrue(Math.abs(spark.x()) < spark.z(), "and stays in the cone");
        }
    }

    @Test
    void trailHasNoGaps() {
        List<Point> points = ShotFeel.between(new Point(0, 0, 0), new Point(0, 0, 3), 0.5);
        assertEquals(6, points.size());
        assertEquals(3, points.getLast().z(), 1e-9);
        assertEquals(
                1, ShotFeel.between(new Point(0, 0, 0), new Point(0, 0, 0), 0.5).size());
        assertEquals(
                12,
                ShotFeel.between(new Point(0, 0, 0), new Point(0, 0, 100), 0.5).size());
    }

    @Test
    void squashPuffsUpThenSettles() {
        assertTrue(ShotFeel.squash(0) > ShotFeel.squash(1));
        assertTrue(ShotFeel.squash(1) > ShotFeel.squash(2));
        assertEquals(1.0, ShotFeel.squash(ShotFeel.SQUASH_TICKS - 1));
        assertEquals(1.0, ShotFeel.squash(50));
    }

    @Test
    void rarerCatchesPopBigger() {
        assertTrue(ShotFeel.popupScale(Rarity.LEGENDARNY) > ShotFeel.popupScale(Rarity.POSPOLITY));
        assertTrue(ShotFeel.popupScale(Rarity.WIECZNY) <= 3.0f);
    }

    @Test
    void popupJumpsFastThenFloats() {
        assertEquals(0, ShotFeel.popupRise(0), 1e-9);
        double early = ShotFeel.popupRise(5);
        double late = ShotFeel.popupRise(ShotFeel.POPUP_TICKS) - ShotFeel.popupRise(ShotFeel.POPUP_TICKS - 5);
        assertTrue(early > late, "faster at the start");
        assertEquals(1.2, ShotFeel.popupRise(ShotFeel.POPUP_TICKS * 2), 1e-9);
    }
}
