package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Whoever comes from the pier or crosses the square of the port reads every sign and every name there in full. */
class PortViewTest {

    private static final Path FIGURES = Path.of("..", "core", "src", "main", "resources", "postacie");
    private static final double EYES = Harbour.DECK + 1 + 1.62;

    private static final List<Isle.Stand> SELLERS = Market.islanders().stream()
            .filter(stand -> stand.island() == Island.PORT)
            .toList();

    private static boolean solid(double x, double y, double z) {
        return !HarbourTest.free((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
    }

    private static double top(Isle.Stand stand) throws IOException {
        String figure = Files.readAllLines(FIGURES.resolve(Market.figure(stand.role()) + ".txt")).stream()
                .filter(line -> line.startsWith("figura "))
                .findFirst()
                .orElseThrow();
        return Double.parseDouble(figure.split(" ")[3]) / 16;
    }

    /** How much of an upright board that looks at the eyes is hidden by blocks: 0 to 1. */
    private static double hidden(double eyeX, double eyeZ, double x, double low, double z, double wide, double high) {
        double away = Math.hypot(x - eyeX, z - eyeZ);
        int hit = 0;
        for (double side = -1; side <= 1; side += 0.25) {
            for (double up = 0.05; up < 1; up += 0.3) {
                double toX = x - (z - eyeZ) / away * side * wide / 2;
                double toZ = z + (x - eyeX) / away * side * wide / 2;
                double toY = low + up * high;
                int steps = (int) (away * 10);
                for (int step = 0; step <= steps; step++) {
                    double part = step / (double) steps;
                    if (solid(eyeX + (toX - eyeX) * part, EYES + (toY - EYES) * part, eyeZ + (toZ - eyeZ) * part)) {
                        hit++;
                        break;
                    }
                }
            }
        }
        return hit / 36.0;
    }

    @Test
    void everySignAndNameIsSeenFromThePierAndTheSquare() throws IOException {
        List<String> wrong = new ArrayList<>();
        for (Isle.Stand stand : SELLERS) {
            boolean pier = stand.x() < 9;
            double wide = Market.wide(Market.name(stand));
            Nameplate plate = Nameplate.of(stand, Market.over(top(stand)), wide, PortViewTest::solid);
            double sign = stand.y() + Signs.over(stand, PortViewTest::solid);
            for (double x = pier ? -30.5 : -12.5; x <= (pier ? 6.5 : 22.5); x += 3) {
                for (double z = -1.5; z <= 2.5; z += 2) {
                    // Right below one looks up at a roof, and beside a stall at its end.
                    double away = Math.hypot(x - stand.x(), z - stand.z());
                    double angle = Math.toDegrees(Math.acos((-Math.sin(Math.toRadians(stand.yaw())) * (x - stand.x())
                                    + Math.cos(Math.toRadians(stand.yaw())) * (z - stand.z()))
                            / away));
                    if (away > 9) {
                        double hidden = hidden(x, z, Signs.x(stand), sign, Signs.z(stand), Signs.wide(stand), 3.5);
                        if (hidden > 0) {
                            wrong.add("sign " + stand.role() + " from " + x + " " + z + ": " + hidden);
                        }
                    }
                    if (angle < 60) {
                        double hidden = hidden(
                                x, z, plate.x(stand), stand.y() + plate.up(), plate.z(stand), wide, Nameplate.HIGH);
                        if (hidden > 0) {
                            wrong.add("name " + stand.role() + " from " + x + " " + z + ": " + hidden);
                        }
                    }
                }
            }
        }
        assertEquals(List.of(), wrong);
    }

    /** What the finished world is brought up to, see {@link Refit}, has all that belongs to the sellers. */
    @Test
    void everyStallIsInTheChunksThatChange() {
        for (Isle.Stand stand : SELLERS) {
            for (int side : new int[] {-1, 1}) {
                for (double at : new double[] {stand.x() + side * 3.4, stand.z() + side * 3.4}) {
                    int chunk = (int) Math.floor(at) >> 4;
                    assertTrue(chunk >= Refit.FIRST && chunk <= Refit.LAST, stand + " " + at);
                }
            }
        }
        // And the head of the pier with the mooring posts before it.
        assertTrue((Pier.HEAD_WEST - 7) >> 4 >= Refit.WEST && -15 >> 4 >= Refit.FIRST && 15 >> 4 <= Refit.LAST);
    }
}
