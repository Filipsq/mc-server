package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

class CompanionFollowTest {
    @Test
    void glancesAndSmallReversalsDoNotMoveTheRow() {
        var row = new CompanionFollow();
        row.update(0, 0, 0);
        for (int i = 0; i < 80; i++) {
            row.update(0, i % 2 == 0 ? .48 : -.48, i % 2 == 0 ? 13 : -13);
        }
        row.update(0, 0, 120);
        row.update(0, 0, 0);
        assertEquals(0, row.movingFrames());
        assertEquals(0, row.motion());
        assertEquals(0, row.z());
        assertEquals(1, row.forwardZ());
    }

    @Test
    void sustainedTurnsTakeTheShortWayAndSprintDoesNotRequireWarping() {
        var row = new CompanionFollow();
        row.update(0, 0, 170);
        row.update(0, 0, -140);
        row.update(0, 0, -140);
        assertEquals(Math.cos(Math.toRadians(178)), row.forwardZ(), 1e-6);
        double z = 0;
        for (int i = 1; i <= 60; i++) {
            row.update(0, i * 1.65, -140);
            double distance = row.z() - z;
            double step = CompanionFollow.step(distance, false);
            assertTrue(step < 3);
            z += step;
            assertTrue(i * 1.65 - z < 6);
        }
        for (int i = 0; i < 40; i++) {
            row.update(0, 99, -140);
            z += CompanionFollow.step(row.z() - z, false);
        }
        assertEquals(0, row.motion());
        assertEquals(0, CompanionFollow.step(row.z() - z, false));
        assertEquals(99, z, .5);
        row.update(80, 40, 0);
        assertEquals(80, row.x());
        assertEquals(0, row.motion());
    }

    @Test
    void restingGroundSkeletonsHaveNoResidualStep() {
        // The ultimate ones breathe even when they stand (BonesTest).
        for (int id = 0; id < Roster.ULTIMATE; id++) {
            if (CompanionOrbit.flies(id)) continue;
            for (int tier = 0; tier <= 5; tier++) {
                var rig = CompanionGait.of(id, tier);
                Matrix4f base = new Matrix4f().scale(CompanionGait.size(id, tier));
                for (int beat = 0; beat <= 1; beat++) {
                    var rest = new CompanionGait.Moment(beat * .3, beat * .4, 0, 0, 0, 0);
                    var body = CompanionGait.body(rig, base, rest, .5f, -.6f);
                    assertTrue(base.equals(body, .00001f));
                    for (int i = 0; i < rig.size(); i++)
                        assertTrue(base.equals(CompanionGait.part(rig, body, i, rest), .00001f));
                }
            }
        }
        assertEquals(0, CompanionFollow.stride(.05));
        assertEquals(0, CompanionFollow.stride(17));
    }

    @Test
    void onlyANarrowPlaceMakesThemGoInSingleFile() {
        var follow = new CompanionFollow();
        follow.narrow(true);
        for (int i = 0; i < 4; i++) follow.narrow(false);
        assertFalse(follow.file(), "one post by the way");
        for (int i = 0; i < 4; i++) follow.narrow(true);
        assertTrue(follow.file());
        follow.narrow(false);
        assertTrue(follow.file(), "not in and out of it");
        for (int i = 0; i < 8; i++) follow.narrow(false);
        assertFalse(follow.file());
    }
}
