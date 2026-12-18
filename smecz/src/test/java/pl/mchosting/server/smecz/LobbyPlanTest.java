package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.Cosmetics;

class LobbyPlanTest {
    @Test
    void queuedPlayersCanJumpButCannotCrossPadEdges() {
        for (Mode mode : Mode.values()) {
            if (mode.instant()) continue;
            var pad = LobbyPlan.sector(mode);
            assertTrue(LobbyPlan.inSector(mode, new Vec3(pad.x(), 2, pad.z())));
            assertTrue(!LobbyPlan.inSector(mode, LobbyPlan.SPAWN));
            for (int sign : new int[] {-1, 1}) {
                assertTrue(!LobbyPlan.inSector(mode, new Vec3(pad.x() + sign * 2.51, 0, pad.z())));
                assertTrue(!LobbyPlan.inSector(mode, new Vec3(pad.x(), 0, pad.z() + sign * 2.51)));
            }
        }
    }

    @Test
    void everyPadIsFoundAtItsCentreAndSpawnIsFree() {
        for (LobbyPlan.Pad pad : LobbyPlan.PADS) {
            assertEquals(
                    pad.mode(), LobbyPlan.padAt(pad.x(), pad.z()).orElseThrow().mode());
        }
        assertTrue(LobbyPlan.padAt(LobbyPlan.SPAWN.x(), LobbyPlan.SPAWN.z()).isEmpty());
        assertTrue(LobbyPlan.padAt(LobbyPlan.SHOP.x(), LobbyPlan.SHOP.z()).isEmpty());
    }

    @Test
    void padsAreEvenlySpacedAndMirroredAroundSpawn() {
        var pads = LobbyPlan.PADS;
        for (int i = 0; i < pads.size(); i++) {
            var pad = pads.get(i);
            assertEquals(-20 + 8 * i, pad.x());
            assertEquals(24, pad.z());
            assertEquals(
                    2 * LobbyPlan.SPAWN.x(),
                    pad.x() + pads.get(pads.size() - 1 - i).x());
        }
    }

    @Test
    void hallHasContinuousFloorAndWallsAndAllModes() {
        var occupied = new HashSet<Vec3>();
        for (var block : LobbyPlan.blocks()) {
            occupied.add(new Vec3(block.x(), block.y(), block.z()));
        }
        for (int x = -LobbyPlan.HALF_WIDTH; x <= LobbyPlan.HALF_WIDTH; x++) {
            for (int z = -LobbyPlan.HALF_LENGTH; z <= LobbyPlan.HALF_LENGTH; z++) {
                assertTrue(occupied.contains(new Vec3(x, -1, z)));
                if (Math.abs(x) == LobbyPlan.HALF_WIDTH || Math.abs(z) == LobbyPlan.HALF_LENGTH) {
                    for (int y = 0; y <= 18; y++) {
                        assertTrue(occupied.contains(new Vec3(x, y, z)));
                    }
                }
            }
        }
        assertEquals(
                Mode.values().length,
                LobbyPlan.PADS.stream().map(LobbyPlan.Pad::mode).distinct().count());
        for (var pad : LobbyPlan.PADS) {
            assertTrue(!occupied.contains(new Vec3(pad.x(), 0, pad.z())));
        }
    }

    @Test
    void exhibitionBallClearsNetInBothDirections() {
        for (int i = 0; i < 2 * LobbyPlan.FLIGHT_STEPS; i++) {
            Vec3 at = LobbyPlan.ballPosition(i);
            assertTrue(!LobbyPlan.outside(at));
            if (Math.abs(at.z() - LobbyPlan.COURT_Z) < 1.5) {
                assertTrue(at.y() > 5);
            }
        }
    }

    @Test
    void effectIdsAreValidCosmetics() {
        for (BallEffect effect : BallEffect.values()) {
            assertTrue(Cosmetics.isValidId(effect.id()), effect.id());
            assertTrue(Cosmetics.isValidId(effect.kind().slot()), effect.kind().slot());
            assertEquals(effect, BallEffect.byId(effect.id()).orElseThrow());
        }
    }
}
