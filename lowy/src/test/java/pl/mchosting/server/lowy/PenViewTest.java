package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PenViewTest {

    private static final Set<PenBuild.Cell> TAKEN = new HashSet<>();

    /** Everything around the pens: the map itself and the highest pens on all other bases. */
    @BeforeAll
    static void fillTheMap() {
        for (MapPlan.Placement block : MapPlan.blocks()) {
            PenBuild.Cell cell = new PenBuild.Cell(block.x(), block.y(), block.z());
            if (block.block().equalsIgnoreCase("AIR")) {
                TAKEN.remove(cell);
            } else {
                TAKEN.add(cell);
            }
        }
        for (Plot plot : Layout.plots()) {
            for (PenStyle style : PenStyle.values()) {
                for (PenBuild.Cell cell : PenBuild.of(style, EnumSet.allOf(PenDecor.class), style.level() >= 8)
                        .keySet()) {
                    TAKEN.add(new PenBuild.Cell(
                            plot.minX() + cell.x(), Layout.STAND_Y + cell.y(), plot.penMinZ() + cell.z()));
                }
            }
        }
    }

    @Test
    void theCameraFliesThroughOpenAir() {
        for (Plot plot : Layout.plots()) {
            for (int height = 5; height <= PenBuild.TOP; height++) {
                for (int tick = 0; tick <= PenView.TICKS; tick++) {
                    Point at = PenView.at(plot, height, tick).at();
                    PenBuild.Cell cell = new PenBuild.Cell(
                            (int) Math.floor(at.x()), (int) Math.floor(at.y()), (int) Math.floor(at.z()));
                    assertTrue(!TAKEN.contains(cell), plot.index() + " height " + height + " tick " + tick + " " + at);
                }
            }
        }
    }

    /** A yaw that crosses 180 turns some cameras the long way round. */
    @Test
    void theCameraNeverTurnsPastNorth() {
        for (Plot plot : Layout.plots()) {
            double side = Math.signum(180 - PenView.at(plot, 12, 0).yaw());
            for (int tick = 0; tick <= PenView.TICKS; tick++) {
                float yaw = PenView.at(plot, 12, tick).yaw();
                assertEquals(side, Math.signum(180 - yaw));
                assertTrue(Math.abs(180 - yaw) < 45);
            }
        }
    }

    @Test
    void theCameraMovesSmoothlyAndRises() {
        Plot plot = Layout.plot(1);
        PenView.Shot last = PenView.at(plot, 14, 0);
        for (int tick = 1; tick <= PenView.TICKS; tick++) {
            PenView.Shot next = PenView.at(plot, 14, tick);
            double step = Math.sqrt(Math.pow(next.at().x() - last.at().x(), 2)
                    + Math.pow(next.at().y() - last.at().y(), 2)
                    + Math.pow(next.at().z() - last.at().z(), 2));
            assertTrue(step < 0.6, "jump of " + step + " at " + tick);
            assertTrue(next.at().y() >= last.at().y());
            last = next;
        }
        assertEquals(last, PenView.at(plot, 14, PenView.TICKS + 20));
    }

    /** The name is written when the last blocks land, and while the camera still flies. */
    @Test
    void theNameComesWithTheLastBlocks() {
        int lastRow = PenBuild.GATE;
        int waveTicks = 2 * PenWave.end(PenWave.start(lastRow, PenBuild.TOP));
        assertTrue(PenView.TITLE_TICK >= 2 * lastRow);
        assertTrue(waveTicks <= PenView.TICKS);
        assertTrue(PenView.TITLE_TICK < PenView.TICKS);
    }
}
