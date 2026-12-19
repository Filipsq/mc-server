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

    /** Capes swing, backpacks are stiff, wings and cloaks are drawn by the game; only the back has a mount. */
    @Test
    void backThingsKnowHowTheyAreWorn() {
        assertEquals(BackMount.CAPE, Cosmetic.PELERYNA_BOHATERA.mount());
        assertEquals(BackMount.CAPE, Cosmetic.PELERYNA_ZORZY_POLARNEJ.mount());
        assertEquals(BackMount.WINGS, Cosmetic.SKRZYDLA_FENIKSA.mount());
        assertEquals(BackMount.WINGS, Cosmetic.PLASZCZ_ZORZY.mount());
        assertEquals(BackMount.PACK, Cosmetic.PLECAK_LISEK.mount());
        assertEquals("peleryna.skrzydla_feniksa", Cosmetic.SKRZYDLA_FENIKSA.id());
        assertEquals(
                "kosmetyki/zestaw/rekawice_ogniste__skrzydla_feniksa",
                Pack.glovesWithWings(Cosmetic.REKAWICE_OGNISTE, Cosmetic.SKRZYDLA_FENIKSA));
        for (Cosmetic cosmetic : Cosmetic.values()) {
            assertEquals(cosmetic.slot() == Slot.PELERYNA, cosmetic.mount() != null, cosmetic.name());
        }
    }
}
