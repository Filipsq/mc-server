package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
    }
}
