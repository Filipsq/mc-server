package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.Cosmetics;

class LobbyPlanTest {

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
    void effectIdsAreValidCosmetics() {
        for (BallEffect effect : BallEffect.values()) {
            assertTrue(Cosmetics.isValidId(effect.id()), effect.id());
            assertTrue(Cosmetics.isValidId(effect.kind().slot()), effect.kind().slot());
            assertEquals(effect, BallEffect.byId(effect.id()).orElseThrow());
        }
    }
}
