package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class NameplateTest {

    private static final Path FIGURES = Path.of("..", "core", "src", "main", "resources", "postacie");
    private static final Isle.Stand STAND = new Isle.Stand(Isle.Role.RYBAK, Island.PORT, .5, 64, .5, 0);

    /** Everybody with a name over their head. */
    private static List<Isle.Stand> all() {
        List<Isle.Stand> all = new ArrayList<>(Sea.stands());
        all.add(Market.HOST);
        all.addAll(Lagoon.stands(0));
        return all;
    }

    private static double top(Isle.Role role) throws IOException {
        String figure = Files.readAllLines(FIGURES.resolve(Market.figure(role) + ".txt")).stream()
                .filter(line -> line.startsWith("figura "))
                .findFirst()
                .orElseThrow();
        return Double.parseDouble(figure.split(" ")[3]) / 16;
    }

    private static boolean solid(double x, double y, double z) {
        return !HarbourTest.free((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
    }

    @Test
    void noNameHangsInARoof() throws IOException {
        for (Isle.Stand stand : all()) {
            double wide = Market.wide(Market.name(stand.role()));
            Nameplate plate = Nameplate.of(stand, Market.over(top(stand.role())), wide, NameplateTest::solid);
            assertEquals(0, plate.hidden(stand, wide, NameplateTest::solid), stand + " " + plate);
            assertTrue(plate.up() >= 2.3, stand + ": nobody walks into it: " + plate);
        }
    }

    @Test
    void itStaysOverTheHeadWhereNothingIsInTheWay() {
        assertEquals(new Nameplate(0, 3), Nameplate.of(STAND, 3, 2, (x, y, z) -> false));
    }

    @Test
    void itComesOutFromUnderALowRoof() {
        // A roof three blocks over the ground that ends before the counter, half a block in front of the feet.
        Nameplate.Solid roof = (x, y, z) -> y >= 67 && z < 1;
        Nameplate plate = Nameplate.of(STAND, 3.1, 2, roof);
        assertTrue(plate.ahead() > 0);
        assertEquals(0, plate.hidden(STAND, 2, roof));
        assertEquals(.5, plate.x(STAND), 1e-9);
        assertEquals(.5 + plate.ahead(), plate.z(STAND), 1e-9, "it looks south");
    }

    @Test
    void whereNothingIsFreeTheLeastHiddenPlaceIsTaken() {
        Nameplate.Solid low = (x, y, z) -> y >= 66.6;
        Nameplate plate = Nameplate.of(STAND, 2.75, 2, low);
        assertTrue(plate.hidden(STAND, 2, low) < new Nameplate(0, 2.75).hidden(STAND, 2, low));
    }
}
