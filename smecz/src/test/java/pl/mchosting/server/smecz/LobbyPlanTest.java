package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

    @Test
    void polaKolejkiNieNachodzaNaSiebieAniNaSpawnAniNaLadeSklepu() {
        for (int i = 0; i < LobbyPlan.PADS.size(); i++) {
            LobbyPlan.Pad a = LobbyPlan.PADS.get(i);
            assertTrue(
                    Math.abs(a.x() - LobbyPlan.SPAWN.x()) > LobbyPlan.PAD_HALF + 0.5
                            || Math.abs(a.z() - LobbyPlan.SPAWN.z()) > LobbyPlan.PAD_HALF + 0.5,
                    "pad na spawnie: " + a.mode());
            assertTrue(
                    Math.abs(a.x() - LobbyPlan.SHOP.x()) > LobbyPlan.PAD_HALF + 0.5
                            || Math.abs(a.z() - LobbyPlan.SHOP.z()) > LobbyPlan.PAD_HALF + 0.5,
                    "pad na sklepie: " + a.mode());
            for (int j = i + 1; j < LobbyPlan.PADS.size(); j++) {
                LobbyPlan.Pad b = LobbyPlan.PADS.get(j);
                boolean overlap = Math.abs(a.x() - b.x()) <= LobbyPlan.PAD_HALF * 2
                        && Math.abs(a.z() - b.z()) <= LobbyPlan.PAD_HALF * 2;
                assertFalse(overlap, "pola nachodza na siebie: " + a.mode() + " i " + b.mode());
            }
        }
    }

    @Test
    void kazdePoleWCalosciMiesciSieWOkraguRadius() {
        for (LobbyPlan.Pad pad : LobbyPlan.PADS) {
            for (int dx = -LobbyPlan.PAD_HALF; dx <= LobbyPlan.PAD_HALF; dx++) {
                for (int dz = -LobbyPlan.PAD_HALF; dz <= LobbyPlan.PAD_HALF; dz++) {
                    double x = pad.x() + dx;
                    double z = pad.z() + dz;
                    assertTrue(
                            Math.hypot(x, z) <= LobbyPlan.RADIUS + 0.5,
                            "pole poza okregiem: " + pad.mode() + " (" + x + "," + z + ")");
                }
            }
        }
    }

    @Test
    void kazdyModeMaDokladnieJednoPole() {
        for (Mode mode : Mode.values()) {
            long count = LobbyPlan.PADS.stream().filter(p -> p.mode() == mode).count();
            assertEquals(1, count, "mode " + mode);
        }
    }
}
