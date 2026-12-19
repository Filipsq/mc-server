package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.Cosmetics;

class CosmeticTest {

    @Test
    void idsAreValidUniqueAndLookUp() {
        Set<String> ids = new HashSet<>();
        for (Cosmetic cosmetic : Cosmetic.values()) {
            assertTrue(Cosmetics.isValidId(cosmetic.id()));
            assertTrue(ids.add(cosmetic.id()));
            assertEquals(cosmetic, Cosmetic.byId(cosmetic.id()).orElseThrow());
        }
        for (Slot slot : Slot.values()) {
            assertTrue(Cosmetic.in(slot).size() >= 4);
        }
        assertEquals(Cosmetic.values().length, ids.size());
        assertEquals(
                Cosmetic.values().length,
                Arrays.stream(Cosmetic.values()).map(Cosmetic::id).distinct().count());
    }

    /** Everything of a section fits its window, and each section has its own window picture. */
    @Test
    void sectionsFitTheShop() {
        Set<Integer> windows = new HashSet<>();
        windows.add(Pack.SETS_WINDOW);
        for (Slot slot : Slot.values()) {
            assertTrue(Cosmetic.in(slot).size() <= ShopMenu.SECTION_MAX, slot.name());
            assertEquals(
                    Cosmetic.in(slot).size(), ShopMenu.spaced(Cosmetic.in(slot).size()).length);
            assertTrue(windows.add(Pack.sectionWindow(slot)), slot.name());
        }
        assertTrue(Slot.values().length <= ShopGlyphs.MAX_TILES);
    }

    @Test
    void headwearHasModels() {
        for (Cosmetic cosmetic : Cosmetic.in(Slot.GLOWA)) {
            assertTrue(CosmeticLook.hasModel(cosmetic), cosmetic.name());
            assertTrue(cosmetic.model().startsWith("kosmetyki/glowa_"), cosmetic.name());
        }
    }
}
