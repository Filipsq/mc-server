package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The keys of the fight: every press counts once, however long or short it is. */
final class KeyboardTest {

    @Test
    void aKeyThatStaysDownCountsOnce() {
        Keyboard keys = new Keyboard();
        keys.now(true, false, false, false, false);
        keys.now(true, false, false, false, false);
        keys.now(true, false, false, false, true);
        assertEquals(List.of(Order.LEFT, Order.LAND), keys.taken());
        keys.now(true, false, false, false, true);
        assertEquals(List.of(), keys.taken());
        keys.now(false, false, false, false, true);
        keys.now(true, false, false, false, true);
        assertEquals(List.of(Order.LEFT), keys.taken());
    }

    /** Whoever hits a key between two looks has hit it. */
    @Test
    void aShortPressIsNotLost() {
        Keyboard keys = new Keyboard();
        keys.now(false, true, false, false, false);
        keys.now(false, false, false, false, false);
        keys.now(false, false, true, false, false);
        keys.now(false, false, false, true, false);
        keys.now(false, true, false, false, false);
        assertEquals(List.of(Order.RIGHT, Order.UP, Order.DOWN, Order.RIGHT), keys.taken());
        assertEquals(List.of(), keys.taken());
    }
}
