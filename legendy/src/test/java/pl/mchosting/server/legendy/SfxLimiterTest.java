package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.SfxLimiter.Priority;

class SfxLimiterTest {
    @Test
    void aQuietFightPlaysEverything() {
        SfxLimiter limiter = new SfxLimiter();
        for (Priority priority : Priority.values()) assertEquals(1, limiter.admit(10, priority, 0.2));
    }

    @Test
    void companionsGoFirstThenOtherPlayersThenAccents() {
        SfxLimiter limiter = new SfxLimiter();
        // Four companions shoot at once, each at 0.35.
        assertEquals(1, limiter.admit(0, Priority.COMPANION, 0.35));
        assertEquals(1, limiter.admit(0, Priority.COMPANION, 0.35));
        assertEquals(1, limiter.admit(0, Priority.COMPANION, 0.35));
        assertEquals(1, limiter.admit(0, Priority.COMPANION, 0.35));
        // The fifth and later ones are turned down, then dropped.
        assertEquals(Priority.COMPANION.duck, limiter.admit(0, Priority.COMPANION, 0.35));
        for (int i = 0; i < 20; i++) limiter.admit(0, Priority.COMPANION, 0.35);
        assertEquals(0, limiter.admit(1, Priority.COMPANION, 0.35));
        // Companions alone never silence another player's attack or the listener's own.
        assertEquals(1, limiter.admit(1, Priority.OTHER, 0.7));
        assertEquals(1, limiter.admit(1, Priority.OWN, 1));

        SfxLimiter loud = new SfxLimiter();
        for (int i = 0; i < 3; i++) assertEquals(1, loud.admit(0, Priority.OWN, 1));
        assertEquals(0, loud.admit(0, Priority.COMPANION, 0.35));
        assertEquals(Priority.OTHER.duck, loud.admit(0, Priority.OTHER, 0.7));
        assertEquals(1, loud.admit(0, Priority.ACCENT, 0.8));
        assertEquals(1, loud.admit(0, Priority.OWN, 1));
        assertEquals(0, loud.admit(0, Priority.OTHER, 0.7));
        assertEquals(Priority.ACCENT.duck, loud.admit(0, Priority.ACCENT, 0.8));
    }

    @Test
    void theListenersOwnAttackIsNeverDropped() {
        SfxLimiter limiter = new SfxLimiter();
        for (int i = 0; i < 40; i++) assertTrue(limiter.admit(3, Priority.OWN, 1) > 0);
        assertEquals(Priority.OWN.duck, limiter.admit(3, Priority.OWN, 1));
        assertEquals(0, limiter.admit(3, Priority.ACCENT, 1));
    }

    @Test
    void noMoreThanACapOfForeignSoundsInOneWindow() {
        SfxLimiter limiter = new SfxLimiter();
        int played = 0;
        for (int i = 0; i < 100; i++) if (limiter.admit(i / 25, Priority.ACCENT, 0.02) > 0) played++;
        assertEquals(SfxLimiter.MOST, played);
    }

    @Test
    void theWindowForgets() {
        SfxLimiter limiter = new SfxLimiter();
        for (int i = 0; i < 10; i++) limiter.admit(0, Priority.OWN, 1);
        assertEquals(0, limiter.admit(SfxLimiter.WINDOW - 1, Priority.OTHER, 0.7));
        assertEquals(1, limiter.admit(SfxLimiter.WINDOW, Priority.OTHER, 0.7));
        assertEquals(1, limiter.admit(SfxLimiter.WINDOW, Priority.COMPANION, 0.35));
        // A slot of the ring is reused after exactly one window; old load must not leak into it.
        assertEquals(1, limiter.admit(3 * SfxLimiter.WINDOW, Priority.COMPANION, 0.35));
    }
}
