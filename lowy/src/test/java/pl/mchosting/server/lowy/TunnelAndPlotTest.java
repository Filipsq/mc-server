package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TunnelAndPlotTest {
    @Test
    void fullSpeciesNamesOnGates() {
        assertEquals("5 gatunków", Species.countLabel(Zone.LAKA));
        assertEquals("4 gatunki", Species.countLabel(Zone.LAS));
    }

    @Test
    void fiveReservedPlacesAndOnlyFrontPlots() {
        assertEquals(5, Layout.plots().size());
        assertTrue(Layout.hasRoom(4));
        assertFalse(Layout.hasRoom(5));
        assertEquals(-Layout.PLATFORM_MIN_X, Layout.PLATFORM_MAX_X);
        for (int i = 0; i < 5; i++) {
            assertEquals(-Layout.plot(i).minX(), Layout.plot(4 - i).maxX());
            assertEquals(
                    Layout.plot(i).minX() + Plot.WIDTH / 2.0, Stalls.keeper(i).x());
            assertTrue(Stalls.minX(i) > Layout.PLATFORM_MIN_X);
            assertTrue(Stalls.minX(i) + Stalls.WIDTH <= Layout.PLATFORM_MAX_X);
            assertTrue(Stalls.COUNTER_Z < Layout.plot(i).penMinZ());
            assertTrue(Stalls.BACK_Z > Layout.PLATFORM_MIN_Z);
        }
        assertFalse(Layout.hasRoom(6));
        assertFalse(Layout.hasRoom(7));
        for (Plot plot : Layout.plots()) {
            assertEquals(-9, plot.yardMaxZ());
            assertEquals(plot.index(), Layout.plotAt(plot.spotX(), plot.trainingZ()));
            assertEquals(-1, Layout.plotAt(plot.spotX(), plot.trainingZ() - 25));
        }
    }

    @Test
    void plotTrainingSpotAndBoardStayInYardAndMatchLookup() {
        for (Plot plot : Layout.plots()) {
            assertTrue(plot.spotX() >= plot.minX() && plot.spotX() <= plot.maxX());
            assertTrue(plot.boardX() > plot.minX() && plot.boardX() < plot.maxX());
            // The whole board stays over the own yard.
            assertTrue(plot.board().z() - TrainingDrill.BOARD_RADIUS > plot.yardMinZ());
            assertTrue(plot.board().z() + TrainingDrill.BOARD_RADIUS < plot.yardMaxZ() + 1);
            assertTrue(plot.trainingZ() >= plot.yardMinZ() && plot.trainingZ() <= plot.yardMaxZ());

            assertEquals(plot.index(), Layout.spotPlot(plot.spotX(), plot.trainingZ()));
            assertEquals(-1, Layout.spotPlot(plot.spotX() + 1, plot.trainingZ()));

            for (int y = Layout.STAND_Y + 1; y <= Layout.STAND_Y + 4; y++) {
                for (int z = plot.trainingZ() - 1; z <= plot.trainingZ() + 1; z++) {
                    assertEquals(plot.index(), Layout.boardOwnerPlot(plot.boardX(), y, z));
                }
            }
            assertEquals(-1, Layout.boardOwnerPlot(plot.boardX(), Layout.STAND_Y, plot.trainingZ()));
            assertEquals(-1, Layout.boardOwnerPlot(plot.boardX(), Layout.STAND_Y + 5, plot.trainingZ()));
            assertEquals(-1, Layout.boardOwnerPlot(plot.boardX(), Layout.STAND_Y + 2, plot.trainingZ() + 2));
            assertEquals(-1, Layout.boardOwnerPlot(plot.boardX() + 1, Layout.STAND_Y + 2, plot.trainingZ()));
        }
    }

    @Test
    void standEdgeBoundary() {
        assertFalse(Layout.beyondStand(6.5));
        assertTrue(Layout.beyondStand(7));
    }

    @Test
    void sixteenZonesWithIncreasingRangeAndFarthestUnlocked() {
        Zone[] zones = Zone.values();
        assertEquals(16, zones.length);
        assertEquals(0, zones[0].requiredRange());

        for (int i = 1; i < zones.length; i++) {
            assertTrue(zones[i].requiredRange() > zones[i - 1].requiredRange());
        }

        assertEquals(Zone.LAKA, Zone.farthestUnlocked(0));
        assertEquals(Zone.LAKA, Zone.farthestUnlocked(Zone.LAS.requiredRange() - 1));
        assertEquals(Zone.LAS, Zone.farthestUnlocked(Zone.LAS.requiredRange()));
        assertEquals(Zone.END, Zone.farthestUnlocked(Zone.END.requiredRange()));
    }
}
