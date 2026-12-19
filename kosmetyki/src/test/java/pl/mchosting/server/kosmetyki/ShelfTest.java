package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ShelfTest {

    @Test
    void everyCosmeticLiesOnAShelfOfItsCategory() {
        for (Cosmetic cosmetic : Cosmetic.values()) {
            assertEquals(cosmetic.slot(), Shelf.of(cosmetic).slot(), cosmetic.name());
        }
        for (Slot slot : Slot.values()) {
            assertTrue(Shelf.CATEGORIES.contains(slot), slot.name());
            assertTrue(!Shelf.filled(slot).isEmpty() && Shelf.in(slot).size() <= 4, slot.name());
        }
    }

    /**
     * The pictures of the resource pack are numbered like the enums, and the catalog puts every product on
     * the same shelf as the shop: shop3.py writes down what it drew.
     */
    @Test
    void resourcePackHasAPictureForEveryTabAndCosmetic() throws IOException {
        List<String> expected = new ArrayList<>();
        for (int category = 0; category < Shelf.CATEGORIES.size(); category++) {
            for (Shelf shelf : Shelf.in(Shelf.CATEGORIES.get(category))) {
                expected.add("tab " + category + " " + shelf.number() + " " + shelf.title());
            }
        }
        for (Cosmetic cosmetic : Cosmetic.values()) {
            expected.add("product " + cosmetic.ordinal() + " " + cosmetic.name() + " "
                    + Shelf.of(cosmetic).number());
        }
        Path layout = Path.of("..", "resourcepack", "shop3-layout.txt");
        assertEquals(expected, Files.readAllLines(layout, StandardCharsets.UTF_8));
    }
}
