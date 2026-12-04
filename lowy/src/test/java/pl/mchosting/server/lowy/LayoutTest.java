package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LayoutTest {

    @Test
    void zoneAtBoundaries() {
        assertEquals(Optional.of(Zone.LAKA), Layout.zoneAt(0, Layout.FIRST_ZONE_Z));
        assertEquals(Optional.of(Zone.END), Layout.zoneAt(0, Layout.fieldsEndZ()));
        assertEquals(Optional.empty(), Layout.zoneAt(0, Layout.fieldsEndZ() + 1));
        assertEquals(Optional.empty(), Layout.zoneAt(0, Layout.FIRST_ZONE_Z - 1));
        assertEquals(Optional.empty(), Layout.zoneAt(Layout.FIELD_MAX_X + 1, 20));
    }

    @Test
    void plotsFitOnPlatformAndDoNotOverlap() {
        List<Plot> plots = Layout.plots();
        assertEquals(12, plots.size());
        for (int i = 0; i < plots.size(); i++) {
            Plot plot = plots.get(i);
            int minZ = Math.min(plot.yardMinZ(), plot.penMinZ());
            int maxZ = Math.max(plot.yardMaxZ(), plot.penMaxZ());
            assertTrue(plot.minX() >= Layout.PLATFORM_MIN_X);
            assertTrue(plot.maxX() <= Layout.PLATFORM_MAX_X);
            assertTrue(minZ >= Layout.PLATFORM_MIN_Z);
            assertTrue(maxZ <= Layout.PLATFORM_MAX_Z);
            for (int j = i + 1; j < plots.size(); j++) {
                Plot other = plots.get(j);
                int otherMinZ = Math.min(other.yardMinZ(), other.penMinZ());
                int otherMaxZ = Math.max(other.yardMaxZ(), other.penMaxZ());
                boolean separated = plot.maxX() < other.minX()
                        || other.maxX() < plot.minX()
                        || maxZ < otherMinZ
                        || otherMaxZ < minZ;
                assertTrue(separated, "plots overlap: " + plot + " and " + other);
            }
        }
    }

    @Test
    void plotSlotsStayInsideFenceAndRejectOutOfRange() {
        Plot plot = Layout.plot(0);
        for (int i = 0; i < 16; i++) {
            Point spot = plot.slot(i);
            assertTrue(spot.x() > plot.minX() + 1 && spot.x() < plot.maxX());
            assertTrue(spot.z() > plot.penMinZ() + 1 && spot.z() < plot.penMaxZ());
        }
        assertThrows(IllegalArgumentException.class, () -> plot.slot(16));
    }

    @Test
    void mapPlanIsDeterministicAndPlacesTargetsAtPlotDummies() {
        List<MapPlan.Placement> first = MapPlan.blocks();
        List<MapPlan.Placement> second = MapPlan.blocks();
        assertEquals(first, second);

        int targetCount = 0;
        for (MapPlan.Placement placement : first) {
            if ("TARGET".equals(placement.block())) {
                assertTrue(Layout.dummyOwnerPlot(placement.x(), placement.y(), placement.z()) >= 0);
                targetCount++;
            }
        }
        assertEquals(Layout.PLOT_COUNT * 2, targetCount);
    }
}
