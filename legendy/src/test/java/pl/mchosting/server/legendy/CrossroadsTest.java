package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.Crossroads.Way;

final class CrossroadsTest {
    @Test
    void theWayOutIsOnTheLeftAndTheWayOnIsOnTheRight() {
        assertEquals(Way.OUT, Crossroads.at(-Crossroads.SIDE, Crossing.DEPTH));
        assertEquals(Way.ON, Crossroads.at(Crossroads.SIDE, Crossing.DEPTH));
        assertEquals(Way.STAY, Crossroads.at(0, Crossing.DEPTH), "between the portals");
        assertEquals(Way.STAY, Crossroads.at(Crossroads.SIDE, 0), "in front of the portal");
    }

    @Test
    void aDuetGoesOnlyWhereBothWantTo() {
        assertEquals(Way.ON, Crossroads.agreed(List.of(Way.ON)));
        assertEquals(Way.OUT, Crossroads.agreed(List.of(Way.OUT, Way.OUT)));
        assertEquals(Way.STAY, Crossroads.agreed(List.of(Way.ON, Way.OUT)));
        assertEquals(Way.STAY, Crossroads.agreed(List.of(Way.ON, Way.STAY)));
    }

    /** WildsTest walks over all of the open ground, so the portals only have to stand on it. */
    @Test
    void portalsStandOnOpenGround() {
        for (int floor = 0; floor < Chart.BOSS_FLOOR; floor++) {
            int[] out = Vault.wayOut(floor);
            for (int hall = 0; hall < 3; hall++) open(Vault.shape(0, floor), hall, out[0], out[1]);
        }
        for (int side : new int[] {-1, 1}) open(Wilds.Shape.ROUND, 0, side * Crossroads.SIDE, -Crossing.DEPTH);
    }

    private static void open(Wilds.Shape shape, int hall, double x, double z) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = 0; dz <= 3; dz++) {
                String spot = shape + " " + hall + " at " + (x + dx) + "," + (z + dz);
                assertTrue(shape.edge(x + dx, z + dz) < -.5, "in the cliffs: " + spot);
                if (shape == Wilds.Shape.HALL)
                    assertFalse(
                            Vault.obstacle(hall, (int) Math.abs(x + dx), (int) Math.abs(z + dz)),
                            "in a pillar: " + spot);
            }
    }

    @Test
    void theWayOutIsFarFromTheWaysOn() {
        for (int lane = 0; lane < Chart.LANES; lane++)
            for (int floor = 0; floor < Chart.BOSS_FLOOR; floor++) {
                int[] out = Vault.wayOut(floor);
                double apart = Math.hypot(out[0] - Crossing.offset(lane), out[1] + Crossing.DEPTH);
                assertTrue(apart > 5, "floor " + floor + " lane " + lane + ": " + apart);
            }
    }
}
