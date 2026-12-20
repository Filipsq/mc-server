package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.Cosmetics;

class CourtShowTest {

    @Test
    void tenShowsOfEveryKind() {
        for (CourtShow.Stage stage : CourtShow.Stage.values()) {
            long count = Arrays.stream(CourtShow.values())
                    .filter(show -> show.stage == stage)
                    .count();
            assertEquals(10, count, stage.name());
        }
    }

    @Test
    void idsBoughtBeforeStayTheSame() {
        // Players own these: they must never change.
        assertEquals("smecz_wejscie.vortex", CourtShow.VORTEX.id());
        assertEquals("smecz_wejscie.comets", CourtShow.COMETS.id());
        assertEquals("smecz_wygrana.crown", CourtShow.CROWN.id());
        assertEquals("smecz_wygrana.rainbow", CourtShow.RAINBOW.id());
    }

    @Test
    void idsAreUniqueAndValid() {
        Set<String> ids = new HashSet<>();
        for (CourtShow show : CourtShow.values()) {
            assertTrue(Cosmetics.isValidId(show.id()), show.id());
            assertTrue(ids.add(show.id()), show.id());
            assertTrue(show.finaleTick() > 0 && show.finaleTick() % 2 == 0, show.name());
        }
    }
}
