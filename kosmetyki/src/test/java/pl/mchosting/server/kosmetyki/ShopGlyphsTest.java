package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class ShopGlyphsTest {

    @Test
    void moveUsesBitCharacters() {
        assertEquals("", ShopGlyphs.move(0));
        assertEquals(String.valueOf((char) 0xF811), ShopGlyphs.move(1));
        assertEquals(String.valueOf((char) 0xF801), ShopGlyphs.move(-1));
        assertThrows(IllegalArgumentException.class, () -> ShopGlyphs.move(512));
    }

    @Test
    void slotsOfTiles() {
        assertArrayEquals(new int[] {18, 19, 27, 28}, ShopGlyphs.slots(0));
        assertArrayEquals(new int[] {36, 37, 45, 46}, ShopGlyphs.slots(4));
        assertThrows(
                IllegalArgumentException.class,
                () -> ShopGlyphs.title(List.of("1", "2", "3", "4", "5", "6", "7", "8", "9")));
    }
}
