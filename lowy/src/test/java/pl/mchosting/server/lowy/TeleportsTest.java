package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class TeleportsTest {

    @Test
    void everyLandingIsFreeAndOnTheFloor() {
        var blocks = new HashMap<String, String>();
        for (var p : MapPlan.upgradedSquare()) {
            blocks.put(p.x() + ":" + p.y() + ":" + p.z(), p.block());
        }
        for (Teleports.Spot spot : Teleports.Spot.values()) {
            for (int plot = 0; plot < Layout.PLOT_COUNT; plot++) {
                Teleports.Landing landing =
                        Teleports.landing(spot, OptionalInt.of(plot)).orElseThrow();
                int x = (int) Math.floor(landing.at().x());
                int z = (int) Math.floor(landing.at().z());
                assertEquals(Layout.STAND_Y + 1, landing.at().y());
                String floor = blocks.get(x + ":" + Layout.STAND_Y + ":" + z);
                assertTrue(floor != null && !floor.equals("AIR"), spot + " floor " + floor);
                for (int up = 1; up <= 2; up++) {
                    String body = blocks.getOrDefault(x + ":" + (Layout.STAND_Y + up) + ":" + z, "AIR");
                    // The red carpet before the podium is fine to stand on.
                    assertTrue(body.equals("AIR") || body.endsWith("_CARPET"), spot + " at plot " + plot + ": " + body);
                }
            }
        }
    }

    @Test
    void shopkeepersAreWithinReachAndBaseNeedsAPlot() {
        for (Teleports.Spot spot : Teleports.Spot.values()) {
            if (spot.stall() < 0) continue;
            Teleports.Landing landing =
                    Teleports.landing(spot, OptionalInt.empty()).orElseThrow();
            Point keeper = Stalls.keeper(spot.stall());
            assertEquals(keeper.x(), landing.at().x());
            assertEquals(2.0, landing.at().z() - keeper.z());
            assertEquals(180f, landing.yaw());
        }
        assertTrue(
                Teleports.landing(Teleports.Spot.ZAGRODA, OptionalInt.empty()).isEmpty());
        for (Plot plot : Layout.plots()) {
            Teleports.Landing home = Teleports.landing(Teleports.Spot.ZAGRODA, OptionalInt.of(plot.index()))
                    .orElseThrow();
            assertEquals(plot.index(), Layout.plotAt(home.at().x(), home.at().z()));
            // Yaw 0 looks south, 180 north: at the gate, not at the plaza.
            double looksZ = Math.cos(Math.toRadians(home.yaw()));
            assertTrue(looksZ * (plot.middleZ() - home.at().z()) > 0);
        }
    }
}
