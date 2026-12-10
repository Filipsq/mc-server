package pl.mchosting.server.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class CosmeticsTest {

    @Test
    void ownsAndWears() {
        Cosmetics bought = Cosmetics.NONE.withOwned("skrzydla.aniola");
        assertTrue(bought.owns("skrzydla.aniola"));
        Cosmetics worn = bought.withWorn("skrzydla", Optional.of("skrzydla.aniola"));
        assertEquals(Optional.of("skrzydla.aniola"), worn.worn("skrzydla"));
        assertTrue(worn.withWorn("skrzydla", Optional.empty()).worn("skrzydla").isEmpty());
        assertThrows(
                IllegalArgumentException.class,
                () -> Cosmetics.NONE.withWorn("skrzydla", Optional.of("skrzydla.aniola")));
    }

    @Test
    void ids() {
        assertTrue(Cosmetics.isValidId("skrzydla.aniola"));
        assertFalse(Cosmetics.isValidId("Skrzydla"));
        assertFalse(Cosmetics.isValidId("a..b"));
        assertFalse(Cosmetics.isValidId(""));
        assertFalse(Cosmetics.isValidId(null));
    }
}
