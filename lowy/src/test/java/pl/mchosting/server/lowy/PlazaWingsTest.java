package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PlazaWingsTest {
    @Test
    void arcsLeaveTunnelAndPlotsClear() {
        var spots = CrateSpots.all();
        assertTrue(spots.get(0).ground().z() < spots.get(1).ground().z());
        assertTrue(spots.get(1).ground().z() < spots.get(2).ground().z());
        assertTrue(spots.get(0).ground().x() < spots.get(1).ground().x());
        assertTrue(spots.get(1).ground().x() < spots.get(2).ground().x());
        assertEquals(270f, spots.get(0).yaw());
        assertEquals(225f, spots.get(1).yaw());
        assertEquals(180f, spots.get(2).yaw());
        PlazaDecor.build((x, y, z, block) -> {
            assertTrue(Math.abs(x) > Layout.FIELD_MAX_X);
            assertTrue(Math.abs(x) <= Layout.PLATFORM_MAX_X);
            assertTrue(Math.abs(x) > Layout.plot(4).maxX() || z > Layout.plot(4).yardMaxZ());
        });
    }

    @Test
    void plotsLeaveThreeBlocksAtMarketAndThresholdMatchesEntry() {
        for (Plot plot : Layout.plots()) {
            assertEquals(3, plot.penMinZ() - Layout.PATH_MIN_Z);
            assertEquals(-9, plot.yardMaxZ());
        }
        var floor = new java.util.HashMap<Integer, String>();
        for (var p : MapPlan.upgradedSquare()) {
            if (p.y() == Layout.STAND_Y && p.z() == Layout.PLATFORM_MAX_Z) floor.put(p.x(), p.block());
        }
        for (int x = Layout.PLATFORM_MIN_X; x <= Layout.PLATFORM_MAX_X; x++) {
            String tile = floor.get(x);
            assertEquals(
                    Layout.onBoard(x + 0.5, Layout.PLATFORM_MAX_Z),
                    "LIME_CONCRETE".equals(tile) || "VERDANT_FROGLIGHT".equals(tile));
        }
    }

    @Test
    void namesClearTheCanopiesAndMarketIsPaved() {
        for (int i = 0; i < Stalls.COUNT; i++) assertTrue(Stalls.name(i).z() >= Stalls.COUNTER_Z + 5);
        assertFalse(MapPlan.upgradedSquare().stream()
                .anyMatch(p -> p.z() < -31 && p.block().contains("SANDSTONE")));
    }
}
