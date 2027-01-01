package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The round signs over the sellers and the arrows on the market. */
class SignsTest {

    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting", "items", "lowisko");

    private static List<Isle.Stand> all() {
        List<Isle.Stand> all = new ArrayList<>(Market.islanders());
        all.addAll(Lagoon.stands(0));
        return all;
    }

    private static boolean solid(double x, double y, double z) {
        return !HarbourTest.free((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
    }

    @Test
    void everybodyHasASignOfTheirOwn() {
        List<Signs.Look> seen = new ArrayList<>();
        for (Isle.Role role : Isle.Role.values()) {
            Signs.Look look = Signs.look(role);
            assertTrue(Files.exists(PACK.resolve(look.model() + ".json")), look.model());
            assertTrue(look.words().length() <= 13, look.words());
            assertTrue(seen.stream()
                    .noneMatch(other ->
                            other.model().equals(look.model()) || other.words().equals(look.words())));
            seen.add(look);
        }
    }

    @Test
    void aSignFloatsInTheOpenOverTheRoofs() {
        for (Isle.Stand stand : all()) {
            double low = Signs.over(stand, SignsTest::solid);
            assertTrue(low >= Signs.LOW && low < Signs.TOP, stand + " " + low);
            double half = Signs.WIDE / 2;
            for (double up = 0; up <= Signs.HIGH; up += 0.5) {
                for (double dx = -half; dx <= half; dx += half / 2) {
                    for (double dz = -half; dz <= half; dz += half / 2) {
                        double y = stand.y() + low + up;
                        assertFalse(
                                solid(Signs.x(stand) + dx, y, Signs.z(stand) + dz),
                                stand + " " + up + " " + dx + " " + dz);
                    }
                }
            }
        }
    }

    @Test
    void everyArrowPointsAtWhomItNames() {
        for (Signs.Arrow arrow : Signs.ARROWS) {
            Square.Seller to = Square.SELLERS.stream()
                    .filter(seller -> seller.role() == arrow.role())
                    .findFirst()
                    .orElseThrow();
            double turn = Signs.turn(arrow);
            double far = Math.hypot(to.x() - Signs.POST_X, to.z() - Signs.POST_Z);
            String name = arrow.role().name();
            assertEquals(to.x(), Signs.POST_X + Math.cos(turn) * far, 1e-6, name);
            assertEquals(to.z(), Signs.POST_Z - Math.sin(turn) * far, 1e-6, name);
            assertTrue(Math.abs(to.x()) > 30, "whoever stands near needs no arrow: " + arrow.role());
        }
    }

    /** The boards to one side are above each other, and nothing of the market is in their place, no portal either. */
    @Test
    void thePostStandsInTheOpen() {
        for (Signs.Arrow one : Signs.ARROWS) {
            for (Signs.Arrow other : Signs.ARROWS) {
                boolean beside = Math.cos(Signs.turn(one)) * Math.cos(Signs.turn(other)) > 0;
                assertTrue(one == other || !beside || Math.abs(one.high() - other.high()) >= 0.7);
            }
            double turn = Signs.turn(one);
            for (double out = -0.6; out <= 3; out += 0.25) {
                double x = Signs.POST_X + Math.cos(turn) * out;
                double z = Signs.POST_Z - Math.sin(turn) * out;
                for (int y = Harbour.DECK + 1; y <= Harbour.DECK + 5; y++) {
                    assertFalse(solid(Lagoon.middle(0) + x, y, z), one.role() + " " + out + " " + y);
                }
                assertTrue(solid(Lagoon.middle(0) + x, Harbour.DECK, z));
                assertFalse(Portals.on((int) Math.floor(x), (int) Math.floor(z)), one.role() + " " + out);
            }
        }
    }
}
