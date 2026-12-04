package pl.mchosting.server.znajomi;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class AgoTest {

    private static final Instant BASE = Instant.ofEpochSecond(1_000_000);

    @Test
    void formatsElapsedDurationsInPolish() {
        assertEquals("przed chwilą", Ago.format(Duration.between(BASE, BASE)));
        assertEquals("przed chwilą", Ago.format(Duration.between(BASE, BASE.minusSeconds(30))));
        assertEquals("5 min temu", Ago.format(Duration.between(BASE, BASE.plus(Duration.ofMinutes(5)))));
        assertEquals("3 godz. temu", Ago.format(Duration.between(BASE, BASE.plus(Duration.ofHours(3)))));
        assertEquals("1 dzień temu", Ago.format(Duration.between(BASE, BASE.plus(Duration.ofHours(30)))));
        assertEquals("3 dni temu", Ago.format(Duration.between(BASE, BASE.plus(Duration.ofDays(3)))));
    }
}
