package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The end of the map, and where the boats from a settlement come out. */
class EdgeTest {

    /** Somewhere far from all islands on every side of the map, and where one looks who sails out there. */
    private static final double[][] SIDES = {
        {Sea.WEST + 60, 420, 90}, {Sea.EAST - 60, 300, 270}, {-200, Sea.NORTH + 60, 180}, {-150, Sea.SOUTH - 60, 0}
    };

    /** Whoever only holds W has to come back from the end of the map; without the turn of the look they would hang there. */
    @ParameterizedTest
    @EnumSource
    void whoeverHoldsTheKeyComesBackFromTheEndOfTheMap(Boat boat) {
        BoatLook size = BoatLook.of(boat);
        double turn = (6.4 - size.length() * 0.32) * (boat.trait == Trait.START ? 2 : 1);
        for (double[] side : SIDES) {
            for (int off = -50; off <= 50; off += 25) {
                Hull hull = new Hull(size.length(), size.width(), (x, z) -> false, side[0], side[1], side[2] + off);
                double look = side[2] + off;
                boolean turned = false;
                int inside = 0;
                int ticks = 0;
                while (!turned
                        || inside > 0 && Edge.at(hull.x(), hull.z(), Boat.WIDMO).isPresent()) {
                    Optional<Edge> edge = Edge.at(hull.x(), hull.z(), Boat.WIDMO);
                    if (edge.isPresent()) {
                        inside++;
                        if (!turned && edge.get().depth() > Edge.TURNS) {
                            turned = true;
                            look = edge.get().back();
                        }
                    }
                    hull.sail(Hull.Helm.ahead(look), boat.speed / 20, turn, false, edge);
                    ticks++;
                    assertTrue(ticks < 1_500, boat + " never gets there or back, look " + look);
                    assertTrue(Sea.inside(hull.x(), hull.z()), boat + " leaves the map");
                }
                assertTrue(inside < 20 * 14, boat + " needs " + inside / 20 + " s to come back");
            }
        }
    }

    @Test
    void theWordsNameTheRightSide() {
        Map<String, Edge> sides = Map.of(
                "na wschodzie", Edge.at(Sea.WEST + 5, 420, Boat.TRATWA).orElseThrow(),
                "na zachodzie", Edge.at(Sea.EAST - 5, 300, Boat.TRATWA).orElseThrow(),
                "na południu", Edge.at(-200, Sea.NORTH + 5, Boat.WIDMO).orElseThrow(),
                "na północy", Edge.at(-150, Sea.SOUTH - 5, Boat.TRATWA).orElseThrow());
        sides.forEach((side, edge) -> {
            assertTrue(edge.words().contains(side), edge.words());
            assertTrue(Texts.width(edge.words(), false) * 2 <= Texts.SCREEN, edge.words());
        });
    }

    /** Boats from a settlement came out with the bow to the end of the map, only a few blocks before it. */
    @ParameterizedTest
    @EnumSource
    void fromASettlementTheWayLeadsToTheOtherIslands(Boat boat) {
        BoatLook size = BoatLook.of(boat);
        Hull hull = new Hull(size.length(), size.width(), TrackTest::land, Gates.OUT_X, Gates.PORT_Z, Gates.OUT_YAW);
        assertTrue(hull.afloat());
        assertTrue(hull.open(Gates.OUT_YAW, 100) >= 100, "something is in the way");
        double x = hull.x();
        for (int tick = 0; tick < 400 && x - hull.x() < 100; tick++) {
            Optional<Edge> edge = Edge.at(hull.x(), hull.z(), Boat.TRATWA);
            assertTrue(edge.isEmpty(), "a current after " + (x - hull.x()) + " blocks");
            hull.sail(Hull.Helm.ahead(Gates.OUT_YAW), boat.speed / 20, 4, false, edge);
            assertTrue(hull.x() < Gates.PORT_X - 6, "it goes through the gate again");
        }
        assertTrue(x - hull.x() > 60, boat + " came only " + (x - hull.x()) + " blocks far");
    }
}
