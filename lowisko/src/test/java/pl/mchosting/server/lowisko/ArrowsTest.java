package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

/** How somebody goes along the golden arrows. */
final class ArrowsTest {

    private static final List<Vector> WAY =
            List.of(new Vector(0, 64, 0), new Vector(10, 64, 0), new Vector(10, 64, 10));

    @Test
    void aPlaceAheadOnTheWay() {
        assertEquals(new Vector(4, 64, 0), Arrows.along(WAY, 4));
        assertEquals(new Vector(10, 64, 3), Arrows.along(WAY, 13));
        // It is shorter than that.
        assertEquals(new Vector(10, 64, 10), Arrows.along(WAY, 50));
        assertEquals(new Vector(0, 64, 0), Arrows.along(WAY.subList(0, 1), 4));
    }

    @Test
    void theCornerThatComesNext() {
        assertEquals(1, Arrows.next(new Vector(3, 64, 1), WAY));
        assertEquals(2, Arrows.next(new Vector(9, 64, 4), WAY));
        assertEquals(2, Arrows.next(new Vector(12, 64, 14), WAY));
    }
}
